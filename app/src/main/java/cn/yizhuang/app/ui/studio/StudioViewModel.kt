package cn.yizhuang.app.ui.studio

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.yizhuang.app.LocalLibrary
import cn.yizhuang.app.YizhuangApplication
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.LoadState
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel @JvmOverloads constructor(
    application: Application,
    val library: LocalLibrary = (application as YizhuangApplication).guest,
    accountNickname: String? = null,
) : AndroidViewModel(application) {
    private val repo = library.studio
    private val gateway = AssistantGateway()
    private val retry = MutableStateFlow(0)
    val loadError = MutableStateFlow(false)
    private fun <T> observed(flow: Flow<T>, initial: T) = retry.flatMapLatest { flow.catch { loadError.value = true } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initial)
    private val accountDefaults = StudioProfile(accountNickname?.let { mapOf("nickname" to it) }.orEmpty())
    val profile = observed(repo.profile.map { local ->
        if (local["nickname"].isBlank()) StudioProfile(local.values + accountDefaults.values) else local
    }, accountDefaults)
    val inventory = observed(library.inventory.items, emptyList())
    val messages = observed(repo.messages, emptyList())
    val favorites = observed(repo.favorites, emptyList())
    val preferences = observed(repo.preferences, emptyList())
    val sessions = observed(repo.sessions, emptyList())
    private var chatJob: Job? = null
    val busy = MutableStateFlow(false)
    val chatBusy = MutableStateFlow(false)
    val chatError = MutableStateFlow<String?>(null)
    val recommendation = MutableStateFlow<OutfitRecommendation?>(null)
    val recommendationError = MutableStateFlow<String?>(null)
    val privateMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val delayed = MutableStateFlow<List<String>>(emptyList())
    val delayedLookId = MutableStateFlow<String?>(null)
    val draft = MutableStateFlow("")
    val events = Channel<String>(Channel.BUFFERED)
    val serviceStatus = MutableStateFlow("")
    val scene get() = profile.value["scene"].ifBlank { StudioCatalog.scenes.first() }
    val style get() = profile.value["style"].ifBlank { StudioCatalog.styles.first() }
    fun remaining(profile: StudioProfile = this.profile.value): Int =
        if (profile["quota_day"] != LocalDate.now().toString()) 40 else (40 - (profile["quota_used"].toIntOrNull() ?: 0)).coerceAtLeast(0)

    init {
        viewModelScope.launch {
            try { repo.profile.first().let { if (draft.value.isBlank()) draft.value = it["chat_draft"] } }
            catch (_: Exception) { loadError.value = true }
        }
        viewModelScope.launch {
            try { repo.messages.first().filter { it.status == "sending" }.forEach { repo.message(it.copy(status = "failed")) } }
            catch (_: Exception) { loadError.value = true }
        }
    }
    fun retryLoad() { loadError.value = false; retry.update { it + 1 } }
    private fun work(block: suspend () -> Unit) { viewModelScope.launch {
        try { block() } catch (e: CancellationException) { throw e }
        catch (_: Exception) { events.send(StudioCopy.ViewModel001) }
    } }
    fun set(key: String, value: String) = work { repo.set(key, value); if (key in setOf("scene", "style", "mode", "service_url")) recommendation.value = null }
    fun recordSkin(result: String) = work {
        val history = runCatching { JSONArray(repo.profile.first()["skin_history"]) }.getOrDefault(JSONArray())
        history.put(JSONObject().put("time", java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))).put("result", result))
        repo.setAll(mapOf("skin_result" to result, "skin_history" to history.toString()))
    }
    fun saveInfo(values: Map<String, String>) = work {
        val age = values["age"].orEmpty()
        require(age.isBlank() || (age.toIntOrNull() ?: -1) in 1..120)
        repo.setAll(values.mapValues { it.value.trim() }); events.send(StudioCopy.ViewModel002)
    }
    fun updateDraft(text: String) { draft.value = text.take(2000); if (!profile.value.privateMode) set("chat_draft", draft.value) }
    fun preference(text: String, id: String? = null) = work {
        if (text.trim().isNotEmpty()) repo.preference(UserPreference(id = id ?: java.util.UUID.randomUUID().toString(), content = text.trim().take(300)))
        recommendation.value = null
    }
    fun removePreference(id: String) = work { repo.removePreference(id); recommendation.value = null }
    fun clearPreferences() = work { repo.clearPreferences(); recommendation.value = null }
    fun deleteItem(id: String) = work { library.inventory.delete(id); recommendation.value = null; events.send(StudioCopy.ViewModel003) }
    fun hideSample(id: String) = set("hidden_samples", (profile.value["hidden_samples"].split('|') + id).distinct().joinToString("|"))
    fun resetSamples() = set("hidden_samples", "")
    fun generate(onDone: () -> Unit = {}) {
        if (busy.value) return
        busy.value = true; recommendationError.value = null
        viewModelScope.launch {
            try {
                recommendation.value = gateway.outfit(inventory.value, preferences.value, profile.value, scene, style)
                onDone()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { recommendationError.value = e.message ?: StudioCopy.ViewModel004 }
            finally { busy.value = false }
        }
    }
    fun favorite(outfit: OutfitRecommendation) = work {
        val json = JSONObject().put("items", JSONArray(outfit.items.map { JSONObject().put("id", it.id).put("name", it.name) }))
            .put("reason", outfit.reason).put("colors", outfit.colorNote).put("demo", outfit.demo)
        repo.favorite(Favorite(outfit.id, "outfit", "${outfit.scene} × ${outfit.style}", json.toString()))
        events.send(StudioCopy.ViewModel005)
    }
    fun favoriteLook(look: MakeupLook) = work { repo.favorite(Favorite("look-${look.id}", "look", look.title, look.id)); events.send(StudioCopy.ViewModel006) }
    fun removeFavorite(id: String) = work { repo.removeFavorite(id) }
    fun session(look: MakeupLook) = sessions.value.firstOrNull { it.lookId == look.id } ?: TutorialSession(look.id)
    fun choose(look: MakeupLook, choice: String, onDone: () -> Unit) = work {
        val missing = RecommendationRules.matchSupplies(look.required, inventory.value).filter { it.owned.isEmpty() && it.substitutes.isEmpty() }.map { it.purpose }
        repo.updateSession(look.id) { TutorialRules.choose(it, choice, missing) }; onDone()
    }
    fun step(look: MakeupLook, index: Int, completed: Boolean = false) = work {
        repo.updateSession(look.id) { it.copy(currentStep = index.coerceIn(0, look.steps.lastIndex), completed = completed, updatedAt = System.currentTimeMillis()) }
    }
    fun leaveTutorial(look: MakeupLook, onDone: () -> Unit) = work {
        var panel: List<String> = emptyList()
        repo.updateSession(look.id) { current -> TutorialRules.leave(current).let { panel = it.second; it.first } }
        if (panel.isNotEmpty()) { delayedLookId.value = look.id; delayed.value = panel }
        onDone()
    }
    fun restartTutorial(look: MakeupLook, onDone: () -> Unit) = work { repo.session(TutorialSession(look.id)); onDone() }
    fun cancelDelayed(look: MakeupLook) = work { repo.updateSession(look.id) { TutorialRules.choose(it, "no", emptyList()) }; delayed.value = emptyList(); delayedLookId.value = null }
    fun closeDelayed() { delayed.value = emptyList(); delayedLookId.value = null }
    fun facePhoto(uri: Uri?) = work {
        val previous = profile.value["face_photo"]
        val imported = uri?.let { library.inventory.images.import(it) }
        try { repo.set("face_photo", imported.orEmpty()) }
        catch (e: Exception) { library.inventory.images.delete(imported); throw e }
        library.inventory.images.delete(previous)
    }
    fun send(retry: ChatMessage? = null) {
        if (chatBusy.value) return
        val text = retry?.content ?: draft.value.trim()
        if (text.isBlank()) return
        if (remaining() <= 0) { chatError.value = StudioCopy.ViewModel007; return }
        chatBusy.value = true; chatError.value = null
        val private = profile.value.privateMode
        val user = retry?.copy(status = "sending") ?: ChatMessage(role = "user", content = text, status = "sending")
        chatJob = viewModelScope.launch {
            suspend fun store(message: ChatMessage) {
                if (private) privateMessages.update { list -> (list.filter { it.id != message.id } + message).sortedBy { it.createdAt } }
                else repo.message(message)
            }
            try {
                store(user)
                val reply = gateway.chat(user.id, text, inventory.value, preferences.value, profile.value, scene, style)
                store(user.copy(status = "sent"))
                store(ChatMessage(id = "reply-${user.id}", role = "assistant", content = (if (reply.demo && !reply.content.startsWith(StudioCopy.ViewModel008)) StudioCopy.ViewModel009 else "") + reply.content,
                    createdAt = user.createdAt + 1, replyTo = user.id))
                val used = 40 - remaining() + 1
                repo.setAll(mapOf("quota_day" to LocalDate.now().toString(), "quota_used" to used.toString()))
                if (draft.value.trim() == text) { draft.value = ""; if (!private) repo.set("chat_draft", "") }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                runCatching { store(user.copy(status = "failed")) }
                chatError.value = e.message ?: StudioCopy.ViewModel010
            }
            finally { chatBusy.value = false }
        }
    }
    fun checkService(url: String) {
        serviceStatus.value = StudioCopy.ViewModel011
        viewModelScope.launch { serviceStatus.value = try { gateway.check(url) } catch (e: Exception) { e.message ?: StudioCopy.ViewModel012 } }
    }
    fun clearChat() = work { chatJob?.cancelAndJoin(); repo.clearChat(); privateMessages.value = emptyList(); draft.value = ""; repo.set("chat_draft", "") }
    fun clearPersonal() = work {
        library.inventory.images.delete(profile.value["face_photo"])
        listOf("height", "weight", "bust", "waist", "hip", "face_photo").forEach { repo.set(it, "") }
        faceFields.forEach { repo.set("face_${it.key}", "") }; events.send(StudioCopy.ViewModel013)
    }
    fun clearAll(onDone: () -> Unit) = work {
        chatJob?.cancelAndJoin()
        val images = inventory.value.mapNotNull { it.imageRef } + profile.value["face_photo"]
        withContext(Dispatchers.IO) { library.database.clearAllTables() }
        images.forEach { library.inventory.images.delete(it) }
        library.profiles.clear()
        privateMessages.value = emptyList(); recommendation.value = null; draft.value = ""; delayed.value = emptyList()
        onDone(); events.send(StudioCopy.ViewModel014)
    }
}

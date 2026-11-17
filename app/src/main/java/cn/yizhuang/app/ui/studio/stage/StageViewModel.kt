package cn.yizhuang.app.ui.studio.stage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import cn.yizhuang.app.YizhuangApplication
import cn.yizhuang.app.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class StageViewModel(application: Application, private val saved: SavedStateHandle) : AndroidViewModel(application) {
    private val app = application as YizhuangApplication
    val bundle = MutableStateFlow<StageBundle?>(null)
    val loadFailed = MutableStateFlow(false)
    val saveFailed = MutableStateFlow(false)
    private val restoredIds = saved.get<ArrayList<String>>("stage_choice_ids")
    val selection = MutableStateFlow(StageChoice())
    val yaw = saved.getStateFlow("stage_rotation", 0f)
    val avatarVisible = saved.getStateFlow("stage_avatar_visible", true)
    private var candidates = emptyList<StageCandidate>()
    private var scope: Boolean? = null
    private var initialized = false
    private var lastUpper: String? = null
    private var lastLower: String? = null
    private val persistence = Channel<StageChoice>(Channel.CONFLATED)
    init {
        reload()
        viewModelScope.launch {
            val profile = try { app.studio.profile.first() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { saveFailed.value = true; StudioProfile(emptyMap()) }
            val top = profile["stage_top"].ifBlank { null }
            val bottom = profile["stage_bottom"].ifBlank { null }
            lastUpper = saved.get<String>("stage_last_upper") ?: profile["stage_last_upper"].ifBlank { top }
            lastLower = saved.get<String>("stage_last_lower") ?: profile["stage_last_lower"].ifBlank { bottom }
            val ids = restoredIds
            val restored = if (ids?.size == 3) StageChoice(ids[0].ifBlank { null }, ids[1].ifBlank { null }, ids[2].ifBlank { null }, saved["stage_hair_index"] ?: 0)
            else StageChoice(top, bottom, hairIndex = StudioCatalog.hairstyles.indexOf(profile["hair"]).coerceAtLeast(0))
            if (selection.value.revision == 0L) selection.value = if (candidates.isEmpty()) restored else StageRules.reconcile(restored, candidates)
            rememberPair(selection.value)
            initialized = true
            persistence.trySend(selection.value)
        }
        viewModelScope.launch {
            for (choice in persistence) {
                try { app.studio.setAll(mapOf("stage_top" to choice.topId.orEmpty(), "stage_bottom" to choice.lowerId.orEmpty(),
                    "stage_last_upper" to lastUpper.orEmpty(), "stage_last_lower" to lastLower.orEmpty(),
                    "hair" to StudioCatalog.hairstyles[choice.hairIndex.coerceIn(0, StudioCatalog.hairstyles.lastIndex)])); saveFailed.value = false }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { saveFailed.value = true }
            }
        }
    }
    fun reload() { viewModelScope.launch {
        loadFailed.value = false
        try { bundle.value = StageAssetRepository(app).load() }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { loadFailed.value = true }
    } }
    fun candidates(samples: Boolean, items: List<StageCandidate>) {
        if (scope == samples && candidates == items) return
        val changedScope = scope != null && scope != samples
        scope = samples; candidates = items
        val current = if (changedScope) StageChoice(hairIndex = selection.value.hairIndex) else selection.value
        val next = StageRules.reconcile(current, items)
        if (initialized) commit(next) else selection.value = next
    }
    private fun commit(next: StageChoice) {
        selection.value = next
        rememberPair(next)
        saved["stage_choice_ids"] = arrayListOf(next.upperId.orEmpty(), next.lowerId.orEmpty(), next.dressId.orEmpty())
        saved["stage_hair_index"] = next.hairIndex
        saved["stage_last_upper"] = lastUpper
        saved["stage_last_lower"] = lastLower
        if (initialized) persistence.trySend(next)
    }
    private fun rememberPair(next: StageChoice) {
        next.upperId?.takeIf { id -> candidates.any { it.id == id && it.category != Category.DRESS } }?.let { lastUpper = it }
        next.lowerId?.takeIf { id -> candidates.any { it.id == id && it.category == Category.BOTTOM } }?.let { lastLower = it }
    }
    private fun validUpper() = lastUpper?.takeIf { id -> candidates.any { it.id == id && it.category in setOf(Category.TOP, Category.OUTERWEAR) } }
        ?: candidates.firstOrNull { it.category in setOf(Category.TOP, Category.OUTERWEAR) }?.id
    fun retrySave() { persistence.trySend(selection.value) }
    fun selectTop(id: String) {
        val item = candidates.firstOrNull { it.id == id && it.category in setOf(Category.TOP, Category.OUTERWEAR, Category.DRESS) } ?: return
        var next = StageRules.upper(selection.value, item)
        if (item.category != Category.DRESS) next = StageRules.reconcile(next.copy(lowerId = next.lowerId ?: lastLower), candidates)
        commit(next)
    }
    fun selectBottom(id: String) {
        val item = candidates.firstOrNull { it.id == id && it.category == Category.BOTTOM } ?: return
        commit(StageRules.reconcile(StageRules.lower(selection.value, item, validUpper()), candidates))
    }
    fun twoPiece() = commit(StageRules.reconcile(selection.value.copy(dressId = null, upperId = validUpper(),
        lowerId = lastLower, revision = selection.value.revision + 1), candidates))
    fun hair(index: Int) { commit(selection.value.copy(hairIndex = index.coerceIn(0, StudioCatalog.hairstyles.lastIndex), revision = selection.value.revision + 1)) }
    fun rotate(delta: Float) { saved["stage_rotation"] = StageRules.yaw(yaw.value + delta) }
    fun toggleAvatar() { saved["stage_avatar_visible"] = !avatarVisible.value }
    fun front() { saved["stage_rotation"] = 0f }
}

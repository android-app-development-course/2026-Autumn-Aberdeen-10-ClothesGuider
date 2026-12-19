package cn.yizhuang.app.ui.studio.stage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import cn.yizhuang.app.LocalLibrary
import cn.yizhuang.app.YizhuangApplication
import cn.yizhuang.app.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class StageViewModel @JvmOverloads constructor(application: Application, private val saved: SavedStateHandle, val library: LocalLibrary = (application as YizhuangApplication).guest) : AndroidViewModel(application) {
    val saveFailed = MutableStateFlow(false)
    private val restoredIds = saved.get<ArrayList<String>>("stage_choice_ids")
    val selection = MutableStateFlow(StageChoice())
    val avatarVisible = saved.getStateFlow("stage_avatar_visible", true)
    private var candidates = emptyList<StageCandidate>()
    private var scope: Boolean? = null
    private var initialized = false
    private var lastUpper: String? = null
    private var lastLower: String? = null
    private val persistence = Channel<StageChoice>(Channel.CONFLATED)
    init {
        viewModelScope.launch {
            val profile = try { library.studio.profile.first() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { saveFailed.value = true; StudioProfile(emptyMap()) }
            val top = profile["stage_top"].ifBlank { null }
            val bottom = profile["stage_bottom"].ifBlank { null }
            lastUpper = saved.get<String>("stage_last_upper") ?: profile["stage_last_upper"].ifBlank { top }
            lastLower = saved.get<String>("stage_last_lower") ?: profile["stage_last_lower"].ifBlank { bottom }
            val ids = restoredIds
            val restored = if (ids?.size == 3) StageChoice(ids[0].ifBlank { null }, ids[1].ifBlank { null }, ids[2].ifBlank { null })
            else StageChoice(top, bottom)
            if (selection.value.revision == 0L) selection.value = if (candidates.isEmpty()) restored else StageRules.reconcile(restored, candidates)
            rememberPair(selection.value)
            initialized = true
            persistence.trySend(selection.value)
        }
        viewModelScope.launch {
            for (choice in persistence) {
                try { library.studio.setAll(mapOf("stage_top" to choice.topId.orEmpty(), "stage_bottom" to choice.lowerId.orEmpty(),
                    "stage_last_upper" to lastUpper.orEmpty(), "stage_last_lower" to lastLower.orEmpty())); saveFailed.value = false }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { saveFailed.value = true }
            }
        }
    }
    fun candidates(samples: Boolean, items: List<StageCandidate>) {
        if (scope == samples && candidates == items) return
        val changedScope = scope != null && scope != samples
        scope = samples; candidates = items
        val current = if (changedScope) StageChoice() else selection.value
        val next = StageRules.reconcile(current, items)
        if (initialized) commit(next) else selection.value = next
    }
    private fun commit(next: StageChoice) {
        selection.value = next
        rememberPair(next)
        saved["stage_choice_ids"] = arrayListOf(next.upperId.orEmpty(), next.lowerId.orEmpty(), next.dressId.orEmpty())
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
    fun toggleAvatar() { saved["stage_avatar_visible"] = !avatarVisible.value }
}

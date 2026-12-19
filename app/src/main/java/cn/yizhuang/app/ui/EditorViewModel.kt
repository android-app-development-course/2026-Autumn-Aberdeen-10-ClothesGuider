package cn.yizhuang.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.yizhuang.app.R
import cn.yizhuang.app.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import androidx.core.net.toUri

data class EditorState(
    val loading: Boolean = true, val busy: Boolean = false,
    val draft: ItemDraft = ItemDraft(), val previous: InventoryItem? = null,
    val error: Int? = null, val loadFailed: Boolean = false,
) {
    val dirty: Boolean get() = draft != (previous?.let(ItemDraft::from) ?: ItemDraft())
}
class EditorViewModel(private val saved: SavedStateHandle, private val repository: InventoryRepository,
    routeItemId: String? = null) : ViewModel() {
    private val id: String? = (routeItemId ?: saved.get<String>("itemId"))?.takeUnless { it == "new" }
    val state = MutableStateFlow(EditorState())
    private val completed = Channel<Unit>(Channel.BUFFERED)
    val events = completed.receiveAsFlow()
    init { load() }
    fun load() {
        state.value = state.value.copy(loading = true, loadFailed = false, error = null)
        viewModelScope.launch {
            try {
                val item = id?.let { repository.find(it) ?: error("Missing item") }
                val draft = if (saved.get<Boolean>("initialized") == true) restore() else item?.let(ItemDraft::from) ?: ItemDraft()
                state.value = EditorState(loading = false, draft = draft, previous = item)
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { state.value = state.value.copy(loading = false, loadFailed = true, error = R.string.load_failed) }
        }
    }
    fun edit(change: (ItemDraft) -> ItemDraft) {
        if (state.value.busy) { return }
        val draft = change(state.value.draft)
        if (draft.sourceUri != state.value.draft.sourceUri || draft.imageRef != state.value.draft.imageRef) saved["has_cutout"] = false
        state.value = state.value.copy(draft = draft, error = null)
        saved["initialized"] = true
        saved["name"] = draft.name; saved["category"] = draft.category.name
        saved["color"] = draft.color; saved["tags"] = draft.tags; saved["notes"] = draft.notes
        saved["brand"] = draft.brand; saved["shade"] = draft.shade; saved["purpose"] = draft.purpose
        saved["imageRef"] = draft.imageRef; saved["sourceUri"] = draft.sourceUri
    }
    private fun restore() = ItemDraft(
        name = saved["name"] ?: "", category = Category.valueOf(saved["category"] ?: "TOP"),
        color = saved["color"] ?: "", tags = saved["tags"] ?: "", notes = saved["notes"] ?: "",
        brand = saved["brand"] ?: "", shade = saved["shade"] ?: "", purpose = saved["purpose"] ?: "",
        imageRef = saved["imageRef"], sourceUri = saved["sourceUri"],
    )
    fun selectPhoto(uri: String) {
        edit { it.copy(sourceUri = uri) }
        suggestPhotoFields()
    }
    fun suggestPhotoFields() {
        val draft = state.value.draft
        val uri = draft.sourceUri?.toUri() ?: repository.images.resolve(draft.imageRef)?.let(android.net.Uri::fromFile) ?: return
        if (state.value.busy || (draft.color.isNotBlank() && draft.tags.isNotBlank())) return
        viewModelScope.launch {
            try {
                val color = repository.images.suggestColor(uri) ?: return@launch
                val current = state.value.draft
                if (current.sourceUri == draft.sourceUri && current.imageRef == draft.imageRef) {
                    edit { it.copy(color = it.color.ifBlank { color }, tags = it.tags.ifBlank { color }) }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { /* Optional color hint; manual entry remains available. */ }
        }
    }
    fun photoFailed() { state.value = state.value.copy(error = R.string.photo_failed) }
    fun cutout() {
        if (state.value.busy) { return }
        val draft = state.value.draft
        val alreadyProcessed = saved.get<Boolean>("has_cutout") == true
        val uri = draft.sourceUri?.toUri() ?: repository.images.resolve(draft.imageRef)?.let(android.net.Uri::fromFile) ?: return
        state.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val result = repository.images.cutout(uri)
                if (!alreadyProcessed) {
                    saved["original_source"] = draft.sourceUri
                    saved["original_image"] = draft.imageRef
                }
                state.value = state.value.copy(busy = false)
                edit { it.copy(sourceUri = result.toString()) }
                saved["has_cutout"] = true
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) { state.value = state.value.copy(busy = false, error = R.string.cutout_failed) }
        }
    }
    fun restorePhoto() {
        if (state.value.busy || saved.get<Boolean>("has_cutout") != true) { return }
        edit { it.copy(sourceUri = saved["original_source"], imageRef = saved["original_image"]) }
        saved["has_cutout"] = false
    }
    fun save() {
        if (state.value.busy || state.value.loading) { return }
        if (!state.value.draft.isValid()) { state.value = state.value.copy(error = R.string.invalid_fields); return }
        state.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                repository.save(id, state.value.draft)
                completed.send(Unit)
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { state.value = state.value.copy(busy = false, error = R.string.item_save_failed) }
        }
    }
    fun delete() {
        if (state.value.busy || id == null) { return }
        state.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try { repository.delete(id); completed.send(Unit) }
            catch (error: CancellationException) { throw error }
            catch (error: Exception) { state.value = state.value.copy(busy = false, error = R.string.delete_failed) }
        }
    }
}

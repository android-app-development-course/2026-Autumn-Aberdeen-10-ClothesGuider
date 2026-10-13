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

data class EditorState(
    val loading: Boolean = true, val busy: Boolean = false,
    val draft: ItemDraft = ItemDraft(), val previous: InventoryItem? = null,
    val error: Int? = null, val loadFailed: Boolean = false,
) {
    val dirty: Boolean get() = draft != (previous?.let(ItemDraft::from) ?: ItemDraft())
}
class EditorViewModel(private val saved: SavedStateHandle, private val repository: InventoryRepository) : ViewModel() {
    private val id: String? = saved.get<String>("itemId")?.takeUnless { it == "new" }
    val state = MutableStateFlow(EditorState())
    private val completed = Channel<Category?>(Channel.BUFFERED)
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
        if (state.value.busy) return
        val draft = change(state.value.draft)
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
    fun photoFailed() { state.value = state.value.copy(error = R.string.photo_failed) }
    fun save() {
        if (state.value.busy || state.value.loading) return
        if (!state.value.draft.isValid()) { state.value = state.value.copy(error = R.string.invalid_fields); return }
        state.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val item = repository.save(id, state.value.draft)
                completed.send(item.category)
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) { state.value = state.value.copy(busy = false, error = R.string.item_save_failed) }
        }
    }
    fun delete() {
        if (state.value.busy || id == null) return
        state.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try { repository.delete(id); completed.send(null) }
            catch (error: CancellationException) { throw error }
            catch (error: Exception) { state.value = state.value.copy(busy = false, error = R.string.delete_failed) }
        }
    }
}

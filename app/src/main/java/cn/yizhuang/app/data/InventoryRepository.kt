package cn.yizhuang.app.data

import androidx.core.net.toUri
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class InventoryRepository(private val dao: InventoryDao, val images: ImageStore) {
    val items = dao.observeAll()
    private val writes = Mutex()
    suspend fun find(id: String) = dao.find(id)
    // Finish a started local mutation even if its screen is removed. All disk work stays off the main thread.
    suspend fun save(id: String?, draft: ItemDraft): InventoryItem = writes.withLock {
        require(draft.isValid())
        withContext(NonCancellable) {
            val previous = id?.let { requireNotNull(dao.find(it)) { "Item no longer exists" } }
            val imported = draft.sourceUri?.let { images.import(it.toUri()) }
            val item = draft.normalized().toItem(previous, imported ?: draft.imageRef)
            try {
                if (previous == null) dao.insert(item) else check(dao.update(item) == 1)
            } catch (error: Exception) {
                images.delete(imported)
                throw error
            }
            if (previous?.imageRef != item.imageRef) images.delete(previous?.imageRef)
            images.clearCameraCache()
            item
        }
    }
    suspend fun delete(id: String) = writes.withLock {
        withContext(NonCancellable) {
            val item = dao.find(id)
            dao.delete(id)
            images.delete(item?.imageRef)
            images.clearCameraCache()
        }
    }
}

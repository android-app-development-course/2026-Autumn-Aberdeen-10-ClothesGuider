package cn.yizhuang.app

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cn.yizhuang.app.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PersistenceTest {
    @Test fun imageSurvivesSourceRemovalAndDatabaseReopenThenIsDeletedWithItem() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "test-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, AppDatabase::class.java, databaseName).build()
        val images = ImageStore(context)
        val source = File(context.cacheDir, "test-${UUID.randomUUID()}.png")
        val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }; bitmap.recycle()
        var id: String? = null
        try {
            val repo = InventoryRepository(db.inventory(), images)
            val original = repo.save(null, ItemDraft(name = "衬衫", tags = "通勤", sourceUri = Uri.fromFile(source).toString()))
            id = original.id
            source.delete()
            assertTrue(images.resolve(original.imageRef)!!.exists())
            db.close()
            db = Room.databaseBuilder(context, AppDatabase::class.java, databaseName).build()
            val reopened = InventoryRepository(db.inventory(), images)
            assertEquals(original, reopened.find(original.id))
            val edited = reopened.save(original.id, ItemDraft.from(original).copy(name = "白衬衫"))
            assertEquals(original.imageRef, edited.imageRef)
            reopened.delete(original.id)
            assertNull(reopened.find(original.id))
            assertFalse(images.resolve(original.imageRef)!!.exists())
        } finally {
            id?.let { db.inventory().find(it)?.imageRef?.let { ref -> images.delete(ref) } }
            source.delete(); db.close(); context.deleteDatabase(databaseName)
        }
    }
    @Test fun invalidPhotoDoesNotInsertItemOrLeaveFilesAndNoPhotoStillSaves() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val images = ImageStore(context)
        val repo = InventoryRepository(db.inventory(), images)
        val source = File(context.cacheDir, "bad-${UUID.randomUUID()}.png").apply { writeText("not an image") }
        val directory = File(context.filesDir, "inventory_images")
        val before = directory.list()?.toSet() ?: emptySet()
        try {
            try {
                repo.save(null, ItemDraft(name = "眉笔", category = Category.COSMETIC, sourceUri = Uri.fromFile(source).toString()))
                fail("Invalid image must be rejected")
            } catch (_: java.io.IOException) { }
            assertTrue(repo.items.first().isEmpty())
            assertEquals(before, directory.list()?.toSet() ?: emptySet<String>())
            val item = repo.save(null, ItemDraft(name = "眉笔", category = Category.COSMETIC, purpose = "眉部"))
            assertNull(item.imageRef)
            assertEquals("眉部", repo.find(item.id)?.purpose)
        } finally { source.delete(); db.close() }
    }
    @Test fun photoPathCannotEscapePrivateDirectory() {
        val store = ImageStore(ApplicationProvider.getApplicationContext())
        assertNull(store.resolve("../profile.json"))
        assertNull(store.resolve("content://provider/photo"))
    }
}

package cn.yizhuang.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

/** Only app-owned basenames are persisted; provider URIs never enter Room. */
class ImageStore(private val context: Context) {
    private val directory get() = File(context.filesDir, "inventory_images")
    fun resolve(ref: String?): File? = ref?.takeIf { it.matches(Regex("[a-f0-9-]+\\.img")) }
        ?.let { File(directory, it) }

    suspend fun import(uri: Uri): String = withContext(Dispatchers.IO) {
        check(directory.exists() || directory.mkdirs())
        val name = "${UUID.randomUUID()}.img"
        val temp = File(directory, "$name.part")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val size = input.read(buffer)
                        if (size < 0) break
                        total += size
                        if (total > MAX_BYTES) throw IOException("Image too large")
                        output.write(buffer, 0, size)
                    }
                }
            } ?: throw IOException("Image unavailable")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temp.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Invalid image")
            if (!temp.renameTo(File(directory, name))) throw IOException("Image commit failed")
            name
        } finally { temp.delete() }
    }
    suspend fun delete(ref: String?) = withContext(Dispatchers.IO) { resolve(ref)?.delete(); Unit }
    suspend fun clearCameraCache() = withContext(Dispatchers.IO) {
        File(context.cacheDir, "camera").listFiles()?.forEach { it.delete() }
    }
    companion object { const val MAX_BYTES = 20L * 1024 * 1024 }
}

package cn.yizhuang.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Bitmap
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
    suspend fun cutout(uri: Uri): Uri = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Invalid image")
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1024) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val input = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Image unavailable")
        try {
            val pixels = IntArray(input.width * input.height)
            input.getPixels(pixels, 0, input.width, 0, 0, input.width, input.height)
            val result = Bitmap.createBitmap(CutoutRules.removeWhiteEdgeBackground(pixels, input.width, input.height), input.width, input.height, Bitmap.Config.ARGB_8888)
            try {
                val directory = File(context.cacheDir, "cutouts").apply { mkdirs() }
                val file = File(directory, "${UUID.randomUUID()}.png")
                file.outputStream().use { if (!result.compress(Bitmap.CompressFormat.PNG, 100, it)) throw IOException("Cutout unavailable") }
                Uri.fromFile(file)
            } finally { result.recycle() }
        } finally { input.recycle() }
    }
    suspend fun clearCameraCache() = withContext(Dispatchers.IO) {
        File(context.cacheDir, "camera").listFiles()?.forEach { it.delete() }
        File(context.cacheDir, "cutouts").listFiles()?.forEach { it.delete() }
    }
    companion object { const val MAX_BYTES = 20L * 1024 * 1024 }
}

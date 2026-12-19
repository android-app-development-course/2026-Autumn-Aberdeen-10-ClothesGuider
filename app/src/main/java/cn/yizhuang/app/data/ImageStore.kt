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
class ImageStore(private val context: Context, private val folder: String = "inventory_images") {
    private val directory get() = File(context.filesDir, folder)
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
    /** Approximate the dominant foreground color; editable and entirely on-device. */
    suspend fun suggestColor(uri: Uri): String? = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 256) sample *= 2
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@withContext null
        try {
            val counts = mutableMapOf<String, Int>()
            val hsv = FloatArray(3)
            for (y in bitmap.height / 4 until bitmap.height * 3 / 4 step 2) {
                for (x in bitmap.width / 4 until bitmap.width * 3 / 4 step 2) {
                    val pixel = bitmap.getPixel(x, y)
                    if (android.graphics.Color.alpha(pixel) < 160) continue
                    android.graphics.Color.colorToHSV(pixel, hsv)
                    val (hue, saturation, value) = hsv
                    val color = when {
                        value < .18f -> "黑色"
                        saturation < .14f -> if (value > .86f) "白色" else "灰色"
                        hue < 15f || hue >= 345f -> "红色"
                        hue < 42f -> if (value < .68f) "棕色" else "橙色"
                        hue < 70f -> if (saturation < .35f) "米色" else "黄色"
                        hue < 165f -> "绿色"
                        hue < 255f -> "蓝色"
                        hue < 300f -> "紫色"
                        else -> "粉色"
                    }
                    counts[color] = counts.getOrDefault(color, 0) + 1
                }
            }
            counts.maxByOrNull { it.value }?.key
        } finally { bitmap.recycle() }
    }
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

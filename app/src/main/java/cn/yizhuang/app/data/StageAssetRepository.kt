package cn.yizhuang.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.MessageDigest

class StageAssetRepository(private val context: Context) {
    suspend fun load(): StageBundle = withContext(Dispatchers.IO) {
        val json = JSONObject(context.assets.open("models/stage-manifest.json").bufferedReader().use { it.readText() })
        require(json.getInt("schemaVersion") == 1)
        val file = json.getString("modelFile")
        require(file.matches(Regex("[a-zA-Z0-9_-]+\\.glb")))
        val bytes = context.assets.open("models/$file").use { it.readBytes() }
        require(bytes.size in 20..(24 * 1024 * 1024))
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        require(hash == json.getString("modelSha256"))
        val rows = json.getJSONArray("garments")
        val garments = (0 until rows.length()).map { index -> rows.getJSONObject(index).let {
            val masks = it.getJSONArray("hideBodyNodes")
            StageGarmentAsset(it.getString("itemId"), it.getString("nodeGroup"), it.getString("slot"),
                (0 until masks.length()).map(masks::getString).toSet())
        } }
        require(garments.map { it.itemId }.distinct().size == garments.size)
        require(garments.map { it.itemId }.toSet() == StudioCatalog.samples.map { it.id }.toSet())
        val hairs = json.getJSONArray("hairNodes").let { a -> (0 until a.length()).map(a::getString) }
        require(hairs.size == StudioCatalog.hairstyles.size)
        StageBundle(bytes, hash, garments, hairs)
    }
}

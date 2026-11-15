package cn.yizhuang.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI

data class AssistantReply(val content: String, val demo: Boolean)

object ServiceEndpoint {
    fun valid(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.userInfo == null && uri.query == null && uri.fragment == null && uri.host != null &&
            (uri.scheme == "https" || (uri.scheme == "http" && uri.host in setOf("127.0.0.1", "localhost", "10.0.2.2")))
    }.getOrDefault(false)
}

/** Only text and confirmed context are sent; photos and body measurements are never included. */
class AssistantGateway {
    private fun context(items: List<InventoryItem>, preferences: List<UserPreference>, profile: StudioProfile): JSONObject = JSONObject()
        .put("inventory", JSONArray(items.map { item -> JSONObject().put("id", item.id).put("name", item.name)
            .put("category", item.category.name).put("color", item.color).put("tags", item.tags).put("purpose", item.purpose) }))
        .put("preferences", JSONArray(preferences.filter { it.confirmed && it.source == "explicit" }.map { it.content }))
        .put("face_tags", if (profile.privateMode) "" else profile.faceSummary)
        .put("mode", profile.mode)

    suspend fun chat(requestId: String, text: String, items: List<InventoryItem>, preferences: List<UserPreference>,
        profile: StudioProfile, scene: String, style: String): AssistantReply {
        if (profile.serviceUrl.isBlank() || profile.privateMode) {
            val outfit = RecommendationRules.recommend(items, scene, style, preferences)
            val content = if (text.contains(StudioCopy.AssistantGateway001) || text.contains(StudioCopy.Recommendation020) || text.contains(StudioCopy.Recommendation023)) {
                val owned = RecommendationRules.matchSupplies(StudioCatalog.natural.required, items)
                StudioCopy.AssistantGateway002 +
                    owned.joinToString("\n") { "${it.purpose}：" + if (it.owned.isEmpty()) StudioCopy.AssistantGateway003 else it.owned.joinToString("、") { i -> i.name } } +
                    StudioCopy.AssistantGateway004
            } else "${outfit.reason}\n" + (if (outfit.items.isEmpty()) StudioCopy.AssistantGateway005 else StudioCopy.format(StudioCopy.AssistantGateway006, (outfit.items.joinToString(" + ") { it.name }))) +
                "\n${outfit.colorNote}\n" + outfit.gaps.joinToString("\n")
            return AssistantReply(StudioCopy.format(StudioCopy.AssistantGateway007, (content)), true)
        }
        val response = post(profile.serviceUrl, "/v1/chat", context(items, preferences, profile)
            .put("request_id", requestId).put("message", text).put("scene", scene).put("style", style))
        val content = response.getString("content").trim()
        if (content.isEmpty() || content.length > 16000) throw IOException(StudioCopy.AssistantGateway008)
        return AssistantReply(content, response.getBoolean("demo"))
    }

    suspend fun outfit(items: List<InventoryItem>, preferences: List<UserPreference>, profile: StudioProfile,
        scene: String, style: String): OutfitRecommendation {
        if (profile.serviceUrl.isBlank() || profile.privateMode) return RecommendationRules.recommend(items, scene, style, preferences)
        val result = post(profile.serviceUrl, "/v1/outfits", context(items, preferences, profile).put("scene", scene).put("style", style))
        fun ids(key: String): List<String> = result.getJSONArray(key).let { array -> List(array.length()) { array.getString(it) } }
        val selected = ids("item_ids")
        val alternatives = ids("alternative_ids")
        if (!RecommendationRules.validIds(selected, items) || !RecommendationRules.validIds(alternatives, items))
            throw IOException(StudioCopy.AssistantGateway009)
        val reason = result.getString("reason").trim()
        val colors = result.getString("color_note").trim()
        if (reason.isEmpty() || colors.isEmpty()) throw IOException(StudioCopy.AssistantGateway010)
        return OutfitRecommendation(scene = scene, style = style,
            items = selected.map { id -> items.first { it.id == id }.snapshot() }, reason = reason, colorNote = colors,
            alternatives = alternatives.map { id -> items.first { it.id == id }.snapshot() },
            gaps = result.getJSONArray("gaps").let { array -> List(array.length()) { array.getString(it) } }, demo = result.getBoolean("demo"))
    }

    suspend fun check(url: String): String = withContext(Dispatchers.IO) {
        require(ServiceEndpoint.valid(url)) { StudioCopy.AssistantGateway011 }
        val connection = URI(url.trimEnd('/') + "/health").toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8000; connection.readTimeout = 8000
            if (connection.responseCode != 200) throw IOException(StudioCopy.AssistantGateway012)
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            if (json.getString("service") != "aggrebeauty") throw IOException(StudioCopy.AssistantGateway013)
            if (json.getBoolean("demo")) StudioCopy.AssistantGateway014 else StudioCopy.AssistantGateway015
        } finally { connection.disconnect() }
    }

    private suspend fun post(base: String, path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        require(ServiceEndpoint.valid(base)) { StudioCopy.AssistantGateway016 }
        val connection = URI(base.trimEnd('/') + path).toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8000; connection.readTimeout = 35000
            connection.requestMethod = "POST"; connection.doOutput = true
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            when (connection.responseCode) {
                200 -> JSONObject(connection.inputStream.bufferedReader().use { it.readText().take(100000) })
                429 -> throw IOException(StudioCopy.AssistantGateway017)
                504 -> throw IOException(StudioCopy.AssistantGateway018)
                else -> throw IOException(StudioCopy.AssistantGateway019)
            }
        } catch (error: java.net.SocketTimeoutException) { throw IOException(StudioCopy.AssistantGateway020, error) }
        finally { connection.disconnect() }
    }
}

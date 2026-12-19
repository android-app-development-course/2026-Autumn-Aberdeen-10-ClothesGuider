package cn.yizhuang.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private val Context.accountSession by preferencesDataStore("account_session")
data class Account(val id: String, val username: String, val nickname: String)
class AccountFailure(val code: String, val count: Int = 0) : IOException()

class AccountRepository(private val context: Context) {
    private val key = stringPreferencesKey("bearer")
    private suspend fun token() = context.accountSession.data.first()[key]

    private suspend fun post(action: String, body: JSONObject = JSONObject(), bearer: String? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val url = URL(context.getString(cn.yizhuang.app.R.string.account_endpoint) + "/v1/auth/" + action)
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.requestMethod = "POST"
                connection.connectTimeout = 4500
                connection.readTimeout = 8000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                bearer?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                if (connection.responseCode != 200) {
                    val error = connection.errorStream?.bufferedReader()?.use { JSONObject(it.readText()) }
                    throw AccountFailure(error?.optString("error").orEmpty(),
                        error?.optInt("retry_after", error.optInt("attempts_remaining")) ?: 0)
                }
                JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            } finally { connection.disconnect() }
        }

    private fun account(result: JSONObject): Account {
        val user = result.getJSONObject("user")
        return Account(user.getString("id"), user.getString("username"), user.getString("nickname")).also {
            if (!it.id.matches(Regex("[a-f0-9]{32}")) || it.username.isBlank()) throw IOException()
        }
    }

    suspend fun restore(): Account? {
        val bearer = token() ?: return null
        return try { account(post("me", bearer = bearer)) }
        catch (failure: AccountFailure) {
            if (failure.code != "session_expired") throw failure
            context.accountSession.edit { it.remove(key) }
            null
        }
    }

    suspend fun enter(username: String, password: String, nickname: String?): Account {
        val body = JSONObject().put("username", username.trim()).put("password", password)
        nickname?.let { body.put("nickname", it.trim()) }
        val result = post(if (nickname == null) "login" else "register", body)
        val account = account(result)
        val token = result.getString("token").takeIf { it.isNotBlank() } ?: throw IOException()
        context.accountSession.edit { it[key] = token }
        return account
    }

    suspend fun logout() {
        token()?.let { post("logout", bearer = it) }
        context.accountSession.edit { it.remove(key) }
    }
}

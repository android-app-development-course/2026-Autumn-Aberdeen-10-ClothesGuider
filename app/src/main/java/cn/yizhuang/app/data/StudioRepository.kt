package cn.yizhuang.app.data

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class StudioRepository(private val dao: StudioDao) {
    private val sessionWrites = Mutex()
    val profile = dao.settings().map { StudioProfile(it.associate { row -> row.key to row.value }) }
    val messages = dao.messages()
    val favorites = dao.favorites()
    val preferences = dao.preferences()
    val sessions = dao.sessions()
    suspend fun set(key: String, value: String) = dao.put(StudioSetting(key, value))
    suspend fun setAll(values: Map<String, String>) = dao.putAll(values.map { StudioSetting(it.key, it.value) })
    suspend fun message(message: ChatMessage) = dao.message(message)
    suspend fun favorite(favorite: Favorite) = dao.favorite(favorite)
    suspend fun removeFavorite(id: String) = dao.removeFavorite(id)
    suspend fun preference(preference: UserPreference) = dao.preference(preference)
    suspend fun removePreference(id: String) = dao.removePreference(id)
    suspend fun session(session: TutorialSession) = sessionWrites.withLock { dao.session(session) }
    suspend fun updateSession(lookId: String, change: (TutorialSession) -> TutorialSession): TutorialSession = sessionWrites.withLock {
        val updated = change(dao.findSession(lookId) ?: TutorialSession(lookId))
        dao.session(updated)
        updated
    }
    suspend fun clearChat() = dao.clearChat()
    suspend fun clearPreferences() = dao.clearPreferences()
}

package cn.yizhuang.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.profileStore by preferencesDataStore("profile")
class ProfileRepository(context: Context, prefix: String = "") {
    private val store = context.profileStore
    private val onboarded = booleanPreferencesKey(prefix + "onboarded")
    private val gender = stringPreferencesKey(prefix + "gender")
    val profile = store.data.map { values ->
        UserProfile(values[onboarded] ?: false,
            Gender.entries.firstOrNull { it.name == values[gender] } ?: Gender.UNDISCLOSED)
    }
    suspend fun save(value: Gender, completeOnboarding: Boolean = false) {
        store.edit {
            it[gender] = value.name
            if (completeOnboarding) it[onboarded] = true
        }
    }
    suspend fun clear() { store.edit { it.remove(gender); it.remove(onboarded) } }
}

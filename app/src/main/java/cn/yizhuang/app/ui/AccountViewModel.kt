package cn.yizhuang.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import cn.yizhuang.app.R
import cn.yizhuang.app.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

data class AccessState(val account: Account? = null, val guest: Boolean = false, val busy: Boolean = false,
    val error: String? = null, val retrySession: Boolean = false) {
    val libraryKey get() = account?.id ?: if (guest) "guest" else null
}

class AccountViewModel(private val application: Application, private val saved: SavedStateHandle) : AndroidViewModel(application) {
    private val repo = AccountRepository(application)
    val state = MutableStateFlow(AccessState(guest = saved["guest"] ?: false))
    init { if (!state.value.guest) restore() }

    private fun request(restoring: Boolean = false, action: suspend () -> AccessState) {
        if (state.value.busy) return
        state.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try { state.value = action() }
            catch (error: CancellationException) { throw error }
            catch (error: Exception) {
                val failure = error as? AccountFailure
                val message = when (failure?.code) {
                    "account_exists" -> R.string.account_exists
                    "account_not_found" -> R.string.account_missing
                    "wrong_password" -> R.string.account_wrong
                    "rate_limited", "account_locked" -> R.string.account_locked
                    "invalid_username" -> R.string.account_user_hint
                    "invalid_password" -> R.string.account_password_hint
                    "invalid_nickname" -> R.string.account_nickname_hint
                    else -> if (state.value.account == null) R.string.account_unavailable else R.string.account_logout_unavailable
                }
                state.value = state.value.copy(busy = false, error = application.getString(message, failure?.count ?: 0), retrySession = restoring)
            }
        }
    }

    fun restore() = request(restoring = true) { AccessState(account = repo.restore()) }
    fun enter(username: String, password: String, nickname: String?) = request {
        AccessState(account = repo.enter(username, password, nickname))
    }
    fun guest() {
        if (state.value.busy) return
        saved["guest"] = true
        state.value = AccessState(guest = true)
    }
    fun leave() = request {
        if (!state.value.guest) repo.logout()
        saved["guest"] = false
        AccessState()
    }
    fun dismissError() { state.value = state.value.copy(error = null) }
}

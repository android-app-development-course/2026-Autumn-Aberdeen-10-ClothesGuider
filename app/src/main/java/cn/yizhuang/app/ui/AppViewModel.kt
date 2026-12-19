package cn.yizhuang.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cn.yizhuang.app.R
import cn.yizhuang.app.LocalLibrary
import cn.yizhuang.app.YizhuangApplication
import cn.yizhuang.app.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
    data object Failed : LoadState<Nothing>
}
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel @JvmOverloads constructor(application: Application, val library: LocalLibrary = (application as YizhuangApplication).guest) : AndroidViewModel(application) {
    private val profileRetry = MutableStateFlow(0)
    private val inventoryRetry = MutableStateFlow(0)
    val profile = profileRetry.flatMapLatest {
        library.profiles.profile.map<UserProfile, LoadState<UserProfile>> { LoadState.Ready(it) }
            .onStart { emit(LoadState.Loading) }.catch { emit(LoadState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LoadState.Loading)
    val inventory = inventoryRetry.flatMapLatest {
        library.inventory.items.map<List<InventoryItem>, LoadState<List<InventoryItem>>> { LoadState.Ready(it) }
            .onStart { emit(LoadState.Loading) }.catch { emit(LoadState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LoadState.Loading)
    val saving = MutableStateFlow(false)
    val actionError = MutableStateFlow<Int?>(null)
    fun retryProfile() { profileRetry.update { it + 1 } }
    fun retryInventory() { inventoryRetry.update { it + 1 } }
    fun saveGender(gender: Gender, completeOnboarding: Boolean = false) {
        if (saving.value) return
        saving.value = true
        actionError.value = null
        viewModelScope.launch {
            try { library.profiles.save(gender, completeOnboarding) }
            catch (error: java.io.IOException) { actionError.value = R.string.save_failed }
            finally { saving.value = false }
        }
    }
}

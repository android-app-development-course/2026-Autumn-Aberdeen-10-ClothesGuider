package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay

import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.yizhuang.app.ui.studio.StudioApp

@Composable fun YizhuangApp(vm: AppViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val busy by vm.saving.collectAsStateWithLifecycle()
    val error by vm.actionError.collectAsStateWithLifecycle()
    var launching by rememberSaveable { mutableStateOf(true) }
    if (launching) {
        LaunchedEffect(Unit) {
            delay(3000)
            launching = false
        }
        LaunchScreen()
        return
    }
    Surface(Modifier.fillMaxSize()) {
        when (val loaded = profile) {
            LoadState.Loading -> LoadingPanel()
            LoadState.Failed -> ErrorPanel(vm::retryProfile, Modifier.safeDrawingPadding())
            is LoadState.Ready -> {
                if (!loaded.value.onboarded) OnboardingScreen(busy, error) { vm.saveGender(it, true) }
                else StudioApp(vm, loaded.value)
            }
        }
    }
}

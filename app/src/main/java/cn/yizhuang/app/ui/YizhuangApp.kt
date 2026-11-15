package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.yizhuang.app.ui.studio.StudioApp

@Composable fun YizhuangApp(vm: AppViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val busy by vm.saving.collectAsStateWithLifecycle()
    val error by vm.actionError.collectAsStateWithLifecycle()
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

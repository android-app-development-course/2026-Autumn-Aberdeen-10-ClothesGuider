package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.*
import cn.yizhuang.app.R
import cn.yizhuang.app.YizhuangApplication
import cn.yizhuang.app.ui.studio.StudioApp
import cn.yizhuang.app.ui.studio.StudioViewModel
import cn.yizhuang.app.ui.studio.stage.StageViewModel
import kotlinx.coroutines.delay

@Composable fun YizhuangApp(auth: AccountViewModel = viewModel()) {
    var launching by rememberSaveable { mutableStateOf(true) }
    if (launching) {
        LaunchedEffect(Unit) {
            delay(3000)
            launching = false
        }
        LaunchScreen()
        return
    }
    val state by auth.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val app = LocalContext.current.applicationContext as YizhuangApplication
    val scope = state.libraryKey
    Surface(Modifier.fillMaxSize()) {
        NavHost(nav, startDestination = "access") {
            composable("access") { if (scope == null) AccountScreen(state, auth) }
            composable("library/{scope}") { entry ->
                if (scope != null && entry.arguments?.getString("scope") == scope) {
                    val library = remember(scope) { app.library(state.account?.id) }
                    val nickname = state.account?.nickname
                    val factory = remember(library, nickname) { viewModelFactory {
                        initializer { AppViewModel(app, library) }
                        initializer { StudioViewModel(app, library, nickname) }
                        initializer { StageViewModel(app, createSavedStateHandle(), library) }
                    } }
                    val core: AppViewModel = viewModel(factory = factory)
                    val profile by core.profile.collectAsStateWithLifecycle()
                    val busy by core.saving.collectAsStateWithLifecycle()
                    val error by core.actionError.collectAsStateWithLifecycle()
                    when (val loaded = profile) {
                        LoadState.Loading -> LoadingPanel()
                        LoadState.Failed -> ErrorPanel(core::retryProfile, Modifier.safeDrawingPadding())
                        is LoadState.Ready -> if (!loaded.value.onboarded) {
                            OnboardingScreen(busy, error) { core.saveGender(it, true) }
                        } else {
                            val label = state.account?.let { stringResource(R.string.account_logout, it.username) }
                                ?: stringResource(R.string.account_guest_login)
                            StudioApp(core, loaded.value, viewModel(factory = factory), viewModel(factory = factory), label, auth::leave)
                        }
                    }
                    state.error?.let { message -> AlertDialog(onDismissRequest = auth::dismissError, text = { Text(message) },
                        confirmButton = { TextButton(onClick = auth::dismissError) { Text(stringResource(R.string.account_ok)) } }) }
                }
            }
        }
        LaunchedEffect(scope, state.busy) {
            if (state.busy) return@LaunchedEffect
            val destination = if (scope == null) "access" else "library/$scope"
            if (nav.currentBackStackEntry?.destination?.route == "library/{scope}" &&
                scope != null && nav.currentBackStackEntry?.arguments?.getString("scope") == scope) return@LaunchedEffect
            if (destination != nav.currentDestination?.route) nav.navigate(destination) {
                popUpTo(nav.graph.id)
                launchSingleTop = true
            }
        }
    }
}

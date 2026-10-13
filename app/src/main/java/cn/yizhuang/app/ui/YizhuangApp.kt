package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import cn.yizhuang.app.R
import cn.yizhuang.app.YizhuangApplication
import cn.yizhuang.app.data.*

private data class MainDestination(val route: String, val label: Int, val icon: ImageVector)
private val mainDestinations = listOf(
    MainDestination("home", R.string.home, Icons.Outlined.Home),
    MainDestination("inventory", R.string.my_items, Icons.Outlined.Checkroom),
    MainDestination("profile", R.string.my_profile, Icons.Outlined.Person),
)
@OptIn(ExperimentalMaterial3Api::class)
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
                else MainNavigation(vm, loaded.value, busy, error)
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun MainNavigation(vm: AppViewModel, profile: UserProfile, busy: Boolean, error: Int?) {
    val app = LocalContext.current.applicationContext as YizhuangApplication
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val current by nav.currentBackStackEntryAsState()
    val route = current?.destination?.route ?: "home"
    val editor = route.startsWith("editor")
    val detail = route.startsWith("style")
    fun navigateMain(target: String) {
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(modifier = if (editor) Modifier else Modifier.imePadding(), contentWindowInsets = WindowInsets(0), topBar = {
        if (!editor) TopAppBar(title = {
            Text(stringResource(mainDestinations.firstOrNull { it.route == route }?.label ?: R.string.explore_styles))
        }, navigationIcon = {
            if (detail) IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
        })
    }, bottomBar = {
        if (!editor) NavigationBar {
            mainDestinations.forEach { target ->
                NavigationBarItem(modifier = Modifier.testTag("nav_${target.route}"), selected = route == target.route || (detail && target.route == "home"),
                    onClick = { navigateMain(target.route) },
                    icon = { Icon(target.icon, null) }, label = { Text(stringResource(target.label)) })
            }
        }
    }) { padding ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") {
                HomeScreen(onAdd = { nav.navigate("editor/new") }, onInventory = { navigateMain("inventory") },
                    onStyle = { nav.navigate("style/$it") })
            }
            composable("inventory") { entry ->
                val savedCategory by entry.savedStateHandle.getStateFlow<String?>("saved_category", null).collectAsStateWithLifecycle()
                InventoryScreen(inventory, app.inventory.images, vm::retryInventory, savedCategory = savedCategory,
                    onSavedCategoryConsumed = { entry.savedStateHandle["saved_category"] = null },
                    onAdd = { nav.navigate("editor/new") }, onEdit = { nav.navigate("editor/$it") })
            }
            composable("profile") { ProfileScreen(profile, inventory, busy, error) { vm.saveGender(it) } }
            composable("style/{styleId}") { entry ->
                val style = initialStyles.first { it.id == entry.arguments?.getString("styleId") }
                StyleScreen(style) { nav.navigate("editor/new") }
            }
            composable("editor/{itemId}") {
                val editorVm: EditorViewModel = viewModel(factory = viewModelFactory {
                    initializer { EditorViewModel(createSavedStateHandle(), app.inventory) }
                })
                EditorScreen(editorVm, app.inventory.images, onBack = { nav.popBackStack() }, onSaved = { category ->
                    nav.popBackStack()
                    navigateMain("inventory")
                    nav.getBackStackEntry("inventory").savedStateHandle["saved_category"] = category?.name
                })
            }
        }
    }
}
@Composable private fun ProfileScreen(profile: UserProfile, inventory: LoadState<List<InventoryItem>>,
    busy: Boolean, error: Int?, save: (Gender) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium) }
        item {
            Card {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.local_library), style = MaterialTheme.typography.titleLarge)
                    if (inventory is LoadState.Ready) {
                        Text(stringResource(R.string.library_stats, inventory.value.count { !it.category.isBeauty }, inventory.value.count { it.category.isBeauty }))
                    }
                    Text(stringResource(R.string.local_storage_body), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            Text(stringResource(R.string.gender_prompt), style = MaterialTheme.typography.titleLarge)
            GenderSelector(profile.gender, !busy, save)
            Text(stringResource(R.string.gender_help), style = MaterialTheme.typography.bodySmall)
            InlineError(error)
        }
        item {
            Text(stringResource(R.string.privacy_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.privacy_body))
        }
    }
}

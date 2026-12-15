package cn.yizhuang.app.ui.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import cn.yizhuang.app.ui.studio.stage.StageViewModel
import cn.yizhuang.app.YizhuangApplication
import cn.yizhuang.app.R
import androidx.compose.ui.res.painterResource
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.*
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable fun StudioApp(core: AppViewModel, user: UserProfile, vm: StudioViewModel = viewModel(), stage: StageViewModel = viewModel()) {
    val context = LocalContext.current
    val app = context.applicationContext as YizhuangApplication
    val profile by vm.profile.collectAsStateWithLifecycle()
    val inventory by core.inventory.collectAsStateWithLifecycle()
    val delayed by vm.delayed.collectAsStateWithLifecycle()
    val delayedLookId by vm.delayedLookId.collectAsStateWithLifecycle()
    val loadError by vm.loadError.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    var chat by rememberSaveable { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }
    val editor = route.startsWith("editor")
    val tutorial = route.startsWith("tutorial")
    // A dismissed dialog can leave the platform's visibility flag set with zero IME height.
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val currentLook = StudioCatalog.looks.firstOrNull { it.id == entry?.arguments?.getString("lookId") }
    var windowSize by remember { mutableStateOf(IntSize.Zero) }
    val backdropImage by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null) {
        value = withContext(Dispatchers.IO) { context.assets.open("reference/asset_00.jpg").use { android.graphics.BitmapFactory.decodeStream(it).asImageBitmap() } }
    }
    fun navigate(target: String) {
        fun perform() { nav.navigate(target) { popUpTo(nav.graph.findStartDestination().id); launchSingleTop = true } }
        if (tutorial && currentLook != null) vm.leaveTutorial(currentLook, ::perform) else perform()
    }
    LaunchedEffect(vm) { for (message in vm.events) { toast = message; delay(2000); toast = "" } }
    CompositionLocalProvider(LocalStudioBackdrop provides backdropImage?.let { StudioBackdrop(it, windowSize) }) {
    Box(Modifier.fillMaxSize().onSizeChanged { windowSize = it }.background(StudioColors.Cream)) {
        // Compose blur is unavailable before Android 12. Enlarge a small filtered
        // copy on those devices to soften the background without blurring controls.
        val legacyBlur = !editor && android.os.Build.VERSION.SDK_INT < 31
        val softBackdrop by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, backdropImage) {
            val source = backdropImage ?: return@produceState
            if (android.os.Build.VERSION.SDK_INT < 31) {
                value = withContext(Dispatchers.Default) {
                    android.graphics.Bitmap.createScaledBitmap(
                        source.asAndroidBitmap(), 28, (28 * source.height / source.width).coerceAtLeast(1), true
                    ).asImageBitmap()
                }
            }
        }
        if (legacyBlur) {
            softBackdrop?.let {
                Image(it, null, Modifier.fillMaxSize(), alignment = Alignment.TopCenter,
                    contentScale = ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.High)
            }
        } else AsyncImage("file:///android_asset/reference/asset_00.jpg", null,
            Modifier.fillMaxSize().then(if (!editor) Modifier.blur(8.dp).graphicsLayer { scaleX = 1.03f; scaleY = 1.03f } else Modifier),
            alignment = Alignment.TopCenter, contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x1AFAF5EE), Color(0x85F6EFE6), Color(0xDBF4EDE4)))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.weight(1f)) {
                NavHost(nav, startDestination = "home", modifier = Modifier.fillMaxSize()) {
                    composable("home") { StudioHome(vm, profile, inventory, user.gender, { core.saveGender(it) },
                        onAdd = { nav.navigate("editor/new") }, onEdit = { nav.navigate("editor/${it}") }, onProfile = { navigate("profile") },
                        onScene = { vm.set("scene", it); navigate("scenes") }, onAi = { chat = true }, onRetry = core::retryInventory) }
                    composable("scenes") { StudioScenes(vm, profile, { navigate("outfit") }, { nav.navigate("editor/new") }) }
                    composable("outfit") {
                        StudioOutfit(vm, onAdd = { nav.navigate("editor/new") }, onAsk = { chat = true }, stage = stage)
                    }
                    composable("beauty") { StudioBeauty(vm, profile, { nav.navigate("look/${it.id}") }, { nav.navigate("editor/new") }) }
                    composable("profile") { StudioProfileScreen(vm, profile, user.gender, { core.saveGender(it) }, { navigate("home") },
                        { nav.navigate("look/${it.id}") }, { navigate("home"); core.saveGender(Gender.UNDISCLOSED) }) }
                    composable("look/{lookId}") { backStack ->
                        StudioCatalog.looks.firstOrNull { it.id == backStack.arguments?.getString("lookId") }?.let { look ->
                            StudioLookDetail(vm, look, { nav.navigate("tutorial/${look.id}") }, { nav.navigate("editor/new") }, { nav.popBackStack() })
                        }
                    }
                    composable("tutorial/{lookId}") { backStack ->
                        StudioCatalog.looks.firstOrNull { it.id == backStack.arguments?.getString("lookId") }?.let { look ->
                            StudioTutorial(vm, look, { vm.leaveTutorial(look) { nav.popBackStack() } }, { chat = true })
                        }
                    }
                    composable("editor/{itemId}") { editorEntry ->
                        StudioHome(vm, profile, inventory, user.gender, { core.saveGender(it) }, { nav.navigate("editor/new") },
                            { nav.navigate("editor/$it") }, { navigate("profile") }, { vm.set("scene", it); navigate("scenes") }, { chat = true }, core::retryInventory)
                        val editorVm: EditorViewModel = viewModel(viewModelStoreOwner = editorEntry, factory = viewModelFactory {
                            initializer { EditorViewModel(createSavedStateHandle(), app.inventory, editorEntry.arguments?.getString("itemId")) }
                        })
                        StudioEditor(editorVm, app.inventory.images, { nav.popBackStack() }, { nav.popBackStack(); navigate("home") })
                    }
                }
                if (!editor && !keyboardVisible) {
                    Row(Modifier.align(Alignment.BottomCenter).padding(start = 14.dp, end = 14.dp, bottom = 12.dp).fillMaxWidth().height(56.dp)
                        .clip(CircleShape).background(Color.White.copy(alpha = .85f)).border(1.dp, Color.White.copy(alpha = .88f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 4.dp)) {
                        val icons = listOf(R.drawable.ic_studio_home, R.drawable.ic_studio_scenes, R.drawable.ic_studio_outfit, R.drawable.ic_studio_beauty, R.drawable.ic_studio_profile)
                        listOf("home" to StudioCopy.App001, "scenes" to StudioCopy.App002, "outfit" to StudioCopy.App003, "beauty" to StudioCopy.App004, "profile" to StudioCopy.App005).forEachIndexed { index, (target, label) ->
                            val active = route == target || ((route.startsWith("look") || tutorial) && target == "beauty")
                            Column(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(if (active) Color.White.copy(alpha = .82f) else Color.Transparent)
                                .clickable { navigate(target) }.testTag("nav_${target}"), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(painterResource(icons[index]), null, Modifier.size(18.dp), tint = if (active) StudioColors.Dark else StudioColors.Subtle)
                                SText(label, 9.5f, active, if (active) StudioColors.Dark else StudioColors.Subtle)
                            }
                        }
                    }
                    if (route != "home" && route != "outfit") {
                        StudioPeekBot(Modifier.align(Alignment.BottomEnd).padding(bottom = 88.dp).offset(x = 32.dp)) { chat = true }
                    }
                }
                if (loadError) GlassCard(Modifier.align(Alignment.TopCenter).padding(14.dp)) { SText(StudioCopy.App006); SmallAction(StudioCopy.App007, onClick = vm::retryLoad) }
                androidx.compose.animation.AnimatedVisibility(visible = chat, modifier = Modifier.fillMaxSize(), enter = slideInVertically { it }, exit = slideOutVertically { it }) { StudioChat(vm, profile) { chat = false } }
                if (toast.isNotBlank()) Box(Modifier.align(Alignment.TopCenter).padding(top = 8.dp).clip(CircleShape).background(StudioColors.Dark).padding(horizontal = 14.dp, vertical = 7.dp)) { SText(toast, 11f, color = Color.White) }
            }
        }
        if (!keyboardVisible) Box(Modifier.align(Alignment.TopCenter).padding(top = 11.dp).clip(CircleShape).background(Color(0xFF1D1A17)).clickable { chat = true }.padding(horizontal = 10.dp, vertical = 5.dp)) {
            SText(StudioCopy.format(StudioCopy.App010, (if (profile.serviceUrl.isBlank() || profile.privateMode) StudioCopy.App008 else StudioCopy.App009), (vm.remaining(profile))), 8.5f, color = Color.White)
        }
    }
    }
    if (delayed.isNotEmpty()) SupplySuggestions(delayed, vm::closeDelayed, onNo = { StudioCatalog.looks.firstOrNull { it.id == delayedLookId }?.let(vm::cancelDelayed) ?: vm.closeDelayed() })
}

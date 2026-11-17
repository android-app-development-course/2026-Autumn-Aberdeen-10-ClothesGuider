package cn.yizhuang.app.ui.studio.stage

import android.view.TextureView
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.studio.*

val StageReceiptSemantics = SemanticsPropertyKey<StageReceipt>("Presented3DStageReceipt")

@Composable fun StudioStageView(bundle: StageBundle?, choice: StageChoice, yaw: Float, failed: Boolean,
    names: Map<String, String>, onRotate: (Float) -> Unit, onFront: () -> Unit, onRetry: () -> Unit, avatarVisible: Boolean = true, onToggleAvatar: (() -> Unit)? = null) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var controller by remember { mutableStateOf<FilamentStageRenderer?>(null) }
    var ready by remember(bundle?.sha256) { mutableStateOf(false) }
    var renderFailed by remember(bundle?.sha256) { mutableStateOf(false) }
    var receipt by remember { mutableStateOf(StageReceipt(null, null, 0f, -1, 0)) }
    var retry by remember { mutableIntStateOf(0) }
    val rotate by rememberUpdatedState(onRotate)
    val missing = listOfNotNull(choice.topId, choice.lowerId).filter { id -> bundle != null && bundle.garments.none { it.itemId == id } }
    DisposableEffect(lifecycle, controller) {
        val renderer = controller
        val observer = LifecycleEventObserver { _, event ->
            when (event) { Lifecycle.Event.ON_RESUME -> renderer?.resume(); Lifecycle.Event.ON_PAUSE -> renderer?.pause(); else -> Unit }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) renderer?.resume()
        onDispose { lifecycle.removeObserver(observer); renderer?.pause() }
    }
    Column(Modifier.fillMaxWidth().height(296.dp).testTag("stage_preview")) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SText(if (avatarVisible) StudioCopy.StageStandard else StudioCopy.StageClothesOnly, 9f, color = StudioColors.Subtle, modifier = Modifier.weight(1f), maxLines = 1)
            if (onToggleAvatar != null) SmallAction(if (avatarVisible) StudioCopy.StageHideAvatar else StudioCopy.StageShowAvatar, Modifier.testTag("stage_avatar_toggle"), onClick = onToggleAvatar)
            Spacer(Modifier.width(4.dp))
            SmallAction(StudioCopy.StageFront, Modifier.testTag("stage_front"), onClick = onFront)
        }
        Box(Modifier.fillMaxWidth().weight(1f).testTag("stage_surface").semantics {
            contentDescription = StudioCopy.StageAccessible
            stateDescription = StudioCopy.format(StudioCopy.StageSpoken, receipt.yaw.toInt(),
                names[receipt.upperId].orEmpty(), names[receipt.lowerId].orEmpty())
            this[StageReceiptSemantics] = receipt
        }) {
            if (bundle != null) key(bundle.sha256, retry) {
                AndroidView(factory = { context ->
                    TextureView(context).apply {
                        isOpaque = false
                        try {
                            controller = FilamentStageRenderer(this, bundle,
                                onReady = { ready = true }, onReceipt = { receipt = it }, onError = { renderFailed = true })
                            tag = controller
                            controller?.update(choice, yaw, avatarVisible)
                            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) controller?.resume()
                        } catch (_: Exception) { renderFailed = true }
                    }
                }, modifier = Modifier.fillMaxSize(), update = { (it.tag as? FilamentStageRenderer)?.update(choice, yaw, avatarVisible) },
                    onRelease = { view -> (view.tag as? FilamentStageRenderer)?.destroy(); if (controller === view.tag) controller = null })
                // A Compose gesture surface leaves vertical drags available to the parent LazyColumn.
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    detectHorizontalDragGestures { change, delta ->
                        change.consume(); if (size.width > 0) rotate(delta / size.width * 180f)
                    }
                })
            }
            if (failed || renderFailed) Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                SText(StudioCopy.StageFailed, 11f)
                SmallAction(StudioCopy.App007) { renderFailed = false; ready = false; retry++; onRetry() }
            } else if (!ready) SText(StudioCopy.StageLoading, 11f, modifier = Modifier.align(Alignment.Center))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            CircleButton("‹", Modifier.testTag("stage_left").semantics { contentDescription = StudioCopy.StageRotateLeft }, 28.dp) { onRotate(-45f) }
            SText(if (missing.isEmpty()) StudioCopy.StageHint else StudioCopy.StageUnavailable, 8.5f,
                color = StudioColors.Subtle, modifier = Modifier.weight(1f).padding(horizontal = 7.dp))
            CircleButton("›", Modifier.testTag("stage_right").semantics { contentDescription = StudioCopy.StageRotateRight }, 28.dp) { onRotate(45f) }
        }
        SText(StudioCopy.StageApproximation, 8f, color = StudioColors.Subtle)
    }
}

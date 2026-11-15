package cn.yizhuang.app.ui.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.EditorViewModel
import cn.yizhuang.app.ui.label
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun StudioEditor(vm: EditorViewModel, images: ImageStore, onBack: () -> Unit, onSaved: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val draft = state.draft
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    var discard by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    var extra by rememberSaveable { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok && cameraUri != null) vm.edit { it.copy(sourceUri = cameraUri) } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.edit { it.copy(sourceUri = uri.toString()) } }
    fun leave() { if (!state.busy) { if (state.dirty) discard = true else scope.launch { images.clearCameraCache(); onBack() } } }
    ModalBottomSheet(onDismissRequest = ::leave, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFFFBF8F3), dragHandle = null) {
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(vm) { vm.events.collect { focus.clearFocus(force = true); keyboard?.hide(); onSaved() } }
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SText(if (state.previous == null) StudioCopy.Editor001 else StudioCopy.Editor002, 16f, true)
            SText(StudioCopy.Editor003, color = StudioColors.Muted)
            when {
                state.loading -> SText(StudioCopy.Editor004)
                state.loadFailed -> { SText(StudioCopy.Editor005); SmallAction(StudioCopy.App007, onClick = vm::load) }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        StudioField(StudioCopy.Editor006, draft.name, { value -> vm.edit { it.copy(name = value.take(80)) } }, Modifier.weight(1f), placeholder = StudioCopy.Editor007)
                        StudioSelect(StudioCopy.Editor008, context.getString(draft.category.label), Category.entries.map { context.getString(it.label) }, Modifier.weight(1f)) { label ->
                            val category = Category.entries.first { context.getString(it.label) == label }; vm.edit { it.copy(category = category) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction(StudioCopy.Editor009) { if (!state.busy) runCatching { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }.onFailure { vm.photoFailed() } }
                        SmallAction(if (preparing) StudioCopy.Editor010 else StudioCopy.Editor011) {
                            if (!state.busy && !preparing) {
                                preparing = true
                                scope.launch {
                                    try {
                                        val uri = withContext(Dispatchers.IO) {
                                            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                            FileProvider.getUriForFile(context, "${context.packageName}.files", File.createTempFile("capture-", ".jpg", dir))
                                        }
                                        cameraUri = uri.toString(); camera.launch(uri)
                                    } catch (_: Exception) { vm.photoFailed() }
                                    finally { preparing = false }
                                }
                            }
                        }
                        if (draft.sourceUri != null || draft.imageRef != null) SmallAction(StudioCopy.Editor012) { vm.edit { it.copy(sourceUri = null, imageRef = null) } }
                    }
                    if (draft.sourceUri != null || draft.imageRef != null) {
                        SText(StudioCopy.Editor013, 10f, color = StudioColors.Dark)
                        AsyncImage(draft.sourceUri?.let(Uri::parse) ?: images.resolve(draft.imageRef), StudioCopy.Editor013, Modifier.fillMaxWidth().height(96.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallAction(StudioCopy.CutoutAction) { vm.cutout() }
                            SmallAction(StudioCopy.CutoutRestore) { vm.restorePhoto() }
                        }
                        SText(StudioCopy.CutoutHelp, 10f, color = StudioColors.Subtle)
                    }
                    SmallAction(if (extra) StudioCopy.Editor014 else StudioCopy.Editor015) { extra = !extra }
                    if (extra || state.previous != null || draft.category.isBeauty) {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            StudioField(StudioCopy.Editor016, draft.color, { value -> vm.edit { it.copy(color = value.take(80)) } }, Modifier.weight(1f))
                            StudioField(StudioCopy.Editor017, draft.tags, { value -> vm.edit { it.copy(tags = value) } }, Modifier.weight(1f))
                        }
                        if (draft.category.isBeauty) {
                            StudioField(StudioCopy.Editor018, draft.purpose, { value -> vm.edit { it.copy(purpose = value.take(200)) } })
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                StudioField(StudioCopy.Editor019, draft.brand, { value -> vm.edit { it.copy(brand = value.take(100)) } }, Modifier.weight(1f))
                                StudioField(StudioCopy.Editor020, draft.shade, { value -> vm.edit { it.copy(shade = value.take(100)) } }, Modifier.weight(1f))
                            }
                        }
                        StudioField(StudioCopy.Editor021, draft.notes, { value -> vm.edit { it.copy(notes = value) } }, singleLine = false)
                    }
                    state.error?.let { SText(context.getString(it), color = MaterialTheme.colorScheme.error) }
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction(StudioCopy.Editor022, Modifier.weight(1f), onClick = ::leave)
                        PrimaryAction(if (state.busy) StudioCopy.Editor023 else StudioCopy.Editor024, Modifier.weight(1.4f), !state.busy && !preparing, vm::save)
                    }
                    if (state.previous != null) SmallAction(StudioCopy.Editor025) { if (!state.busy) delete = true }
                }
            }
        }
    }
    if (discard) AlertDialog(onDismissRequest = { discard = false }, title = { Text(StudioCopy.Editor026) }, text = { Text(StudioCopy.Editor027) },
        confirmButton = { TextButton(onClick = { discard = false; scope.launch { images.clearCameraCache(); onBack() } }) { Text(StudioCopy.Editor028) } },
        dismissButton = { TextButton(onClick = { discard = false }) { Text(StudioCopy.Editor029) } })
    if (delete) AlertDialog(onDismissRequest = { delete = false }, title = { Text(StudioCopy.Editor030) }, text = { Text(StudioCopy.Editor031) },
        confirmButton = { TextButton(onClick = { delete = false; vm.delete() }) { Text(StudioCopy.Editor025) } }, dismissButton = { TextButton(onClick = { delete = false }) { Text(StudioCopy.Editor022) } })
}

package cn.yizhuang.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.yizhuang.app.R
import cn.yizhuang.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun EditorScreen(vm: EditorViewModel, images: ImageStore, onBack: () -> Unit, onSaved: (Category?) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val draft = state.draft
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var preparingCamera by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && cameraUri != null) vm.edit { it.copy(sourceUri = cameraUri) }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { vm.edit { old -> old.copy(sourceUri = it.toString()) } }
    }
    val discardAndLeave = {
        if (!leaving) { leaving = true; scope.launch { images.clearCameraCache(); onBack() } }
        Unit
    }
    val leave = { if (!state.busy && !leaving) { if (state.dirty) confirmLeave = true else discardAndLeave() } }
    BackHandler { leave() }
    LaunchedEffect(vm) { vm.events.collect { onSaved(it) } }
    Scaffold(modifier = Modifier.imePadding(), topBar = {
        TopAppBar(title = { Text(stringResource(if (state.previous == null) R.string.add_item else R.string.edit_item)) },
            navigationIcon = { IconButton(onClick = leave, enabled = !state.busy) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) } })
    }, bottomBar = {
        if (!state.loading && !state.loadFailed) Surface(shadowElevation = 3.dp) {
            Button(onClick = vm::save, enabled = !state.busy && !preparingCamera,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text(stringResource(if (state.busy) R.string.saving else R.string.save_item))
            }
        }
    }) { padding ->
        when {
            state.loading -> LoadingPanel(Modifier.padding(padding))
            state.loadFailed -> ErrorPanel(vm::load, Modifier.padding(padding))
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item {
                    ItemPhoto(draft.sourceUri?.let(Uri::parse) ?: images.resolve(draft.imageRef), draft.category,
                        Modifier.fillMaxWidth().height(200.dp))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(enabled = !state.busy, onClick = {
                            try { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            catch (_: Exception) { vm.photoFailed() }
                        }) { Text(stringResource(R.string.choose_photo)) }
                        TextButton(enabled = !state.busy && !preparingCamera, onClick = {
                            preparingCamera = true
                            scope.launch {
                                try {
                                    val uri = withContext(Dispatchers.IO) {
                                        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                                        FileProvider.getUriForFile(context, "${context.packageName}.files", File.createTempFile("capture-", ".jpg", dir))
                                    }
                                    cameraUri = uri.toString()
                                    camera.launch(uri)
                                } catch (_: Exception) { vm.photoFailed() }
                                finally { preparingCamera = false }
                            }
                        }) { Text(stringResource(R.string.take_photo)) }
                        if (draft.sourceUri != null || draft.imageRef != null) TextButton(enabled = !state.busy,
                            onClick = { vm.edit { it.copy(sourceUri = null, imageRef = null) } }) { Text(stringResource(R.string.remove_photo)) }
                    }
                    Text(stringResource(R.string.photo_optional), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                item { InlineError(state.error) }
                item { EditorField(draft.name, R.string.item_name, state.busy, 80) { value -> vm.edit { it.copy(name = value) } } }
                item {
                    Text(stringResource(R.string.category), style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Category.entries.forEach { category ->
                            FilterChip(selected = draft.category == category, onClick = { vm.edit { it.copy(category = category) } },
                                enabled = !state.busy, label = { Text(stringResource(category.label)) })
                        }
                    }
                }
                item { EditorField(draft.color, R.string.color, state.busy, 80) { value -> vm.edit { it.copy(color = value) } } }
                item { EditorField(draft.tags, R.string.tags, state.busy, 300) { value -> vm.edit { it.copy(tags = value) } } }
                if (draft.category.isBeauty) {
                    item { EditorField(draft.purpose, R.string.purpose, state.busy, 200) { value -> vm.edit { it.copy(purpose = value) } } }
                    item { EditorField(draft.brand, R.string.brand, state.busy, 100) { value -> vm.edit { it.copy(brand = value) } } }
                    item { EditorField(draft.shade, R.string.shade, state.busy, 100) { value -> vm.edit { it.copy(shade = value) } } }
                }
                item { EditorField(draft.notes, R.string.notes, state.busy, 2000, multiline = true) { value -> vm.edit { it.copy(notes = value) } } }
                if (state.previous != null) item {
                    OutlinedButton(onClick = { confirmDelete = true }, enabled = !state.busy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text(stringResource(R.string.delete_item)) }
                }
            }
        }
    }
    if (confirmLeave) AlertDialog(onDismissRequest = { confirmLeave = false }, title = { Text(stringResource(R.string.discard_title)) },
        text = { Text(stringResource(R.string.discard_body)) }, confirmButton = { TextButton(onClick = { confirmLeave = false; discardAndLeave() }) { Text(stringResource(R.string.discard)) } },
        dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.keep_editing)) } })
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text(stringResource(R.string.delete_title)) },
        text = { Text(stringResource(R.string.delete_body)) }, confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete() }) { Text(stringResource(R.string.delete_item)) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } })
}
@Composable private fun EditorField(value: String, label: Int, busy: Boolean, limit: Int,
    multiline: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(value, { onChange(it.take(limit)) }, modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) }, enabled = !busy, singleLine = !multiline,
        minLines = if (multiline) 3 else 1)
}

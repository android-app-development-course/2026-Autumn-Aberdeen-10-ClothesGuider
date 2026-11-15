package cn.yizhuang.app.ui.studio

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.YizhuangApplication
import cn.yizhuang.app.data.*
import coil.compose.AsyncImage
import java.net.URLEncoder
import androidx.core.net.toUri

@Composable internal fun FaceGrid(profile: StudioProfile, onSet: (String, String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        faceFields.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            row.forEach { field -> StudioSelect(field.label, profile["face_${field.key}"].ifBlank { StudioCopy.Beautys001 }, field.options, Modifier.weight(1f)) { onSet("face_${field.key}", it) } }
        } }
    }
}

internal fun openExternal(context: android.content.Context, url: String, onFailure: () -> Unit) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }.onFailure { onFailure() }
}

@Composable fun StudioBeauty(vm: StudioViewModel, profile: StudioProfile, onLook: (MakeupLook) -> Unit, onAdd: () -> Unit) {
    var skin by rememberSaveable { mutableStateOf(false) }
    var photoMode by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) vm.facePhoto(it) }
    val context = LocalContext.current
    val app = context.applicationContext as YizhuangApplication
    var matched by rememberSaveable { mutableStateOf(false) }
    var linkError by remember { mutableStateOf(false) }
    val need = profile["course_need"].ifBlank { StudioCopy.Beautys002 }
    LazyColumn(Modifier.fillMaxSize().testTag("studio_beauty"), contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 94.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item { SectionHeading(StudioCopy.Beautys003) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(StudioCopy.Beautys004, !skin) { skin = false }
            Chip(StudioCopy.Beautys005, skin) { skin = true }
        } }
        if (!skin) {
            item { GlassCard {
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(StudioCopy.Beautys006 to true, StudioCopy.Beautys007 to false).forEach { (label, mode) ->
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (photoMode == mode) StudioColors.Mauve else Color.White.copy(alpha = .75f))
                            .border(1.dp, StudioColors.Wood.copy(alpha = .28f), RoundedCornerShape(11.dp)).clickable { photoMode = mode }.padding(vertical = 9.dp), Alignment.Center) {
                            SText(label, 11.5f, true, if (photoMode == mode) Color.White else StudioColors.Muted)
                        }
                    }
                }
                if (photoMode) {
                    SText(StudioCopy.Beautys008, 10.5f, color = StudioColors.Muted)
                    SmallAction(StudioCopy.Beautys009, Modifier.padding(vertical = 8.dp)) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    if (profile["face_photo"].isNotBlank()) {
                        AsyncImage(app.inventory.images.resolve(profile["face_photo"]), StudioCopy.Beautys010, Modifier.fillMaxWidth().height(90.dp))
                        SmallAction(StudioCopy.Beautys011) { vm.facePhoto(null) }
                    }
                } else FaceGrid(profile, vm::set)
            } }
            item { GlassCard(padding = 11.dp) {
                SText(StudioCopy.Beautys012, 12f, true)
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StudioField("", need, { vm.set("course_need", it) }, Modifier.weight(1f), placeholder = StudioCopy.Beautys013)
                    SmallAction(StudioCopy.Beautys014, dark = true) { matched = true }
                }
                if (matched) {
                    SText(StudioCopy.format(StudioCopy.Beautys016, (profile.faceSummary.ifBlank { StudioCopy.Beautys015 })), 10.5f, color = StudioColors.Dark, modifier = Modifier.padding(top = 6.dp))
                    val q = URLEncoder.encode(StudioCopy.format(StudioCopy.Beautys017, (need)), "UTF-8")
                    CourseLink(StudioCopy.format(StudioCopy.Beautys018, (need)), StudioCopy.Beautys019, StudioCopy.Beautys020) {
                        openExternal(context, "https://search.bilibili.com/all?keyword=${q}") { linkError = true }
                    }
                    CourseLink(StudioCopy.format(StudioCopy.Beautys021, (need)), StudioCopy.Beautys022, StudioCopy.Beautys023) {
                        openExternal(context, "https://www.douyin.com/search/${q}") { linkError = true }
                    }
                    if (linkError) SText(StudioCopy.Beautys024, color = MaterialTheme.colorScheme.error)
                }
            } }
            if (matched) {
                item { SText(StudioCopy.Beautys025, 13f, true, modifier = Modifier.padding(top = 4.dp)) }
                StudioCatalog.looks.forEach { look -> item {
                    GlassCard(Modifier.fillMaxWidth().clickable { onLook(look) }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) { SText(look.title, 12.5f, true); SText(StudioCopy.format(StudioCopy.Beautys026, (look.minutes), (look.steps.size)), 10f, color = StudioColors.Subtle) }
                            SText(StudioCopy.Beautys027, 11f, color = StudioColors.Dark)
                        }
                    }
                } }
                item { SmallAction(StudioCopy.Beautys028, onClick = onAdd) }
            }
        } else {
            item { GlassCard {
                SText(StudioCopy.Beautys029, 12.5f, true)
                Spacer(Modifier.height(6.dp))
                val options = listOf(StudioCopy.Beautys030, StudioCopy.Beautys031, StudioCopy.Beautys032, StudioCopy.Beautys033)
                StudioSelect(StudioCopy.Beautys034, profile["skin_answer"].ifBlank { options.first() }, options) { vm.set("skin_answer", it) }
                Spacer(Modifier.height(7.dp))
                PrimaryAction(StudioCopy.Beautys035) {
                    val selected = options.indexOf(profile["skin_answer"].ifBlank { options.first() }).coerceAtLeast(0)
                    vm.set("skin_result", listOf(StudioCopy.Beautys036, StudioCopy.Beautys037, StudioCopy.Beautys038, StudioCopy.Beautys039)[selected])
                }
                if (profile["skin_result"].isNotBlank()) SText(StudioCopy.format(StudioCopy.Beautys040, (profile["skin_result"])), color = StudioColors.Dark, modifier = Modifier.padding(top = 8.dp))
            } }
            item { GlassCard {
                SText(StudioCopy.Beautys041, 12.5f, true)
                listOf(StudioCopy.Beautys042, StudioCopy.Beautys043).forEach { name ->
                    Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .72f)).padding(9.dp)) {
                        SText(name, 11.5f, true, StudioColors.Dark)
                        SText(StudioCopy.Beautys044, 11f, color = StudioColors.Muted)
                    }
                }
                SmallAction(StudioCopy.Beautys045, Modifier.padding(top = 8.dp), onClick = onAdd)
            } }
            item { GlassCard {
                SText(StudioCopy.Beautys046, 12.5f, true); Spacer(Modifier.height(6.dp))
                val allergies = profile["allergies"].split('|').filter(String::isNotBlank)
                AllergyChips(allergies) { value -> vm.set("allergies", (if (value in allergies) allergies - value else allergies + value).joinToString("|")) }
                Spacer(Modifier.height(7.dp)); StudioField("", profile["allergy_notes"], { vm.set("allergy_notes", it) }, placeholder = StudioCopy.Beautys047)
                SText(StudioCopy.Beautys048, 10f, color = StudioColors.Subtle, modifier = Modifier.padding(top = 6.dp))
            } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun AllergyChips(selected: List<String>, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(StudioCopy.Beautys049, StudioCopy.Beautys050, StudioCopy.Beautys051, StudioCopy.Beautys052).forEach { Chip(it, it in selected) { onSelect(it) } }
    }
}

@Composable private fun CourseLink(title: String, subtitle: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 7.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .88f))
        .border(1.dp, Color.White, RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { SText(title, 11f, true); SText(subtitle, 9.5f, color = StudioColors.Muted) }
        SText(action, 11f, true, StudioColors.Dark)
    }
}

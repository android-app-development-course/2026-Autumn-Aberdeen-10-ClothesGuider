package cn.yizhuang.app.ui.studio

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import androidx.activity.compose.BackHandler
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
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
    var matched by rememberSaveable { mutableStateOf(false) }

    var courseUrl by rememberSaveable { mutableStateOf("") }
    var coursePackage by rememberSaveable { mutableStateOf("") }
    var platform by rememberSaveable { mutableStateOf(StudioCopy.CourseAll) }
    var duration by rememberSaveable { mutableStateOf(StudioCopy.CourseAll) }
    var sort by rememberSaveable { mutableStateOf(StudioCopy.CourseMatch) }
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    fun launchCourse(url: String, packageName: String) {
        val opened = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).setPackage(packageName)) }.isSuccess
        if (!opened) { coursePackage = packageName; courseUrl = url }
    }
    val need = profile["course_need"].ifBlank { StudioCopy.Beautys002 }
    LazyColumn(Modifier.fillMaxSize().testTag("studio_beauty"), contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item { SectionHeading(StudioCopy.Beautys003) }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(StudioCopy.Beautys004, !skin, Modifier.weight(1f)) { skin = false }
            Chip(StudioCopy.Beautys005, skin, Modifier.weight(1f)) { skin = true }
        } }
        if (!skin) {
            item { GlassCard {
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(StudioCopy.Beautys006 to true, StudioCopy.Beautys007 to false).forEach { (label, mode) ->
                        Chip(label, photoMode == mode, Modifier.weight(1f)) { photoMode = mode }
                    }
                }
                if (photoMode) {
                    SText(StudioCopy.Beautys008, 10.5f, color = StudioColors.Muted)
                    SmallAction(StudioCopy.Beautys009, Modifier.fillMaxWidth().padding(vertical = 8.dp)) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    if (profile["face_photo"].isNotBlank()) {
                        AsyncImage(vm.library.inventory.images.resolve(profile["face_photo"]), StudioCopy.Beautys010, Modifier.fillMaxWidth().height(90.dp))
                        SmallAction(StudioCopy.Beautys011, Modifier.fillMaxWidth()) { vm.facePhoto(null) }
                    }
                } else FaceGrid(profile, vm::set)
            } }
            item { GlassCard(padding = 11.dp) {
                    SText(StudioCopy.Beautys012, 14f, true)
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StudioField("", need, { vm.set("course_need", it) }, Modifier.weight(1f), placeholder = StudioCopy.Beautys013)
                    SmallAction(StudioCopy.Beautys014, dark = true) { matched = true }
                }
            } }
            if (matched) {
                item { GlassCard {
                    SText(StudioCopy.CourseResults, 14f, true)
                    SText(StudioCopy.format(StudioCopy.Beautys016, profile.faceSummary.ifBlank { StudioCopy.Beautys015 }), color = StudioColors.Dark, modifier = Modifier.padding(top = 6.dp))
                    SText(StudioCopy.CoursePlatform, 11f, true, modifier = Modifier.padding(top = 8.dp))
                    ChipRow(listOf(StudioCopy.CourseAll, StudioCopy.CourseLocal, "B站", "抖音"), platform) { platform = it }
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioSelect(StudioCopy.CourseDuration, duration, listOf(StudioCopy.CourseAll, StudioCopy.CourseShort), Modifier.weight(1f)) { duration = it }
                        StudioSelect(StudioCopy.CourseSort, sort, listOf(StudioCopy.CourseMatch, StudioCopy.CourseTime), Modifier.weight(1f)) { sort = it }
                    }
                } }
                val local = StudioCatalog.looks.filter { (duration != StudioCopy.CourseShort || it.minutes <= 15) }
                val relevant: (MakeupLook) -> Boolean = { look -> need.split(' ', '·', '、', '/', '，').any { it.isNotBlank() && (look.title.contains(it, true) || look.intro.contains(it, true)) } }
                val sorted = if (sort == StudioCopy.CourseTime) local.sortedBy { it.minutes } else local.sortedByDescending(relevant)
                if (platform in listOf(StudioCopy.CourseAll, StudioCopy.CourseLocal)) {
                    sorted.forEach { look -> item {
                        MakeupCourseCard(look, StudioCopy.format(StudioCopy.CourseLocalMatch,
                            if (relevant(look)) StudioCopy.CourseHigh else StudioCopy.CourseGeneral)) { onLook(look) }
                    } }
                }
                if (duration == StudioCopy.CourseAll && platform != StudioCopy.CourseLocal) {
                    item { GlassCard {
                        val query = URLEncoder.encode(StudioCopy.format(StudioCopy.Beautys017, need), "UTF-8")
                        if (platform in listOf(StudioCopy.CourseAll, "B站")) CourseLink(StudioCopy.format(StudioCopy.Beautys018, need), StudioCopy.format(StudioCopy.CourseSearchMatch, need) + "\n" + StudioCopy.CourseUnknown, StudioCopy.CourseOpen) {
                            launchCourse("https://search.bilibili.com/all?keyword=$query", "tv.danmaku.bili")
                        }
                        if (platform in listOf(StudioCopy.CourseAll, "抖音")) CourseLink(StudioCopy.format(StudioCopy.Beautys021, need), StudioCopy.format(StudioCopy.CourseSearchMatch, need) + "\n" + StudioCopy.CourseUnknown, StudioCopy.CourseOpen) {
                            launchCourse("https://www.douyin.com/search/$query", "com.ss.android.ugc.aweme")
                        }
                    } }
                } else if (platform !in listOf(StudioCopy.CourseAll, StudioCopy.CourseLocal)) item { GlassCard { SText(StudioCopy.CourseEmpty) } }
                item { SmallAction(StudioCopy.Beautys028, Modifier.fillMaxWidth(), onClick = onAdd) }
            } else {
                item { SText(StudioCopy.Beautys025, 13f, true) }
                StudioCatalog.looks.forEach { look -> item { MakeupCourseCard(look) { onLook(look) } } }
            }
        } else {
            item { GlassCard {
                SText(StudioCopy.Beautys029, 12.5f, true)
                Spacer(Modifier.height(6.dp))
                val zones = listOf("额头", "鼻翼", "两颊", "下巴")
                val options = listOf(StudioCopy.SkinNormal, StudioCopy.SkinOil, StudioCopy.SkinDry, StudioCopy.SkinSensitive)
                zones.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                    row.forEach { zone -> StudioSelect(zone, profile["skin_zone_$zone"].ifBlank { options.first() }, options, Modifier.weight(1f)) { vm.set("skin_zone_$zone", it) } }
                } }
                PrimaryAction(StudioCopy.Beautys035) {
                    val record = zones.joinToString(" · ") { zone -> "$zone ${profile["skin_zone_$zone"].ifBlank { options.first() }}" }
                    vm.recordSkin(record)
                }
                if (profile["skin_result"].isNotBlank()) SText(StudioCopy.format(StudioCopy.Beautys040, profile["skin_result"]), color = StudioColors.Dark, modifier = Modifier.padding(top = 8.dp))
            } }
            item { GlassCard {
                SText(StudioCopy.SkinHistory, 13f, true)
                val history = runCatching { JSONArray(profile["skin_history"]) }.getOrDefault(JSONArray())
                if (history.length() == 0) SText(StudioCopy.SkinNoHistory, color = StudioColors.Muted)
                for (index in history.length() - 1 downTo 0) {
                    val record = history.optJSONObject(index) ?: continue
                    SText(record.optString("time"), 11f, true, modifier = Modifier.padding(top = 8.dp))
                    SText(record.optString("result"), color = StudioColors.Muted)
                }
            } }
            item { GlassCard {
                SText(StudioCopy.Beautys041, 12.5f, true)
                val allergyTerms = (profile["allergies"].split('|') + profile["allergy_notes"].split('、', '，', ',', ';')).map { it.trim().replace("不耐受", "") }.filter(String::isNotBlank)
                if (allergyTerms.isNotEmpty()) {
                    SText(StudioCopy.format(StudioCopy.SkinAllergyWarning, allergyTerms.joinToString("、")), color = StudioColors.Dark, modifier = Modifier.padding(top = 6.dp))
                    val flagged = inventory.filter { item -> item.category.isBeauty && allergyTerms.any { term -> listOf(item.name, item.notes, item.tags, item.purpose).any { it.contains(term, true) } } }
                    if (flagged.isNotEmpty()) SText(StudioCopy.format(StudioCopy.SkinKnownMatch, flagged.joinToString("、") { it.name }), color = MaterialTheme.colorScheme.error)
                }
                listOf(StudioCopy.Beautys042, StudioCopy.Beautys043).forEach { name ->
                    Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .72f)).padding(9.dp)) {
                        SText(name, 11.5f, true, StudioColors.Dark)
                        SText(StudioCopy.Beautys044, 11f, color = StudioColors.Muted)
                    }
                }
                SmallAction(StudioCopy.Beautys045, Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onAdd)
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
    if (courseUrl.isNotBlank()) CourseBrowser(courseUrl, coursePackage) { courseUrl = "" }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun AllergyChips(selected: List<String>, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(StudioCopy.Beautys049, StudioCopy.Beautys050, StudioCopy.Beautys051, StudioCopy.Beautys052).forEach { Chip(it, it in selected) { onSelect(it) } }
    }
}

@Composable private fun MakeupCourseCard(look: MakeupLook, match: String? = null, onClick: () -> Unit) {
    GlassCard(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SText(look.title, 14f, true)
                SText(StudioCopy.format(StudioCopy.Beautys026, look.minutes, look.steps.size), 12f, color = StudioColors.Dark)
                match?.let { SText(it, 12f, color = StudioColors.Muted) }
            }
            SmallAction(StudioCopy.Beautys027, onClick = onClick)
        }
    }
}

@Composable private fun CourseLink(title: String, subtitle: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 7.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .88f))
        .border(1.dp, Color.White, RoundedCornerShape(13.dp)).heightIn(min = 64.dp).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SText(title, 14f, true)
            SText(subtitle, 12f, color = StudioColors.Muted)
        }
        SmallAction(action, onClick = onClick)
    }
}

/** Keep the matching screen intact when a platform link is opened. */
@Composable private fun CourseBrowser(url: String, packageName: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var failed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var appUnavailable by remember { mutableStateOf(false) }
    fun openApp() {
        appUnavailable = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).setPackage(packageName))
        }.isFailure
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BackHandler { if (webView?.canGoBack() == true) webView?.goBack() else onClose() }
        Column(Modifier.fillMaxSize().background(StudioColors.Cream).statusBarsPadding().navigationBarsPadding().padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallAction(StudioCopy.CourseReturn, Modifier.weight(1f), onClick = onClose)
                SmallAction(StudioCopy.CourseOpenApp, Modifier.weight(1f), onClick = ::openApp)
            }
            if (appUnavailable) SText(StudioCopy.CourseNoApp, color = StudioColors.Muted)
            if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
            if (failed) {
                GlassCard { SText(StudioCopy.CourseWebError); SmallAction(StudioCopy.App007) { failed = false; loading = true; webView?.reload() } }
            }
            AndroidView(modifier = Modifier.weight(1f).fillMaxWidth(), factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                            request.url.scheme != "https"
                        override fun onPageFinished(view: WebView, url: String) { loading = false }
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) { failed = true; loading = false }
                        }
                    }
                    webView = this
                    loadUrl(url)
                }
            }, onRelease = { it.stopLoading(); it.destroy(); webView = null })
        }
    }
}

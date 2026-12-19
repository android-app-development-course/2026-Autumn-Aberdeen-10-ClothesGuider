package cn.yizhuang.app.ui.studio

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.data.*
import org.json.JSONObject

@Composable private fun Accordion(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    GlassCard(padding = 0.dp) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SText(title, 14f, true)
                SText(subtitle, 12f, color = StudioColors.Subtle)
            }
            SText(if (open) "⌄" else "›", 16f)
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable fun StudioProfileScreen(vm: StudioViewModel, profile: StudioProfile, accountLabel: String, onAccount: () -> Unit, gender: Gender,
    onGender: (Gender) -> Unit, onInventory: () -> Unit, onLook: (MakeupLook) -> Unit, onCleared: () -> Unit) {
    val remaining = vm.remaining(profile)
    val focus = LocalFocusManager.current
    var plan by remember { mutableStateOf(false) }
    var quota by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf("") }
    var nickname by rememberSaveable(profile.nickname) { mutableStateOf(profile.nickname) }
    var age by rememberSaveable(profile["age"]) { mutableStateOf(profile["age"]) }
    var assistant by rememberSaveable(profile.assistant) { mutableStateOf(profile.assistant) }
    var inputError by remember { mutableStateOf("") }
    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    var preferenceText by rememberSaveable { mutableStateOf("") }
    var editPreference by remember { mutableStateOf<UserPreference?>(null) }
    var serviceUrl by rememberSaveable(profile.serviceUrl) { mutableStateOf(profile.serviceUrl) }
    val serviceStatus by vm.serviceStatus.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item { SectionHeading(StudioCopy.App005) }
        item { Accordion(StudioCopy.Profile026, StudioCopy.Profile027) {
            listOf(listOf("height" to StudioCopy.Profile028, "weight" to StudioCopy.Profile029), listOf("bust" to StudioCopy.Profile030, "waist" to StudioCopy.Profile031), listOf("hip" to StudioCopy.Profile032)).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    row.forEach { (key, label) -> StudioField(label, profile[key], { value -> if (value.isEmpty() || value.matches(Regex("\\d{0,3}(\\.\\d{0,1})?"))) vm.set(key, value) }, Modifier.weight(1f), numeric = true) }
                    if (row.size == 1) Column(Modifier.weight(1f)) { SText(StudioCopy.Profile033, 11f, true, StudioColors.Muted); SText(bodyDescription(profile), color = StudioColors.Dark) }
                }
            }
            SText(StudioCopy.Profile034, 10f, color = StudioColors.Subtle)
        } }
        item { Accordion(StudioCopy.Profile035, StudioCopy.Profile036) { FaceGrid(profile, vm::set) } }
        item { Accordion(StudioCopy.Profile050, StudioCopy.format(StudioCopy.Profile051, (favorites.size))) {
                if (favorites.isEmpty()) SText(StudioCopy.Profile052)
                favorites.forEach { favorite ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SText(favorite.title, 12f, true)
                        if (favorite.kind == "outfit") {
                            val payload = runCatching { JSONObject(favorite.payload) }.getOrNull()
                            val array = payload?.optJSONArray("items")
                            if (array != null) repeat(array.length()) { i -> val item = array.optJSONObject(i)
                                if (item != null) SText(item.optString("name") + if (inventory.none { it.id == item.optString("id") }) StudioCopy.Profile053 else StudioCopy.Profile054)
                            }
                            payload?.optString("reason")?.let { SText(it, color = StudioColors.Muted) }
                        } else StudioCatalog.looks.firstOrNull { it.id == favorite.payload }?.let { look -> SmallAction(StudioCopy.Profile055, Modifier.fillMaxWidth()) { onLook(look) } }
                        SmallAction(StudioCopy.Profile056, Modifier.fillMaxWidth()) { vm.removeFavorite(favorite.id) }
                    }
                }
            } }
        item { GlassCard(strong = true, padding = 13.dp) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                SText(StudioCopy.Profile001, 14f, true, modifier = Modifier.weight(1f))
                Chip(StudioCopy.format(StudioCopy.Profile002, (remaining)), true) { quota = true }
            }
            SText(StudioCopy.Profile003, color = StudioColors.Muted)
            SmallAction(StudioCopy.Profile005, Modifier.fillMaxWidth().padding(top = 6.dp)) { quota = true }
        } }
        item { GlassCard {
            SText(StudioCopy.Profile006, 12.5f, true); Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(StudioCopy.Profile007, StudioCopy.Profile008, StudioCopy.Profile009).forEach { mode ->
                    Chip(mode.removeSuffix("模式"), profile.mode == mode, Modifier.weight(1f)) {
                        vm.set("mode", mode)
                        vm.recommendation.value = null
                    }
                }
            }
            if (profile.privateMode) SText(StudioCopy.Profile010, 10f, color = StudioColors.Subtle)
            if (profile.mode == StudioCopy.Profile008) SText(StudioCopy.Profile011, 10f, color = StudioColors.Subtle)
        } }
        item { Accordion(StudioCopy.Profile012, StudioCopy.Profile013) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                StudioField(StudioCopy.Profile014, nickname, { nickname = it }, Modifier.weight(1f))
                StudioField(StudioCopy.Profile015, age, { age = it }, Modifier.weight(1f), numeric = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                StudioField(StudioCopy.Profile016, assistant, { assistant = it }, Modifier.weight(1f))
                Column(Modifier.weight(1f)) {
                    SText(StudioCopy.Profile017, StudioControls.labelSize, true, StudioColors.Muted)
                    Spacer(Modifier.height(4.dp))
                    SmallAction(accountLabel, Modifier.fillMaxWidth(), onClick = onAccount)
                }
            }
            if (inputError.isNotEmpty()) SText(inputError, color = MaterialTheme.colorScheme.error)
            PrimaryAction(StudioCopy.Profile019) {
                if (age.isNotBlank() && (age.toIntOrNull() ?: -1) !in 1..120) inputError = StudioCopy.Profile020
                else { inputError = ""; vm.saveInfo(mapOf("nickname" to nickname, "age" to age, "assistant" to assistant)); focus.clearFocus() }
            }
            StudioSelect(StudioCopy.Profile021, when (gender) { Gender.WOMAN -> StudioCopy.Profile022; Gender.MAN -> StudioCopy.Profile023; Gender.OTHER -> StudioCopy.Profile024; else -> StudioCopy.Profile025 }, listOf(StudioCopy.Profile022, StudioCopy.Profile023, StudioCopy.Profile024, StudioCopy.Profile025)) {
                onGender(when (it) { StudioCopy.Profile022 -> Gender.WOMAN; StudioCopy.Profile023 -> Gender.MAN; StudioCopy.Profile024 -> Gender.OTHER; else -> Gender.UNDISCLOSED })
            }
            Accordion(StudioCopy.Profile037, StudioCopy.format(StudioCopy.Profile038, (inventory.count { !it.category.isBeauty }), (inventory.count { it.category.isBeauty }))) {
                PrimaryAction(StudioCopy.Profile039, onClick = onInventory)
                SmallAction(StudioCopy.Profile040, Modifier.fillMaxWidth()) { vm.resetSamples() }
            }
            Accordion(StudioCopy.Profile041, StudioCopy.Profile042) {
                StudioField(StudioCopy.Profile043, preferenceText, { preferenceText = it }, placeholder = StudioCopy.Profile044)
                SmallAction(StudioCopy.Profile045, Modifier.fillMaxWidth()) { vm.preference(preferenceText); preferenceText = "" }
                preferences.forEach { pref ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SText(pref.content, modifier = Modifier.weight(1f).clickable { editPreference = pref; preferenceText = pref.content })
                        SmallAction(StudioCopy.Profile046) { editPreference = pref; preferenceText = pref.content }
                        SmallAction(StudioCopy.Profile047) { vm.removePreference(pref.id) }
                    }
                }
                if (editPreference != null) SmallAction(StudioCopy.Profile048, Modifier.fillMaxWidth()) { vm.preference(preferenceText, editPreference!!.id); editPreference = null; preferenceText = "" }
                if (preferences.isNotEmpty()) SmallAction(StudioCopy.Profile049, Modifier.fillMaxWidth()) { confirmation = "preferences" }
            }
            Accordion(StudioCopy.Profile057, StudioCopy.Profile058) {
                SText(if (profile.serviceUrl.isBlank() || profile.privateMode) StudioCopy.PrivacyDemo else StudioCopy.PrivacyOnline, 11f, color = StudioColors.Muted)
                SText(StudioCopy.Profile059, 11f, color = StudioColors.Muted)
                StudioField(StudioCopy.Profile060, serviceUrl, { serviceUrl = it }, placeholder = "https://your-service.example")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallAction(StudioCopy.Profile061, Modifier.weight(1f)) { vm.checkService(serviceUrl) }
                    SmallAction(StudioCopy.Profile062, Modifier.weight(1f)) {
                        if (serviceUrl.isBlank() || ServiceEndpoint.valid(serviceUrl.trim())) vm.set("service_url", serviceUrl.trim().trimEnd('/'))
                        else vm.serviceStatus.value = StudioCopy.Profile063
                    }
                }
                if (serviceStatus.isNotBlank()) SText(serviceStatus, color = StudioColors.Dark)
                SText(StudioCopy.Profile064, 10f, color = StudioColors.Subtle)
            }
            Accordion(StudioCopy.Profile065, StudioCopy.Profile066) {
                SmallAction(StudioCopy.Profile067, Modifier.fillMaxWidth()) { confirmation = "personal" }
                SmallAction(StudioCopy.Profile068, Modifier.fillMaxWidth()) { confirmation = "chat" }
                SmallAction(StudioCopy.Profile069, Modifier.fillMaxWidth()) { confirmation = "all" }
            }
        } }


    }
    if (plan || quota) AlertDialog(onDismissRequest = { plan = false; quota = false }, title = { Text(if (plan) StudioCopy.Profile070 else StudioCopy.Profile071) },
        text = { Text(if (plan) StudioCopy.Profile072 else StudioCopy.Profile073) },
        confirmButton = { TextButton(onClick = { plan = false; quota = false }) { Text(StudioCopy.Profile074) } })
    if (confirmation.isNotBlank()) AlertDialog(onDismissRequest = { confirmation = "" }, title = { Text(StudioCopy.Profile075) },
        text = { Text(when (confirmation) { "all" -> StudioCopy.Profile076; "personal" -> StudioCopy.Profile077; "chat" -> StudioCopy.Profile078; else -> StudioCopy.Profile079 }) },
        confirmButton = { TextButton(onClick = {
            when (confirmation) { "all" -> vm.clearAll(onCleared); "personal" -> vm.clearPersonal(); "chat" -> vm.clearChat(); else -> vm.clearPreferences() }; confirmation = ""
        }) { Text(StudioCopy.Profile080) } }, dismissButton = { TextButton(onClick = { confirmation = "" }) { Text(StudioCopy.Editor022) } })
}

private fun bodyDescription(profile: StudioProfile): String {
    val bust = profile["bust"].toFloatOrNull() ?: return StudioCopy.Profile081
    val waist = profile["waist"].toFloatOrNull() ?: return StudioCopy.Profile081
    val hip = profile["hip"].toFloatOrNull() ?: return StudioCopy.Profile081
    if (bust <= 0 || waist <= 0 || hip <= 0) return StudioCopy.Profile082
    return when {
        hip - bust > 7 -> StudioCopy.Profile083
        bust - hip > 7 -> StudioCopy.Profile084
        waist < minOf(bust, hip) * .78f -> StudioCopy.Profile085
        else -> StudioCopy.Profile086
    }
}

package cn.yizhuang.app.ui.studio

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.data.*

@Composable fun StudioLookDetail(vm: StudioViewModel, look: MakeupLook, onStart: () -> Unit, onAdd: () -> Unit, onBack: () -> Unit) {
    val items by vm.inventory.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val saved = favorites.any { it.id == "look-${look.id}" }
    val session = sessions.firstOrNull { it.lookId == look.id } ?: TutorialSession(look.id)
    val matches = RecommendationRules.matchSupplies(look.required, items)
    val missing = matches.filter { it.owned.isEmpty() && it.substitutes.isEmpty() }.map { it.purpose }
    var ask by rememberSaveable { mutableStateOf(false) }
    var suggest by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SmallAction(StudioCopy.Tutorial001, onClick = onBack); SectionHeading(look.title) }
        item { GlassCard {
            SText(look.intro, 12f); SText(StudioCopy.format(StudioCopy.Tutorial002, (look.minutes)), color = StudioColors.Subtle, modifier = Modifier.padding(top = 6.dp))
            SText(StudioCopy.Tutorial003, color = StudioColors.Muted, modifier = Modifier.padding(top = 6.dp))
            SmallAction(if (saved) StudioCopy.ProfileSaved else StudioCopy.Tutorial004, Modifier.fillMaxWidth().padding(top = 8.dp)) { if (saved) vm.removeFavorite("look-${look.id}") else vm.favoriteLook(look) }
            if (saved) SText(StudioCopy.ProfileFavoriteHelp, color = StudioColors.Muted)
        } }
        item { GlassCard {
            SText(StudioCopy.Tutorial005, 13f, true)
            matches.forEach { match ->
                SText("${match.purpose}：" + when {
                    match.owned.isNotEmpty() -> StudioCopy.format(StudioCopy.Tutorial006, (match.owned.joinToString("、") { it.name }))
                    match.substitutes.isNotEmpty() -> StudioCopy.format(StudioCopy.Tutorial007, (match.substitutes.joinToString("、") { it.name }))
                    else -> StudioCopy.Tutorial008
                }, modifier = Modifier.padding(top = 7.dp))
            }
            SmallAction(StudioCopy.Tutorial009, Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onAdd)
        } }
        item { GlassCard {
            SText(StudioCopy.Tutorial010, 13f, true)
            look.steps.forEachIndexed { index, step -> SText("${index + 1}. ${step.title}", modifier = Modifier.padding(top = 6.dp)) }
            if (session.currentStep > 0 || session.completed) SText(if (session.completed) StudioCopy.Tutorial011 else StudioCopy.format(StudioCopy.Tutorial012, (session.currentStep + 1)), color = StudioColors.Dark, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(10.dp))
            PrimaryAction(if (session.currentStep > 0 && !session.completed) StudioCopy.Tutorial013 else StudioCopy.Tutorial014) {
                if (session.completed) vm.restartTutorial(look) { if (missing.isNotEmpty()) ask = true else onStart() }
                else if (missing.isNotEmpty() && session.choice == "undecided") ask = true
                else onStart()
            }
            if (session.choice == "later") SmallAction(StudioCopy.Tutorial015, Modifier.fillMaxWidth().padding(top = 8.dp)) { vm.cancelDelayed(look) }
        } }
    }
    if (ask) AlertDialog(onDismissRequest = { ask = false }, title = { Text(StudioCopy.Tutorial016) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SText(missing.joinToString("、"), 13f, true)
            SText(StudioCopy.Tutorial017)
            PrimaryAction(StudioCopy.Tutorial018) { vm.choose(look, "now") { ask = false; suggest = true } }
            SText(StudioCopy.TutorialNowHelp, color = StudioColors.Muted)
            PrimaryAction(StudioCopy.Tutorial019) { vm.choose(look, "no") { ask = false; onStart() } }
            SText(StudioCopy.TutorialNoHelp, color = StudioColors.Muted)
            PrimaryAction(StudioCopy.Tutorial020) { vm.choose(look, "later") { ask = false; onStart() } }
            SText(StudioCopy.TutorialLaterHelp, color = StudioColors.Muted)
        } }, confirmButton = {}, dismissButton = { TextButton(onClick = { ask = false }) { Text(StudioCopy.Tutorial021) } })
    if (suggest) SupplySuggestions(missing, onClose = { suggest = false }, onContinue = { suggest = false; onStart() })
}

@Composable fun StudioTutorial(vm: StudioViewModel, look: MakeupLook, onLeave: () -> Unit, onAi: () -> Unit) {
    BackHandler(onBack = onLeave)
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val items by vm.inventory.collectAsStateWithLifecycle()
    val session = sessions.firstOrNull { it.lookId == look.id } ?: TutorialSession(look.id)
    val index = session.currentStep.coerceIn(0, look.steps.lastIndex)
    val step = look.steps[index]
    LazyColumn(Modifier.fillMaxSize().testTag("tutorial_screen"), contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SmallAction(StudioCopy.Tutorial022, onClick = onLeave); SmallAction(StudioCopy.Tutorial023, onClick = onAi)
        } }
        item { SectionHeading(look.title); SText(StudioCopy.format(StudioCopy.Tutorial026, (index + 1), (look.steps.size), (if (session.completed) StudioCopy.Tutorial024 else StudioCopy.Tutorial025)), color = StudioColors.Dark)
            LinearProgressIndicator(progress = { (index + 1f) / look.steps.size }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = StudioColors.Wood) }
        item { GlassCard {
            SText(step.title, 18f, true); SText(step.goal, 12f, color = StudioColors.Muted)
            TutorialIllustration(index)
            SText(StudioCopy.Tutorial027, 9f, color = StudioColors.Subtle)
            val matched = RecommendationRules.matchSupplies(listOf(step.purpose), items).first()
            SText(StudioCopy.format(StudioCopy.Tutorial029, (if (matched.owned.isNotEmpty()) matched.owned.joinToString("、") { it.name } else StudioCopy.format(StudioCopy.Tutorial028, (step.purpose)))), 12f, true, modifier = Modifier.padding(top = 8.dp))
            if (matched.owned.isEmpty()) {
                Spacer(Modifier.height(10.dp))
                SText(StudioCopy.TutorialAlternative, 12f, true, StudioColors.Dark)
                if (matched.substitutes.isNotEmpty()) SText(StudioCopy.format(StudioCopy.Tutorial007, matched.substitutes.joinToString("、") { it.name }))
                SText(when (step.purpose) {
                    StudioCopy.Tutorial038 -> StudioCopy.Tutorial039
                    StudioCopy.Tutorial040 -> StudioCopy.Tutorial041
                    StudioCopy.Tutorial042 -> StudioCopy.Tutorial043
                    else -> StudioCopy.Tutorial044
                }, color = StudioColors.Muted)
            }
            SText(step.action, 13f, modifier = Modifier.padding(top = 10.dp))
            SText(StudioCopy.format(StudioCopy.Tutorial030, (step.caution)), 11.5f, color = StudioColors.Muted, modifier = Modifier.padding(top = 12.dp))
        } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (index > 0) PrimaryAction(StudioCopy.Tutorial031, Modifier.weight(1f)) { vm.step(look, index - 1) }
            PrimaryAction(if (index == look.steps.lastIndex) if (session.completed) StudioCopy.Tutorial032 else StudioCopy.Tutorial033 else StudioCopy.Tutorial034, Modifier.weight(1f)) {
                if (index == look.steps.lastIndex) { if (session.completed) onLeave() else vm.step(look, index, true) }
                else vm.step(look, index + 1)
            }
        } }
        if (session.choice == "later") item { SmallAction(StudioCopy.Tutorial035, Modifier.fillMaxWidth()) { vm.cancelDelayed(look) } }
    }
}

@Composable private fun TutorialIllustration(step: Int) {
    Canvas(Modifier.fillMaxWidth().height(170.dp).padding(top = 10.dp).background(Color(0xFFF5EEE5))) {
        val cx = size.width / 2; val cy = size.height / 2
        drawOval(Color(0xFFEED7C1), Offset(cx - 48, cy - 65), Size(96f, 128f))
        drawArc(StudioColors.Dark, 195f, 145f, false, Offset(cx - 35, cy - 20), Size(26f, 16f), style = Stroke(2f))
        drawArc(StudioColors.Dark, 195f, 145f, false, Offset(cx + 9, cy - 20), Size(26f, 16f), style = Stroke(2f))
        drawLine(StudioColors.Dark, Offset(cx - 32, cy - 27), Offset(cx - 12, cy - 30), 3f)
        drawLine(StudioColors.Dark, Offset(cx + 12, cy - 30), Offset(cx + 32, cy - 27), 3f)
        drawLine(StudioColors.Wood, Offset(cx, cy - 10), Offset(cx - 4, cy + 12), 2f)
        drawArc(Color(0xFFAD706C), 0f, 180f, false, Offset(cx - 16, cy + 23), Size(32f, 14f), style = Stroke(4f))
        when (step) {
            0 -> { drawCircle(Color.White.copy(alpha = .65f), 5f, Offset(cx - 25, cy + 5)); drawCircle(Color.White.copy(alpha = .65f), 5f, Offset(cx + 25, cy + 5)) }
            1 -> { drawLine(StudioColors.Wood, Offset(cx + 20, cy - 32), Offset(cx + 73, cy - 65), 5f) }
            2 -> { drawOval(Color(0x66D6877F), Offset(cx - 42, cy), Size(24f, 16f)); drawOval(Color(0x66D6877F), Offset(cx + 18, cy), Size(24f, 16f)) }
            3 -> drawArc(Color(0xFFD17873), 0f, 180f, false, Offset(cx - 16, cy + 23), Size(32f, 14f), style = Stroke(6f))
            else -> { drawCircle(StudioColors.Wood, 5f, Offset(cx + 65, cy - 45)); drawCircle(StudioColors.Wood, 3f, Offset(cx + 78, cy - 30)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun SupplySuggestions(missing: List<String>, onClose: () -> Unit, onContinue: (() -> Unit)? = null, onNo: (() -> Unit)? = null) {
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Color(0xFFFBF8F3)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SText(StudioCopy.Tutorial036, 17f, true)
            SText(StudioCopy.Tutorial037, color = StudioColors.Muted)
            missing.forEach { purpose -> GlassCard(frosted = false) {
                SText(purpose, 13f, true)
                SText(when (purpose) { StudioCopy.Tutorial038 -> StudioCopy.Tutorial039; StudioCopy.Tutorial040 -> StudioCopy.Tutorial041; StudioCopy.Tutorial042 -> StudioCopy.Tutorial043; else -> StudioCopy.Tutorial044 })
            } }
            if (onContinue != null) PrimaryAction(StudioCopy.Tutorial045, onClick = onContinue)
            if (onNo != null) SmallAction(StudioCopy.Tutorial046, Modifier.fillMaxWidth(), onClick = onNo)
            SmallAction(StudioCopy.Tutorial047, Modifier.fillMaxWidth(), onClick = onClose)
        }
    }
}

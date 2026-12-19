package cn.yizhuang.app.ui.studio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.yizhuang.app.ui.studio.stage.StageViewModel
import cn.yizhuang.app.ui.studio.stage.StudioStageView
import cn.yizhuang.app.R
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.*
import coil.compose.AsyncImage

internal data class StudioGarment(val id: String, val name: String, val category: Category,
    val label: String, val photo: Any?, val sample: Boolean = false, val description: String = "")

@Composable private fun studioGarments(vm: StudioViewModel, samples: Boolean): List<StudioGarment> {
    val context = LocalContext.current
    val profile by vm.profile.collectAsStateWithLifecycle()
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    return if (samples) StudioCatalog.samples.filter { it.id !in profile["hidden_samples"].split('|') }.map {
        StudioGarment(it.id, it.name, it.category, it.label, "file:///android_asset/reference/${it.asset}", true, it.description)
    } else inventory.map {
        StudioGarment(it.id, it.name, it.category, context.getString(it.category.label),
            vm.library.inventory.images.resolve(it.imageRef))
    }
}

@Composable fun StudioHome(vm: StudioViewModel, profile: StudioProfile, inventory: LoadState<List<InventoryItem>>, gender: Gender,
    onGender: (Gender) -> Unit, onAdd: () -> Unit, onEdit: (String) -> Unit, onProfile: () -> Unit,
    onScene: (String) -> Unit, onAi: () -> Unit, onRetry: () -> Unit) {
    val actual = if (inventory is LoadState.Ready) inventory.value else emptyList()
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var library by rememberSaveable { mutableStateOf("auto") }
    var category by rememberSaveable { mutableStateOf("all") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sampleDetail by remember { mutableStateOf<StudioGarment?>(null) }
    var deletion by remember { mutableStateOf<StudioGarment?>(null) }
    val samples = library == "sample" || (library == "auto" && actual.isEmpty())
    val matchingIds = filterItems(actual, query, Category.entries.firstOrNull { it.name == category }).map { it.id }.toSet()
    val list = studioGarments(vm, samples).filter { garment ->
        if (garment.sample) (category == "all" || garment.category.name == category) && garment.name.contains(query.trim(), true)
        else garment.id in matchingIds
    }
    LazyColumn(Modifier.fillMaxSize().testTag("studio_home"), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 16.dp)) {
        if (!searching) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f, fill = false).widthIn(max = 180.dp).fillMaxWidth().clip(CircleShape)
                        .background(Color.White.copy(alpha = .68f)).border(1.dp, Color.White.copy(alpha = .88f), CircleShape).padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        listOf(StudioCopy.Profile022 to Gender.WOMAN, StudioCopy.Profile023 to Gender.MAN, StudioCopy.Wardrobes001 to Gender.UNDISCLOSED).forEach { (label, value) ->
                            Box(Modifier.weight(1f).clip(CircleShape).background(if (gender == value || (value == Gender.UNDISCLOSED && gender == Gender.OTHER)) StudioColors.Dark else Color.Transparent)
                                .heightIn(min = StudioControls.height).clickable { onGender(value) }.padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center) {
                                SText(label, StudioControls.textSize, true, if (gender == value || (value == Gender.UNDISCLOSED && gender == Gender.OTHER)) Color.White else StudioColors.Muted,
                                    lineHeight = StudioControls.lineHeight, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CircleButton("⚙", Modifier.semantics { contentDescription = StudioCopy.Wardrobes002 }, onClick = onProfile)
                        CircleButton("＋", Modifier.testTag("add_item").semantics { contentDescription = StudioCopy.Wardrobes003 }, onClick = onAdd)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(Modifier.weight(1f)) {
                        SText(StudioCopy.format(StudioCopy.Chat001, (profile.assistant)), 11.5f, true, StudioColors.Dark)
                        SText(StudioCopy.format(StudioCopy.Wardrobes004, (profile.nickname)), 26f, true, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp))
                        Column(Modifier.clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)).background(Color(0xD6FFFCF6))
                            .border(1.dp, Color.White.copy(alpha = .92f), RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp))
                            .clickable(onClick = onAi).padding(horizontal = 11.dp, vertical = 8.dp)) {
                            SText(StudioCopy.format(StudioCopy.Wardrobes005, (profile.assistant)), 11f)
                            Box(Modifier.padding(top = 5.dp).size(96.dp, 3.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF7AA7FF), StudioColors.Wood, Color.Transparent))))
                        }
                    }
                    StudioRobot(onClick = onAi)
                }
            }
            item {
                GlassCard(Modifier.padding(bottom = 8.dp), padding = 10.dp) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        SText(StudioCopy.Wardrobes006, 17f, true, modifier = Modifier.weight(1f))
                        SmallAction(StudioCopy.Wardrobes007) { onScene(vm.scene) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        StudioCatalog.scenes.forEachIndexed { index, scene ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(15.dp)).background(Color.White.copy(alpha = .56f))
                                .border(1.dp, Color.White.copy(alpha = .85f), RoundedCornerShape(15.dp)).clickable { onScene(scene) }.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(30.dp).clip(CircleShape).background(if (scene == vm.scene) StudioColors.Wood else Color.White.copy(alpha = .9f)), Alignment.Center) {
                                    SText(listOf("💼", "🌷", "📸", "☕")[index], 14f)
                                }
                                Spacer(Modifier.height(4.dp))
                                SText(scene, 11.5f, true, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SText(if (samples) StudioCopy.Wardrobes008 else StudioCopy.Wardrobes009, 16f, true)
                SmallAction(if (samples) StudioCopy.Wardrobes026 else StudioCopy.Wardrobes027) { library = if (samples) "owned" else "sample"; category = "all" }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallAction(StudioCopy.Wardrobes028, Modifier.weight(1f)) { searching = !searching; if (!searching) { query = ""; focus.clearFocus(force = true); keyboard?.hide() } }
                SmallAction(StudioCopy.Wardrobes010, Modifier.weight(1f).then(if (searching) Modifier.testTag("add_item") else Modifier), dark = true, onClick = onAdd)
            }
            Row(Modifier.fillMaxWidth().then(if (samples) Modifier else Modifier.horizontalScroll(rememberScrollState())).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all" to StudioCopy.Wardrobes011, "TOP" to StudioCopy.Wardrobes012, "DRESS" to StudioCopy.Wardrobes013, "BOTTOM" to StudioCopy.Wardrobes014,
                    "COSMETIC" to StudioCopy.Wardrobes015, "TOOL" to StudioCopy.Wardrobes016, "OUTERWEAR" to StudioCopy.Wardrobes017, "SHOES" to StudioCopy.Wardrobes018, "BAG" to StudioCopy.Wardrobes019, "EARRINGS" to StudioCopy.Wardrobes020, "NECKLACE" to StudioCopy.Wardrobes021, "RING" to StudioCopy.Wardrobes022, "ACCESSORY" to StudioCopy.Wardrobes023).let { if (samples) it.take(4) else it }.forEach { (key, label) ->
                    Chip(label, category == key, if (samples) Modifier.weight(1f) else Modifier) { category = key }
                }
            }
            if (searching) StudioField("", query, { query = it }, Modifier.padding(bottom = 8.dp), placeholder = StudioCopy.Wardrobes029)
        }
        when (inventory) {
            LoadState.Loading -> item { GlassCard { SText(StudioCopy.Wardrobes030); Spacer(Modifier.height(12.dp)); repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { repeat(3) { Box(Modifier.weight(1f).height(95.dp).clip(RoundedCornerShape(12.dp)).background(StudioColors.Cream)) } }; Spacer(Modifier.height(8.dp)) } } }
            LoadState.Failed -> item { GlassCard { SText(StudioCopy.Wardrobes031); SmallAction(StudioCopy.App007, onClick = onRetry) } }
            is LoadState.Ready -> {
                if (list.isEmpty()) item {
                    GlassCard { SText(if (query.isNotBlank()) StudioCopy.Wardrobes032 else StudioCopy.Wardrobes033, 14f, true)
                        SText(StudioCopy.Wardrobes034, color = StudioColors.Muted)
                        Spacer(Modifier.height(8.dp)); PrimaryAction(StudioCopy.Wardrobes003, onClick = onAdd) }
                }
                list.chunked(3).forEach { row -> item {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { garment ->
                            Box(Modifier.weight(1f)) {
                                GlassCard(Modifier.fillMaxWidth().clickable { if (garment.sample) sampleDetail = garment else onEdit(garment.id) }, padding = 8.dp) {
                                    AsyncImage(garment.photo, garment.name, Modifier.fillMaxWidth().height(70.dp), contentScale = ContentScale.Fit)
                                    Spacer(Modifier.height(5.dp)); SText(garment.label, 9f, color = StudioColors.Subtle)
                                    SText(garment.name, 11f, true)
                                }
                                Box(Modifier.align(Alignment.TopEnd).size(48.dp)
                                    .clickable { deletion = garment }.semantics { contentDescription = if (garment.sample) StudioCopy.format(StudioCopy.Wardrobes035, (garment.name)) else StudioCopy.format(StudioCopy.Wardrobes036, (garment.name)) }, Alignment.Center) {
                                    Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0xFF9B4836)), Alignment.Center) { SText("×", 14f, true, Color.White) }
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                } }
            }
        }
    }
    sampleDetail?.let { item -> AlertDialog(onDismissRequest = { sampleDetail = null }, title = { SText(item.name, 17f, true) },
        text = { Column {
            AsyncImage(item.photo, item.name, Modifier.fillMaxWidth().height(180.dp))
            SText(item.description)
            Spacer(Modifier.height(8.dp))
            SText(StudioCopy.Wardrobes037, color = StudioColors.Subtle)
        } },
        confirmButton = { TextButton(onClick = { sampleDetail = null; onAdd() }) { Text(StudioCopy.Wardrobes038) } },
        dismissButton = { TextButton(onClick = { sampleDetail = null }) { Text(StudioCopy.Tutorial047) } }) }
    deletion?.let { item -> AlertDialog(onDismissRequest = { deletion = null }, title = { Text(if (item.sample) StudioCopy.Wardrobes039 else StudioCopy.Editor030) },
        text = { Text(if (item.sample) StudioCopy.Wardrobes040 else StudioCopy.Wardrobes041) },
        confirmButton = { TextButton(onClick = { if (item.sample) vm.hideSample(item.id) else vm.deleteItem(item.id); deletion = null }) { Text(if (item.sample) StudioCopy.Wardrobes042 else StudioCopy.Editor025) } },
        dismissButton = { TextButton(onClick = { deletion = null }) { Text(StudioCopy.Editor022) } }) }
}

@Composable fun StudioScenes(vm: StudioViewModel, profile: StudioProfile, onOutfit: () -> Unit, onAdd: () -> Unit) {
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val scene = profile["scene"].ifBlank { StudioCatalog.scenes.first() }
    val style = profile["style"].ifBlank { StudioCatalog.styles.first() }
    val preview = remember(inventory, scene, style, preferences) { RecommendationRules.recommend(inventory, scene, style, preferences) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.recommendationError.collectAsStateWithLifecycle()
    val result by vm.recommendation.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionHeading(StudioCopy.Wardrobes043) }
        item { GlassCard {
            SText(StudioCopy.Wardrobes044, 14f, true)
            Spacer(Modifier.height(6.dp))
            ChipRow(StudioCatalog.scenes, scene) { vm.set("scene", it) }
        } }
        item { GlassCard {
            SText(StudioCopy.Wardrobes045, 14f, true)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioCatalog.styles.chunked(3).forEach { options ->
                    ChipRow(options, style) { vm.set("style", it) }
                }
            }
        } }
        item { GlassCard(strong = true) {
            SText("${scene} × ${style}", 13f, true)
            Spacer(Modifier.height(4.dp))
            SText(if (preview.items.isEmpty()) StudioCopy.format(StudioCopy.Wardrobes046,
                StudioCopy.SampleOatmealTopName, StudioCopy.SampleIvoryTrousersName,
                StudioCopy.SampleYellowCardiganName, StudioCopy.SamplePleatedSkirtName)
                else StudioCopy.format(StudioCopy.Wardrobes047, (preview.items.joinToString(" + ") { it.name }), (preview.reason)), color = StudioColors.Muted)
            Spacer(Modifier.height(8.dp))
            PrimaryAction(if (busy) StudioCopy.Wardrobes048 else StudioCopy.Wardrobes049, enabled = !busy) { vm.generate(onOutfit) }
            if (inventory.isEmpty()) SmallAction(StudioCopy.Wardrobes050, Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onAdd)
            error?.let { SText(it, color = MaterialTheme.colorScheme.error); SmallAction(StudioCopy.App007, onClick = { vm.generate(onOutfit) }) }
        } }
        if (result != null) item { RecommendationCard(result!!, inventory, favorites.any { it.id == result!!.id }, { if (favorites.any { it.id == result!!.id }) vm.removeFavorite(result!!.id) else vm.favorite(result!!) }, onAdd) }
    }
}

@Composable internal fun RecommendationCard(result: OutfitRecommendation, inventory: List<InventoryItem>, saved: Boolean, onFavorite: () -> Unit, onAdd: () -> Unit) {
    GlassCard {
        SText(if (result.demo) StudioCopy.Wardrobes051 else StudioCopy.Wardrobes052, 12f, true, StudioColors.Dark)
        result.items.forEach { item -> SText("${item.name}${if (inventory.none { it.id == item.id }) StudioCopy.Profile053 else StudioCopy.Profile054}") }
        SText(result.reason.replace("。", "。\n").trim(), color = StudioColors.Muted, modifier = Modifier.padding(top = 6.dp))
        SText(result.colorNote, color = StudioColors.Muted, modifier = Modifier.padding(top = 6.dp))
        if (result.alternatives.isNotEmpty()) SText(StudioCopy.format(StudioCopy.Wardrobes053, (result.alternatives.joinToString("、") { it.name })), modifier = Modifier.padding(top = 6.dp))
        result.gaps.forEach { SText("• ${it}", modifier = Modifier.padding(top = 4.dp)) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction(if (saved) StudioCopy.ProfileSaved else StudioCopy.Wardrobes054, Modifier.weight(1f), onClick = onFavorite)
            SmallAction(StudioCopy.Wardrobes055, Modifier.weight(1f), onClick = onAdd)
        }
        if (saved) SText(StudioCopy.ProfileFavoriteHelp, color = StudioColors.Muted)
    }
}

@Composable fun StudioOutfit(vm: StudioViewModel, onAdd: () -> Unit, onAsk: () -> Unit, stage: StageViewModel) {
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    var library by rememberSaveable { mutableStateOf("auto") }
    val samples = library == "sample" || (library == "auto" && inventory.none { it.category in setOf(Category.TOP, Category.OUTERWEAR, Category.DRESS, Category.BOTTOM) })
    val items = studioGarments(vm, samples)
    val tops = items.filter { it.category == Category.TOP || it.category == Category.DRESS || it.category == Category.OUTERWEAR }
    val bottoms = items.filter { it.category == Category.BOTTOM }
    val candidates = items.map { StageCandidate(it.id, it.category) }
    LaunchedEffect(samples, candidates) { stage.candidates(samples, candidates) }
    val choice by stage.selection.collectAsStateWithLifecycle()
    val avatarVisible by stage.avatarVisible.collectAsStateWithLifecycle()
    val saveFailed by stage.saveFailed.collectAsStateWithLifecycle()
    val top = tops.firstOrNull { it.id == choice.topId }
    val bottom = bottoms.firstOrNull { it.id == choice.lowerId }
    val result by vm.recommendation.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize().testTag("outfit_screen"),
        contentPadding = PaddingValues(14.dp, 6.dp, 14.dp, 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SText(StudioCopy.Wardrobes056, 19f, true, modifier = Modifier.weight(1f))
                    Row(Modifier.weight(1.6f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction(StudioCopy.StageAsk, Modifier.weight(1f), onClick = onAsk)
                        SmallAction(if (samples) StudioCopy.Wardrobes026 else StudioCopy.Wardrobes027,
                            Modifier.weight(1f).testTag("stage_library_toggle")) {
                            library = if (samples) "owned" else "sample"
                        }
                    }
                }
                if (top?.category == Category.DRESS && tops.any { it.category != Category.DRESS }) {
                    SmallAction(StudioCopy.Wardrobes057, Modifier.fillMaxWidth(), onClick = stage::twoPiece)
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth(), strong = true, padding = 10.dp) {
                StudioStageView(top, bottom, avatarVisible, onToggleAvatar = stage::toggleAvatar)
            }
        }
        if (saveFailed) item { SmallAction(StudioCopy.StageSaveFailed, onClick = stage::retrySave) }
        item { GarmentRotator(StudioCopy.Wardrobes061, tops, top) { stage.selectTop(it.id) } }
        item { GarmentRotator(StudioCopy.Wardrobes062, bottoms, bottom) { stage.selectBottom(it.id) } }
        if (tops.isEmpty() || bottoms.isEmpty()) item { GlassCard { SText(StudioCopy.Wardrobes066); SmallAction(StudioCopy.Wardrobes050, onClick = onAdd) } }
        if (result != null) item { RecommendationCard(result!!, inventory, favorites.any { it.id == result!!.id }, { if (favorites.any { it.id == result!!.id }) vm.removeFavorite(result!!.id) else vm.favorite(result!!) }, onAdd) }
    }
}

@Composable private fun GarmentRotator(title: String, items: List<StudioGarment>, selected: StudioGarment?, onSelect: (StudioGarment) -> Unit) {
    GlassCard(padding = 10.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SText(title, 11.5f, true, modifier = Modifier.weight(1f))
            SText(selected?.name ?: StudioCopy.Wardrobes067, 9.5f, color = StudioColors.Dark, modifier = Modifier.weight(1.5f))
        }
        Row(Modifier.fillMaxWidth().height(96.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            fun rotate(delta: Int) { onSelect(items[Math.floorMod(items.indexOf(selected) + delta, items.size)]) }
            if (items.size > 1) CircleButton("‹",
                Modifier.testTag(if (title == StudioCopy.Wardrobes061) "stage_top_prev" else "stage_bottom_prev")
                    .semantics { contentDescription = StudioCopy.format(StudioCopy.StagePreviousItem, title) },
                size = 48.dp, onClick = { rotate(-1) })
            if (items.isNotEmpty()) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                val index = items.indexOf(selected).coerceAtLeast(0)
                val offsets = when (items.size) {
                    1 -> listOf(0)
                    2 -> listOf(0, 1)
                    else -> listOf(-1, 0, 1)
                }
                offsets.forEach { off -> val item = items[Math.floorMod(index + off, items.size)]
                    Column(Modifier.padding(horizontal = 3.dp).weight(1f).height(96.dp)
                        .graphicsLayer { alpha = if (off == 0) 1f else .72f }
                        .clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .75f))
                        .border(1.dp, if (off == 0) StudioColors.Dark else Color.White, RoundedCornerShape(13.dp))
                        .clickable { onSelect(item) }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                        AsyncImage(item.photo, item.name, Modifier.fillMaxWidth().height(54.dp), contentScale = ContentScale.Fit)
                        SText(item.name, 9.5f, true, maxLines = 2)
                    }
                }
            } else SText(StudioCopy.Wardrobes068, modifier = Modifier.padding(16.dp), color = StudioColors.Subtle)
            if (items.size > 1) CircleButton("›",
                Modifier.testTag(if (title == StudioCopy.Wardrobes061) "stage_top_next" else "stage_bottom_next")
                    .semantics { contentDescription = StudioCopy.format(StudioCopy.StageNextItem, title) },
                size = 48.dp, onClick = { rotate(1) })
        }
    }
}

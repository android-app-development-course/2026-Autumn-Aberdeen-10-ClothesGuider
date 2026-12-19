package cn.yizhuang.app.ui.studio

import cn.yizhuang.app.data.StudioCopy
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

object StudioColors {
    val Ink = Color(0xFF2A241F)
    val Muted = Color(0xFF5F554C)
    val Subtle = Color(0xFF66584C)
    val Wood = Color(0xFF866345)
    val Dark = Color(0xFF6E523A)
    val Mauve = Color(0xFF7B667D)
    val Cream = Color(0xFFF5EFE6)
}

internal object StudioControls {
    val height = 48.dp
    val horizontalPadding = 12.dp
    val verticalPadding = 8.dp
    val fieldShape = RoundedCornerShape(12.dp)
    const val textSize = 13f
    const val lineHeight = 17f
    const val labelSize = 12f
}

@Composable fun SText(text: String, size: Float = 11.5f, bold: Boolean = false, color: Color = StudioColors.Ink,
    modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, lineHeight: Float = size * 1.2f,
    textAlign: TextAlign = TextAlign.Start) {
    Text(text = text, modifier = modifier, color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        lineHeight = lineHeight.sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)))
}

@Composable fun GlassCard(modifier: Modifier = Modifier, strong: Boolean = false, padding: Dp = 12.dp, frosted: Boolean = true,
    content: @Composable ColumnScope.() -> Unit) {
    val backdrop = LocalStudioBackdrop.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.fillMaxWidth().onGloballyPositioned { origin = it.positionInRoot() }
        .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = StudioColors.Dark.copy(alpha = .09f),
        spotColor = StudioColors.Dark.copy(alpha = .1f)).clip(RoundedCornerShape(20.dp))
        .border(1.dp, Color.White.copy(alpha = .88f), RoundedCornerShape(20.dp))) {
        if (frosted && backdrop != null && backdrop.size.width > 0) Canvas(Modifier.matchParentSize().blur(22.dp)) {
            val factor = maxOf(backdrop.size.width.toFloat() / backdrop.image.width, backdrop.size.height.toFloat() / backdrop.image.height)
            translate(-origin.x, -origin.y) {
                drawImage(backdrop.image, dstOffset = IntOffset(((backdrop.size.width - backdrop.image.width * factor) / 2).toInt(), 0),
                    dstSize = IntSize((backdrop.image.width * factor).toInt(), (backdrop.image.height * factor).toInt()))
                drawRect(Brush.verticalGradient(listOf(Color(0x1AFAF5EE), Color(0x85F6EFE6), Color(0xDBF4EDE4)), endY = backdrop.size.height.toFloat()),
                    size = Size(backdrop.size.width.toFloat(), backdrop.size.height.toFloat()))
            }
        }
        Column(Modifier.fillMaxWidth().background(Color.White.copy(alpha = if (strong) .85f else .60f)).padding(padding), content = content)
    }
}

@Composable fun Chip(text: String, selected: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.defaultMinSize(minWidth = StudioControls.height, minHeight = StudioControls.height)
        .clip(CircleShape).background(if (selected) StudioColors.Dark else Color.White.copy(alpha = .66f))
        .border(1.dp, if (selected) StudioColors.Dark else Color.White.copy(alpha = .88f), CircleShape)
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center) {
        SText(text, StudioControls.textSize, true, if (selected) Color.White else StudioColors.Muted,
            lineHeight = StudioControls.lineHeight, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun Chips(options: List<String>, selected: String, modifier: Modifier = Modifier, onSelect: (String) -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { Chip(it, it == selected) { onSelect(it) } }
    }
}

@Composable internal fun ChipRow(options: List<String>, selected: String, modifier: Modifier = Modifier, onSelect: (String) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option -> Chip(option, option == selected, Modifier.weight(1f)) { onSelect(option) } }
    }
}

@Composable fun CircleButton(label: String, modifier: Modifier = Modifier, size: Dp = 34.dp, onClick: () -> Unit) {
    Box(modifier.size(maxOf(size, StudioControls.height)).shadow(4.dp, CircleShape).clip(CircleShape).background(Color.White.copy(alpha = .7f))
        .border(1.dp, Color.White.copy(alpha = .88f), CircleShape).clickable(role = Role.Button, onClick = onClick), Alignment.Center) {
        SText(label, 15f)
    }
}

@Composable fun PrimaryAction(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    StudioAction(text, modifier.fillMaxWidth(), dark = true, enabled = enabled, onClick = onClick)
}

@Composable fun SmallAction(text: String, modifier: Modifier = Modifier, dark: Boolean = false, onClick: () -> Unit) {
    StudioAction(text, modifier, dark = dark, enabled = true, onClick = onClick)
}

/** The shared action treatment; width is determined by the surrounding layout. */
@Composable private fun StudioAction(text: String, modifier: Modifier, dark: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val fill = if (dark) StudioColors.Dark.copy(alpha = if (enabled) 1f else .45f) else Color.White.copy(alpha = .92f)
    Box(modifier.defaultMinSize(minWidth = 72.dp, minHeight = StudioControls.height)
        .clip(CircleShape).background(fill)
        .border(1.dp, if (dark) Color.Transparent else StudioColors.Dark.copy(alpha = .65f), CircleShape)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = StudioControls.horizontalPadding, vertical = StudioControls.verticalPadding), Alignment.Center) {
        SText(text, StudioControls.textSize, true, if (dark) Color.White else StudioColors.Dark,
            lineHeight = StudioControls.lineHeight, textAlign = TextAlign.Center)
    }
}

@Composable fun StudioField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier,
    numeric: Boolean = false, placeholder: String = "", singleLine: Boolean = true) {
    val inputStyle = TextStyle(color = StudioColors.Ink, fontSize = StudioControls.textSize.sp,
        lineHeight = StudioControls.lineHeight.sp, platformStyle = PlatformTextStyle(includeFontPadding = false))
    Column(modifier) {
        if (label.isNotEmpty()) { SText(label, StudioControls.labelSize, true, StudioColors.Muted); Spacer(Modifier.height(4.dp)) }
        BasicTextField(value, { onChange(it.take(if (singleLine) 300 else 2000)) },
            Modifier.fillMaxWidth().clip(StudioControls.fieldShape).background(Color.White.copy(alpha = .92f))
                .border(1.dp, StudioColors.Wood.copy(alpha = .28f), StudioControls.fieldShape)
                .semantics { contentDescription = label.ifBlank { placeholder } },
            textStyle = inputStyle,
            singleLine = singleLine, keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().heightIn(min = if (singleLine) StudioControls.height else 72.dp)
                    .padding(horizontal = StudioControls.horizontalPadding, vertical = StudioControls.verticalPadding),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                    if (value.isEmpty()) Text(placeholder, style = inputStyle.copy(color = StudioColors.Subtle),
                        maxLines = if (singleLine) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
                    inner()
                }
            })
    }
}

@Composable fun StudioSelect(label: String, value: String, options: List<String>, modifier: Modifier = Modifier,
    onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        SText(label, StudioControls.labelSize, true, StudioColors.Muted)
        Spacer(Modifier.height(4.dp))
        Box {
            Row(Modifier.fillMaxWidth().heightIn(min = StudioControls.height).clip(StudioControls.fieldShape).background(Color.White.copy(alpha = .92f))
                .border(1.dp, StudioColors.Wood.copy(alpha = .28f), StudioControls.fieldShape)
                .semantics { contentDescription = label }.clickable(role = Role.Button) { expanded = true }
                .padding(horizontal = StudioControls.horizontalPadding, vertical = StudioControls.verticalPadding),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                SText(value, StudioControls.textSize, modifier = Modifier.weight(1f), lineHeight = StudioControls.lineHeight)
                SText("⌄", StudioControls.textSize, lineHeight = StudioControls.lineHeight)
            }
            DropdownMenu(expanded, { expanded = false }) {
                options.forEach { option -> DropdownMenuItem(text = { SText(option, StudioControls.textSize, lineHeight = StudioControls.lineHeight) }, onClick = { onSelect(option); expanded = false }) }
            }
        }
    }
}

@Composable fun SectionHeading(title: String, modifier: Modifier = Modifier) = SText(title, 19f, true, modifier = modifier.padding(top = 4.dp, bottom = 9.dp))

@Composable fun AssetImage(asset: String, description: String?, modifier: Modifier = Modifier) {
    AsyncImage("file:///android_asset/reference/${asset}", description, modifier, contentScale = ContentScale.Fit)
}

@Composable fun StudioRobot(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "robot")
    val bob by infinite.animateFloat(0f, -5f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "float")
    AssetImage("assistant.png", StudioCopy.Components001, modifier.size(100.dp, 108.dp).graphicsLayer { translationY = bob }.clickable(onClick = onClick)
        .testTag("studio_robot"))
}

@Composable fun StudioPeekBot(modifier: Modifier = Modifier, onClick: () -> Unit) {
    AssetImage("assistant_head.png", StudioCopy.Components001, modifier.size(62.dp, 60.dp).clickable(onClick = onClick))
}

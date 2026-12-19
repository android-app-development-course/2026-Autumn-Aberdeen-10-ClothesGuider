package cn.yizhuang.app.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.yizhuang.app.ui.studio.AssetImage

@Composable
internal fun LaunchScreen() {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(450, easing = LinearOutSlowInEasing)) }
    val motion = rememberInfiniteTransition(label = "Launch")
    val lift by motion.animateFloat(
        0f, 5f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "Robot lift"
    )
    val brown = Color(0xFF705641)
    Box(Modifier.fillMaxSize().background(Color(0xFFF6EFE5)).safeDrawingPadding(),
        contentAlignment = Alignment.Center) {
        Column(
            Modifier.graphicsLayer {
                alpha = reveal.value
                translationY = (1f - reveal.value) * 12.dp.toPx()
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(144.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFAF8), Color(0xFFF1E6E1), Color(0xFFF6EFE5))), CircleShape)
                    .border(3.dp, Color(0x66FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AssetImage("assistant.png", null, Modifier.size(90.dp).graphicsLayer {
                    translationY = (8f - lift).dp.toPx()
                })
            }
            Spacer(Modifier.height(12.dp))
            Text("衣妆有度", color = Color(0xFF30251E), fontSize = 24.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(6.dp))
            Text("AggreBeauty", color = brown, fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic, fontSize = 15.sp)
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator(Modifier.size(22.dp), color = brown,
                strokeWidth = 2.dp, trackColor = Color(0xFFDED4C6))
            Spacer(Modifier.height(20.dp))
            Text("正在打开你的专属衣橱...", color = Color(0xFF57483E), fontSize = 12.sp)
        }
    }
}

package cn.yizhuang.app.ui.studio

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize

data class StudioBackdrop(val image: ImageBitmap, val size: IntSize)
val LocalStudioBackdrop = staticCompositionLocalOf<StudioBackdrop?> { null }

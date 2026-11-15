package cn.yizhuang.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF6E523A), onPrimary = Color.White,
    primaryContainer = Color(0xFFECDDCD), onPrimaryContainer = Color(0xFF2A241F),
    secondary = Color(0xFF846856), secondaryContainer = Color(0xFFF2E3D7),
    background = Color(0xFFF5EFE6), surface = Color(0xFFFBF8F3),
    surfaceContainer = Color(0xFFF2EFE8), surfaceVariant = Color(0xFFEAE8DF),
    onSurface = Color(0xFF2A241F), onSurfaceVariant = Color(0xFF5F554C),
)
@Composable fun YizhuangTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }
    MaterialTheme(colorScheme = LightColors, content = content)
}

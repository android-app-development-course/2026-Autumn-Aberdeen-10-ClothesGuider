package cn.yizhuang.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF566B49), onPrimary = Color.White,
    primaryContainer = Color(0xFFE3EBD9), onPrimaryContainer = Color(0xFF293C20),
    secondary = Color(0xFF846856), secondaryContainer = Color(0xFFF2E3D7),
    background = Color(0xFFFCFAF6), surface = Color(0xFFFCFAF6),
    surfaceContainer = Color(0xFFF2EFE8), surfaceVariant = Color(0xFFEAE8DF),
    onSurface = Color(0xFF292F26), onSurfaceVariant = Color(0xFF62665B),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFB8CEA7), primaryContainer = Color(0xFF3E5233),
    secondary = Color(0xFFDCC0AC), background = Color(0xFF171B15), surface = Color(0xFF171B15),
    surfaceContainer = Color(0xFF242A21), onSurface = Color(0xFFE4E9DE),
)
@Composable fun YizhuangTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val view = LocalView.current
    SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}

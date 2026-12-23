package com.aibuddy.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val Light = lightColorScheme(
    primary = Color(0xFF315D6E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E9ED),
    onPrimaryContainer = Color(0xFF163541),
    background = Color(0xFFF9FAF8),
    onBackground = Color(0xFF1E282A),
    surface = Color(0xFFF9FAF8),
    onSurface = Color(0xFF1E282A),
    surfaceVariant = Color(0xFFE9EFED),
    onSurfaceVariant = Color(0xFF445052)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA8CBD6),
    onPrimary = Color(0xFF143642),
    primaryContainer = Color(0xFF254C59),
    onPrimaryContainer = Color(0xFFD8E9ED),
    background = Color(0xFF151C1E),
    onBackground = Color(0xFFE7EEEC),
    surface = Color(0xFF151C1E),
    onSurface = Color(0xFFE7EEEC),
    surfaceVariant = Color(0xFF293436),
    onSurfaceVariant = Color(0xFFC1CDCB)
)

@Composable
fun AIBuddyTheme(
    style: String = "NEUTRAL",
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) Dark else Light
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        val window = (view.context as Activity).window
        window.statusBarColor = colors.background.toArgb()
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
    }
    MaterialTheme(colorScheme = colors, typography = Typography, content = content)
}

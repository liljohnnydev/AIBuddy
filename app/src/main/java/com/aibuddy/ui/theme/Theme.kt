package com.aibuddy.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

private val GirlColorScheme = lightColorScheme(
    primary = GirlRose,
    onPrimary = Color.White,
    secondary = GirlPink,
    onSecondary = Color(0xFF880E4F),
    tertiary = GirlLavender,
    onTertiary = Color(0xFF4A148C),
    surface = GirlLavender,
    onSurface = Color(0xFF212121),
    background = GirlLavender,
    onBackground = Color(0xFF212121),
    primaryContainer = GirlPink,
    onPrimaryContainer = Color(0xFF880E4F)
)

private val BoyColorScheme = darkColorScheme(
    primary = BoyBlue,
    onPrimary = Color(0xFF003355),
    secondary = BoyNavy,
    onSecondary = Color.White,
    tertiary = BoyGraphite,
    onTertiary = Color.White,
    surface = BoyGraphite,
    onSurface = Color.White,
    background = BoyGraphite,
    onBackground = Color.White,
    primaryContainer = BoyNavy,
    onPrimaryContainer = Color.White
)

private val TsukiColorScheme = darkColorScheme(
    primary = TsukiRed,
    onPrimary = Color.White,
    secondary = TsukiCrimson,
    onSecondary = Color.White,
    surface = Color(0xFF1A0000),
    onSurface = Color(0xFFFFCDD2),
    background = Color(0xFF1A0000),
    onBackground = Color(0xFFFFCDD2),
    primaryContainer = TsukiCrimson,
    onPrimaryContainer = Color.White
)

private val VXMTGColorScheme = darkColorScheme(
    primary = Color.Green,
    onPrimary = Color.Black,
    secondary = Color.DarkGray,
    onSecondary = Color.Green,
    background = Color.Black,
    onBackground = Color.Green,
    surface = Color.Black,
    onSurface = Color.Green,
    primaryContainer = Color(0xFF003300),
    onPrimaryContainer = Color.Green
)

private val LilJohnnyColorScheme = darkColorScheme(
    primary = MikuTeal,
    onPrimary = MikuBlack,
    secondary = MikuPink,
    onSecondary = Color.White,
    tertiary = MikuDarkTeal,
    onTertiary = Color.White,
    background = MikuBlack,
    onBackground = MikuGrey,
    surface = MikuDarkGrey,
    onSurface = MikuGrey,
    primaryContainer = MikuDarkTeal,
    onPrimaryContainer = Color.White,
    secondaryContainer = MikuPink,
    onSecondaryContainer = Color.White
)

@Composable
fun AIBuddyTheme(
    style: String = "LIL JOHNNY",
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when (style.uppercase()) {
        "GIRL" -> GirlColorScheme
        "BOY" -> BoyColorScheme
        "TSUKI" -> TsukiColorScheme
        "VXMTG" -> VXMTGColorScheme
        "LIL JOHNNY" -> LilJohnnyColorScheme
        else -> {
            if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) DarkColorScheme else LightColorScheme
            }
        }
    }

    val shapes = when (style) {
        "VXMTG" -> Shapes(
            small = RoundedCornerShape(0.dp),
            medium = RoundedCornerShape(0.dp),
            large = RoundedCornerShape(0.dp)
        )
        "GIRL" -> Shapes(
            small = RoundedCornerShape(16.dp),
            medium = RoundedCornerShape(24.dp),
            large = RoundedCornerShape(32.dp)
        )
        "LIL JOHNNY" -> Shapes(
            small = RoundedCornerShape(24.dp),
            medium = RoundedCornerShape(32.dp),
            large = CircleShape
        )
        else -> Shapes()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                style == "GIRL" || (style == "NEUTRAL" && !darkTheme)
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = shapes,
        content = content
    )
}

package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.ThemeMode

private val NamazDarkColorScheme = darkColorScheme(
    primary = WarmGold,
    onPrimary = EmeraldMidnight,
    primaryContainer = GoldMuted,
    onPrimaryContainer = WarmGoldSoft,
    secondary = AlignedEmerald,
    onSecondary = EmeraldMidnight,
    secondaryContainer = EmeraldSurfaceHigh,
    onSecondaryContainer = SageText,
    tertiary = AmberAccent,
    onTertiary = EmeraldMidnight,
    background = EmeraldMidnight,
    onBackground = IvoryText,
    surface = EmeraldDeep,
    onSurface = IvoryText,
    surfaceVariant = EmeraldSurface,
    onSurfaceVariant = SageText,
    surfaceContainerLow = EmeraldDeep,
    surfaceContainer = EmeraldSurface,
    surfaceContainerHigh = EmeraldSurfaceHigh,
    outline = EmeraldOutline,
    error = ErrorCoral,
    onError = EmeraldMidnight
)

private val NamazLightColorScheme = lightColorScheme(
    primary = JadePrimary,
    onPrimary = Color.White,
    primaryContainer = JadeContainer,
    onPrimaryContainer = EmeraldMidnight,
    secondary = GoldDarkAccent,
    onSecondary = Color.White,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = Color(0xFF2D1E00),
    tertiary = GoldDarkAccent,
    onTertiary = Color.White,
    background = ParchmentBackground,
    onBackground = InkText,
    surface = ParchmentSurface,
    onSurface = InkText,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLow = ParchmentBackground,
    surfaceContainer = ParchmentSurface,
    surfaceContainerHigh = ParchmentSurfaceVariant,
    outline = ParchmentOutline,
    error = ErrorCoralDark,
    onError = Color.White
)

val NamazShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NamazTimeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (darkTheme) NamazDarkColorScheme else NamazLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NamazTypography,
        shapes = NamazShapes,
        content = content
    )
}

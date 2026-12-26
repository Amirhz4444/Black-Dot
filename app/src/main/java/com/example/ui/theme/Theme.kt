package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ClassicLightColorScheme = lightColorScheme(
    primary = PureBlack,
    onPrimary = PureWhite,
    primaryContainer = PureBlack,
    onPrimaryContainer = PureWhite,
    secondary = PureBlack,
    onSecondary = PureWhite,
    secondaryContainer = BlackSurfaceSubtle,
    onSecondaryContainer = PureBlack,
    tertiary = PureBlack,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = PureBlack,
    surface = PureWhite,
    onSurface = PureBlack,
    surfaceVariant = BlackSurfaceSubtle,
    onSurfaceVariant = BlackMuted,
    outline = PureBlack,
    outlineVariant = BlackHairline,
    error = PureBlack,
    onError = PureWhite,
)

private val InvertedDarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = PureBlack,
    primaryContainer = PureWhite,
    onPrimaryContainer = PureBlack,
    secondary = PureWhite,
    onSecondary = PureBlack,
    secondaryContainer = WhiteSurfaceSubtle,
    onSecondaryContainer = PureWhite,
    tertiary = PureWhite,
    onTertiary = PureBlack,
    background = PureBlack,
    onBackground = PureWhite,
    surface = PureBlack,
    onSurface = PureWhite,
    surfaceVariant = WhiteSurfaceSubtle,
    onSurfaceVariant = WhiteMuted,
    outline = PureWhite,
    outlineVariant = WhiteHairline,
    error = PureWhite,
    onError = PureBlack,
)

val BlackDotShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BlackDotTheme(
    inverted: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (inverted) InvertedDarkColorScheme else ClassicLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !inverted
            insetsController.isAppearanceLightNavigationBars = !inverted
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BlackDotTypography,
        shapes = BlackDotShapes,
        content = content,
    )
}

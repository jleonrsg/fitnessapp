package com.appfitness.presentation.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val AppColorScheme = darkColorScheme(
    primary              = AccentOrange,
    onPrimary            = Color.White,
    primaryContainer     = AccentOrangeDim,
    onPrimaryContainer   = AccentOrangeLight,
    secondary            = AccentGold,
    onSecondary          = Color(0xFF1A0A00),
    secondaryContainer   = AccentGoldDim,
    onSecondaryContainer = AccentGold,
    tertiary             = AccentTeal,
    onTertiary           = Color(0xFF001A17),
    tertiaryContainer    = AccentTealDim,
    onTertiaryContainer  = AccentTeal,
    background           = BackgroundDark,
    onBackground         = TextPrimary,
    surface              = SurfaceDark,
    onSurface            = TextPrimary,
    surfaceVariant       = CardDark,
    onSurfaceVariant     = TextSecondary,
    error                = ErrorRed,
    onError              = Color.White,
    outline              = Color(0xFF333355),
    outlineVariant       = Color(0xFF222235),
)

@Composable
fun AppFitnessTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = BackgroundDark.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = Typography,
        content = content
    )
}

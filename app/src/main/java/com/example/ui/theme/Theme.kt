package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val AuraColorScheme = darkColorScheme(
    primary = AuraPrimaryCyan,
    onPrimary = AuraDarkBackground,
    primaryContainer = AuraDarkSurfaceVariant,
    onPrimaryContainer = AuraPrimaryCyanGlow,
    secondary = AuraSecondaryViolet,
    onSecondary = AuraTextPrimary,
    secondaryContainer = AuraDarkSurfaceVariant,
    onSecondaryContainer = AuraSecondaryViolet,
    tertiary = AuraTertiaryPink,
    background = AuraDarkBackground,
    onBackground = AuraTextPrimary,
    surface = AuraDarkSurface,
    onSurface = AuraTextPrimary,
    surfaceVariant = AuraDarkSurfaceVariant,
    onSurfaceVariant = AuraTextSecondary,
    outline = AuraBorderColor,
    error = AuraErrorRed
)

@Composable
fun AuraTheme(
    content: @Composable () -> Unit
) {
    val colorScheme = AuraColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = AuraDarkBackground.toArgb()
            window.navigationBarColor = AuraDarkBackground.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

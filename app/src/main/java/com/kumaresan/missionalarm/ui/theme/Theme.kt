package com.kumaresan.missionalarm.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val TactileDarkColorScheme = darkColorScheme(
    primary = MissionColors.ElectricLime,
    onPrimary = MissionColors.CanvasObsidian,
    primaryContainer = MissionColors.ElectricLimeGlow,
    onPrimaryContainer = MissionColors.ElectricLime,
    secondary = MissionColors.TextSecondary,
    onSecondary = MissionColors.CanvasObsidian,
    tertiary = MissionColors.SignalRed,
    onTertiary = MissionColors.TextPrimary,
    background = MissionColors.CanvasObsidian,
    onBackground = MissionColors.TextPrimary,
    surface = MissionColors.SurfaceElevated,
    onSurface = MissionColors.TextPrimary,
    surfaceVariant = MissionColors.SurfaceElevatedHigh,
    onSurfaceVariant = MissionColors.TextSecondary,
    outline = MissionColors.BorderHairline,
    outlineVariant = MissionColors.BorderActive,
    error = MissionColors.SignalRed,
    onError = MissionColors.TextPrimary
)

@Composable
fun MissionAlarmTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = TactileDarkColorScheme,
        typography = Typography,
        content = content
    )
}

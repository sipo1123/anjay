package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SifaDarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = ObsidianBackground,
    primaryContainer = AmberGoldDim,
    onPrimaryContainer = AmberGold,
    secondary = OpticalCyan,
    onSecondary = ObsidianBackground,
    secondaryContainer = OpticalCyanDim,
    onSecondaryContainer = OpticalCyan,
    tertiary = LevelGreen,
    error = TallyRed,
    background = ObsidianBackground,
    onBackground = OpticalWhite,
    surface = GraphiteSurface,
    onSurface = OpticalWhite,
    surfaceVariant = GraphiteSurfaceElevated,
    onSurfaceVariant = MutedSilver,
    outline = HairlineBorder
)

@Composable
fun SifaKameraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SifaDarkColorScheme,
        typography = SifaTypography,
        content = content
    )
}

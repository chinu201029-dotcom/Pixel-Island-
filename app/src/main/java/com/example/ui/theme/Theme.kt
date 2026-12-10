package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class DynamicIslandColors(
    val pillBlack: Color,
    val pillRim: Color,
    val pillControlBg: Color,
    val studioVoid: Color,
    val studioCard: Color,
    val studioOutline: Color,
    val pureWhite: Color,
    val neutralSilver: Color,
    val mutedGray: Color,
    val trackRail: Color,
    val darkInk: Color,
    val accentGreen: Color,
    val accentRed: Color,
    val accentAmber: Color,
    val accentOrange: Color,
    val accentBlue: Color,
    val accentIndigo: Color,
    val accentTeal: Color
)

val LocalIslandColors = staticCompositionLocalOf {
    DynamicIslandColors(
        pillBlack = IslandPitchBlack,
        pillRim = IslandRimSubtle,
        pillControlBg = IslandControlPill,
        studioVoid = StudioVoid,
        studioCard = StudioCard,
        studioOutline = StudioOutline,
        pureWhite = PureWhite,
        neutralSilver = NeutralSilver,
        mutedGray = MutedLabelGray,
        trackRail = TrackBackground,
        darkInk = DarkInk,
        accentGreen = IslandGreen,
        accentRed = IslandRed,
        accentAmber = IslandAmber,
        accentOrange = IslandOrange,
        accentBlue = IslandBlue,
        accentIndigo = IslandIndigo,
        accentTeal = IslandTeal
    )
}

private val DynamicIslandColorScheme = darkColorScheme(
    primary = IslandBlue,
    onPrimary = PureWhite,
    primaryContainer = IslandControlPill,
    onPrimaryContainer = SoftWhite,
    secondary = IslandGreen,
    onSecondary = DarkInk,
    secondaryContainer = StudioCard,
    onSecondaryContainer = SoftWhite,
    tertiary = IslandAmber,
    onTertiary = DarkInk,
    error = IslandRed,
    onError = PureWhite,
    background = StudioVoid,
    onBackground = PureWhite,
    surface = StudioSurface,
    onSurface = PureWhite,
    surfaceVariant = StudioCard,
    onSurfaceVariant = NeutralSilver,
    outline = StudioOutline,
    outlineVariant = IslandRimSubtle
)

@Composable
fun ObsidianIslandTheme(
    content: @Composable () -> Unit
) {
    val islandColors = DynamicIslandColors(
        pillBlack = IslandPitchBlack,
        pillRim = IslandRimSubtle,
        pillControlBg = IslandControlPill,
        studioVoid = StudioVoid,
        studioCard = StudioCard,
        studioOutline = StudioOutline,
        pureWhite = PureWhite,
        neutralSilver = NeutralSilver,
        mutedGray = MutedLabelGray,
        trackRail = TrackBackground,
        darkInk = DarkInk,
        accentGreen = IslandGreen,
        accentRed = IslandRed,
        accentAmber = IslandAmber,
        accentOrange = IslandOrange,
        accentBlue = IslandBlue,
        accentIndigo = IslandIndigo,
        accentTeal = IslandTeal
    )

    CompositionLocalProvider(LocalIslandColors provides islandColors) {
        MaterialTheme(
            colorScheme = DynamicIslandColorScheme,
            typography = ObsidianTypography,
            content = content
        )
    }
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class ObsidianGlassPalette(
    val glassSurface: Color,
    val glassInnerLayer: Color,
    val specularBorderTop: Color,
    val specularBorderBottom: Color,
    val hairlineDivider: Color,
    val brushedSilver: Color,
    val mutedGraphite: Color,
    val recessedRail: Color,
    val activeTrackFill: Color,
    val pureWhite: Color,
    val invertedInk: Color,
    val canvasVoid: Color
) {
    val specularBorderBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(specularBorderTop, specularBorderBottom)
        )

    val smokedGlassFillBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(glassInnerLayer, glassSurface)
        )
}

val LocalObsidianGlass = staticCompositionLocalOf {
    ObsidianGlassPalette(
        glassSurface = SmokedGlassCore,
        glassInnerLayer = SmokedGlassInner,
        specularBorderTop = SmokedGlassRim,
        specularBorderBottom = SmokedGlassRimSoft,
        hairlineDivider = CharcoalOutline,
        brushedSilver = BrushedSilver,
        mutedGraphite = MutedGraphite,
        recessedRail = RecessedRail,
        activeTrackFill = ActiveTrackFill,
        pureWhite = PureWhite,
        invertedInk = InvertedObsidianInk,
        canvasVoid = VoidBlack
    )
}

private val MonochromeColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = InvertedObsidianInk,
    primaryContainer = ObsidianCard,
    onPrimaryContainer = PlatinumWhite,
    secondary = BrushedSilver,
    onSecondary = InvertedObsidianInk,
    secondaryContainer = RecessedRail,
    onSecondaryContainer = PlatinumWhite,
    tertiary = MutedGraphite,
    onTertiary = PureWhite,
    background = ObsidianCanvas,
    onBackground = PureWhite,
    surface = ObsidianElevated,
    onSurface = PureWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = BrushedSilver,
    outline = CharcoalOutline,
    outlineVariant = RecessedRail
)

@Composable
fun ObsidianIslandTheme(
    content: @Composable () -> Unit
) {
    val glassPalette = ObsidianGlassPalette(
        glassSurface = SmokedGlassCore,
        glassInnerLayer = SmokedGlassInner,
        specularBorderTop = SmokedGlassRim,
        specularBorderBottom = SmokedGlassRimSoft,
        hairlineDivider = CharcoalOutline,
        brushedSilver = BrushedSilver,
        mutedGraphite = MutedGraphite,
        recessedRail = RecessedRail,
        activeTrackFill = ActiveTrackFill,
        pureWhite = PureWhite,
        invertedInk = InvertedObsidianInk,
        canvasVoid = VoidBlack
    )

    CompositionLocalProvider(LocalObsidianGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = MonochromeColorScheme,
            typography = ObsidianTypography,
            content = content
        )
    }
}

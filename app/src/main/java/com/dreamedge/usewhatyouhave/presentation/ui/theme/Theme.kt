package com.dreamedge.usewhatyouhave.presentation.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import com.dreamedge.usewhatyouhave.presentation.ui.color.*
import com.dreamedge.usewhatyouhave.presentation.ui.type.UwyhType
import com.dreamedge.usewhatyouhave.presentation.ui.type.uwyhMaterialTypography

/**
 * The tokens Material 3 has no slot for: the accent and info roles, the tinted fills, the
 * category ramp and the gradients.
 *
 * `accentTint`, `ytCard` and `profileHero` are a flat colour in light but a gradient in
 * dark, so they are typed as [Brush] in both — a solid colour just becomes a
 * `SolidColor`. That keeps every call site identical across themes.
 */
@Immutable
data class UwyhColors(
    val isDark: Boolean,
    val accent: Color,
    val accentContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val surfaceDim: Color,
    val outlineStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val onMint: Color,
    val onCitrus: Color,
    val hover: Color,
    val navPill: Color,
    val primaryTint: Color,
    val primaryTint2: Color,
    val primaryEdge: Color,
    val accentEdge: Color,
    val secondaryTint: Color,
    val tertiaryTint: Color,
    val accentTint: Brush,
    val ytCard: Brush,
    val profileHero: Brush,
    val ramp: List<Color>,
    val rampContainer: List<Color>,
    val pastels: List<Color>,
) {
    /** Same index → same colour app-wide. Wraps, so a bad index can never crash a screen. */
    fun accentFor(index: Int): Color = ramp[((index % ramp.size) + ramp.size) % ramp.size]

    fun containerFor(index: Int): Color =
        rampContainer[((index % rampContainer.size) + rampContainer.size) % rampContainer.size]

    fun pastelFor(index: Int): Color =
        pastels[((index % pastels.size) + pastels.size) % pastels.size]
}

/** The three sanctioned gradients, plus the CTA and progress fills the design also uses. */
@Immutable
data class UwyhGradients(
    val hero: Brush,
    val combine: Brush,
    val splash: Brush,
    val surprise: Brush,
    val impact: Brush,
    val cta: Brush,
    val shuffle: Brush,
    val progress: Brush,
    /** Quick-mode tiles, in the order Home lists them. Indexed by [HomeMode.ordinal]. */
    val modes: List<Brush>,
)

val LocalUwyhColors = staticCompositionLocalOf<UwyhColors> {
    error("UwyhColors requested outside UwyhTheme")
}
val LocalUwyhGradients = staticCompositionLocalOf<UwyhGradients> {
    error("UwyhGradients requested outside UwyhTheme")
}
val LocalUwyhType = staticCompositionLocalOf { UwyhType() }

/** Convenience accessors so screens read `UwyhTheme.colors.accent`, not a CompositionLocal. */
object UwyhTheme {
    val colors: UwyhColors
        @Composable @ReadOnlyComposable get() = LocalUwyhColors.current
    val gradients: UwyhGradients
        @Composable @ReadOnlyComposable get() = LocalUwyhGradients.current
    val type: UwyhType
        @Composable @ReadOnlyComposable get() = LocalUwyhType.current
}

private val LightScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondary,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiary,
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightText2,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightError,
    scrim = LightScrim,
)

private val DarkScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkSecondary,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkTertiary,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkText2,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DarkError,
    onError = Color.White,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkError,
    scrim = DarkScrim,
)

private fun lightExtras() = UwyhColors(
    isDark = false,
    accent = LightAccent,
    accentContainer = LightAccentContainer,
    info = LightInfo,
    infoContainer = LightInfoContainer,
    surfaceDim = LightSurfaceDim,
    outlineStrong = LightOutlineStrong,
    textPrimary = LightText,
    textSecondary = LightText2,
    textTertiary = LightText3,
    onMint = LightOnMint,
    onCitrus = LightOnCitrus,
    hover = LightHover,
    navPill = LightNavPill,
    primaryTint = LightPrimaryTint,
    primaryTint2 = LightPrimaryTint2,
    primaryEdge = LightPrimaryEdge,
    accentEdge = LightAccentEdge,
    secondaryTint = LightSecondaryTint,
    tertiaryTint = LightTertiaryTint,
    accentTint = SolidColor(LightAccentTint),
    ytCard = SolidColor(LightYtCard),
    profileHero = SolidColor(LightProfileHero),
    ramp = LightRamp,
    rampContainer = LightRampContainer,
    pastels = Pastels,
)

private fun darkExtras() = UwyhColors(
    isDark = true,
    accent = DarkAccent,
    accentContainer = DarkAccentContainer,
    info = DarkInfo,
    infoContainer = DarkInfoContainer,
    surfaceDim = DarkSurfaceDim,
    outlineStrong = DarkOutlineStrong,
    textPrimary = DarkText,
    textSecondary = DarkText2,
    textTertiary = DarkText3,
    onMint = DarkOnMint,
    onCitrus = DarkOnCitrus,
    hover = DarkHover,
    navPill = DarkNavPill,
    primaryTint = DarkPrimaryTint,
    primaryTint2 = DarkPrimaryTint2,
    primaryEdge = DarkPrimaryEdge,
    accentEdge = DarkAccentEdge,
    secondaryTint = DarkSecondaryTint,
    tertiaryTint = DarkTertiaryTint,
    // In dark these three are gradients, not flat fills.
    accentTint = Brush.horizontalGradient(listOf(Color(0x29FF6B5A), Color(0x08FF6B5A))),
    ytCard = Brush.linearGradient(listOf(Color(0x29FF0033), Color(0x6612111C))),
    profileHero = Brush.linearGradient(listOf(Color(0x8C3C288C), Color(0x3312111C))),
    ramp = DarkRamp,
    rampContainer = DarkRampContainer,
    pastels = Pastels,
)

private fun gradients() = UwyhGradients(
    hero = Brush.linearGradient(GradientHeroStops),
    combine = Brush.linearGradient(GradientCombineStops),
    splash = Brush.verticalGradient(GradientSplashStops),
    surprise = Brush.verticalGradient(GradientSurpriseStops),
    impact = Brush.linearGradient(GradientImpactStops),
    cta = Brush.linearGradient(GradientCtaStops),
    shuffle = Brush.horizontalGradient(GradientShuffleStops),
    progress = Brush.horizontalGradient(GradientProgressStops),
    // The design's `135deg` is top-left to bottom-right, which is what the default
    // linearGradient does, so no explicit start/end offsets are needed.
    modes = listOf(
        Brush.linearGradient(GradientModeSurpriseStops),
        Brush.linearGradient(GradientModeZeroBuyStops),
        Brush.linearGradient(GradientModeOneObjectStops),
        Brush.linearGradient(GradientModeWhatIfStops),
    ),
)

/**
 * Dynamic colour is deliberately disabled — the brand is the point, and Material You
 * would repaint the violet on every device.
 */
@Composable
fun UwyhTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val type = UwyhType()

    CompositionLocalProvider(
        LocalUwyhColors provides if (dark) darkExtras() else lightExtras(),
        LocalUwyhGradients provides gradients(),
        LocalUwyhType provides type,
    ) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = uwyhMaterialTypography(type),
            content = content,
        )
    }
}

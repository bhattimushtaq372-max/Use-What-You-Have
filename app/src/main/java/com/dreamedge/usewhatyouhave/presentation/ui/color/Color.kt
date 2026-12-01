package com.dreamedge.usewhatyouhave.presentation.ui.color

import androidx.compose.ui.graphics.Color

/**
 * Raw brand tokens, transcribed from the design project's `L` and `D` theme objects.
 *
 * **Only `Theme.kt` may read this file.** Screens use semantic roles from
 * `MaterialTheme.colorScheme` or `LocalUwyhColors`. Never hardcode `Color(0x…)` in a
 * screen, and never add a parallel palette object — add a token and a role instead.
 */

// ---------------------------------------------------------------------------------
// Light
// ---------------------------------------------------------------------------------

internal val LightBg = Color(0xFFF7F5FF)
internal val LightSurface = Color(0xFFFFFFFF)
internal val LightSurfaceVariant = Color(0xFFF1EEFA)
internal val LightSurfaceDim = Color(0xFFEDE9F8)
internal val LightOutline = Color(0xFFDAD3EE)
internal val LightOutlineStrong = Color(0xFFB7ADD9)

internal val LightText = Color(0xFF171332)
internal val LightText2 = Color(0xFF5D5680)
internal val LightText3 = Color(0xFF8B84A8)

internal val LightPrimary = Color(0xFF6C4DF6)
internal val LightOnPrimary = Color(0xFFFFFFFF)
internal val LightPrimaryContainer = Color(0xFFE9E2FF)
internal val LightOnPrimaryContainer = Color(0xFF241065)

internal val LightSecondary = Color(0xFFFFB020)
internal val LightOnSecondary = Color(0xFF2B1A00)
internal val LightSecondaryContainer = Color(0xFFFFEFCC)

internal val LightTertiary = Color(0xFF16C79A)
internal val LightOnTertiary = Color(0xFF0B5544)
internal val LightTertiaryContainer = Color(0xFFCFF6EA)

internal val LightAccent = Color(0xFFFF6B5A)
internal val LightAccentContainer = Color(0xFFFFE1DC)
internal val LightInfo = Color(0xFF3DA9FC)
internal val LightInfoContainer = Color(0xFFDDEEFE)

internal val LightError = Color(0xFFE5484D)
internal val LightErrorContainer = Color(0xFFFFE3E3)

internal val LightScrim = Color(0x73171332) // #171332 @ 45%
internal val LightHover = Color(0x146C4DF6)
internal val LightNavPill = Color(0x47171332)
internal val LightPrimaryTint = Color(0x0F6C4DF6)
internal val LightPrimaryTint2 = Color(0xFFF3EFFF)
internal val LightPrimaryEdge = Color(0x526C4DF6)
internal val LightAccentTint = Color(0x14FF6B5A)
internal val LightAccentEdge = Color(0x4DFF6B5A)
internal val LightSecondaryTint = Color(0x1AFFB020)
internal val LightTertiaryTint = Color(0x1416C79A)
internal val LightYtCard = Color(0xFFFFF1F4)
internal val LightProfileHero = Color(0xFFF3EFFF)
internal val LightOnMint = Color(0xFFFFFFFF)
internal val LightOnCitrus = Color(0xFF2B1A00)

// ---------------------------------------------------------------------------------
// Dark — the design opens here (`startLight` defaults to false)
// ---------------------------------------------------------------------------------

internal val DarkBg = Color(0xFF07070E)
internal val DarkSurface = Color(0xFF12111C)
internal val DarkSurfaceVariant = Color(0xFF221E33)
internal val DarkSurfaceDim = Color(0xFF1A1828)
internal val DarkOutline = Color(0xFF272338)
internal val DarkOutlineStrong = Color(0xFF4B4368)

internal val DarkText = Color(0xFFF2EFFF)
internal val DarkText2 = Color(0xFFB6AED0)
internal val DarkText3 = Color(0xFF877FA3)

internal val DarkPrimary = Color(0xFFB9A6FF)
internal val DarkOnPrimary = Color(0xFF22124F)
internal val DarkPrimaryContainer = Color(0xFF3B2A82)
internal val DarkOnPrimaryContainer = Color(0xFFE9E2FF)

internal val DarkSecondary = Color(0xFFFFC759)
internal val DarkOnSecondary = Color(0xFF4A3305)
internal val DarkSecondaryContainer = Color(0xFF4A3305)

internal val DarkTertiary = Color(0xFF4FE0B8)
internal val DarkOnTertiary = Color(0xFF0B5544)
internal val DarkTertiaryContainer = Color(0xFF0B5544)

internal val DarkAccent = Color(0xFFFF8B7C)
internal val DarkAccentContainer = Color(0xFF5A241C)
internal val DarkInfo = Color(0xFF7AC5FF)
internal val DarkInfoContainer = Color(0xFF1B3348)

internal val DarkError = Color(0xFFFF6B6E)
internal val DarkErrorContainer = Color(0xFF4A1416)

internal val DarkScrim = Color(0x99000000)
internal val DarkHover = Color(0x1FB9A6FF)
internal val DarkNavPill = Color(0x52F2EFFF)
internal val DarkPrimaryTint = Color(0x1A6C4DF6)
internal val DarkPrimaryTint2 = Color(0x246C4DF6)
internal val DarkPrimaryEdge = Color(0x57B9A6FF)
internal val DarkAccentTint = Color(0x29FF6B5A)
internal val DarkAccentEdge = Color(0x4DFF6B5A)
internal val DarkSecondaryTint = Color(0x1AFFB020)
internal val DarkTertiaryTint = Color(0x1A4FE0B8)
internal val DarkYtCard = Color(0x29FF0033)
internal val DarkProfileHero = Color(0x8C3C288C)
internal val DarkOnMint = Color(0xFF0B5544)
internal val DarkOnCitrus = Color(0xFF4A3305)

// ---------------------------------------------------------------------------------
// Category accent ramp — same index means the same colour everywhere in the app
// ---------------------------------------------------------------------------------

internal val LightRamp = listOf(
    Color(0xFF6C4DF6), // 0 Violet
    Color(0xFFFF6B5A), // 1 Coral
    Color(0xFFFFB020), // 2 Citrus
    Color(0xFF16C79A), // 3 Mint
    Color(0xFF3DA9FC), // 4 Sky
    Color(0xFFE252A8), // 5 Magenta
)

internal val DarkRamp = listOf(
    Color(0xFFB9A6FF),
    Color(0xFFFF8B7C),
    Color(0xFFFFC759),
    Color(0xFF4FE0B8),
    Color(0xFF7AC5FF),
    Color(0xFFF27BC0),
)

/** Container variants: 12% over surface in light, 22% in dark. */
internal val LightRampContainer = listOf(
    Color(0x1F6C4DF6),
    Color(0x1FFF6B5A),
    Color(0x24FFB020),
    Color(0x1F16C79A),
    Color(0x1F3DA9FC),
    Color(0x1FE252A8),
)

internal val DarkRampContainer = listOf(
    Color(0x38B9A6FF),
    Color(0x38FF8B7C),
    Color(0x38FFC759),
    Color(0x384FE0B8),
    Color(0x387AC5FF),
    Color(0x38F27BC0),
)

/**
 * Pastel fills used behind item glyphs on tiles. Indexed by item, not by category, so a
 * shelf of jars does not turn into a wall of one colour.
 */
internal val Pastels = listOf(
    Color(0xFF9DE3B6), Color(0xFF8FC0E8), Color(0xFFF5C86B), Color(0xFFF58A8A),
    Color(0xFFF5A8C8), Color(0xFFF5C86B), Color(0xFFC3AEF0), Color(0xFF8FD9C7),
    Color(0xFF8FC0E8), Color(0xFFF5A8C8), Color(0xFFF58A8A), Color(0xFFC3AEF0),
    Color(0xFFF5C86B), Color(0xFF9DE3B6),
)

// ---------------------------------------------------------------------------------
// Gradient stops. Max one gradient element per screen viewport.
// ---------------------------------------------------------------------------------

internal val GradientHeroStops = listOf(Color(0xFF6C4DF6), Color(0xFF9B4DE0), Color(0xFFFF6B5A))
internal val GradientCombineStops = listOf(Color(0xFF6C4DF6), Color(0xFFA24BD8), Color(0xFFFF6B5A))
internal val GradientSplashStops = listOf(Color(0xFF6B3FE0), Color(0xFF5B32D6), Color(0xFF7A3FBF))
internal val GradientSurpriseStops = listOf(Color(0xFFFF5A6E), Color(0xFFFF7A3D), Color(0xFFF5A623))
internal val GradientImpactStops = listOf(Color(0xFF16C79A), Color(0xFF3DA9FC))
internal val GradientCtaStops = listOf(Color(0xFF6C4DF6), Color(0xFF8B6BFF))
internal val GradientShuffleStops = listOf(Color(0xFF8A4DF6), Color(0xFFFF6B5A))
internal val GradientProgressStops = listOf(Color(0xFF16C79A), Color(0xFF3DA9FC))

// The four Quick-mode tiles on Home. The design gives each mode its own 135° gradient
// rather than a slot from the category ramp, so they are named here rather than derived —
// the ramp is for item categories, and reusing it would make a mode change colour if the
// ramp ever did.
internal val GradientModeSurpriseStops = listOf(Color(0xFFFF8A3D), Color(0xFFF5A623))
internal val GradientModeZeroBuyStops = listOf(Color(0xFF5B3BE0), Color(0xFF7C4DF6))
internal val GradientModeOneObjectStops = listOf(Color(0xFF0E6B5C), Color(0xFF12977E))
internal val GradientModeWhatIfStops = listOf(Color(0xFFE0457B), Color(0xFFFF6B5A))

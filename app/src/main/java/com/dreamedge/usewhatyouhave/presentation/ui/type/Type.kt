package com.dreamedge.usewhatyouhave.presentation.ui.type

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dreamedge.usewhatyouhave.R

/**
 * Manrope carries display and headings, Inter carries body and UI — both SIL OFL, both
 * bundled in `res/font`, so nothing is fetched at runtime.
 *
 * Every size is in sp and no text container has a fixed height, so the whole set survives
 * fontScale 1.0 → 1.5 without clipping.
 */
val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/**
 * The app's own type scale. Material 3's `Typography` slots do not line up one-to-one
 * with the design's names, so the real scale lives here and is reached through
 * `LocalUwyhType`; [UwyhMaterialTypography] maps what it can onto Material for the
 * components that read `MaterialTheme.typography` internally.
 */
@Immutable
data class UwyhType(
    val displayL: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp,
    ),
    val displayM: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp,
    ),
    /** Card-sized display, as on the Home hero headline. */
    val displayS: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp,
    ),
    val titleL: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 30.sp, letterSpacing = (-0.2).sp,
    ),
    val titleM: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.Bold,
        fontSize = 18.sp, lineHeight = 26.sp,
    ),
    val titleS: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp,
    ),
    /** Titles inside narrow cards — the 172dp carousel tiles, where 16sp wraps. */
    val titleXS: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.Bold,
        fontSize = 14.sp, lineHeight = 19.sp,
    ),
    val bodyL: TextStyle = TextStyle(
        fontFamily = Inter, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp,
    ),
    val bodyM: TextStyle = TextStyle(
        fontFamily = Inter, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 21.sp,
    ),
    val bodyS: TextStyle = TextStyle(
        fontFamily = Inter, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.1.sp,
    ),
    val label: TextStyle = TextStyle(
        fontFamily = Inter, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp,
    ),
    val labelS: TextStyle = TextStyle(
        fontFamily = Inter, fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp,
    ),
    /** Big stat numbers. Tabular figures so columns of numbers line up. */
    val numeric: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.5).sp,
    ),
    /** The same figure in a third-of-a-row stat card, where 30sp has nowhere to go. */
    val numericS: TextStyle = TextStyle(
        fontFamily = Manrope, fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp, lineHeight = 26.sp, letterSpacing = (-0.5).sp,
    ),
    /** Sub-captions under a stat. Smaller than [labelS] and deliberately not a label. */
    val labelXS: TextStyle = TextStyle(
        fontFamily = Inter, fontWeight = FontWeight.Normal,
        fontSize = 10.sp, lineHeight = 13.sp,
    ),
    /** Uppercase section eyebrows: "PREFERENCES", "SELECTED ITEM". */
    val eyebrow: TextStyle = TextStyle(
        fontFamily = Inter, fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.7.sp,
    ),
)

/** Material 3 slots, so built-in components inherit the right families. */
internal fun uwyhMaterialTypography(t: UwyhType) = Typography(
    displayLarge = t.displayL,
    displayMedium = t.displayM,
    displaySmall = t.titleL,
    headlineLarge = t.displayM,
    headlineMedium = t.titleL,
    headlineSmall = t.titleM,
    titleLarge = t.titleL,
    titleMedium = t.titleM,
    titleSmall = t.titleS,
    bodyLarge = t.bodyL,
    bodyMedium = t.bodyM,
    bodySmall = t.bodyS,
    labelLarge = t.label,
    labelMedium = t.label,
    labelSmall = t.labelS,
)

package com.dreamedge.usewhatyouhave.presentation.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Spacing scale. Screens use these names, never a raw `16.dp`.
 */
object Spacing {
    val s2 = 2.dp
    val s4 = 4.dp
    val s6 = 6.dp
    val s8 = 8.dp
    val s12 = 12.dp
    val s16 = 16.dp
    val s20 = 20.dp
    val s24 = 24.dp
    val s32 = 32.dp
    val s40 = 40.dp
    val s48 = 48.dp
    val s64 = 64.dp

    /** Screen horizontal padding: compact vs medium-and-up. */
    val screenH = s20
    val screenHMedium = s32
}

/** Corner radii. `rFull` is a pill — use it on buttons, chips, avatars and the FAB. */
object Radius {
    val r8 = RoundedCornerShape(8.dp)
    val r12 = RoundedCornerShape(12.dp)
    val r14 = RoundedCornerShape(14.dp)
    val r16 = RoundedCornerShape(16.dp)
    val r18 = RoundedCornerShape(18.dp)
    val r20 = RoundedCornerShape(20.dp)
    val r22 = RoundedCornerShape(22.dp)
    val r28 = RoundedCornerShape(28.dp)
    val rFull = RoundedCornerShape(percent = 50)

    /** Sheets and the body card that overlaps a collapsing header. */
    val topR28 = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    /** Gradient bands that bleed off the top of the screen. */
    val bottomR28 = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

    /** The Combine hero's image bleed sits flush against the card's right edge. */
    val endR18 = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)

    /** Impact chart bars. */
    val bar = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp)

    /** "WILD IDEA" corner ribbon on the What If card. */
    val ribbon = RoundedCornerShape(bottomEnd = 8.dp)
}

/**
 * Depth comes from colour plus a 1dp outline, not heavy shadows. In dark theme the
 * shadows collapse to zero — separation is carried by surface-vs-background lightness.
 */
object Elevation {
    val elev0 = 0.dp
    val elev1 = 2.dp
    val elev2 = 8.dp
    val elev3 = 16.dp
}

/** Fixed component dimensions from the design spec. */
object Dimens {
    val buttonHeightL = 56.dp
    val buttonHeightM = 48.dp
    val buttonHeightS = 40.dp
    val chipHeight = 36.dp
    val filterChipHeight = 40.dp

    /** Every tappable is at least this big, even when the glyph inside is 24dp. */
    val minTouchTarget = 48.dp

    val iconS = 18.dp
    val iconM = 24.dp
    val iconL = 32.dp

    val topBarHeight = 56.dp
    val bottomBarHeight = 72.dp
    val fabSize = 60.dp

    val itemTileMinWidth = 104.dp
    val heroCardMinHeight = 186.dp
    val avatarM = 40.dp
    val avatarL = 72.dp
    val progressBarHeight = 10.dp
    val dividerThickness = 1.dp

    val sheetMaxWidth = 560.dp
    val contentMaxWidth = 720.dp

    val projectCardImageRatio = 4f / 3f

    /** Ceiling for the above, so a full-width card does not become mostly artwork. */
    val projectCardImageMax = 168.dp

    /** Breakpoints. */
    val breakpointMedium = 600.dp
    val breakpointExpanded = 840.dp
}

/**
 * Motion tokens. Durations are read through [Motion.scaled] so that turning on
 * "Remove animations" in Accessibility genuinely collapses them to zero.
 */
object Motion {
    const val FAST = 120
    const val STD = 220
    const val SLOW = 380

    /** Skeleton shimmer sweep. */
    const val SHIMMER = 1100

    /** Combine "mixing" orbit, one full turn. */
    const val ORBIT = 1200

    /** How long the mixing screen shows before results, per the prototype. */
    const val MIXING = 2100

    /** Rotating micro-copy interval on the mixing screen. */
    const val LOAD_MESSAGE = 700

    /** Splash auto-advance. */
    const val SPLASH = 1500

    val EaseStandard: Easing = FastOutSlowInEasing
    val EaseEnter: Easing = LinearOutSlowInEasing

    /** The design's own `cubic-bezier(.2,.8,.2,1)`, used by sheets and dialogs. */
    val EaseEmphasised: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    /** Selection bounce and counter chips. */
    fun <T> springy() = spring<T>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)

    /** Press feedback on every card and button. */
    const val PRESS_SCALE = 0.97f
}

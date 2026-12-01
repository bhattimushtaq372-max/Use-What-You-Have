package com.dreamedge.usewhatyouhave.presentation.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * The geometric illustrations DESIGN PRD §1.2 asks for: shapes and gradients drawn in
 * Compose, no stock art and no paid asset anywhere.
 *
 * The splash, onboarding and notification illustrations that used to live here were
 * stand-ins for the design's photography, which now ships as cut-outs in `drawable-nodpi`
 * — those, and the `DriftingShape` helper only they used, have been deleted rather than
 * left as dead code. What remains is genuinely drawn, not a placeholder.
 */

/** Combine "mixing" — glyph blocks orbiting, then converging. */
@Composable
fun MixingIllustration(modifier: Modifier = Modifier) {
    val c = UwyhTheme.colors
    val rotation = if (animationsEnabled()) {
        val transition = rememberInfiniteTransition(label = "orbit")
        val r by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(animation = tween(1200, easing = androidx.compose.animation.core.LinearEasing)),
            label = "orbitR",
        )
        r
    } else {
        0f
    }

    Box(
        modifier = modifier
            .size(180.dp)
            .graphicsLayer { rotationZ = rotation }
            .decorative(),
        contentAlignment = Alignment.Center,
    ) {
        // Children counter-rotate so they stay upright, exactly like the design's spinOut.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer { rotationZ = -rotation }
                .size(42.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(c.accentFor(0)),
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .graphicsLayer { rotationZ = -rotation }
                .size(38.dp)
                .clip(Radius.r12)
                .background(c.accentFor(2)),
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .graphicsLayer { rotationZ = -rotation }
                .size(38.dp)
                .clip(TriangleShape)
                .background(c.accentFor(3)),
        )
        Box(
            Modifier
                .size(20.dp)
                .clip(Radius.r8)
                .background(c.accentFor(1)),
        )
    }
}

/** The generated monogram avatar on Profile — two overlapping shapes in a circle. */
@Composable
fun MonogramAvatar(
    seed: String,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) {
    val c = UwyhTheme.colors
    val hash = seed.fold(0) { acc, ch -> acc * 31 + ch.code }
    val a = c.accentFor(hash)
    val b = c.accentFor(hash / 7 + 3)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(percent = 50))
            .background(c.containerFor(hash))
            .decorative(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .offset(x = (-8).dp)
                .size(size * 0.44f)
                .clip(RoundedCornerShape(percent = 50))
                .background(a),
        )
        Box(
            Modifier
                .offset(x = 8.dp, y = 4.dp)
                .size(size * 0.38f)
                .clip(Radius.r8)
                .background(b),
        )
    }
}

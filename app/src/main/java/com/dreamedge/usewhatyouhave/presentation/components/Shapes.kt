package com.dreamedge.usewhatyouhave.presentation.components

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape

/**
 * The design's five `clip-path` polygons, none of which Compose can express with
 * `RoundedCornerShape`. Each takes fractions of the box so they scale with the caller.
 */
private fun polygonShape(points: List<Pair<Float, Float>>): Shape = GenericShape { size, _ ->
    points.forEachIndexed { i, (fx, fy) ->
        val x = fx * size.width
        val y = fy * size.height
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Splash mark, loading orbit, confetti, and the `tri` item shape. */
val TriangleShape: Shape = polygonShape(
    listOf(0.5f to 0f, 1f to 1f, 0f to 1f),
)

/** Achievement badges on Challenges. */
val HexagonShape: Shape = polygonShape(
    listOf(
        0.50f to 0.00f, 0.93f to 0.25f, 0.93f to 0.75f,
        0.50f to 1.00f, 0.07f to 0.75f, 0.07f to 0.25f,
    ),
)

/** The favourite/bookmark mark on the project header. */
val BookmarkShape: Shape = polygonShape(
    listOf(0f to 0f, 1f to 0f, 1f to 1f, 0.5f to 0.72f, 0f to 1f),
)

/** Eight-point sparkle, used on Profile, What If and One Object. */
val SparkleShape: Shape = polygonShape(
    listOf(
        0.50f to 0.00f, 0.61f to 0.39f, 1.00f to 0.50f, 0.61f to 0.61f,
        0.50f to 1.00f, 0.39f to 0.61f, 0.00f to 0.50f, 0.39f to 0.39f,
    ),
)

/**
 * The organic blob behind the One Object hero — CSS `border-radius: 44% 56% 52% 48%`.
 * Compose's `RoundedCornerShape` cannot express per-corner percentage-of-both-axes
 * radii, so it is drawn as a cubic path.
 */
val BlobShape: Shape = GenericShape { size: Size, _ ->
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.50f, 0f)
        cubicTo(w * 0.86f, 0f, w, h * 0.16f, w, h * 0.48f)
        cubicTo(w, h * 0.82f, w * 0.80f, h, w * 0.48f, h)
        cubicTo(w * 0.16f, h, 0f, h * 0.80f, 0f, h * 0.52f)
        cubicTo(0f, h * 0.18f, w * 0.16f, 0f, w * 0.50f, 0f)
        close()
    }
    addPath(path)
}

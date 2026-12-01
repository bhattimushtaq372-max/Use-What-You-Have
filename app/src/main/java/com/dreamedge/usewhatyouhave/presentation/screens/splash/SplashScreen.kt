package com.dreamedge.usewhatyouhave.presentation.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.TriangleShape
import com.dreamedge.usewhatyouhave.presentation.components.animationsEnabled
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Motion
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** 296 of the design's 390dp frame. */
private const val SHELF_WIDTH_FRACTION = 0.76f

/** The panel's own 296×288, so `Crop` has nothing to trim. */
private const val SHELF_ASPECT = 296f / 288f

private val LampCordHeight = 50.dp
private val LampShadeWidth = 86.dp
private val LampShadeHeight = 43.dp
private val LogoMarkSize = 48.dp

/** The lamp's own colours — not theme roles. The splash gradient is brand, not theme. */
private val LampShade = Color(0xFFD5D2DC)
private val LampGlow = Color(0xFFFFF3D6)

/**
 * The pendant lamp lights the shelf, the shelf panel rises in, the logo shapes snap
 * together and the wordmark follows, then a progress line fills.
 *
 * The artwork is a framed panel, not a cut-out: it keeps its own lit wall and square
 * corners and sits as a rectangle on the gradient, which is how the splash is drawn. Its
 * aspect ratio is pinned to the asset's so the frame never letterboxes or crops.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val animate = animationsEnabled()
    val density = LocalDensity.current

    val art = remember { Animatable(0f) }
    val mark = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    val line = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (animate) {
            // The panel and the logo snap run together — sequencing them would push the
            // splash past two and a half seconds before Home could even start.
            coroutineScope {
                launch { art.animateTo(1f, tween(700, easing = Motion.EaseEmphasised)) }
                launch { mark.animateTo(1f, tween(900, easing = Motion.EaseEmphasised)) }
            }
            word.animateTo(1f, tween(400, easing = Motion.EaseEnter))
            line.animateTo(1f, tween(600, easing = Motion.EaseStandard))
        } else {
            art.snapTo(1f)
            mark.snapTo(1f)
            word.snapTo(1f)
            line.snapTo(1f)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UwyhTheme.gradients.splash),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = Spacing.s20),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PendantLamp(alpha = art.value)

            val rise = with(density) { 18.dp.toPx() }
            Image(
                painter = painterResource(R.drawable.img_splash_shelf),
                contentDescription = stringResource(R.string.cd_splash_shelf),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(SHELF_WIDTH_FRACTION)
                    .aspectRatio(SHELF_ASPECT)
                    .graphicsLayer {
                        alpha = art.value
                        translationY = rise * (1f - art.value)
                    },
            )

            Spacer(Modifier.height(Spacing.s24))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
            ) {
                LogoMark(progress = mark.value)
                Text(
                    text = stringResource(R.string.splash_wordmark),
                    // displayM, not displayL: the design's lockup puts the wordmark beside
                    // the mark, and at 34sp "Use What You Have" cannot share a line with
                    // it on a 360dp screen.
                    style = UwyhTheme.type.displayM,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alpha(word.value),
                )
            }

            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = stringResource(R.string.splash_tagline),
                style = UwyhTheme.type.bodyM,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(word.value),
            )
        }

        // Progress line, s48 above the bottom inset.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = Spacing.s48, start = Spacing.s48, end = Spacing.s48)
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(Color.White.copy(alpha = 0.24f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(line.value)
                    .height(3.dp)
                    .background(Color.White),
            )
        }
    }
}

/**
 * Cord, bowl shade and the pool of light under it, all drawn — there is no lamp asset.
 *
 * It fades with the panel rather than animating separately, so the light and the thing it
 * lights arrive together.
 */
@Composable
private fun PendantLamp(alpha: Float) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer { this.alpha = alpha }
            .decorative(),
    ) {
        Box(
            Modifier
                .width(1.5.dp)
                .height(LampCordHeight)
                .background(Color.White.copy(alpha = 0.30f)),
        )
        // The shade is the lower half of a circle: a bowl, flat edge up. Drawn as an arc
        // rather than a rounded rectangle so the curve is a true semicircle at any size.
        Canvas(
            Modifier
                .width(LampShadeWidth)
                .height(LampShadeHeight),
        ) {
            drawArc(
                color = LampShade,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(0f, -size.height),
                size = Size(size.width, size.height * 2f),
            )
        }
        // The pool of light. A radial fade from the bulb, clipped to its own box so it
        // never tints the whole gradient.
        Canvas(
            Modifier
                .width(LampShadeWidth)
                .height(Spacing.s24),
        ) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(LampGlow.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width / 2f, 0f),
                    radius = size.width * 0.6f,
                ),
            )
        }
    }
}

/**
 * Circle, rounded square and triangle snapping into one mark — the design's `snapA`,
 * `snapB` and `snapC` keyframes, at the lockup's smaller size.
 *
 * Positions come from the design's 132×120 logo box, scaled by [size]; the offsets each
 * shape flies in from are scaled the same way, so the motion reads identically whatever
 * size the mark is used at.
 */
@Composable
private fun LogoMark(progress: Float, size: Dp = LogoMarkSize) {
    val scale = size / 132.dp
    val opacity = (progress / 0.45f).coerceAtMost(1f)

    @Composable
    fun Shape(
        modifier: Modifier,
        color: Color,
        shape: androidx.compose.ui.graphics.Shape,
        fromX: Dp,
        fromY: Dp,
        fromRotation: Float,
    ) {
        val dx = with(LocalDensity.current) { (fromX * scale).toPx() }
        val dy = with(LocalDensity.current) { (fromY * scale).toPx() }
        Box(
            modifier
                .graphicsLayer {
                    this.alpha = opacity
                    translationX = dx * (1f - progress)
                    translationY = dy * (1f - progress)
                    rotationZ = fromRotation * (1f - progress)
                }
                .clip(shape)
                .background(color),
        )
    }

    Box(
        Modifier
            .size(width = size, height = 120.dp * scale)
            .decorative(),
    ) {
        Shape(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = 14.dp * scale)
                .size(62.dp * scale),
            color = Color(0xFFFFB020),
            shape = RoundedCornerShape(percent = 50),
            fromX = (-64).dp,
            fromY = (-46).dp,
            fromRotation = -46f,
        )
        Shape(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(60.dp * scale),
            color = Color.White,
            // The design's 14px radius on a 60px square. As a percentage it stays right
            // when the mark is scaled down; a fixed 8dp would read as a blob at 22dp.
            shape = RoundedCornerShape(percent = 23),
            fromX = 70.dp,
            fromY = (-30).dp,
            fromRotation = 52f,
        )
        Shape(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 35.dp * scale)
                .size(width = 64.dp * scale, height = 56.dp * scale),
            color = Color(0xFF16C79A),
            shape = TriangleShape,
            fromX = 0.dp,
            fromY = 72.dp,
            fromRotation = -24f,
        )
    }
}

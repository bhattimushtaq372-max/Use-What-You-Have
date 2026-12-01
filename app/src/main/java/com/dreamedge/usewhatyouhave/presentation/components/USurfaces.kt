package com.dreamedge.usewhatyouhave.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Elevation
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * Depth is colour plus a 1dp outline, not a heavy shadow. In dark theme the shadow is
 * dropped entirely — separation comes from surface-vs-background lightness.
 */
@Composable
fun UCard(
    modifier: Modifier = Modifier,
    shape: Shape = Radius.r16,
    background: Color = MaterialTheme.colorScheme.surface,
    border: Color? = MaterialTheme.colorScheme.outline,
    contentPadding: Dp = Spacing.s16,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = UwyhTheme.colors.isDark
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressScale(interaction) else Modifier)
            .then(if (dark) Modifier else Modifier.shadow(Elevation.elev1, shape, clip = false))
            .clip(shape)
            .background(background)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = ripple(),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * The gradient hero. Decorative translucent circles sit behind the content, and it never
 * fixes its own height — `heightIn(min)` only, so it grows with the text.
 */
@Composable
fun UHeroCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    minHeight: Dp = Dimens.heroCardMinHeight,
    shape: Shape = Radius.r20,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(shape)
            .background(brush),
    ) {
        // Two overlapping circles at ~12% white, straight from the design.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 40.dp, y = (-40).dp)
                .size(150.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(Color.White.copy(alpha = 0.12f))
                .decorative(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 30.dp, y = 30.dp)
                .size(100.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(Color.White.copy(alpha = 0.10f))
                .decorative(),
        )
        Column(modifier = Modifier.padding(Spacing.s20), content = content)
    }
}

/** `titleM` plus an optional "See all" on the end. */
@Composable
fun USectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    /**
     * A read-only note on the right — a count, a ratio, a status.
     *
     * Separate from [actionLabel] because that one is drawn as a text button: primary
     * colour, ripple, announced as a button. Project Details was passing "0 of 2" through
     * it with an empty `onAction`, so a plain tally looked like the way to see the full
     * list and did nothing when pressed.
     */
    trailingLabel: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = UwyhTheme.type.titleM,
            color = UwyhTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            UTextButton(text = actionLabel, onClick = onAction)
        } else if (trailingLabel != null) {
            Text(
                text = trailingLabel,
                style = UwyhTheme.type.label,
                color = UwyhTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A big number with a caption underneath, in a category colour. */
@Composable
fun UStatCard(
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
    subCaption: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    /** Draws the design's header row: a tinted glyph tile, and a chevron if tappable. */
    @DrawableRes icon: Int? = null,
    iconContainer: Color = accent.copy(alpha = 0.16f),
    onClick: (() -> Unit)? = null,
) {
    UCard(
        modifier = modifier.heightIn(min = 104.dp),
        contentPadding = Spacing.s12,
        onClick = onClick,
    ) {
        if (icon != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(Radius.r12)
                        .background(iconContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (onClick != null) {
                    Icon(
                        painter = painterResource(UwyhIcons.ChevronRight),
                        contentDescription = null,
                        tint = UwyhTheme.colors.textTertiary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s8))
        }
        Text(
            text = value,
            style = UwyhTheme.type.numericS,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s6))
        Text(
            text = caption,
            style = UwyhTheme.type.labelS.copy(fontWeight = FontWeight.Bold),
            color = UwyhTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (subCaption != null) {
            Text(
                text = subCaption,
                style = UwyhTheme.type.labelXS,
                color = UwyhTheme.colors.textTertiary,
                // Three of these share a row, so a two-word sub-caption has to be allowed
                // to wrap — clamping it to one line just clipped it mid-word.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Tinted inline notice with a 20dp icon and an optional action. */
@Composable
fun UBanner(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = UwyhIcons.Info,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    title: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.r12)
            .background(container)
            .padding(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            if (title != null) {
                Text(
                    text = title,
                    style = UwyhTheme.type.titleS,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = text,
                style = UwyhTheme.type.bodyS,
                color = contentColor,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (actionLabel != null && onAction != null) {
            UTextButton(text = actionLabel, onClick = onAction, color = contentColor)
        }
    }
}

/**
 * The shared empty state. One CTA, and a geometric illustration rather than stock art —
 * DESIGN PRD §1.2.
 */
@Composable
fun UEmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    ctaLabel: String? = null,
    onCta: (() -> Unit)? = null,
    illustration: @Composable () -> Unit = { GeometricEmptyIllustration() },
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        illustration()
        Spacer(Modifier.height(Spacing.s24))
        Text(
            text = title,
            style = UwyhTheme.type.titleM,
            color = UwyhTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.s8))
        Text(
            text = body,
            style = UwyhTheme.type.bodyM,
            color = UwyhTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (ctaLabel != null && onCta != null) {
            Spacer(Modifier.height(Spacing.s24))
            UPrimaryButton(
                text = ctaLabel,
                onClick = onCta,
                modifier = Modifier.width(220.dp),
            )
        }
    }
}

/** The 120dp shape stack the design uses wherever there is nothing to show yet. */
@Composable
fun GeometricEmptyIllustration(modifier: Modifier = Modifier) {
    val colors = UwyhTheme.colors
    Box(
        modifier = modifier
            .size(120.dp)
            .decorative(),
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .size(width = 96.dp, height = 64.dp)
                .clip(Radius.r12)
                .background(colors.containerFor(0)),
        )
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 6.dp, top = 6.dp)
                .size(44.dp)
                .clip(Radius.r12)
                .background(colors.containerFor(2)),
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = 8.dp)
                .size(38.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(colors.containerFor(3)),
        )
    }
}

/** Progress track. The fill takes a brush so it can be a gradient or a category colour. */
@Composable
fun UProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = Dimens.progressBarHeight,
    fill: Brush = UwyhTheme.gradients.progress,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(percent = 50))
            .background(track),
    ) {
        Box(
            Modifier
                .fillMaxWidth(clamped)
                .height(height)
                .clip(RoundedCornerShape(percent = 50))
                .background(fill),
        )
    }
}

/** Ribbon on a Combine result card. Text carries the meaning, not just the colour. */
@Composable
fun URibbon(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onTertiaryContainer,
    @DrawableRes icon: Int = UwyhIcons.Check,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(container)
            .padding(horizontal = Spacing.s12, vertical = Spacing.s6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = UwyhTheme.type.labelS,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Skeleton block with the design's 1100ms shimmer sweep. */
@Composable
fun USkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = Radius.r12,
) {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = UwyhTheme.colors.surfaceDim

    val brush = if (animationsEnabled()) {
        val transition = rememberInfiniteTransition(label = "shimmer")
        val x by transition.animateFloat(
            initialValue = -400f,
            targetValue = 800f,
            animationSpec = infiniteRepeatable(animation = tween(1100)),
            label = "shimmerX",
        )
        Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(x, 0f),
            end = Offset(x + 400f, 0f),
        )
    } else {
        Brush.linearGradient(listOf(base, base))
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .decorative(),
    )
}

/** Bordered container used by the sticky bottom CTA bars. */
@Composable
fun UStickyBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val dark = UwyhTheme.colors.isDark
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (dark) Modifier else Modifier.shadow(Elevation.elev2, Radius.topR28, clip = false))
            .clip(Radius.topR28)
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), Radius.topR28)
            // The bar owns the bottom edge of the screen, so it has to clear the system
            // navigation itself. Without this the CTA sat underneath the gesture bar on
            // any screen whose root did not already consume the inset — Project details
            // put "Start making" straight under the three-button nav. The inset goes
            // inside the background so the surface still bleeds to the screen edge, and
            // it resolves to zero where a parent has already consumed it.
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(Spacing.s16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        content = content,
    )
}

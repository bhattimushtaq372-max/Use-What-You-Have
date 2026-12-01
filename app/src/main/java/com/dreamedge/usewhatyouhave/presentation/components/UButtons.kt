package com.dreamedge.usewhatyouhave.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * The button set. All of them are pill-shaped, full-width by default, and never fix the
 * height of the text — `heightIn(min = …)` only, so they survive fontScale 1.5.
 */

@Composable
fun UPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: Painter? = null,
    /** The chevron on "Make this ›" — sits after the label, inside the pill. */
    trailingIcon: Painter? = null,
    subtitle: String? = null,
    /** Inverted variant: white fill with a primary label, used on gradient heroes. */
    inverted: Boolean = false,
    /** Gradient fill, as on the notification CTA and the scan commit bar. */
    brush: Brush? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val container: Brush = when {
        brush != null -> brush
        inverted -> SolidColor(Color.White)
        else -> SolidColor(scheme.primary)
    }
    val content = when {
        inverted -> scheme.primary
        else -> scheme.onPrimary
    }
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.buttonHeightL)
            .pressScale(interaction)
            .clip(Radius.rFull)
            .background(container, Radius.rFull)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.s20, vertical = Spacing.s12),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8, Alignment.CenterHorizontally),
            ) {
                if (leadingIcon != null) {
                    Icon(
                        painter = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconS + Spacing.s2),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = text,
                        style = UwyhTheme.type.titleS,
                        color = content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = UwyhTheme.type.labelS,
                            color = content.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (trailingIcon != null) {
                    Icon(
                        painter = trailingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.iconS),
                    )
                }
            }
        }
    }
}

@Composable
fun USecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: Painter? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.buttonHeightM)
            .pressScale(interaction)
            .clip(Radius.rFull)
            .border(BorderStroke(1.5.dp, scheme.primary), Radius.rFull)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.s20, vertical = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8, Alignment.CenterHorizontally),
        ) {
            if (leadingIcon != null) {
                Icon(
                    painter = leadingIcon,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(Dimens.iconS + Spacing.s2),
                )
            }
            Text(
                text = text,
                style = UwyhTheme.type.titleS,
                color = scheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun UTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .heightIn(min = Dimens.buttonHeightS)
            .clip(Radius.rFull)
            .alpha(if (enabled) 1f else 0.38f)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = UwyhTheme.type.label,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A 48dp touch target around a 24dp glyph — the visual stays small, the tappable area
 * does not. [contentDescription] is required: an icon-only control with no label is
 * invisible to TalkBack.
 */
@Composable
fun UIconButton(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    background: Color = Color.Transparent,
    /** Hairline ring, as on the Combine header's back button. Drawn over the fill. */
    border: Color? = null,
    size: Dp = Dimens.minTouchTarget,
    iconSize: Dp = Dimens.iconM,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            // `size` is how big the button *looks*. Some of the design's icon buttons are
            // as small as 28dp, which is well under the 48dp a finger needs, so the touch
            // target is reserved separately from the drawn circle rather than shrinking
            // with it.
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = size, minHeight = size)
            .size(size)
            .clip(RoundedCornerShape(percent = 50))
            .background(background)
            .then(
                if (border != null) {
                    Modifier.border(1.dp, border, RoundedCornerShape(percent = 50))
                } else {
                    Modifier
                }
            )
            .pressScale(interaction)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(bounded = false),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

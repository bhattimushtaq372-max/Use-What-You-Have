package com.dreamedge.usewhatyouhave.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Motion
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/** One entry in [UBottomBar]. */
data class BottomBarItem(
    val label: String,
    @param:DrawableRes val icon: Int,
    val selected: Boolean,
    /** Combine is the elevated centre tab and is always drawn filled. */
    val emphasised: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Five tabs, 72dp plus the navigation-bar inset so content never sits under gesture nav.
 * The active tab gets a pill behind the glyph *and* a `selected` semantic, so the state
 * is not carried by colour alone.
 */
@Composable
fun UBottomBar(
    items: List<BottomBarItem>,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(scheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(scheme.outline)
                .decorative(),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.bottomBarHeight)
                .padding(horizontal = Spacing.s4, vertical = Spacing.s8),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item -> BottomBarTab(item) }
        }
    }
}

@Composable
private fun BottomBarTab(item: BottomBarItem) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val active = item.selected || item.emphasised

    // 26dp inactive → 44dp active, as in the design.
    val pillWidth by animateDpAsState(
        targetValue = if (active) 44.dp else 26.dp,
        animationSpec = androidx.compose.animation.core.tween(motionDuration(Motion.STD)),
        label = "tabPill",
    )

    Column(
        modifier = Modifier
            .width(64.dp)
            .heightIn(min = Dimens.minTouchTarget)
            .clip(RoundedCornerShape(percent = 30))
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = item.onClick,
            )
            .semantics {
                selected = item.selected
                role = Role.Tab
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .width(pillWidth)
                .height(26.dp)
                .clip(RoundedCornerShape(percent = 50))
                .then(
                    when {
                        item.emphasised -> Modifier.background(scheme.primary)
                        item.selected -> Modifier.background(scheme.primaryContainer)
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                tint = when {
                    item.emphasised -> scheme.onPrimary
                    item.selected -> scheme.primary
                    else -> UwyhTheme.colors.textTertiary
                },
                modifier = Modifier.size(if (item.emphasised) 22.dp else 20.dp),
            )
        }
        Text(
            text = item.label,
            style = UwyhTheme.type.labelS,
            color = if (item.selected) scheme.primary else UwyhTheme.colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** Top bar: a 56dp row with a back target, a title, and optional trailing actions. */
@Composable
fun UTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String = "",
    actions: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.topBarHeight)
            .padding(horizontal = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
        // 4dp put the title hard against the back circle; the title needs to clear it.
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        if (onBack != null) {
            UIconButton(
                icon = painterResource(UwyhIcons.ChevronLeft),
                contentDescription = backContentDescription,
                onClick = onBack,
                tint = UwyhTheme.colors.textPrimary,
                // The design draws the chevron on a soft circular chip. Left transparent
                // it read as a loose glyph beside the title rather than a button, and the
                // 48dp touch target gave no hint of where the button actually was.
                background = UwyhTheme.colors.surfaceDim,
                size = 40.dp,
            )
        } else {
            Box(Modifier.width(Spacing.s12))
        }

        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = UwyhTheme.type.titleM,
                color = UwyhTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = UwyhTheme.type.bodyS,
                    color = UwyhTheme.colors.textSecondary,
                    // One line clipped the mode screens' subtitles mid-word; two is enough
                    // for every one of them and the bar is min-height, not fixed.
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        actions?.invoke()
    }
}

/** The gradient band several screens hang under a top bar. */
@Composable
fun UGradientBand(
    brush: Brush,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius.bottomR28)
            .background(brush)
            .padding(horizontal = Spacing.s20, vertical = Spacing.s20),
        content = content,
    )
}

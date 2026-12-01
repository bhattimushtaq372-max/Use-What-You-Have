package com.dreamedge.usewhatyouhave.presentation.screens.project

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.TriangleShape
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USecondaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UStatCard
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.animationsEnabled
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.androidx.compose.koinViewModel

/**
 * Confetti is four positioned shapes with a staggered `pop`, not a particle system —
 * which is exactly what the design does, and it costs nothing to run.
 */
@Composable
fun CompletionScreen(
    onSaved: () -> Unit,
    onShare: (title: String) -> Unit,
    onHome: () -> Unit,
    viewModel: ProjectViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val animate = animationsEnabled()

    val tile = remember { Animatable(if (animate) 0.4f else 1f) }
    val confetti = List(4) { remember { Animatable(if (animate) 0f else 1f) } }

    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        tile.animateTo(1f, tween(500))
    }
    confetti.forEachIndexed { i, anim ->
        LaunchedEffect(animate, i) {
            if (!animate) return@LaunchedEffect
            anim.animateTo(1f, tween(durationMillis = 600 + i * 100))
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        val colors = UwyhTheme.colors
        // All four hug a corner. The lower two used to be Center-aligned, which put them
        // straight through the body sentence — the content column is vertically centred, so
        // "centre" is exactly where the text is. Decorative shapes must never land on copy.
        ConfettiShape(confetti[0].value, Alignment.TopStart, 26.dp, colors.accentFor(0), Radius.r8, 40.dp, 40.dp)
        ConfettiShape(confetti[1].value, Alignment.TopEnd, 20.dp, colors.accentFor(2), RoundedCornerShape(percent = 50), (-36).dp, 70.dp)
        ConfettiShape(confetti[2].value, Alignment.BottomStart, 22.dp, colors.accentFor(3), TriangleShape, 34.dp, (-64).dp)
        ConfettiShape(confetti[3].value, Alignment.BottomEnd, 18.dp, colors.accentFor(1), Radius.r8, (-30).dp, (-104).dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.s24),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .scale(tile.value)
                    .clip(Radius.r28)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(UwyhIcons.Check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(64.dp),
                )
            }

            Spacer(Modifier.height(Spacing.s24))
            Text(
                text = stringResource(R.string.complete_title),
                style = UwyhTheme.type.displayL,
                color = UwyhTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = stringResource(
                    R.string.complete_body,
                    state.title,
                    state.savedLabel,
                    state.wasteLabel,
                ),
                style = UwyhTheme.type.bodyM,
                color = UwyhTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(Spacing.s24))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
            ) {
                UStatCard(
                    value = "+1",
                    caption = stringResource(R.string.complete_stat_project),
                    accent = UwyhTheme.colors.accentFor(0),
                    modifier = Modifier.weight(1f),
                )
                UStatCard(
                    value = "+${state.needed.count { it.owned }}",
                    caption = stringResource(R.string.complete_stat_items),
                    accent = UwyhTheme.colors.accentFor(3),
                    modifier = Modifier.weight(1f),
                )
                UStatCard(
                    value = "+40",
                    caption = stringResource(R.string.complete_stat_xp),
                    accent = UwyhTheme.colors.accentFor(2),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(Spacing.s32))
            UPrimaryButton(
                text = stringResource(R.string.complete_save),
                onClick = onSaved,
            )
            Spacer(Modifier.height(Spacing.s8))
            USecondaryButton(
                text = stringResource(R.string.complete_share),
                onClick = { onShare(state.title) },
            )
            Spacer(Modifier.height(Spacing.s8))
            UTextButton(
                text = stringResource(R.string.complete_home),
                onClick = onHome,
                color = UwyhTheme.colors.textSecondary,
            )
            Spacer(Modifier.height(Spacing.s24))
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.ConfettiShape(
    progress: Float,
    alignment: Alignment,
    size: androidx.compose.ui.unit.Dp,
    color: androidx.compose.ui.graphics.Color,
    shape: androidx.compose.ui.graphics.Shape,
    offsetX: androidx.compose.ui.unit.Dp,
    offsetY: androidx.compose.ui.unit.Dp,
) {
    // 0 → 0.4 scale, overshooting slightly at 60%, exactly like the design's `pop`.
    val scale = when {
        progress <= 0.6f -> 0.4f + (progress / 0.6f) * 0.68f
        else -> 1.08f - ((progress - 0.6f) / 0.4f) * 0.08f
    }
    Box(
        Modifier
            .align(alignment)
            .offset(x = offsetX, y = offsetY)
            .size(size)
            .scale(scale)
            .clip(shape)
            .background(color.copy(alpha = progress))
            .decorative(),
    )
}

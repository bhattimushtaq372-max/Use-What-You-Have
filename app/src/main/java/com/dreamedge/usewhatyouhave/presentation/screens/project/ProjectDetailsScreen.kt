package com.dreamedge.usewhatyouhave.presentation.screens.project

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.FlatProjectArt
import com.dreamedge.usewhatyouhave.presentation.components.UBanner
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UChip
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USectionHeader
import com.dreamedge.usewhatyouhave.presentation.components.UStepper
import com.dreamedge.usewhatyouhave.presentation.components.UStickyBar
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.StepState
import com.dreamedge.usewhatyouhave.presentation.navigation.stickyBarContentPadding
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.androidx.compose.koinViewModel
import com.dreamedge.usewhatyouhave.presentation.components.projectDuration

private const val STEP_PREVIEW = 3

@Composable
fun ProjectDetailsScreen(
    onBack: () -> Unit,
    onStartMaking: (String) -> Unit,
    viewModel: ProjectViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val accent = UwyhTheme.colors.accentFor(state.colorIndex)
    val container = UwyhTheme.colors.containerFor(state.colorIndex)

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(contentPadding = stickyBarContentPadding()) {
            item("header") {
                Box(Modifier.fillMaxWidth()) {
                    FlatProjectArt(
                        accent = accent,
                        container = container,
                        photo = state.photoRes,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(Spacing.s8),
                    ) {
                        UIconButton(
                            icon = painterResource(UwyhIcons.ChevronLeft),
                            contentDescription = stringResource(R.string.action_back),
                            onClick = onBack,
                            tint = Color.White,
                            background = Color.Black.copy(alpha = 0.22f),
                        )
                        Spacer(Modifier.weight(1f))
                        UIconButton(
                            icon = painterResource(
                                if (state.isFavorite) UwyhIcons.HeartFilled else UwyhIcons.Heart
                            ),
                            contentDescription = stringResource(
                                if (state.isFavorite) {
                                    R.string.action_favorite_remove
                                } else {
                                    R.string.action_favorite_add
                                }
                            ),
                            onClick = viewModel::toggleFavorite,
                            tint = if (state.isFavorite) {
                                MaterialTheme.colorScheme.error
                            } else {
                                Color.White
                            },
                            background = Color.Black.copy(alpha = 0.22f),
                        )
                    }
                }
            }

            item("body") {
                // The body card overlaps the header by 24dp, as in the design.
                Column(
                    modifier = Modifier
                        .offset(y = (-24).dp)
                        .fillMaxWidth()
                        .clip(Radius.topR28)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = Spacing.s20, vertical = Spacing.s24),
                ) {
                    Text(
                        text = state.title,
                        style = UwyhTheme.type.displayM,
                        color = UwyhTheme.colors.textPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    Text(
                        text = state.description,
                        style = UwyhTheme.type.bodyM,
                        color = UwyhTheme.colors.textSecondary,
                    )

                    Spacer(Modifier.height(Spacing.s16))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                        MetaPill(
                            label = stringResource(R.string.project_time),
                            value = projectDuration(state.minutes),
                            icon = UwyhIcons.Clock,
                            modifier = Modifier.weight(1f),
                        )
                        MetaPill(
                            label = stringResource(R.string.project_effort),
                            value = stringResource(state.difficultyRes),
                            icon = UwyhIcons.BarChart,
                            modifier = Modifier.weight(1f),
                        )
                        MetaPill(
                            label = stringResource(R.string.project_cost),
                            value = state.costLabel ?: stringResource(R.string.project_free),
                            icon = UwyhIcons.Wallet,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(Spacing.s24))
                    USectionHeader(
                        title = stringResource(R.string.project_what_you_need),
                        trailingLabel = stringResource(
                            R.string.project_you_need_count,
                            state.ownedCount,
                            state.needed.size,
                        ),
                    )
                    state.needed.forEach { item -> NeededRow(item) }

                    val substitutes = state.needed.mapNotNull { needed ->
                        needed.substituteName?.let { needed.name to it }
                    }
                    if (substitutes.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.s16))
                        USectionHeader(title = stringResource(R.string.project_substitutes))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                            items(substitutes) { (original, replacement) ->
                                UChip(
                                    label = "$replacement · ${
                                        stringResource(R.string.project_substitute_for, original)
                                    }",
                                    selected = false,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(Spacing.s24))
                    USectionHeader(title = stringResource(R.string.project_steps))
                    state.steps.take(STEP_PREVIEW).forEachIndexed { i, step ->
                        Row(verticalAlignment = Alignment.Top) {
                            UStepper(
                                index = step.index,
                                state = if (step.done) StepState.DONE else StepState.PENDING,
                                showConnector = i < STEP_PREVIEW - 1,
                            )
                            Spacer(Modifier.size(Spacing.s12))
                            Text(
                                text = step.instruction,
                                style = UwyhTheme.type.bodyM,
                                color = UwyhTheme.colors.textPrimary,
                                modifier = Modifier.padding(top = Spacing.s4),
                            )
                        }
                    }
                    if (state.stepCount > STEP_PREVIEW) {
                        UTextButton(
                            text = stringResource(R.string.project_see_all_steps, state.stepCount),
                            onClick = { onStartMaking(state.id) },
                        )
                    }

                    state.tip?.let { tip ->
                        Spacer(Modifier.height(Spacing.s16))
                        UBanner(
                            text = tip,
                            title = stringResource(R.string.project_tip),
                            icon = UwyhIcons.Lightbulb,
                            container = UwyhTheme.colors.infoContainer,
                            contentColor = UwyhTheme.colors.info,
                        )
                    }
                }
            }
        }

        UStickyBar(modifier = Modifier.align(Alignment.BottomCenter)) {
            UPrimaryButton(
                text = stringResource(R.string.project_start),
                onClick = {
                    viewModel.startMaking()
                    onStartMaking(state.id)
                },
                modifier = Modifier.weight(1f),
            )
            // Saving belongs beside the CTA, not only up on the hero image.
            //
            // The header control is at the top of a page that scrolls: by the time someone
            // has read the steps and decided this is worth keeping for later, the only way
            // to save it was to scroll all the way back up. Both toggles read the same
            // `isFavorite`, so they can never disagree, and the glyph is the same heart in
            // both places — one state, one symbol.
            UIconButton(
                icon = painterResource(
                    if (state.isFavorite) UwyhIcons.HeartFilled else UwyhIcons.Heart
                ),
                contentDescription = stringResource(
                    if (state.isFavorite) {
                        R.string.action_favorite_remove
                    } else {
                        R.string.action_favorite_add
                    }
                ),
                onClick = viewModel::toggleFavorite,
                tint = if (state.isFavorite) {
                    MaterialTheme.colorScheme.onError
                } else {
                    MaterialTheme.colorScheme.primary
                },
                background = if (state.isFavorite) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                size = Dimens.minTouchTarget,
            )
        }
    }
}

@Composable
private fun MetaPill(label: String, value: String, icon: Int, modifier: Modifier = Modifier) {
    UCard(modifier = modifier, contentPadding = Spacing.s8) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = UwyhTheme.colors.textTertiary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(Spacing.s6))
            Text(
                text = label,
                style = UwyhTheme.type.labelS,
                color = UwyhTheme.colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = value,
            style = UwyhTheme.type.titleS,
            color = UwyhTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Owned items get a tick and a label; missing ones get an outline circle. Never colour
 * alone (DESIGN PRD §7).
 */
@Composable
private fun NeededRow(item: NeededItemUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(
                    if (item.owned) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (item.owned) {
                Icon(
                    painter = painterResource(UwyhIcons.Check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.size(Spacing.s12))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = UwyhTheme.type.bodyM,
                color = UwyhTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when {
                    item.owned -> stringResource(R.string.project_you_have_this)
                    item.substituteName != null ->
                        stringResource(R.string.project_substitute_for, item.substituteName)

                    item.optional -> stringResource(R.string.project_optional)
                    else -> stringResource(R.string.project_optional)
                },
                style = UwyhTheme.type.labelS,
                color = if (item.owned) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    UwyhTheme.colors.textTertiary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(UwyhIcons.forItem(item.iconKey)),
            contentDescription = null,
            tint = UwyhTheme.colors.accentFor(item.colorIndex),
            modifier = Modifier.size(22.dp),
        )
    }
}

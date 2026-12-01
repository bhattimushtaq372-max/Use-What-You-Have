package com.dreamedge.usewhatyouhave.presentation.screens.combine

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.domain.model.Ribbon
import com.dreamedge.usewhatyouhave.presentation.components.MixingIllustration
import com.dreamedge.usewhatyouhave.presentation.components.UBanner
import com.dreamedge.usewhatyouhave.presentation.components.UChip
import com.dreamedge.usewhatyouhave.presentation.components.UEmptyState
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UItemTile
import com.dreamedge.usewhatyouhave.presentation.components.USearchField
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UProjectCard
import com.dreamedge.usewhatyouhave.presentation.components.URibbon
import com.dreamedge.usewhatyouhave.presentation.components.USecondaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UStickyBar
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.UTopBar
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.components.motionDuration
import com.dreamedge.usewhatyouhave.presentation.components.pressScale
import com.dreamedge.usewhatyouhave.presentation.navigation.stickyBarContentPadding
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.CategoryFilter
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Motion
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import kotlinx.coroutines.delay
import com.dreamedge.usewhatyouhave.presentation.components.projectMeta

/** Matches the width UEmptyState gives its own CTA, so the two never disagree. */
private val BLOCKED_CTA_WIDTH = 220.dp

/**
 * A. Selection. The sticky bottom bar has `heightIn(min = …)` so it never collapses when
 * nothing is selected — it shows the hint instead.
 */
@Composable
fun CombineSelectScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onCombine: () -> Unit,
    viewModel: CombineViewModel,
) {
    val state by viewModel.selectState.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = Dimens.itemTileMinWidth),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding(),
                // Enough for the whole sheet, not just the button: at 140dp the last row
                // of tiles could never be scrolled clear of "Selected Items".
                bottom = contentPadding.calculateBottomPadding() + 190.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
            verticalArrangement = Arrangement.spacedBy(Spacing.s12),
            modifier = Modifier.padding(horizontal = Spacing.s20),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                    ) {
                        UIconButton(
                            icon = painterResource(UwyhIcons.ChevronLeft),
                            contentDescription = stringResource(R.string.action_back),
                            onClick = onBack,
                            tint = MaterialTheme.colorScheme.primary,
                            background = MaterialTheme.colorScheme.surface,
                            border = MaterialTheme.colorScheme.outline,
                            size = 40.dp,
                            iconSize = 16.dp,
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.combine_title),
                                style = UwyhTheme.type.titleL,
                                color = UwyhTheme.colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.combine_subtitle),
                                style = UwyhTheme.type.bodyS,
                                color = UwyhTheme.colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        ResetPill(onClick = viewModel::reset)
                    }

                    Spacer(Modifier.height(Spacing.s12))
                    CombineHeroBand(
                        selectedCount = state.selected.size,
                        maxCount = SelectionRepository.MAX,
                    )

                    Spacer(Modifier.height(Spacing.s12))
                    USearchField(
                        value = state.query,
                        onValueChange = viewModel::setQuery,
                        placeholder = stringResource(R.string.combine_search_placeholder),
                    )
                    Spacer(Modifier.height(Spacing.s12))
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    items(CategoryFilter.entries, key = { it.name }) { entry ->
                        UChip(
                            label = stringResource(entry.labelRes),
                            selected = state.filter == entry,
                            onClick = { viewModel.setCategoryFilter(entry) },
                        )
                    }
                }
            }

            items(state.items, key = { it.id }) { item ->
                val ordinal = state.ordinalOf(item.id)
                UItemTile(
                    name = item.name,
                    icon = UwyhIcons.forItem(item.iconKey),
                    accent = UwyhTheme.colors.accentFor(item.colorIndex),
                    container = UwyhTheme.colors.containerFor(item.colorIndex),
                    quantity = item.quantity,
                    photoUri = item.photoUri,
                    // Combining an unclassified item of your own returns nothing, every
                    // time. Saying so on the tile is the difference between a question the
                    // user can answer and an app that looks broken.
                    needsKind = item.needsKind,
                    selected = ordinal != null,
                    selectionOrdinal = ordinal,
                    selectionTotal = state.selected.size,
                    onClick = { viewModel.toggle(item.id) },
                    // At five of five the repository silently drops any further tap. The
                    // tile has to say so rather than just not respond — deselecting one is
                    // still allowed, which is why only the unselected ones go dim.
                    enabled = ordinal != null || !state.selectionFull,
                )
            }
        }

        SelectionBar(
            state = state,
            onRemove = viewModel::toggle,
            onCombine = onCombine,
            // The scaffold draws the tab bar *over* this Box, so without lifting the sheet
            // by the scaffold's own bottom inset the Combine button ends up behind it and
            // simply cannot be tapped.
            bottomInset = contentPadding.calculateBottomPadding(),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/**
 * One selected item in the bottom sheet: a tinted avatar, the name, and a filled remove
 * button. The × is a real control with its own 48dp target rather than a tap anywhere on
 * the chip — tapping the chip to delete it is too easy to do by accident.
 */
@Composable
private fun SelectedChip(chip: SelectedChipUi, onRemove: () -> Unit) {
    val colors = UwyhTheme.colors

    Row(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(Radius.rFull)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(start = Spacing.s4, end = Spacing.s6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(colors.containerFor(chip.colorIndex))
                .decorative(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(16.dp)
                    .clip(Radius.r8)
                    .background(colors.accentFor(chip.colorIndex)),
            )
        }
        Text(
            text = chip.name,
            style = UwyhTheme.type.label,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        UIconButton(
            icon = painterResource(UwyhIcons.Close),
            contentDescription = stringResource(R.string.action_remove),
            onClick = onRemove,
            tint = MaterialTheme.colorScheme.onPrimary,
            background = MaterialTheme.colorScheme.primary,
            size = 22.dp,
            iconSize = 11.dp,
        )
    }
}

/** Outlined compact pill: refresh glyph plus "Reset", clearing the whole selection. */
@Composable
private fun ResetPill(onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .heightIn(min = Dimens.buttonHeightS)
            .pressScale(interaction)
            .clip(Radius.rFull)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, Radius.rFull)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6),
    ) {
        Icon(
            painter = painterResource(UwyhIcons.Refresh),
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = stringResource(R.string.combine_reset),
            style = UwyhTheme.type.label,
            color = primary,
            maxLines = 1,
        )
    }
}

/** The band gradient's own midpoint, which the photo's scrim has to match to disappear. */
private val BandScrim = Color(0xFFA24BD8)

/**
 * The gradient band above the grid. The white pill is the whole point of it: it is the
 * only place that says how many of the five slots are used, and it has to stay legible on
 * top of a three-stop gradient, which is why it is a solid fill rather than a tint.
 */
@Composable
private fun CombineHeroBand(selectedCount: Int, maxCount: Int) {
    val progress = if (maxCount <= 0) 0f else selectedCount.toFloat() / maxCount
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(motionDuration(Motion.STD)),
        label = "combineProgress",
    )

    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 150.dp)
            .clip(Radius.r18)
            .background(UwyhTheme.gradients.combine),
    ) {
        // The photograph bleeds off the end edge, under a scrim that fades it into the
        // gradient. Without the scrim the picture butts against the purple as a hard seam;
        // with it, the copy stays readable over the busiest part of the band.
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(124.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.img_combine_box),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.00f to BandScrim.copy(alpha = 0.85f),
                            0.34f to BandScrim.copy(alpha = 0.18f),
                            0.62f to Color.Transparent,
                        )
                    )
                    .decorative(),
            )
        }

        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 14.dp, y = (-24).dp)
                .size(110.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(Color.White.copy(alpha = 0.10f))
                .decorative(),
        )

        Column(Modifier.padding(Spacing.s16)) {
            // Capped so the copy wraps clear of the photograph rather than running under
            // it — the scrim only rescues the first third of the image column.
            Text(
                text = stringResource(R.string.combine_hero_title),
                style = UwyhTheme.type.titleL,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 176.dp),
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = stringResource(R.string.combine_hero_body),
                style = UwyhTheme.type.bodyS,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 176.dp),
            )
            Spacer(Modifier.height(Spacing.s16))

            Row(
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .widthIn(max = 220.dp)
                    .clip(Radius.rFull)
                    .background(Color.White)
                    .padding(horizontal = Spacing.s12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            ) {
                Text(
                    text = stringResource(R.string.combine_count_of, selectedCount, maxCount),
                    style = UwyhTheme.type.titleXS,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(Radius.rFull)
                        .background(UwyhTheme.colors.primaryTint),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(animated)
                            .height(8.dp)
                            .clip(Radius.rFull)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionBar(
    state: CombineSelectUiState,
    onRemove: (String) -> Unit,
    onCombine: () -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomInset)
            .clip(Radius.topR28)
            .background(MaterialTheme.colorScheme.surface)
            .padding(Spacing.s16),
    ) {
        Text(
            text = stringResource(R.string.combine_selected, state.selected.size),
            style = UwyhTheme.type.titleXS,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
        Spacer(Modifier.height(Spacing.s8))

        // Never collapses: empty shows the hint at the same height as a row of chips.
        Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.CenterStart) {
            if (state.selected.isEmpty()) {
                Text(
                    text = stringResource(R.string.combine_select_hint),
                    style = UwyhTheme.type.bodyS,
                    color = UwyhTheme.colors.textTertiary,
                    maxLines = 1,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    items(state.selected, key = { it.id }) { chip ->
                        SelectedChip(chip = chip, onRemove = { onRemove(chip.id) })
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.s12))
        UPrimaryButton(
            text = if (state.selected.isEmpty()) {
                stringResource(R.string.combine_cta)
            } else {
                stringResource(R.string.combine_cta_count, state.selected.size)
            },
            subtitle = stringResource(R.string.combine_cta_sub),
            leadingIcon = painterResource(UwyhIcons.Sparkle),
            onClick = onCombine,
            enabled = state.canCombine,
        )
    }
}

/**
 * B. Mixing. Auto-advances after 2100 ms with the micro-copy cycling every 700 ms, both
 * straight from the design — and both collapse to an immediate hand-off when the user has
 * asked for no animations.
 */
@Composable
fun CombineLoadingScreen(onDone: () -> Unit) {
    val messages = listOf(
        stringResource(R.string.combine_load_1),
        stringResource(R.string.combine_load_2),
        stringResource(R.string.combine_load_3),
        stringResource(R.string.combine_load_4),
    )
    var index by remember { mutableIntStateOf(0) }
    val cycle = motionDuration(Motion.LOAD_MESSAGE)
    val total = motionDuration(Motion.MIXING)

    LaunchedEffect(Unit) {
        if (total == 0) {
            onDone()
            return@LaunchedEffect
        }
        var elapsed = 0
        while (elapsed < total) {
            delay(cycle.toLong().coerceAtLeast(1))
            elapsed += cycle
            index = (index + 1) % messages.size
        }
        onDone()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MixingIllustration()
        Spacer(Modifier.height(Spacing.s32))
        Text(
            text = stringResource(R.string.combine_mixing),
            style = UwyhTheme.type.titleM,
            color = UwyhTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.s8))
        Text(
            text = messages[index],
            style = UwyhTheme.type.bodyM,
            color = UwyhTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** C. Results, including the never-a-dead-end empty state. */
@Composable
fun CombineResultsScreen(
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    onChangeItems: () -> Unit,
    onSurprise: () -> Unit,
    /** My Stuff, where an item can be told what it is. */
    onFixKinds: () -> Unit,
    viewModel: CombineViewModel,
) {
    val state by viewModel.resultsState.collectAsStateWithLifecycle()

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        // "Nothing can be made from this" is an answer, not a failure, and it belongs in
        // the middle of the screen where an answer goes. Rendered as a list item it sat
        // tucked under the filter chips at the top with a screen of blank below it, which
        // reads as a page that failed to load rather than a question that got a reply.
        //
        // The headline and the result filters are dropped in this state: the headline said
        // the same sentence the empty state does, and there is nothing to filter.
        if (state.isEmpty) {
            NothingToMake(
                state = state,
                onBack = onBack,
                onSurprise = onSurprise,
                onToggle = viewModel::toggle,
                onFixKinds = onFixKinds,
            )
        } else {
        LazyColumn(
            contentPadding = stickyBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.s16),
            modifier = Modifier.padding(horizontal = Spacing.s20),
        ) {
            item("bar") {
                UTopBar(
                    title = stringResource(R.string.combine_results),
                    onBack = onBack,
                    backContentDescription = stringResource(R.string.action_back),
                )
            }

            item("headline") {
                Text(
                    text = when {
                        // The headline must not claim a count the list cannot back up: when
                        // only near misses are showing, "You can make 3 things" would be a
                        // plain lie about things that need one more item.
                        state.showingNearOnly -> stringResource(R.string.combine_almost_title)
                        state.results.size == 1 -> stringResource(R.string.combine_result_count_one)
                        else -> stringResource(R.string.combine_result_count, state.results.size)
                    },
                    style = UwyhTheme.type.displayM,
                    color = UwyhTheme.colors.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.showingNearOnly) {
                    Spacer(Modifier.height(Spacing.s6))
                    Text(
                        text = stringResource(R.string.combine_almost_body),
                        style = UwyhTheme.type.bodyM,
                        color = UwyhTheme.colors.textSecondary,
                    )
                }
            }

            // Zero Buy Mode is set on another screen and persists. Saying so here, with the
            // way out attached, is the difference between "narrowed on purpose" and "the
            // app lost my projects".
            if (state.zeroBuyOn) {
                item("zerobuy") {
                    UBanner(
                        title = stringResource(R.string.zero_buy_title),
                        text = stringResource(R.string.zero_buy_toggle_on),
                        icon = UwyhIcons.Droplet,
                        actionLabel = stringResource(R.string.zero_buy_turn_off),
                        onAction = { viewModel.setZeroBuyEnabled(false) },
                    )
                }
            }

            if (state.selectedChips.isNotEmpty()) {
                item("chips") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                        items(state.selectedChips, key = { it.id }) { chip ->
                            UChip(label = chip.name, selected = false)
                        }
                    }
                }
            }

            item("filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    items(ResultFilter.entries, key = { it.name }) { entry ->
                        UChip(
                            label = stringResource(entry.labelRes),
                            selected = state.filter == entry,
                            onClick = { viewModel.setResultFilter(entry) },
                        )
                    }
                }
            }

            items(state.results, key = { it.id }) { result ->
                    UProjectCard(
                        title = result.title,
                        meta = projectMeta(result.minutes, result.difficultyRes),
                        accent = UwyhTheme.colors.accentFor(result.colorIndex),
                        container = UwyhTheme.colors.containerFor(result.colorIndex),
                        // Deliberately no `photo`. The category photos are shared — every
                        // storage project shows the same box — so on a results list, where
                        // several cards sit one under another, three different ideas would
                        // all wear the same picture and read as the same idea repeated. The
                        // generated artwork is per-project and never lies about that.
                        footnote = stringResource(R.string.combine_saves, result.savedLabel),
                        onClick = { onProject(result.id) },
                        // Every result here is makeable from the selection, so the ribbon
                        // has only one thing left to say. The "Needs 1 more thing" and
                        // incomplete branches went with the projects that produced them.
                        ribbon = {
                            URibbon(
                                text = pluralStringResource(
                                    R.plurals.combine_ribbon_all,
                                    result.usesCount,
                                    result.usesCount,
                                ),
                            )
                        },
                    )
                }

            // Shown only when nothing is fully makeable. Each names the one thing it is
            // short of, so the card is a next step rather than a taunt.
            items(state.nearResults, key = { "near-${it.id}" }) { result ->
                UProjectCard(
                    title = result.title,
                    meta = projectMeta(result.minutes, result.difficultyRes),
                    accent = UwyhTheme.colors.accentFor(result.colorIndex),
                    container = UwyhTheme.colors.containerFor(result.colorIndex),
                    footnote = stringResource(
                        R.string.project_also_needs,
                        result.missingNames.joinToString(", "),
                    ),
                    onClick = { onProject(result.id) },
                    // "Needs 1 more thing", not "Uses all N items". These cards are near
                    // misses by construction — the engine only puts a project here when it
                    // is short exactly one item — so the complete-result ribbon contradicted
                    // the footnote directly beneath it, which names the thing that is
                    // missing. PRD §5 gives this band its own ribbon; the string had been
                    // translated into every locale and never rendered.
                    ribbon = {
                        URibbon(
                            text = stringResource(R.string.combine_ribbon_one_more),
                            container = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = UwyhTheme.colors.textSecondary,
                        )
                    },
                )
            }
        }
        }

        UStickyBar(modifier = Modifier.align(Alignment.BottomCenter)) {
            USecondaryButton(
                text = stringResource(R.string.combine_change_items),
                onClick = onChangeItems,
                modifier = Modifier.weight(1f),
            )
            UIconButton(
                icon = painterResource(UwyhIcons.Shuffle),
                contentDescription = stringResource(R.string.combine_surprise),
                onClick = onSurprise,
                tint = MaterialTheme.colorScheme.onPrimary,
                background = MaterialTheme.colorScheme.primary,
                size = Dimens.minTouchTarget,
            )
        }
    }
}

/**
 * What the Combine results screen says when the selection makes nothing.
 *
 * Deliberately a full-height layout rather than a list row: this is the whole answer to
 * the question the user asked, so it sits in the middle of the screen with the selection
 * named above it and a way forward below it. Nothing here is a dead end — the engine
 * already knows which item earns its place least and what could be swapped in, and both
 * are one tap away.
 */
@Composable
private fun NothingToMake(
    state: CombineResultsUiState,
    onBack: () -> Unit,
    onSurprise: () -> Unit,
    onToggle: (String) -> Unit,
    onFixKinds: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.s20),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        UTopBar(
            title = stringResource(R.string.combine_results),
            onBack = onBack,
            backContentDescription = stringResource(R.string.action_back),
        )

        // What was actually picked, kept in view: without it the message is about nothing
        // in particular and there is no way to tell which selection produced it.
        if (state.selectedChips.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.s8))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                items(state.selectedChips, key = { it.id }) { chip ->
                    UChip(label = chip.name, selected = false)
                }
            }
        }

        // Equal weights above and below, so the message lands on the optical centre
        // whatever the screen height and however many chips are above it.
        Spacer(Modifier.weight(1f))

        // Two different empty states, because there are two different reasons to be empty.
        //
        // The usual one is "this particular handful does not add up", and swapping or
        // dropping an item genuinely helps. The other is that the picked things never said
        // what they are — and then no combination of them can ever match, so the swap chips
        // send the user round a loop that ends here again. Naming the real cause is the only
        // advice that goes anywhere.
        if (state.blockedByUnclassified) {
            UEmptyState(
                title = stringResource(R.string.combine_needs_kind_title),
                body = stringResource(
                    R.string.combine_needs_kind_body,
                    state.unclassifiedNames.joinToString(", "),
                ),
            )
            Spacer(Modifier.height(Spacing.s24))
            UPrimaryButton(
                text = stringResource(R.string.combine_needs_kind_cta),
                onClick = onFixKinds,
                modifier = Modifier.width(BLOCKED_CTA_WIDTH),
            )
        } else {
            UEmptyState(
                title = stringResource(R.string.combine_empty_title),
                body = stringResource(R.string.combine_empty_body),
            )

            Spacer(Modifier.height(Spacing.s24))
            state.removeSuggestion?.let { drop ->
                USecondaryButton(
                    text = drop.name,
                    onClick = { onToggle(drop.id) },
                    leadingIcon = painterResource(UwyhIcons.Minus),
                )
                Spacer(Modifier.height(Spacing.s12))
            }
            if (state.swapSuggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    items(state.swapSuggestions, key = { it.id }) { swap ->
                        UChip(label = swap.name, selected = false, onClick = { onToggle(swap.id) })
                    }
                }
                Spacer(Modifier.height(Spacing.s12))
            }
            USecondaryButton(text = stringResource(R.string.combine_surprise), onClick = onSurprise)
        }

        Spacer(Modifier.weight(1f))
        // Clears the sticky bar, which is drawn over this column by the parent Box.
        Spacer(Modifier.height(Dimens.minTouchTarget))
    }
}

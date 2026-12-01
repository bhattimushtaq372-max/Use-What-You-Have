package com.dreamedge.usewhatyouhave.presentation.screens.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UChip
import com.dreamedge.usewhatyouhave.presentation.components.UEmptyState
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.UProjectCard
import com.dreamedge.usewhatyouhave.presentation.components.USearchField
import com.dreamedge.usewhatyouhave.presentation.components.USectionHeader
import com.dreamedge.usewhatyouhave.presentation.components.UTopBar
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.androidx.compose.koinViewModel
import com.dreamedge.usewhatyouhave.presentation.components.projectMeta

@Composable
fun DiscoverScreen(
    contentPadding: PaddingValues,
    onCollection: (DiscoverCollection) -> Unit,
    onCategory: (DiscoverCategory) -> Unit,
    onProject: (String) -> Unit,
    viewModel: DiscoverViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The chips stay open once opened, and are forced open while a filter is on — closing
    // them with a filter still applied would hide why results are missing.
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val showFilters = filtersOpen || state.filter != ProjectFilter.ALL

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalArrangement = Arrangement.spacedBy(Spacing.s12),
        modifier = Modifier.padding(horizontal = Spacing.s20),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            val searchFocus = remember { FocusRequester() }

            Column {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                        ) {
                            Text(
                                text = stringResource(R.string.discover_title),
                                style = UwyhTheme.type.titleL,
                                color = UwyhTheme.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                painter = painterResource(UwyhIcons.Sparkle),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp).decorative(),
                            )
                        }
                        Text(
                            text = stringResource(R.string.discover_subtitle),
                            style = UwyhTheme.type.bodyS,
                            color = UwyhTheme.colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.size(Spacing.s8))
                    // The design draws this as a second search affordance next to the
                    // title. It jumps to the field below rather than opening a separate
                    // search screen — two places to type would be two states to keep.
                    UIconButton(
                        icon = painterResource(UwyhIcons.Search),
                        contentDescription = stringResource(R.string.discover_search),
                        onClick = { searchFocus.requestFocus() },
                        tint = MaterialTheme.colorScheme.primary,
                        background = MaterialTheme.colorScheme.surfaceVariant,
                        size = 42.dp,
                        iconSize = 18.dp,
                    )
                }

                Spacer(Modifier.height(Spacing.s16))
                USearchField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    placeholder = stringResource(R.string.discover_search),
                    focusRequester = searchFocus,
                    trailingIcon = UwyhIcons.Tune,
                    trailingContentDescription = stringResource(R.string.action_filter),
                    onTrailingClick = { filtersOpen = !filtersOpen },
                    trailingActive = state.filter != ProjectFilter.ALL,
                )

                if (showFilters) {
                    Spacer(Modifier.height(Spacing.s12))
                    FilterChips(
                        selected = state.filter,
                        onSelect = viewModel::setFilter,
                    )
                }
                Spacer(Modifier.height(Spacing.s8))
            }
        }

        if (state.searching) {
            if (state.noMatches) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    UEmptyState(
                        title = stringResource(R.string.discover_empty_title),
                        body = stringResource(R.string.discover_empty_body),
                        modifier = Modifier.padding(top = Spacing.s32),
                    )
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    USectionHeader(
                        title = stringResource(R.string.discover_results, state.searchResults.size),
                    )
                }
                items(state.searchResults, key = { it.id }) { card ->
                    UProjectCard(
                        title = card.title,
                        meta = projectMeta(card.minutes, card.difficultyRes),
                        accent = UwyhTheme.colors.accentFor(card.colorIndex),
                        container = UwyhTheme.colors.containerFor(card.colorIndex),
                        photo = card.photoRes,
                        isFavorite = card.isFavorite,
                        onFavoriteToggle = { viewModel.toggleFavorite(card.id) },
                        onClick = { onProject(card.id) },
                    )
                }
            }
            return@LazyVerticalGrid
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            USectionHeader(title = stringResource(R.string.discover_browse))
        }

        items(state.categories, key = { it.category.name }) { tile ->
            BrowseTile(
                label = stringResource(tile.category.labelRes),
                count = stringResource(R.string.discover_project_count, tile.count),
                icon = tile.category.icon,
                colorIndex = tile.category.colorIndex,
                onClick = { onCategory(tile.category) },
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(Spacing.s8))
            USectionHeader(
                title = stringResource(R.string.discover_collections),
                actionLabel = stringResource(R.string.discover_view_all),
                onAction = { onCollection(DiscoverCollection.ALL) },
            )
        }

        items(state.collections, key = { it.collection.name }) { tile ->
            CollectionTile(
                label = stringResource(tile.collection.labelRes),
                count = stringResource(R.string.discover_project_count, tile.count),
                icon = tile.collection.icon,
                colorIndex = tile.collection.colorIndex,
                onClick = { onCollection(tile.collection) },
            )
        }
    }
}

/**
 * The glyph sitting on a solid accent tile. The ramp's dark-theme accents are pastels, so
 * white on them is unreadable — the design flips to a dark ink instead of dimming the fill.
 */
@Composable
private fun onAccentInk(): Color =
    if (UwyhTheme.colors.isDark) Color(0xFF1B1B2B) else Color.White

/**
 * A tall browse tile. The design ghosts an oversized copy of the same glyph off the card's
 * bottom-right; drawing it from the icon itself keeps the card asset-free.
 *
 * The copy is pinned to the bottom rather than following the icon, so all six tiles' text
 * lines up however long a label runs.
 */
@Composable
private fun BrowseTile(
    label: String,
    count: String,
    icon: Int,
    colorIndex: Int,
    onClick: () -> Unit,
) {
    val colors = UwyhTheme.colors
    val accent = colors.accentFor(colorIndex)

    UCard(
        modifier = Modifier.heightIn(min = 152.dp),
        background = colors.containerFor(colorIndex),
        // The design's tiles are a flat pastel fill with no ring around them. The outline
        // read as a hard box against the card and made the grid look like a table.
        border = Color.Transparent,
        shape = Radius.r20,
        contentPadding = Spacing.s16,
        onClick = onClick,
    ) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = accent,
                // Sits inside the tile rather than bleeding past the corner: the card
                // clips, so the old offset sliced the glyph off along two straight edges.
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 8.dp, y = 12.dp)
                    .size(92.dp)
                    .alpha(0.22f)
                    .decorative(),
            )

            Box(
                Modifier
                    .size(46.dp)
                    .clip(Radius.r12)
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = onAccentInk(),
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    // Clears the chevron so a long label never runs under it.
                    .padding(end = 36.dp),
            ) {
                Text(
                    text = label,
                    style = UwyhTheme.type.titleS,
                    color = colors.textPrimary,
                    // Two lines always, so a one-word label and a two-word one give the
                    // same text block height and the counts line up across the row.
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s2))
                Text(
                    text = count,
                    style = UwyhTheme.type.labelS,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(26.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(colors.textPrimary.copy(alpha = if (colors.isDark) 0.12f else 0.08f))
                    .decorative(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(UwyhIcons.ChevronRight),
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

/**
 * The projects behind one browse tile or collection.
 *
 * Every one of Discover's ten tiles used to open the Combine results screen, which shows
 * whatever the user last combined — so "Garden & plants" and "Gifts" led to the same place,
 * and to an empty "this mix gave nothing" screen for anyone who had never used Combine.
 */
@Composable
fun DiscoverListScreen(
    filterName: String,
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    viewModel: DiscoverViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The route argument is the only input this screen has; it is set once and cleared on
    // the way out so a returning Discover tab does not keep filtering.
    DisposableEffect(filterName) {
        viewModel.setListFilter(filterName)
        onDispose { viewModel.setListFilter(null) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(bottom = Spacing.s24),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
            verticalArrangement = Arrangement.spacedBy(Spacing.s12),
            modifier = Modifier.padding(horizontal = Spacing.s20),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    UTopBar(
                        title = state.listTitleRes?.let { stringResource(it) }.orEmpty(),
                        subtitle = stringResource(
                            R.string.discover_project_count,
                            state.listResults.size,
                        ),
                        onBack = onBack,
                        backContentDescription = stringResource(R.string.action_back),
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    // Always visible here: there is no search field to hang the toggle on,
                    // and narrowing a category is the main thing to do on this screen.
                    FilterChips(selected = state.filter, onSelect = viewModel::setFilter)
                    Spacer(Modifier.height(Spacing.s4))
                }
            }

            if (state.listResults.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    UEmptyState(
                        title = stringResource(R.string.empty_no_projects_title),
                        body = stringResource(R.string.empty_no_projects_body),
                        modifier = Modifier.padding(top = Spacing.s32),
                    )
                }
            } else {
                items(state.listResults, key = { it.id }) { card ->
                    UProjectCard(
                        title = card.title,
                        meta = projectMeta(card.minutes, card.difficultyRes),
                        accent = UwyhTheme.colors.accentFor(card.colorIndex),
                        container = UwyhTheme.colors.containerFor(card.colorIndex),
                        photo = card.photoRes,
                        isFavorite = card.isFavorite,
                        onFavoriteToggle = { viewModel.toggleFavorite(card.id) },
                        onClick = { onProject(card.id) },
                    )
                }
            }
        }
    }
}

/** Effort / time / cost, the same three axes Combine filters on. */
@Composable
private fun FilterChips(
    selected: ProjectFilter,
    onSelect: (ProjectFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        items(ProjectFilter.entries, key = { it.name }) { entry ->
            UChip(
                label = stringResource(entry.labelRes),
                selected = entry == selected,
                onClick = { onSelect(entry) },
            )
        }
    }
}

/** Collections are a short row, not a tall tile — icon, label, count, no chevron. */
@Composable
private fun CollectionTile(
    label: String,
    count: String,
    icon: Int,
    colorIndex: Int,
    onClick: () -> Unit,
) {
    val colors = UwyhTheme.colors
    val accent = colors.accentFor(colorIndex)

    UCard(
        modifier = Modifier.heightIn(min = 80.dp),
        background = colors.containerFor(colorIndex),
        border = colors.outlineStrong.copy(alpha = 0.10f),
        shape = Radius.r16,
        contentPadding = Spacing.s12,
        onClick = onClick,
    ) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 14.dp)
                    .size(64.dp)
                    .alpha(0.24f)
                    .decorative(),
            )

            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(Radius.r12)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = onAccentInk(),
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = UwyhTheme.type.titleXS,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = count,
                        style = UwyhTheme.type.labelXS,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

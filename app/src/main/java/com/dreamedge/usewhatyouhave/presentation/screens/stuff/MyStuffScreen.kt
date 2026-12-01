package com.dreamedge.usewhatyouhave.presentation.screens.stuff

import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UChip
import com.dreamedge.usewhatyouhave.presentation.components.UEmptyState
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UItemTile
import com.dreamedge.usewhatyouhave.presentation.components.UQuantityStepper
import com.dreamedge.usewhatyouhave.presentation.components.USearchField
import com.dreamedge.usewhatyouhave.presentation.components.USecondaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USheet
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.androidx.compose.koinViewModel

/**
 * Adaptive grid, never a hardcoded column count (DESIGN PRD §3.5), so it goes 2-up on a
 * phone and 4-up on a tablet without a breakpoint check.
 */
@Composable
fun MyStuffScreen(
    contentPadding: PaddingValues,
    onAddItem: () -> Unit,
    onScan: () -> Unit,
    onCombineSelected: (List<String>) -> Unit,
    viewModel: MyStuffViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Which tile's sheet is open. Held here, not in the ViewModel: it is view state, and it
    // must survive rotation but not outlive the screen.
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = state.items.firstOrNull { it.id == editingId }
    val kinds by viewModel.kindOptions.collectAsStateWithLifecycle()

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    // Which tile's kebab is open. Null is none.
    var menuId by rememberSaveable { mutableStateOf<String?>(null) }
    val menuItem = state.items.firstOrNull { it.id == menuId }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = Dimens.itemTileMinWidth),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
            verticalArrangement = Arrangement.spacedBy(Spacing.s12),
            modifier = Modifier.padding(horizontal = Spacing.s20),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    StuffHeader(
                        selectionCount = state.selectedIds.size,
                        selectionMode = state.selectionMode,
                        searchOpen = searchOpen,
                        filtered = state.filter != CategoryFilter.ALL ||
                            state.sort != ItemSort.RECENT,
                        onToggleSearch = {
                            searchOpen = !searchOpen
                            // Closing the field has to clear what was in it, or the grid
                            // stays filtered by a query with nothing on screen saying so.
                            if (!searchOpen) viewModel.onEvent(MyStuffEvent.SetQuery(""))
                        },
                        onOpenFilters = { filtersOpen = true },
                        onScan = onScan,
                        onExitSelection = { viewModel.onEvent(MyStuffEvent.ExitSelection) },
                        onDeleteSelected = { viewModel.onEvent(MyStuffEvent.DeleteSelected) },
                        onCombineSelected = { onCombineSelected(state.selectedIds.toList()) },
                    )
                    Spacer(Modifier.height(Spacing.s12))
                }
            }

            if (searchOpen) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    USearchField(
                        value = state.query,
                        onValueChange = { viewModel.onEvent(MyStuffEvent.SetQuery(it)) },
                        placeholder = stringResource(R.string.combine_search),
                        modifier = Modifier.padding(bottom = Spacing.s12),
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    items(CategoryFilter.entries, key = { it.name }) { entry ->
                        UChip(
                            label = stringResource(entry.labelRes),
                            selected = state.filter == entry,
                            onClick = { viewModel.onEvent(MyStuffEvent.SetFilter(entry)) },
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                StuffStats(
                    total = state.totalItems,
                    categories = state.categoryCount,
                    projects = state.projectCount,
                    waste = state.wasteLabel,
                    modifier = Modifier.padding(vertical = Spacing.s12),
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.stuff_your_items),
                        style = UwyhTheme.type.titleM,
                        color = UwyhTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // The button cycles through the sorts and shows the active one. Without
                    // this label "Recently added" just looks like a caption, not a control.
                    Text(
                        text = stringResource(R.string.stuff_sort_by),
                        style = UwyhTheme.type.labelS,
                        color = UwyhTheme.colors.textTertiary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(Spacing.s4))
                    UTextButton(
                        text = stringResource(state.sort.labelRes),
                        onClick = { viewModel.onEvent(MyStuffEvent.CycleSort) },
                    )
                }
            }

            if (state.isEmpty) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    UEmptyState(
                        title = stringResource(R.string.stuff_empty_title),
                        body = stringResource(R.string.stuff_empty_body),
                        ctaLabel = stringResource(R.string.stuff_add_item),
                        onCta = onAddItem,
                        modifier = Modifier.padding(top = Spacing.s32),
                    )
                }
            } else {
                items(state.items, key = { it.id }) { item ->
                    UItemTile(
                        name = item.name,
                        icon = UwyhIcons.forItem(item.iconKey),
                        accent = UwyhTheme.colors.accentFor(item.colorIndex),
                        container = UwyhTheme.colors.containerFor(item.colorIndex),
                        quantity = item.quantity,
                        photoUri = item.photoUri,
                        needsKind = item.needsKind,
                        categoryLabel = stringResource(item.categoryLabelRes),
                        // No kebab while picking: in selection mode every tap on a tile has
                        // to mean "tick this one", and a second target that means something
                        // else is exactly how you tick the wrong thing.
                        onMenu = if (state.selectionMode) null else { { menuId = item.id } },
                        selected = item.id in state.selectedIds,
                        onClick = {
                            // In selection mode a tap ticks the tile; outside it, a tap
                            // opens the item. Before this, a tap outside selection mode
                            // did nothing at all and quantity could never be changed.
                            if (state.selectionMode) {
                                viewModel.onEvent(MyStuffEvent.Tap(item.id))
                            } else {
                                editingId = item.id
                            }
                        },
                        onLongClick = { viewModel.onEvent(MyStuffEvent.LongPress(item.id)) },
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    AddMoreCard(
                        onClick = onAddItem,
                        modifier = Modifier.padding(top = Spacing.s8),
                    )
                }
            }
        }

        // FAB sits above the bottom bar, not on top of it.
        UIconButton(
            icon = painterResource(UwyhIcons.Plus),
            contentDescription = stringResource(R.string.stuff_add_item),
            onClick = onAddItem,
            tint = MaterialTheme.colorScheme.onPrimary,
            background = MaterialTheme.colorScheme.primary,
            size = Dimens.fabSize,
            iconSize = 26.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = Spacing.s20,
                    bottom = contentPadding.calculateBottomPadding() - Spacing.s24,
                ),
        )
    }

    if (editing != null) {
        ItemSheet(
            item = editing,
            kinds = kinds,
            onDismiss = { editingId = null },
            onQuantityChange = { delta ->
                viewModel.onEvent(MyStuffEvent.ChangeQuantity(editing.id, delta))
            },
            onKindChange = { kind ->
                viewModel.onEvent(MyStuffEvent.SetKind(editing.id, kind))
            },
            onRemove = {
                // Quantity 0 is how this app removes: catalogue rows stay so they can be
                // re-added from the list, user-made rows are dropped by the repository.
                viewModel.onEvent(MyStuffEvent.ChangeQuantity(editing.id, -editing.quantity))
                editingId = null
            },
        )
    }

    if (menuItem != null) {
        ItemMenuSheet(
            item = menuItem,
            onDismiss = { menuId = null },
            onEdit = {
                editingId = menuItem.id
                menuId = null
            },
            onCombine = {
                onCombineSelected(listOf(menuItem.id))
                menuId = null
            },
            onRemove = {
                viewModel.onEvent(MyStuffEvent.ChangeQuantity(menuItem.id, -menuItem.quantity))
                menuId = null
            },
        )
    }

    if (filtersOpen) {
        FilterSheet(
            sort = state.sort,
            filter = state.filter,
            onDismiss = { filtersOpen = false },
            onSort = { viewModel.onEvent(MyStuffEvent.SetSort(it)) },
            onFilter = { viewModel.onEvent(MyStuffEvent.SetFilter(it)) },
            onClear = {
                viewModel.onEvent(MyStuffEvent.SetSort(ItemSort.RECENT))
                viewModel.onEvent(MyStuffEvent.SetFilter(CategoryFilter.ALL))
            },
        )
    }
}

/**
 * The tile kebab. A sheet rather than a dropdown: the tiles are two to a row on a phone, so
 * a menu anchored to one would open over its neighbour and be read as belonging to it.
 */
@Composable
private fun ItemMenuSheet(
    item: ItemUi,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onCombine: () -> Unit,
    onRemove: () -> Unit,
) {
    USheet(onDismiss = onDismiss, title = item.name) {
        MenuRow(
            icon = UwyhIcons.Pencil,
            label = stringResource(R.string.action_edit),
            onClick = onEdit,
        )
        MenuRow(
            icon = UwyhIcons.Sparkle,
            label = stringResource(R.string.combine_cta),
            onClick = onCombine,
        )
        MenuRow(
            icon = UwyhIcons.Trash,
            label = stringResource(R.string.action_remove),
            onClick = onRemove,
            tint = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun MenuRow(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    tint: Color = UwyhTheme.colors.textPrimary,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.minTouchTarget)
            .clip(Radius.r12)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(Spacing.s12))
        Text(
            text = label,
            style = UwyhTheme.type.bodyM,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Sort and category, behind the funnel in the header.
 *
 * Sort was a cycle-on-tap label before this: three states behind one control, with no way
 * to see the other two or to know which you were on until it changed under you.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    sort: ItemSort,
    filter: CategoryFilter,
    onDismiss: () -> Unit,
    onSort: (ItemSort) -> Unit,
    onFilter: (CategoryFilter) -> Unit,
    onClear: () -> Unit,
) {
    USheet(onDismiss = onDismiss, title = stringResource(R.string.action_filter)) {
        Text(
            text = stringResource(R.string.stuff_sort_by),
            style = UwyhTheme.type.label,
            color = UwyhTheme.colors.textSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.height(Spacing.s8))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
            items(ItemSort.entries, key = { it.name }) { entry ->
                UChip(
                    label = stringResource(entry.labelRes),
                    selected = sort == entry,
                    onClick = { onSort(entry) },
                )
            }
        }

        Spacer(Modifier.height(Spacing.s20))
        Text(
            text = stringResource(R.string.stuff_stat_categories),
            style = UwyhTheme.type.label,
            color = UwyhTheme.colors.textSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.height(Spacing.s8))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            CategoryFilter.entries.forEach { entry ->
                UChip(
                    label = stringResource(entry.labelRes),
                    selected = filter == entry,
                    onClick = { onFilter(entry) },
                )
            }
        }

        Spacer(Modifier.height(Spacing.s20))
        USecondaryButton(text = stringResource(R.string.combine_reset), onClick = onClear)
    }
}

/**
 * One item, opened by tapping its tile: change how many you have, or take it off the list.
 * This is the "U" and "D" of the item CRUD the CODE PRD asks of this screen — before it,
 * a quantity could only be set once, at the moment the item was added.
 */
@Composable
private fun ItemSheet(
    item: ItemUi,
    kinds: ImmutableList<ItemUi>,
    onDismiss: () -> Unit,
    onQuantityChange: (Int) -> Unit,
    onKindChange: (String?) -> Unit,
    onRemove: () -> Unit,
) {
    USheet(onDismiss = onDismiss, title = item.name) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(UwyhTheme.colors.containerFor(item.colorIndex)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(UwyhIcons.forItem(item.iconKey)),
                    contentDescription = null,
                    tint = UwyhTheme.colors.accentFor(item.colorIndex),
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(Spacing.s12))
            Text(
                text = stringResource(R.string.add_quantity),
                style = UwyhTheme.type.label,
                color = UwyhTheme.colors.textSecondary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            UQuantityStepper(
                value = item.quantity,
                // The stepper reports an absolute value; the repository takes a delta, so
                // the difference is what travels.
                onChange = { next -> onQuantityChange(next - item.quantity) },
                min = 1,
            )
        }

        // Only for things the user named. A catalogue item already is what it is.
        //
        // Every bundled project asks for catalogue slugs, so an item with a `usr_` id sits
        // in no project's requirements: "old dress" is stock the engine can see and never
        // use, and combining it comes back empty every time. Answering this is what turns
        // it into something that makes t-shirt projects — still under the user's own name.
        if (item.isCustom) {
            Spacer(Modifier.height(Spacing.s16))
            KindPicker(
                kinds = kinds,
                selectedId = item.kindOf,
                onSelect = onKindChange,
            )
        }

        Spacer(Modifier.height(Spacing.s16))
        USecondaryButton(
            text = stringResource(R.string.action_remove),
            onClick = onRemove,
            leadingIcon = painterResource(UwyhIcons.Trash),
        )
    }
}

/**
 * Sits under the grid. The catalogue only helps as far as the shelf is filled in, so the
 * end of the list is exactly where saying so is useful.
 */
@Composable
private fun AddMoreCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    UCard(modifier = modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stuff_add_more),
                    style = UwyhTheme.type.titleS,
                    color = UwyhTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.stuff_add_more_body),
                    style = UwyhTheme.type.bodyS,
                    color = UwyhTheme.colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Deliberately a chevron and not a second primary "+" button. The floating
            // action button sits a hundred dp away doing exactly this job, and with a short
            // list the two circles land almost on top of each other and read as a rendering
            // fault. The whole card is the tap target.
            Spacer(Modifier.width(Spacing.s12))
            Icon(
                painter = painterResource(UwyhIcons.ChevronRight),
                contentDescription = null,
                tint = UwyhTheme.colors.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun StuffHeader(
    selectionCount: Int,
    selectionMode: Boolean,
    searchOpen: Boolean,
    filtered: Boolean,
    onToggleSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    onScan: () -> Unit,
    onExitSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onCombineSelected: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            UIconButton(
                icon = painterResource(UwyhIcons.Close),
                contentDescription = stringResource(R.string.action_close),
                onClick = onExitSelection,
                tint = UwyhTheme.colors.textPrimary,
            )
            Text(
                text = "$selectionCount",
                style = UwyhTheme.type.titleL,
                color = UwyhTheme.colors.textPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = Spacing.s8),
                maxLines = 1,
            )
            UIconButton(
                icon = painterResource(UwyhIcons.Sparkle),
                contentDescription = stringResource(R.string.combine_cta),
                onClick = onCombineSelected,
                tint = MaterialTheme.colorScheme.primary,
            )
            UIconButton(
                icon = painterResource(UwyhIcons.Trash),
                contentDescription = stringResource(R.string.action_delete),
                onClick = onDeleteSelected,
                tint = MaterialTheme.colorScheme.error,
            )
        } else {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.stuff_title),
                    style = UwyhTheme.type.displayM,
                    color = UwyhTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.stuff_subtitle),
                    style = UwyhTheme.type.bodyS,
                    color = UwyhTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // CODE PRD §6.4: with no camera at all the entry point is hidden rather than
            // opening a screen whose only outcome is an apology. Everything the scanner
            // does is still reachable by adding an item by name.
            // Search and filter sit beside scan, as in the design. Search is a toggle
            // rather than a field that is always there: on a screen whose whole job is
            // showing you your things, a permanent search box takes a card's worth of
            // height from the thing you came to look at.
            UIconButton(
                icon = painterResource(UwyhIcons.Search),
                contentDescription = stringResource(R.string.action_search),
                onClick = onToggleSearch,
                tint = if (searchOpen) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    UwyhTheme.colors.textPrimary
                },
                background = if (searchOpen) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                size = 40.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(Spacing.s8))
            // Tinted while a filter is on, so a screen showing four of your forty things
            // says why rather than looking like it lost the rest.
            UIconButton(
                icon = painterResource(UwyhIcons.Funnel),
                contentDescription = stringResource(R.string.action_filter),
                onClick = onOpenFilters,
                tint = if (filtered) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    UwyhTheme.colors.textPrimary
                },
                background = if (filtered) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                size = 40.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(Spacing.s8))

            val context = LocalContext.current
            val hasCamera = remember(context) {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
            }
            if (hasCamera) {
                UIconButton(
                    icon = painterResource(UwyhIcons.ScanFrame),
                    contentDescription = stringResource(R.string.action_scan),
                    onClick = onScan,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    background = MaterialTheme.colorScheme.primary,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
            }
        }
    }
}

@Composable
private fun StuffStats(
    total: Int,
    categories: Int,
    projects: Int,
    waste: String,
    modifier: Modifier = Modifier,
) {
    UCard(modifier = modifier, contentPadding = Spacing.s12) {
        // Four cells, as the design's captions imply — "Projects / you can make" had a
        // string and no cell to live in. IntrinsicSize.Max keeps them level once the
        // two-word sub-captions start wrapping at a large font scale.
        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatCell(
                value = total.toString(),
                label = stringResource(R.string.stuff_stat_items),
                sub = stringResource(R.string.stuff_stat_items_sub),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            Divider()
            StatCell(
                value = categories.toString(),
                label = stringResource(R.string.stuff_stat_categories),
                sub = stringResource(R.string.stuff_stat_categories_sub),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            Divider()
            StatCell(
                value = projects.toString(),
                label = stringResource(R.string.stuff_stat_projects),
                sub = stringResource(R.string.stuff_stat_projects_sub),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            Divider()
            StatCell(
                value = waste,
                label = stringResource(R.string.stuff_stat_waste),
                sub = stringResource(R.string.stuff_stat_waste_sub),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun StatCell(
    value: String,
    label: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = UwyhTheme.type.titleM,
            color = UwyhTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = UwyhTheme.type.labelS,
            color = UwyhTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = sub,
            style = UwyhTheme.type.labelXS,
            color = UwyhTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
            // Two lines in every cell, so one wrapping caption cannot make the row ragged.
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .size(width = 1.dp, height = 32.dp)
            .background(MaterialTheme.colorScheme.outline)
            .decorative(),
    )
}

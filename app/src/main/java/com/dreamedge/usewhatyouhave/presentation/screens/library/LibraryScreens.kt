package com.dreamedge.usewhatyouhave.presentation.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UDialog
import com.dreamedge.usewhatyouhave.presentation.components.UEmptyState
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UProgressBar
import com.dreamedge.usewhatyouhave.presentation.components.UProjectCard
import com.dreamedge.usewhatyouhave.presentation.components.UTopBar
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import com.dreamedge.usewhatyouhave.presentation.components.projectMeta

@Composable
fun CreationsScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    viewModel: LibraryViewModel,
) {
    val state by viewModel.creations.collectAsStateWithLifecycle()
    var showCompleted by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CreationRowUi?>(null) }
    val rows = if (showCompleted) state.completed else state.inProgress

    pendingDelete?.let { row ->
        UDialog(
            title = stringResource(R.string.creations_delete_title),
            body = stringResource(R.string.creations_delete_body, row.title),
            confirmLabel = stringResource(R.string.dialog_keep_everything),
            onConfirm = { pendingDelete = null },
            dismissLabel = stringResource(R.string.creations_delete),
            onDismiss = {
                pendingDelete = null
                viewModel.deleteCreation(row.id)
            },
            icon = UwyhIcons.Trash,
            destructive = true,
        )
    }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.s12),
        modifier = Modifier.padding(horizontal = Spacing.s20),
    ) {
        item("bar") {
            UTopBar(
                title = stringResource(R.string.creations_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
            )
        }

        item("tabs") {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                LibraryTab(
                    label = stringResource(R.string.creations_in_progress),
                    selected = !showCompleted,
                    onClick = { showCompleted = false },
                    modifier = Modifier.weight(1f),
                )
                LibraryTab(
                    label = stringResource(R.string.creations_completed),
                    selected = showCompleted,
                    onClick = { showCompleted = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (rows.isEmpty()) {
            item("empty") {
                UEmptyState(
                    title = stringResource(R.string.creations_empty_title),
                    body = stringResource(R.string.creations_empty_body),
                    modifier = Modifier.padding(top = Spacing.s32),
                )
            }
        } else {
            items(rows, key = { it.id }) { row ->
                UCard(onClick = { onProject(row.projectId) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(Radius.r14)
                                .background(UwyhTheme.colors.containerFor(row.colorIndex)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (row.done) UwyhIcons.Check else UwyhIcons.Wand
                                ),
                                contentDescription = null,
                                tint = UwyhTheme.colors.accentFor(row.colorIndex),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.size(Spacing.s12))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = row.title,
                                style = UwyhTheme.type.titleS,
                                color = UwyhTheme.colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = row.progressLabel,
                                style = UwyhTheme.type.labelS,
                                color = UwyhTheme.colors.textTertiary,
                                maxLines = 1,
                            )
                        }
                        // A creation is user data (CODE PRD §10), so it has to be
                        // removable from where it is listed — the repository could always
                        // delete one, nothing ever asked it to.
                        UIconButton(
                            icon = painterResource(UwyhIcons.Trash),
                            contentDescription = stringResource(R.string.creations_delete),
                            onClick = { pendingDelete = row },
                            tint = UwyhTheme.colors.textTertiary,
                            size = 36.dp,
                            iconSize = 18.dp,
                        )
                    }
                    Spacer(Modifier.height(Spacing.s8))
                    UProgressBar(
                        progress = row.progress,
                        fill = if (row.done) {
                            androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.tertiary)
                        } else {
                            UwyhTheme.gradients.progress
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    viewModel: LibraryViewModel,
) {
    val state by viewModel.favorites.collectAsStateWithLifecycle()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalArrangement = Arrangement.spacedBy(Spacing.s12),
        modifier = Modifier.padding(horizontal = Spacing.s20),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            UTopBar(
                title = stringResource(R.string.favorites_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
            )
        }

        if (state.items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                UEmptyState(
                    title = stringResource(R.string.favorites_empty_title),
                    body = stringResource(R.string.favorites_empty_body),
                    modifier = Modifier.padding(top = Spacing.s32),
                )
            }
        } else {
            items(state.items, key = { it.id }) { card ->
                UProjectCard(
                    title = card.title,
                    meta = projectMeta(card.minutes, card.difficultyRes),
                    accent = UwyhTheme.colors.accentFor(card.colorIndex),
                    container = UwyhTheme.colors.containerFor(card.colorIndex),
                    photo = card.photoRes,
                    isFavorite = true,
                    onFavoriteToggle = { viewModel.toggleFavorite(card.id) },
                    onClick = { onProject(card.id) },
                )
            }
        }
    }
}

@Composable
private fun LibraryTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(Radius.r12)
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s12),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = UwyhTheme.type.titleS,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                UwyhTheme.colors.textTertiary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s6))
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                ),
        )
    }
}

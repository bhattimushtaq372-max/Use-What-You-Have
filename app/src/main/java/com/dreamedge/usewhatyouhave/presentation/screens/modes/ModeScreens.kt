package com.dreamedge.usewhatyouhave.presentation.screens.modes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.rememberAsyncImagePainter
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.domain.model.Scenario
import com.dreamedge.usewhatyouhave.presentation.components.BlobShape
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UChip
import com.dreamedge.usewhatyouhave.presentation.components.UEmptyState
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UItemTile
import com.dreamedge.usewhatyouhave.presentation.components.FlatProjectArt
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USecondaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UProgressBar
import com.dreamedge.usewhatyouhave.presentation.components.UProjectCard
import com.dreamedge.usewhatyouhave.presentation.components.URibbon
import com.dreamedge.usewhatyouhave.presentation.components.USectionHeader
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.UTopBar
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import com.dreamedge.usewhatyouhave.presentation.components.projectMeta
import com.dreamedge.usewhatyouhave.presentation.components.UDialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Surprise Me — full-bleed warm gradient, one reveal card, reproducible shuffle. */
@Composable
fun SurpriseScreen(
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    viewModel: ModesViewModel,
) {
    val state by viewModel.surprise.collectAsStateWithLifecycle()
    var showHowDialog by rememberSaveable { mutableStateOf(false) }

    if (showHowDialog) {
        UDialog(
            title = stringResource(R.string.dialog_how_title),
            body = stringResource(R.string.dialog_how_body),
            confirmLabel = stringResource(R.string.dialog_got_it),
            onConfirm = { showHowDialog = false },
            onDismiss = { showHowDialog = false },
            icon = UwyhIcons.Info,
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(UwyhTheme.gradients.surprise),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = Spacing.s20),
            verticalArrangement = Arrangement.spacedBy(Spacing.s16),
        ) {
            item("bar") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UIconButton(
                        icon = painterResource(UwyhIcons.ChevronLeft),
                        contentDescription = stringResource(R.string.action_back),
                        onClick = onBack,
                        tint = Color.White,
                        background = Color.White.copy(alpha = 0.18f),
                    )
                    Spacer(Modifier.size(Spacing.s8))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.surprise_title),
                            style = UwyhTheme.type.titleL,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.surprise_subtitle),
                            style = UwyhTheme.type.bodyS,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // "How it works". The explanation was written and translated into all
                    // thirty locales and had no way in — `dialog_how_title`, `dialog_how_body`
                    // and this button's own label all sat unreferenced. It answers the one
                    // question this screen invites: on what basis did it pick that?
                    UIconButton(
                        icon = painterResource(UwyhIcons.Info),
                        contentDescription = stringResource(R.string.surprise_how),
                        onClick = { showHowDialog = true },
                        tint = Color.White,
                        background = Color.White.copy(alpha = 0.18f),
                    )
                }
            }

            val project = state.project
            if (project == null) {
                item("empty") {
                    UEmptyState(
                        title = stringResource(R.string.empty_no_projects_title),
                        body = stringResource(R.string.empty_no_projects_body),
                        modifier = Modifier.padding(top = Spacing.s32),
                    )
                }
            } else {
                item("card") {
                    UCard(shape = Radius.r22, contentPadding = Spacing.s16) {
                        URibbon(text = stringResource(R.string.surprise_great_match))
                        Spacer(Modifier.height(Spacing.s12))
                        // Was a single hardcoded photograph, so "Shuffle again" changed
                        // every word on the card and left the picture sitting there — it
                        // read as if the shuffle had not worked. Now it follows the
                        // project, and matches what the same project shows on its card and
                        // in its guide.
                        FlatProjectArt(
                            accent = UwyhTheme.colors.accentFor(project.colorIndex),
                            container = UwyhTheme.colors.containerFor(project.colorIndex),
                            photo = project.photoRes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 11f)
                                .clip(Radius.r14),
                        )
                        Spacer(Modifier.height(Spacing.s12))
                        Text(
                            text = project.title,
                            style = UwyhTheme.type.titleL,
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
                        Spacer(Modifier.height(Spacing.s12))
                        Text(
                            text = stringResource(R.string.surprise_saves, project.savedLabel),
                            style = UwyhTheme.type.label,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                        )

                        if (state.needed.isNotEmpty()) {
                            Spacer(Modifier.height(Spacing.s16))
                            Text(
                                text = stringResource(R.string.surprise_needs),
                                style = UwyhTheme.type.label,
                                color = UwyhTheme.colors.textSecondary,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(Spacing.s8))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                                items(state.needed, key = { it.id }) { item ->
                                    UChip(label = item.name, selected = true)
                                }
                            }
                        }
                    }
                }

                item("actions") {
                    Column {
                        UPrimaryButton(
                            text = stringResource(R.string.surprise_shuffle),
                            onClick = viewModel::shuffle,
                            brush = UwyhTheme.gradients.shuffle,
                        )
                        Spacer(Modifier.height(Spacing.s8))
                        UTextButton(
                            text = stringResource(R.string.surprise_open),
                            onClick = { onProject(project.id) },
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(Spacing.s24))
                    }
                }
            }
        }
    }
}

/** Zero Buy Mode — the scenario predicate, applied and listed, plus the switch that
 *  makes it stick across the rest of the app. */
@Composable
fun ZeroBuyScreen(
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    viewModel: ModesViewModel,
) {
    val state by viewModel.scenarioIdeas.collectAsStateWithLifecycle()
    val enabled by viewModel.zeroBuyEnabled.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.setScenario(Scenario.ZERO_BUY) }

    ScenarioList(
        title = stringResource(R.string.zero_buy_title),
        subtitle = stringResource(R.string.zero_buy_subtitle),
        footer = stringResource(R.string.zero_buy_avoided, state.avoidedCount),
        ideas = state.ideas,
        onBack = onBack,
        onProject = onProject,
        header = {
            ZeroBuyToggle(
                enabled = enabled,
                onChange = viewModel::setZeroBuyEnabled,
            )
        },
    )
}

/**
 * The switch that turns the browse list into a mode. Its subtitle states the consequence
 * outright — a filter the user cannot see applied is a filter they will read as missing
 * results.
 */
@Composable
private fun ZeroBuyToggle(enabled: Boolean, onChange: (Boolean) -> Unit) {
    UCard(
        shape = Radius.r20,
        background = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.zero_buy_title),
                    style = UwyhTheme.type.titleS,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        UwyhTheme.colors.textPrimary
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        if (enabled) R.string.zero_buy_toggle_on else R.string.zero_buy_toggle_off
                    ),
                    style = UwyhTheme.type.bodyS,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    } else {
                        UwyhTheme.colors.textSecondary
                    },
                )
            }
            Switch(checked = enabled, onCheckedChange = onChange)
        }
    }
}

/** One Object, Many Lives — pick one thing, see every idea that uses it. */
@Composable
fun OneObjectScreen(
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    viewModel: ModesViewModel,
) {
    val state by viewModel.oneObject.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20),
        verticalArrangement = Arrangement.spacedBy(Spacing.s16),
    ) {
        item("bar") {
            UTopBar(
                title = stringResource(R.string.oneobject_title),
                subtitle = stringResource(R.string.oneobject_subtitle),
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
            )
        }

        item("hero") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(104.dp)
                        .clip(BlobShape)
                        .background(UwyhTheme.colors.containerFor(state.colorIndex)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(UwyhIcons.forItem(state.itemIconKey)),
                        contentDescription = null,
                        tint = UwyhTheme.colors.accentFor(state.colorIndex),
                        modifier = Modifier.size(48.dp),
                    )
                }
                Spacer(Modifier.size(Spacing.s16))
                Column(Modifier.weight(1f)) {
                    // The screen shows one item large and a row of chips below, and nothing
                    // said which was which — the eyebrow that answers it was translated into
                    // every locale and never placed.
                    Text(
                        text = stringResource(R.string.oneobject_selected),
                        style = UwyhTheme.type.eyebrow,
                        color = UwyhTheme.colors.textTertiary,
                        maxLines = 1,
                    )
                    Text(
                        text = state.itemName,
                        style = UwyhTheme.type.titleL,
                        color = UwyhTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.oneobject_lives, state.ideas.size),
                        style = UwyhTheme.type.bodyS,
                        color = UwyhTheme.colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        item("picker") {
            Column {
                Text(
                    text = stringResource(R.string.oneobject_pick),
                    style = UwyhTheme.type.label,
                    color = UwyhTheme.colors.textSecondary,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.oneobject_pick_body),
                    style = UwyhTheme.type.bodyS,
                    color = UwyhTheme.colors.textTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s8))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    items(state.ownedItems, key = { it.id }) { item ->
                        UChip(
                            label = item.name,
                            selected = item.iconKey == state.itemIconKey &&
                                item.name == state.itemName,
                            onClick = { viewModel.setOneObject(item.id) },
                        )
                    }
                }
            }
        }

        if (state.ideas.isEmpty()) {
            item("empty") {
                UEmptyState(
                    title = stringResource(R.string.empty_no_projects_title),
                    body = stringResource(R.string.empty_no_projects_body),
                    modifier = Modifier.padding(top = Spacing.s24),
                )
            }
        } else {
            items(state.ideas, key = { it.id }) { idea ->
                UProjectCard(
                    title = idea.title,
                    meta = projectMeta(idea.minutes, idea.difficultyRes),
                    accent = UwyhTheme.colors.accentFor(idea.colorIndex),
                    container = UwyhTheme.colors.containerFor(idea.colorIndex),
                    photo = idea.photoRes,
                    footnote = stillNeededLabel(idea.missingNames),
                    onClick = { onProject(idea.id) },
                )
            }
        }
    }
}

/**
 * "You have everything" or "Also needs: garden twine, a jar".
 *
 * These lists answer "what can this one thing become", and until now they answered only
 * half of it: ten ideas, no word on which were within reach. The shortfall is the more
 * useful half — it is a shopping list of things to look for around the house.
 */
@Composable
private fun stillNeededLabel(missing: List<String>): String = if (missing.isEmpty()) {
    stringResource(R.string.project_you_have_all)
} else {
    stringResource(R.string.project_also_needs, missing.joinToString(", "))
}

/** What If — two chips, a dice reroll, and a feasibility meter that is the engine score. */
@Composable
fun WhatIfScreen(
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    viewModel: ModesViewModel,
) {
    val state by viewModel.whatIf.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20),
        verticalArrangement = Arrangement.spacedBy(Spacing.s16),
    ) {
        item("bar") {
            UTopBar(
                title = stringResource(R.string.whatif_title),
                subtitle = stringResource(R.string.whatif_subtitle),
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
            )
        }

        item("prompt") {
            UCard(background = UwyhTheme.colors.primaryTint2, border = null, shape = Radius.r18) {
                Text(
                    text = stringResource(R.string.whatif_prompt_lead),
                    style = UwyhTheme.type.bodyM,
                    color = UwyhTheme.colors.textSecondary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(Spacing.s8))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                ) {
                    UChip(label = state.itemA?.name.orEmpty(), selected = true)
                    Text(
                        text = stringResource(R.string.whatif_prompt_and),
                        style = UwyhTheme.type.bodyM,
                        color = UwyhTheme.colors.textSecondary,
                        maxLines = 1,
                    )
                    UChip(label = state.itemB?.name.orEmpty(), selected = true)
                }
                Spacer(Modifier.height(Spacing.s12))
                UPrimaryButton(
                    text = stringResource(R.string.whatif_lets_see),
                    onClick = viewModel::rerollWhatIf,
                    leadingIcon = painterResource(UwyhIcons.Dice),
                )
            }
        }

        // The screen's question is "what if I combine these two", and until now the only
        // way to answer it was the dice — reroll until the pair you had in mind came up.
        // The items are the user's, so choosing them should be too.
        if (state.ownedItems.isNotEmpty()) {
            item("pick") {
                Column {
                    Text(
                        text = stringResource(R.string.whatif_your_items),
                        style = UwyhTheme.type.titleXS,
                        color = UwyhTheme.colors.textSecondary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                        state.ownedItems.forEach { item ->
                            UChip(
                                label = item.name,
                                selected = item.id == state.itemA?.id || item.id == state.itemB?.id,
                                onClick = { viewModel.chooseWhatIfItem(item.id) },
                            )
                        }
                    }
                }
            }
        }

        // "Try different scenarios" — the heading has been in strings.xml since the first
        // build with nothing under it. These are the engine's own scenario predicates.
        item("lenses") {
            Column {
                Text(
                    text = stringResource(R.string.whatif_scenarios),
                    style = UwyhTheme.type.titleXS,
                    color = UwyhTheme.colors.textSecondary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(Spacing.s8))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                    WhatIfLens.entries.forEach { lens ->
                        UChip(
                            label = stringResource(lens.labelRes),
                            selected = state.lens == lens,
                            onClick = { viewModel.setWhatIfLens(lens) },
                        )
                    }
                }
            }
        }

        state.idea?.let { idea ->
            item("wild") {
                UCard(contentPadding = 0.dp, onClick = { onProject(idea.id) }) {
                    Box {
                        // Same fix as Surprise Me: the picture follows the idea, so trying
                        // a different pair actually looks like a different idea.
                        FlatProjectArt(
                            accent = UwyhTheme.colors.accentFor(idea.colorIndex),
                            container = UwyhTheme.colors.containerFor(idea.colorIndex),
                            photo = idea.photoRes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(Dimens.projectCardImageRatio),
                        )
                        Box(
                            Modifier
                                .align(Alignment.TopStart)
                                .clip(Radius.ribbon)
                                .background(MaterialTheme.colorScheme.error)
                                .padding(horizontal = Spacing.s12, vertical = Spacing.s6),
                        ) {
                            Text(
                                text = stringResource(R.string.whatif_wild),
                                style = UwyhTheme.type.labelS,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                    Column(Modifier.padding(Spacing.s16)) {
                        Text(
                            text = idea.title,
                            style = UwyhTheme.type.titleS,
                            color = UwyhTheme.colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(Spacing.s12))
                        Text(
                            text = "${stringResource(R.string.whatif_feasibility)} · ${state.feasibilityLabel}",
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textTertiary,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(Spacing.s6))
                        UProgressBar(progress = state.feasibility, height = 8.dp)
                    }
                }
            }
        }

        if (state.ideas.isNotEmpty()) {
            item("more-header") {
                USectionHeader(title = stringResource(R.string.whatif_ideas))
            }
            items(state.ideas, key = { it.id }) { idea ->
                UProjectCard(
                    title = idea.title,
                    meta = projectMeta(idea.minutes, idea.difficultyRes),
                    accent = UwyhTheme.colors.accentFor(idea.colorIndex),
                    container = UwyhTheme.colors.containerFor(idea.colorIndex),
                    photo = idea.photoRes,
                    onClick = { onProject(idea.id) },
                )
            }
        }
    }
}

/** Before You Throw It — pick the thing, get a verdict rather than a shrug. */
@Composable
fun BeforeYouThrowItScreen(
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    onPickPhoto: () -> Unit,
    viewModel: ModesViewModel,
) {
    val state by viewModel.throwIt.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20),
        verticalArrangement = Arrangement.spacedBy(Spacing.s16),
    ) {
        item("bar") {
            UTopBar(
                title = stringResource(R.string.throwit_title),
                subtitle = stringResource(R.string.throwit_pick_body),
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
            )
        }

        state.photoUri?.let { uri ->
            item("photo") {
                Column {
                    Image(
                        painter = rememberAsyncImagePainter(uri),
                        contentDescription = stringResource(R.string.cd_throwit_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(Radius.r18),
                    )
                    if (state.identifying || state.photoUnrecognised) {
                        Spacer(Modifier.height(Spacing.s8))
                        Text(
                            text = stringResource(
                                if (state.identifying) {
                                    R.string.throwit_photo_reading
                                } else {
                                    R.string.throwit_photo_unknown
                                }
                            ),
                            style = UwyhTheme.type.bodyS,
                            color = UwyhTheme.colors.textSecondary,
                        )
                    }
                }
            }
        }

        item("picker") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                items(state.ownedItems, key = { it.id }) { item ->
                    UChip(
                        label = item.name,
                        selected = state.selected?.id == item.id,
                        onClick = { viewModel.setThrowIt(item.id) },
                    )
                }
            }
        }

        // The gallery route existed only on Home's card, so anyone who arrived through
        // "Check an item" had no way to reach it without going back a screen.
        item("gallery") {
            USecondaryButton(
                text = stringResource(R.string.scan_pick_from_gallery),
                onClick = onPickPhoto,
                leadingIcon = painterResource(UwyhIcons.Image),
            )
        }

        // Until something is picked this screen had a top bar, a chip row and then nothing
        // at all — a blank page, which DESIGN PRD §6 does not allow for any state.
        if (state.selected == null && state.photoUri == null) {
            item("empty") {
                UEmptyState(
                    title = stringResource(R.string.throwit_empty_title),
                    body = stringResource(R.string.throwit_empty_body),
                    modifier = Modifier.padding(top = Spacing.s24),
                )
            }
        }

        if (state.selected != null) {
            item("verdict") {
                val keep = state.useCount > 0
                val onContainer = if (keep) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    UwyhTheme.colors.info
                }
                UCard(
                    shape = Radius.r20,
                    background = if (keep) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        UwyhTheme.colors.infoContainer
                    },
                    border = null,
                ) {
                    // A verdict, not a headline. At displayM the four words filled the card
                    // edge to edge and the whole thing read as an enormous button nobody
                    // could press — and with no ideas under it, as the entire screen.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(
                                if (keep) UwyhIcons.Sparkle else UwyhIcons.Recycle
                            ),
                            contentDescription = null,
                            tint = onContainer,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.size(Spacing.s8))
                        Text(
                            text = if (keep) {
                                pluralStringResource(
                                    R.plurals.throwit_dont,
                                    state.useCount,
                                    state.useCount,
                                )
                            } else {
                                stringResource(R.string.throwit_recycle)
                            },
                            style = UwyhTheme.type.titleM,
                            color = onContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // "Recycle it" was the end of the road: a coloured block and then a
                    // screenful of nothing, with no word on what to actually do. Saying so
                    // is the difference between a verdict and a shrug.
                    if (!keep) {
                        Spacer(Modifier.height(Spacing.s8))
                        Text(
                            text = stringResource(R.string.throwit_recycle_body),
                            style = UwyhTheme.type.bodyS,
                            color = onContainer,
                        )
                    }
                }
            }


            if (state.ideas.isNotEmpty()) {
                item("uses-header") {
                    USectionHeader(title = stringResource(R.string.throwit_uses))
                }
                items(state.ideas, key = { it.id }) { idea ->
                    UProjectCard(
                        title = idea.title,
                        meta = projectMeta(idea.minutes, idea.difficultyRes),
                        accent = UwyhTheme.colors.accentFor(idea.colorIndex),
                        container = UwyhTheme.colors.containerFor(idea.colorIndex),
                        photo = idea.photoRes,
                        footnote = stillNeededLabel(idea.missingNames),
                        onClick = { onProject(idea.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScenarioList(
    title: String,
    subtitle: String,
    footer: String,
    ideas: List<com.dreamedge.usewhatyouhave.presentation.screens.home.ProjectCardUi>,
    onBack: () -> Unit,
    onProject: (String) -> Unit,
    /** Sits between the top bar and the ribbon. Zero Buy puts its switch here. */
    header: (@Composable () -> Unit)? = null,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.s20),
        verticalArrangement = Arrangement.spacedBy(Spacing.s16),
    ) {
        item("bar") {
            UTopBar(
                title = title,
                subtitle = subtitle,
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
            )
        }
        if (header != null) {
            item("header") { header() }
        }
        item("footer") {
            URibbon(
                text = footer,
                container = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                icon = UwyhIcons.Flame,
            )
        }
        if (ideas.isEmpty()) {
            item("empty") {
                UEmptyState(
                    title = stringResource(R.string.empty_no_projects_title),
                    body = stringResource(R.string.empty_no_projects_body),
                    modifier = Modifier.padding(top = Spacing.s32),
                )
            }
        } else {
            items(ideas, key = { it.id }) { idea ->
                UProjectCard(
                    title = idea.title,
                    meta = projectMeta(idea.minutes, idea.difficultyRes),
                    accent = UwyhTheme.colors.accentFor(idea.colorIndex),
                    container = UwyhTheme.colors.containerFor(idea.colorIndex),
                    photo = idea.photoRes,
                    footnote = stringResource(R.string.combine_saves, idea.savedLabel),
                    onClick = { onProject(idea.id) },
                )
            }
        }
    }
}

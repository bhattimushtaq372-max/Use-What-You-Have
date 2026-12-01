package com.dreamedge.usewhatyouhave.presentation.screens.stuff

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.dreamedge.usewhatyouhave.presentation.components.itemCountLabel
import com.dreamedge.usewhatyouhave.presentation.components.UChip
import com.dreamedge.usewhatyouhave.presentation.components.USearchField
import com.dreamedge.usewhatyouhave.presentation.components.USecondaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USheet
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UQuantityStepper
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import androidx.compose.ui.text.input.ImeAction
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * The row that turns "not in the list" into an item.
 *
 * Reuses the search field the user is already typing into rather than adding a second name
 * field — the text is already there, and a sheet with two text inputs makes the user choose
 * between them before they know the difference.
 */
@Composable
private fun CreateItemRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(Radius.r12)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(Radius.r12)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(UwyhIcons.Plus),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.size(Spacing.s12))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                style = UwyhTheme.type.bodyM,
                color = UwyhTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.scan_add_by_name),
                style = UwyhTheme.type.labelS,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        if (selected) {
            Icon(
                painter = painterResource(UwyhIcons.Check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Adds from the bundled catalogue. The sheet applies `imePadding` so the sticky CTA rides
 * above the keyboard rather than being covered by it (DESIGN PRD §3.7).
 */
@Composable
fun AddItemSheet(
    onDismiss: () -> Unit,
    onAddPhoto: () -> Unit,
    onAdd: (id: String, quantity: Int) -> Unit,
    /** The typed name, when it is not in the catalogue at all, plus what it counts as. */
    onAddNew: (name: String, quantity: Int, kindOf: String?) -> Unit,
    viewModel: AddItemViewModel,
    photoAttached: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingNew by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var kindId by rememberSaveable { mutableStateOf<String?>(null) }

    // Editing the query after choosing "add this name" would otherwise leave the CTA
    // pointing at whatever was typed a moment ago.
    if (creatingNew && !state.canCreate) creatingNew = false

    /** A photo with no catalogue row behind it is a thing that still needs a name. */
    val namingPhoto = photoAttached && selectedId == null

    USheet(onDismiss = onDismiss, title = stringResource(R.string.add_title)) {
        USearchField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            placeholder = stringResource(R.string.add_search),
        )

        // Rooms, because that is how anyone actually looks for a thing: you do not think
        // "rigid plastic", you think "the bin in the kitchen". The material chips on My
        // Stuff answer the other question and both stay.
        Spacer(Modifier.height(Spacing.s12))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
            items(RoomFilter.entries, key = { it.name }) { entry ->
                UChip(
                    label = stringResource(entry.labelRes),
                    selected = state.room == entry.room,
                    onClick = { viewModel.setRoom(entry.room) },
                )
            }
        }
        Spacer(Modifier.height(Spacing.s12))

        LazyColumn(
            modifier = Modifier.heightIn(max = 280.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            // Sits above the matches, not below them: it appears while the user is still
            // typing, and a row that shows up under a scrolled list is a row nobody finds.
            if (state.canCreate) {
                item("create") {
                    CreateItemRow(
                        name = state.query.trim(),
                        selected = creatingNew,
                        onClick = {
                            creatingNew = true
                            selectedId = null
                        },
                    )
                }
            }

            items(state.results, key = { it.id }) { item ->
                val selected = item.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(Radius.r12)
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                        .clickable {
                            selectedId = item.id
                            creatingNew = false
                        }
                        .padding(horizontal = Spacing.s12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(Radius.r12)
                            .background(UwyhTheme.colors.containerFor(item.colorIndex)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(UwyhIcons.forItem(item.iconKey)),
                            contentDescription = null,
                            tint = UwyhTheme.colors.accentFor(item.colorIndex),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.size(Spacing.s12))
                    Text(
                        text = item.name,
                        style = UwyhTheme.type.bodyM,
                        color = UwyhTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.quantity > 0) {
                        Text(
                            text = itemCountLabel(item.quantity),
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    if (selected) {
                        Spacer(Modifier.size(Spacing.s8))
                        Icon(
                            painter = painterResource(UwyhIcons.Check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.s16))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.add_quantity),
                style = UwyhTheme.type.label,
                color = UwyhTheme.colors.textSecondary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            UQuantityStepper(value = quantity, onChange = { quantity = it }, min = 1)
        }

        Spacer(Modifier.height(Spacing.s12))
        USecondaryButton(
            text = stringResource(
                if (photoAttached) R.string.add_photo_attached else R.string.add_photo
            ),
            onClick = onAddPhoto,
            leadingIcon = painterResource(
                if (photoAttached) UwyhIcons.Check else UwyhIcons.Camera
            ),
        )

        // Photographing a thing and then naming it is the natural order — you have the
        // object in your hand. Before this, a photo taken without first picking a catalogue
        // row left the sheet stuck: the CTA stayed dead and the hint said to pick from a
        // list that does not contain the thing you just photographed.
        if (namingPhoto) {
            Spacer(Modifier.height(Spacing.s12))
            USearchField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = stringResource(R.string.scan_needs_name),
                leadingIcon = UwyhIcons.Pencil,
                imeAction = ImeAction.Done,
                onImeAction = {
                    if (newName.isNotBlank()) onAddNew(newName.trim(), quantity, kindId)
                },
            )
        }

        // What the user's own thing counts as.
        //
        // Every bundled project asks for catalogue slugs, so an item with a `usr_` id is in
        // no project's requirements: without this, "old dress" is inventory the engine can
        // see but never use, and combining it returns nothing every time. Pointing it at a
        // catalogue kind makes it match everything that kind makes, still under the user's
        // own name. Optional — skipping it just leaves the item unmatched, as before.
        if (creatingNew || namingPhoto) {
            Spacer(Modifier.height(Spacing.s16))
            KindPicker(
                kinds = state.kinds,
                selectedId = kindId,
                onSelect = { kindId = it },
            )
        }

        Spacer(Modifier.height(Spacing.s12))
        // Adding needs a thing to add, so the button stays disabled until one is picked —
        // but a dead button with no reason on it just reads as broken, which is exactly
        // how it was reported. The hint sits outside the button because the disabled state
        // dims everything inside it to 38%, which is where a hint is least readable.
        //
        // Suppressed while naming a photo: "pick something from the list" is exactly the
        // wrong instruction when the field above is asking for a name.
        if (selectedId == null && !creatingNew && !namingPhoto) {
            Text(
                text = stringResource(R.string.add_pick_first),
                style = UwyhTheme.type.bodyS,
                color = UwyhTheme.colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = Spacing.s8),
            )
        }
        UPrimaryButton(
            text = stringResource(R.string.add_cta),
            onClick = {
                val picked = selectedId
                when {
                    picked != null -> onAdd(picked, quantity)
                    // The typed name wins over the search query: if both are filled the
                    // field the user is looking at is the one they just typed into.
                    newName.isNotBlank() -> onAddNew(newName.trim(), quantity, kindId)
                    creatingNew -> onAddNew(state.query.trim(), quantity, kindId)
                }
            },
            enabled = selectedId != null || creatingNew || newName.isNotBlank(),
        )
    }
}

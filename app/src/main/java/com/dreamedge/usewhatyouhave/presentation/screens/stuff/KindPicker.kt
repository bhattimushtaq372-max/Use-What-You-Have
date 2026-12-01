package com.dreamedge.usewhatyouhave.presentation.screens.stuff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UChip
import com.dreamedge.usewhatyouhave.presentation.components.USearchField
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import kotlinx.collections.immutable.ImmutableList

/** Chips shown at once. Three rows of short labels, so the sheet never has to scroll. */
private const val VISIBLE_KINDS = 9

/**
 * "What is it like?" — what an item the user named counts as during matching.
 *
 * Every one of the bundled projects asks for catalogue slugs, so an item with a `usr_` id
 * sits in no project's requirements: "old dress" is stock the engine can see and can never
 * use, and combining it comes back empty every time. Answering this is what makes it match
 * — still under the user's own name and photo.
 *
 * The catalogue is 120 things, which is far too many for a chip row and far too many for a
 * dropdown. [kinds] arrives ranked by how many projects ask for each one, so the useful
 * answers are the visible ones, and the field narrows the rest. Deliberately optional:
 * skipping it leaves the item exactly as inert as it was, which is the honest result of a
 * question nobody answered.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KindPicker(
    kinds: ImmutableList<ItemUi>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }

    // The current answer is pinned to the front even when it does not match the query, so
    // it never scrolls out of sight and leaves the picker looking unanswered.
    val shown = kinds
        .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        .take(VISIBLE_KINDS)
        .let { visible ->
            val current = kinds.firstOrNull { it.id == selectedId }
            if (current != null && visible.none { it.id == selectedId }) {
                listOf(current) + visible.dropLast(1)
            } else {
                visible
            }
        }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.add_kind_title),
            style = UwyhTheme.type.label,
            color = UwyhTheme.colors.textSecondary,
            maxLines = 1,
        )
        Text(
            text = stringResource(R.string.add_kind_hint),
            style = UwyhTheme.type.bodyS,
            color = UwyhTheme.colors.textTertiary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s8))
        USearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.add_search),
        )
        Spacer(Modifier.height(Spacing.s8))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            shown.forEach { kind ->
                UChip(
                    label = kind.name,
                    selected = kind.id == selectedId,
                    // Tapping the current answer again clears it, so it is retractable
                    // without dismissing the sheet.
                    onClick = { onSelect(if (kind.id == selectedId) null else kind.id) },
                )
            }
        }
    }
}

package com.dreamedge.usewhatyouhave.presentation.screens.scan

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UBanner
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UChip
import com.dreamedge.usewhatyouhave.presentation.components.UEmptyState
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USearchField
import com.dreamedge.usewhatyouhave.presentation.components.USecondaryButton
import com.dreamedge.usewhatyouhave.presentation.components.USheet
import com.dreamedge.usewhatyouhave.presentation.components.UTopBar
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.navigation.stickyBarContentPadding
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

@Composable
fun ScanReviewScreen(
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onCommitted: () -> Unit,
    viewModel: ScanViewModel,
) {
    val context = LocalContext.current
    val state by viewModel.review.collectAsStateWithLifecycle()
    var renameKey by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    renameKey?.let { key ->
        USheet(
            onDismiss = { renameKey = null },
            title = stringResource(R.string.scan_confirm_rename),
        ) {
            USearchField(
                value = renameDraft,
                onValueChange = { renameDraft = it },
                placeholder = stringResource(R.string.add_search),
                leadingIcon = UwyhIcons.Pencil,
                imeAction = ImeAction.Done,
            )
            Spacer(Modifier.height(Spacing.s16))
            UPrimaryButton(
                text = stringResource(R.string.action_add),
                onClick = {
                    viewModel.renameRow(key, renameDraft)
                    renameKey = null
                },
                enabled = renameDraft.isNotBlank(),
            )
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        LazyColumn(
            contentPadding = stickyBarContentPadding(barHeight = 150.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.s12),
            modifier = Modifier.padding(horizontal = Spacing.s20),
        ) {
            item("bar") {
                UTopBar(
                    title = stringResource(R.string.scan_results_title),
                    onBack = onBack,
                    backContentDescription = stringResource(R.string.action_back),
                    actions = {
                        UIconButton(
                            icon = painterResource(UwyhIcons.Refresh),
                            contentDescription = stringResource(R.string.scan_rescan),
                            onClick = onRescan,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                )
            }

            if (state.isEmpty) {
                item("empty") {
                    UEmptyState(
                        title = stringResource(R.string.scan_nothing_title),
                        body = stringResource(R.string.scan_nothing_body),
                        ctaLabel = stringResource(R.string.scan_add_by_name),
                        onCta = onRescan,
                        modifier = Modifier.padding(top = Spacing.s32),
                    )
                }
            } else {
                state.photoUri?.let { uri ->
                    item("photo") {
                        // The frame the detections came from. Seeing it makes an odd
                        // result explainable — a blurry or half-cropped shot is obvious
                        // here, and "Rescan" is right there in the bar.
                        AsyncImage(
                            model = uri,
                            contentDescription = stringResource(R.string.cd_scan_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(Radius.r18),
                        )
                    }
                }

                item("hero") {
                    // Success green is a claim. It only holds when the scan actually
                    // named something; otherwise the band goes neutral rather than
                    // congratulating the user on nothing.
                    val recognised = state.recognisedCount > 0
                    val onBand = if (recognised) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        UwyhTheme.colors.textPrimary
                    }
                    UCard(
                        background = if (recognised) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            UwyhTheme.colors.surfaceDim
                        },
                        border = null,
                    ) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.scan_found,
                                state.detectedCount,
                                state.detectedCount,
                            ),
                            style = UwyhTheme.type.displayM,
                            color = onBand,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(Spacing.s4))
                        Text(
                            text = pluralStringResource(
                                R.plurals.scan_found_detail,
                                state.needsNameCount,
                                state.recognisedCount,
                                state.needsNameCount,
                            ),
                            style = UwyhTheme.type.bodyS,
                            color = onBand,
                        )
                    }
                }

                item("detected-header") {
                    Text(
                        text = stringResource(R.string.scan_detected),
                        style = UwyhTheme.type.titleM,
                        color = UwyhTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                items(state.rows, key = { it.key }) { row ->
                    DetectedRow(
                        row = row,
                        onToggle = { viewModel.toggleRow(row.key) },
                        onRename = {
                            renameDraft = row.rawLabel ?: row.displayName
                            renameKey = row.key
                        },
                    )
                }
            }

            item("missed") {
                UCard {
                    Text(
                        text = stringResource(R.string.scan_missed_title),
                        style = UwyhTheme.type.titleS,
                        color = UwyhTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.scan_missed_body),
                        style = UwyhTheme.type.bodyS,
                        color = UwyhTheme.colors.textSecondary,
                    )
                    Spacer(Modifier.height(Spacing.s12))
                    USearchField(
                        value = state.draftName,
                        onValueChange = viewModel::setDraftName,
                        placeholder = stringResource(R.string.scan_missed_hint),
                        leadingIcon = UwyhIcons.Plus,
                        imeAction = ImeAction.Done,
                        onImeAction = viewModel::addExtra,
                    )
                    if (state.draftMatches.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.s8))
                        Text(
                            text = stringResource(R.string.scan_missed_matches),
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textTertiary,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(Spacing.s6))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                            items(state.draftMatches, key = { it.key }) { match ->
                                UChip(
                                    label = match.displayName,
                                    selected = false,
                                    onClick = { viewModel.addSuggestion(match) },
                                )
                            }
                        }
                    }

                    if (state.extras.isNotEmpty()) {
                        Spacer(Modifier.height(Spacing.s12))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                            items(state.extras) { extra ->
                                UChip(
                                    label = extra,
                                    selected = true,
                                    onClick = { viewModel.removeExtra(extra) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(Spacing.s12))
                    USecondaryButton(
                        text = stringResource(R.string.scan_shoot_alone),
                        onClick = {
                            // Arms the higher threshold before handing back to the
                            // viewfinder; without this the next shot is judged as an
                            // ordinary multi-object scan and the button means nothing.
                            viewModel.armSingleObject()
                            onRescan()
                        },
                        leadingIcon = painterResource(UwyhIcons.Camera),
                    )
                }
            }

            state.bestMatchTitle?.let { title ->
                item("best") {
                    UCard {
                        Text(
                            text = stringResource(R.string.scan_best_match),
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textTertiary,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(Spacing.s4))
                        Text(
                            text = title,
                            style = UwyhTheme.type.titleS,
                            color = UwyhTheme.colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            item("privacy") {
                UBanner(
                    text = stringResource(R.string.scan_privacy),
                    icon = UwyhIcons.Shield,
                    container = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = UwyhTheme.colors.textSecondary,
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(Radius.topR28)
                .background(MaterialTheme.colorScheme.surface)
                .navigationBarsPadding()
                .padding(Spacing.s16),
        ) {
            // A failed write said nothing at all: the button simply became pressable again,
            // so the only signal was that nothing happened. Everything the user ticked is
            // still held in this state, so the honest offer is to try the same write again.
            if (state.commitFailed) {
                UBanner(
                    text = stringResource(R.string.scan_commit_failed),
                    icon = UwyhIcons.Info,
                    container = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = { viewModel.commit(onCommitted) },
                )
                Spacer(Modifier.height(Spacing.s8))
            }
            UPrimaryButton(
                text = pluralStringResource(
                    R.plurals.scan_commit,
                    state.keptCount,
                    state.keptCount,
                ),
                onClick = { viewModel.commit(onCommitted) },
                enabled = state.keptCount > 0 && !state.committing,
                brush = UwyhTheme.gradients.cta,
            )

            state.bestMatchQuery?.let { query ->
                Spacer(Modifier.height(Spacing.s8))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(Radius.r14)
                        .background(UwyhTheme.colors.ytCard)
                        .clickable { context.openTutorialSearch(query) }
                        .padding(Spacing.s12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(UwyhIcons.Explore),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(Spacing.s12))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.scan_watch_video),
                            style = UwyhTheme.type.titleS,
                            color = UwyhTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.scan_watch_video_sub),
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        painter = painterResource(UwyhIcons.ChevronRight),
                        contentDescription = null,
                        tint = UwyhTheme.colors.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetectedRow(
    row: DetectedRowUi,
    onToggle: () -> Unit,
    onRename: () -> Unit,
) {
    val showsPencil = row.needsName && !row.included
    val renameNotToggle = stringResource(
        if (showsPencil) R.string.scan_needs_name else R.string.action_bookmark
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(Radius.r14)
            .background(MaterialTheme.colorScheme.surface)
            .clickable { if (row.needsName) onRename() else onToggle() }
            .padding(Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(Radius.r14)
                .background(UwyhTheme.colors.containerFor(row.colorIndex)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(UwyhIcons.forItem(row.iconKey)),
                contentDescription = null,
                tint = UwyhTheme.colors.accentFor(row.colorIndex),
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.size(Spacing.s12))
        Column(Modifier.weight(1f)) {
            Text(
                text = row.displayName,
                style = UwyhTheme.type.titleS,
                color = UwyhTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (row.needsName) {
                    stringResource(R.string.scan_needs_name)
                } else {
                    stringResource(R.string.scan_confidence, row.confidencePercent)
                },
                style = UwyhTheme.type.labelS,
                color = if (row.needsName) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(
                    if (row.included) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                )
                // The icon is the contract: while it shows a pencil this control renames,
                // and only once the row has a name does it become the include tick. It used
                // to toggle inclusion in both states, so tapping a pencil silently added a
                // raw detector label like "Monochrome" to the user's things.
                .clickable(
                    onClickLabel = renameNotToggle,
                    onClick = if (showsPencil) onRename else onToggle,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(
                    if (showsPencil) UwyhIcons.Pencil else UwyhIcons.Check
                ),
                contentDescription = null,
                tint = if (row.included) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    UwyhTheme.colors.textTertiary
                },
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/**
 * The only outbound action in the app: a user-tapped `ACTION_VIEW` through the system
 * chooser. No YouTube SDK, no embedded player, no API key — and if nothing on the device
 * can open a link, we say so rather than failing silently.
 */
private fun android.content.Context.openTutorialSearch(query: String) {
    val uri = "https://www.youtube.com/results?search_query=${android.net.Uri.encode(query)}".toUri()
    val intent = Intent(Intent.ACTION_VIEW, uri)
    val chooser = Intent.createChooser(intent, null)
    try {
        startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.scan_no_link_app, Toast.LENGTH_LONG).show()
    }
}

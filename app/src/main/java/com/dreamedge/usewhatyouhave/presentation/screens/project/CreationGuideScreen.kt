package com.dreamedge.usewhatyouhave.presentation.screens.project

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.dreamedge.usewhatyouhave.presentation.components.FlatProjectArt
import com.dreamedge.usewhatyouhave.presentation.components.UBanner
import com.dreamedge.usewhatyouhave.presentation.components.UDialog
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UProgressBar
import com.dreamedge.usewhatyouhave.presentation.components.USecondaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * One step per page. Progress is written to Room as each step is ticked, so leaving mid-
 * guide and coming back — or process death — restores exactly where you were.
 */
@Composable
fun CreationGuideScreen(
    onClose: () -> Unit,
    onFinished: (String) -> Unit,
    viewModel: ProjectViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var showLeaveDialog by rememberSaveable { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { state.stepCount.coerceAtLeast(1) })

    // Resume where the user left off, once the steps have loaded.
    LaunchedEffect(state.stepCount) {
        if (state.stepCount > 0) pagerState.scrollToPage(state.currentStep)
    }

    BackHandler { showLeaveDialog = true }

    if (showLeaveDialog) {
        UDialog(
            title = stringResource(R.string.dialog_leave_guide_title),
            body = stringResource(R.string.dialog_leave_guide_body),
            confirmLabel = stringResource(R.string.dialog_keep_making),
            onConfirm = { showLeaveDialog = false },
            dismissLabel = stringResource(R.string.dialog_leave),
            onDismiss = {
                showLeaveDialog = false
                onClose()
            },
        )
    }

    if (state.loading || state.stepCount == 0) return

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.guide_step_of,
                        pagerState.currentPage + 1,
                        state.stepCount,
                    ),
                    style = UwyhTheme.type.labelS,
                    color = UwyhTheme.colors.textTertiary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(Spacing.s6))
                UProgressBar(
                    progress = (pagerState.currentPage + 1f) / state.stepCount,
                    modifier = Modifier.padding(end = Spacing.s12),
                )
            }
            UIconButton(
                icon = painterResource(UwyhIcons.Close),
                contentDescription = stringResource(R.string.action_close),
                onClick = { showLeaveDialog = true },
                tint = UwyhTheme.colors.textPrimary,
            )
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val step = state.steps[page]
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.s20),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(Radius.r20),
                ) {
                    FlatProjectArt(
                        accent = UwyhTheme.colors.accentFor(state.colorIndex),
                        container = UwyhTheme.colors.containerFor(state.colorIndex),
                        photo = state.photoRes,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier
                            .padding(Spacing.s12)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = Spacing.s12, vertical = Spacing.s6),
                    ) {
                        Text(
                            text = stringResource(R.string.guide_step, page + 1),
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(Spacing.s16))
                Text(
                    text = step.instruction,
                    style = UwyhTheme.type.titleM,
                    color = UwyhTheme.colors.textPrimary,
                )
                if (step.detail.isNotBlank()) {
                    Spacer(Modifier.height(Spacing.s8))
                    Text(
                        text = step.detail,
                        style = UwyhTheme.type.bodyM,
                        color = UwyhTheme.colors.textSecondary,
                    )
                }
                step.tip?.let { tip ->
                    Spacer(Modifier.height(Spacing.s16))
                    UBanner(
                        text = tip,
                        icon = UwyhIcons.Lightbulb,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }

                Spacer(Modifier.height(Spacing.s16))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(Radius.r12)
                        .clickable { viewModel.setStepDone(step.index, !step.done) }
                        .padding(Spacing.s8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (step.done) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (step.done) {
                            Icon(
                                painter = painterResource(UwyhIcons.Check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Spacer(Modifier.size(Spacing.s12))
                    Text(
                        text = stringResource(R.string.guide_done),
                        style = UwyhTheme.type.bodyM,
                        color = UwyhTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(Spacing.s24))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.s20, vertical = Spacing.s12),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        ) {
            USecondaryButton(
                text = stringResource(R.string.guide_back),
                onClick = {
                    scope.launch {
                        if (pagerState.currentPage == 0) {
                            showLeaveDialog = true
                        } else {
                            pagerState.animateScrollToPage(pagerState.currentPage - 1)
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            )
            val isLast = pagerState.currentPage == state.stepCount - 1
            UPrimaryButton(
                text = stringResource(if (isLast) R.string.guide_finish else R.string.guide_next),
                onClick = {
                    if (isLast) {
                        viewModel.complete()
                        onFinished(state.id)
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                modifier = Modifier.weight(1.4f),
            )
        }
    }
}

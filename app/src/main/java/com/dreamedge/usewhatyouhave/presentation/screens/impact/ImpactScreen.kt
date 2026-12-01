package com.dreamedge.usewhatyouhave.presentation.screens.impact

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.UBanner
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UGradientBand
import com.dreamedge.usewhatyouhave.presentation.components.UStatCard
import com.dreamedge.usewhatyouhave.presentation.components.UTopBar
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.androidx.compose.koinViewModel

@Composable
fun ImpactScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: ImpactViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        verticalArrangement = Arrangement.spacedBy(Spacing.s12),
        modifier = Modifier.padding(horizontal = Spacing.s20),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                UTopBar(
                    title = "",
                    onBack = onBack,
                    backContentDescription = stringResource(R.string.action_back),
                )
                UGradientBand(brush = UwyhTheme.gradients.impact) {
                    Text(
                        text = stringResource(R.string.impact_headline, state.itemsSaved),
                        style = UwyhTheme.type.displayL,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.impact_stat_reused),
                        style = UwyhTheme.type.bodyM,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(Spacing.s12))
            }
        }

        item {
            UStatCard(
                value = state.itemsSaved.toString(),
                caption = stringResource(R.string.impact_stat_reused),
                accent = UwyhTheme.colors.accentFor(3),
            )
        }
        item {
            UStatCard(
                value = state.projectsCompleted.toString(),
                caption = stringResource(R.string.impact_stat_completed),
                accent = UwyhTheme.colors.accentFor(0),
            )
        }
        item {
            UStatCard(
                value = state.moneyLabel,
                caption = stringResource(R.string.impact_stat_money),
                accent = UwyhTheme.colors.accentFor(2),
            )
        }
        item {
            UStatCard(
                value = state.wasteLabel,
                caption = stringResource(R.string.impact_stat_waste),
                accent = UwyhTheme.colors.accentFor(4),
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            UCard {
                Text(
                    text = stringResource(R.string.impact_last_six),
                    style = UwyhTheme.type.titleM,
                    color = UwyhTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s16))
                MonthBarChart(state.months)
            }
        }

        if (state.materials.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                UCard {
                    Text(
                        text = stringResource(R.string.impact_by_material),
                        style = UwyhTheme.type.titleM,
                        color = UwyhTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    state.materials.forEach { row -> MaterialRow(row) }
                }
            }
        }

        state.topMaterial?.let { top ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                UBanner(
                    text = top,
                    title = stringResource(R.string.impact_by_material),
                    icon = UwyhIcons.Lightbulb,
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(R.string.impact_footnote),
                style = UwyhTheme.type.bodyS,
                color = UwyhTheme.colors.textTertiary,
                modifier = Modifier.padding(vertical = Spacing.s8),
            )
        }
    }
}

/**
 * Six columns of explicit height, category-coloured, no chart library — DESIGN PRD §6.15
 * and CODE PRD §3. The bar heights are a fraction of the tallest, so an empty month is a
 * visible stub rather than nothing at all.
 */
@Composable
private fun MonthBarChart(months: List<MonthBarUi>) {
    val max = (months.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalAlignment = Alignment.Bottom,
    ) {
        months.forEach { month ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = month.value.toString(),
                    style = UwyhTheme.type.labelS,
                    color = UwyhTheme.colors.textTertiary,
                    maxLines = 1,
                )
                Spacer(Modifier.height(Spacing.s4))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((MIN_BAR + (MAX_BAR - MIN_BAR) * month.value / max).dp)
                        .clip(Radius.bar)
                        .background(UwyhTheme.colors.accentFor(month.colorIndex))
                        .decorative(),
                )
                Spacer(Modifier.height(Spacing.s6))
                Text(
                    text = month.label,
                    style = UwyhTheme.type.labelS,
                    color = UwyhTheme.colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

private const val MIN_BAR = 6
private const val MAX_BAR = 130

@Composable
private fun MaterialRow(row: MaterialRowUi) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        Box(
            Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(UwyhTheme.colors.accentFor(row.colorIndex))
                .decorative(),
        )
        Text(
            text = row.label,
            style = UwyhTheme.type.bodyM,
            color = UwyhTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = row.count.toString(),
            style = UwyhTheme.type.bodyS,
            color = UwyhTheme.colors.textSecondary,
            maxLines = 1,
        )
        Text(
            text = row.percentLabel,
            style = UwyhTheme.type.label,
            color = UwyhTheme.colors.textPrimary,
            maxLines = 1,
        )
    }
}

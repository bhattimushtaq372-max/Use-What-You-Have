package com.dreamedge.usewhatyouhave.presentation.screens.challenges

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.HexagonShape
import com.dreamedge.usewhatyouhave.presentation.components.UBanner
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UHeroCard
import com.dreamedge.usewhatyouhave.presentation.components.UProgressBar
import com.dreamedge.usewhatyouhave.presentation.components.URibbon
import com.dreamedge.usewhatyouhave.presentation.components.USectionHeader
import com.dreamedge.usewhatyouhave.presentation.components.UTopBar
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

@Composable
fun ChallengesScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onImpact: () -> Unit,
    onProject: (String) -> Unit,
    /** Discover is where every challenge and collection lives. */
    onSeeAllChallenges: () -> Unit,
    /** Profile holds the full badge wall; this row is only the first few. */
    onSeeAllAchievements: () -> Unit,
    viewModel: ChallengesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.s16),
        modifier = Modifier.padding(horizontal = Spacing.s20),
    ) {
        item("bar") {
            UTopBar(
                title = stringResource(R.string.challenges_streak, state.streakDays),
                subtitle = stringResource(R.string.challenges_streak_sub),
                onBack = onBack,
                backContentDescription = stringResource(R.string.action_back),
                actions = {
                    // Impact is the streak history: the six-month bar chart and the
                    // by-material breakdown are what "history" means here.
                    //
                    // A real pill, not a bare label — the text had no fill and only 8dp of
                    // padding all round, so it neither read as a button nor cleared the
                    // title. Order matters: clip → background → clickable → padding, so the
                    // ripple follows the pill and the padding is inside the tap target.
                    Row(
                        modifier = Modifier
                            .clip(Radius.rFull)
                            .background(
                                MaterialTheme.colorScheme.primary
                                    .copy(alpha = if (UwyhTheme.colors.isDark) 0.22f else 0.12f)
                            )
                            .clickable(onClick = onImpact)
                            .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s6),
                    ) {
                        Icon(
                            painter = painterResource(UwyhIcons.LineChart),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.challenges_history),
                            style = UwyhTheme.type.label,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        }

        item("hero") {
            UHeroCard(brush = UwyhTheme.gradients.hero) {
                // The trophy takes a fixed slice and the copy takes the rest, so a long
                // unlock line reflows instead of running under the artwork.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.challenges_day_of,
                                state.dayOfActive,
                                state.daysOfActive,
                            ),
                            style = UwyhTheme.type.titleL,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.challenges_on_fire),
                            style = UwyhTheme.type.bodyM,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(Modifier.height(Spacing.s12))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
                        ) {
                            UProgressBar(
                                progress = state.activeProgress,
                                track = Color.White.copy(alpha = 0.25f),
                                fill = androidx.compose.ui.graphics.SolidColor(Color.White),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(
                                    R.string.challenges_percent,
                                    (state.activeProgress * 100).roundToInt(),
                                ),
                                style = UwyhTheme.type.label,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }

                        Spacer(Modifier.height(Spacing.s8))
                        val remaining = (state.daysOfActive - state.dayOfActive).coerceAtLeast(0)
                        Text(
                            text = if (remaining == 0) {
                                stringResource(R.string.challenges_unlock_done, state.daysOfActive)
                            } else {
                                stringResource(
                                    R.string.challenges_unlock_in,
                                    remaining,
                                    state.daysOfActive,
                                )
                            },
                            style = UwyhTheme.type.bodyS,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.size(Spacing.s8))
                    Image(
                        painter = painterResource(R.drawable.img_trophy),
                        contentDescription = stringResource(R.string.cd_challenges_trophy),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            // Bleeds into the card's padding, as the design has it.
                            .offset(x = Spacing.s8)
                            .size(104.dp),
                    )
                }
            }
        }

        item("stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
                StreakStat(
                    value = state.purchasesAvoided.toString(),
                    label = stringResource(R.string.challenges_stat_avoided),
                    modifier = Modifier.weight(1f),
                )
                StreakStat(
                    value = state.moneyKept,
                    label = stringResource(R.string.challenges_stat_kept),
                    modifier = Modifier.weight(1f),
                )
                StreakStat(
                    value = state.wasteAvoided,
                    label = stringResource(R.string.challenges_stat_waste),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // "Your 7 Day Streak". The number in the header says how long the run is; this says
        // which days it is made of, which is the part that makes a missed day visible and a
        // kept one worth keeping.
        item("week-header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.challenges_seven_day),
                    style = UwyhTheme.type.titleM,
                    color = UwyhTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // `challenges_completed` / `challenges_missed`, not the pair I first added:
                // both already shipped, translated, in all thirty locales and had simply
                // never been rendered. Two strings for one word is how a translation drifts.
                LegendDot(
                    color = MaterialTheme.colorScheme.tertiary,
                    label = stringResource(R.string.challenges_completed),
                )
                Spacer(Modifier.size(Spacing.s8))
                LegendDot(
                    color = UwyhTheme.colors.textTertiary,
                    label = stringResource(R.string.challenges_missed),
                )
            }
        }

        item("week") {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s8)) {
                state.week.forEach { day ->
                    WeekDay(day = day, modifier = Modifier.weight(1f))
                }
            }
        }

        item("challenges-header") {
            USectionHeader(
                title = stringResource(R.string.challenges_title),
                actionLabel = stringResource(R.string.home_see_all),
                onAction = onSeeAllChallenges,
            )
        }

        items(state.challenges, key = { it.id }) { challenge ->
            UCard(onClick = { viewModel.join(challenge.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(Radius.r14)
                            .background(UwyhTheme.colors.containerFor(challenge.colorIndex)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(UwyhIcons.forBadge(challenge.iconKey)),
                            contentDescription = null,
                            tint = UwyhTheme.colors.accentFor(challenge.colorIndex),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.size(Spacing.s12))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = challenge.title,
                            style = UwyhTheme.type.titleS,
                            color = UwyhTheme.colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.challenges_days,
                                challenge.days,
                                challenge.days,
                            ),
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // A text chip, not just a colour — the state has to survive greyscale.
                    URibbon(
                        text = stringResource(challenge.stateLabelRes),
                        container = when {
                            challenge.done -> MaterialTheme.colorScheme.tertiaryContainer
                            challenge.joined -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = when {
                            challenge.done -> MaterialTheme.colorScheme.onTertiaryContainer
                            challenge.joined -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> UwyhTheme.colors.textSecondary
                        },
                        icon = if (challenge.done) UwyhIcons.Check else UwyhIcons.Flame,
                    )
                }
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = challenge.description,
                    style = UwyhTheme.type.bodyS,
                    color = UwyhTheme.colors.textSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.s8))
                UProgressBar(progress = challenge.progress, height = 7.dp)
                Spacer(Modifier.height(Spacing.s6))
                Text(
                    // "3 / 8 tasks". It read as a bare "3 / 8" under the bar, which could be
                    // days, steps or items; the string that says which has been translated
                    // into every locale since the first build and was never rendered.
                    text = stringResource(
                        R.string.challenges_tasks,
                        challenge.tasksDone,
                        challenge.taskCount,
                    ),
                    style = UwyhTheme.type.labelS,
                    color = UwyhTheme.colors.textTertiary,
                    maxLines = 1,
                )
            }
        }

        item("achievements-header") {
            USectionHeader(
                title = stringResource(R.string.challenges_achievements),
                actionLabel = stringResource(R.string.home_see_all),
                onAction = onSeeAllAchievements,
            )
        }

        item("achievements") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s12)) {
                items(state.achievements, key = { it.id }) { badge ->
                    Column(
                        modifier = Modifier.size(width = 84.dp, height = 120.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(width = 58.dp, height = 64.dp)
                                .alpha(if (badge.unlocked) 1f else 0.4f)
                                .clip(HexagonShape)
                                .background(UwyhTheme.colors.containerFor(badge.colorIndex)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (badge.unlocked) {
                                        UwyhIcons.forBadge(badge.iconKey)
                                    } else {
                                        UwyhIcons.Lock
                                    }
                                ),
                                contentDescription = null,
                                tint = UwyhTheme.colors.accentFor(badge.colorIndex),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.height(Spacing.s6))
                        Text(
                            text = badge.title,
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                if (badge.unlocked) {
                                    R.string.challenges_unlocked
                                } else {
                                    R.string.challenges_locked
                                }
                            ),
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // The card had one sentence baked into the layout and no action behind the chevron.
        // It now carries a real tip off a real project — chosen by the date, so it is the
        // same all day and different tomorrow — and opens that project when tapped.
        state.dailyTip?.let { tip ->
            item("tip") {
                UBanner(
                    text = tip.text,
                    title = stringResource(R.string.challenges_daily_tip),
                    icon = UwyhIcons.Gift,
                    actionLabel = tip.projectTitle,
                    onAction = { onProject(tip.projectId) },
                )
            }
        }
    }
}

/**
 * One square in the week strip.
 *
 * A tick for a day that counted, the date for one that did not. Never colour alone
 * (DESIGN PRD §7): a done day has a tick as well as a fill, a missed one has a hollow ring,
 * and today carries an outline, so the strip survives greyscale and colour blindness.
 */
@Composable
private fun WeekDay(day: WeekDayUi, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val fill = when (day.state) {
        DayState.DONE -> scheme.tertiary
        DayState.TODAY -> scheme.primaryContainer
        else -> scheme.surface
    }
    val content = when (day.state) {
        DayState.DONE -> scheme.onTertiary
        DayState.TODAY -> scheme.onPrimaryContainer
        DayState.MISSED -> UwyhTheme.colors.textTertiary
        DayState.UPCOMING -> UwyhTheme.colors.textTertiary
    }
    val description = stringResource(
        when (day.state) {
            DayState.DONE -> R.string.cd_week_done
            DayState.TODAY -> R.string.cd_week_today
            DayState.MISSED -> R.string.cd_week_missed
            DayState.UPCOMING -> R.string.cd_week_upcoming
        },
        day.label,
    )

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                // Upcoming days are dimmed rather than hidden: the week has a shape, and
                // seeing the two days still ahead of you is half the point of a streak.
                .alpha(if (day.state == DayState.UPCOMING) 0.45f else 1f)
                .clip(Radius.rFull)
                .background(fill)
                .then(
                    if (day.state == DayState.DONE) {
                        Modifier
                    } else {
                        Modifier.border(1.dp, scheme.outline, Radius.rFull)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (day.state == DayState.DONE) {
                Icon(
                    painter = painterResource(UwyhIcons.Check),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text(
                    text = day.dayOfMonth.toString(),
                    style = UwyhTheme.type.labelS,
                    color = content,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(Spacing.s6))
        Text(
            text = day.label,
            style = UwyhTheme.type.labelS,
            color = UwyhTheme.colors.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The "● Completed  ● Missed" key beside the week heading. */
@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(Radius.rFull)
                .background(color)
        )
        Spacer(Modifier.size(Spacing.s4))
        Text(
            text = label,
            style = UwyhTheme.type.labelS,
            color = UwyhTheme.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun StreakStat(value: String, label: String, modifier: Modifier = Modifier) {
    UCard(modifier = modifier, contentPadding = Spacing.s12) {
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

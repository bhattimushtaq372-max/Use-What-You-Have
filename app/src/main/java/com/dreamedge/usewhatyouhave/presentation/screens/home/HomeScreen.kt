package com.dreamedge.usewhatyouhave.presentation.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.fillMaxSize
import coil3.compose.AsyncImage
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.FlatProjectArt
import com.dreamedge.usewhatyouhave.presentation.components.UCard
import com.dreamedge.usewhatyouhave.presentation.components.UIconButton
import com.dreamedge.usewhatyouhave.presentation.components.UEmptyState
import com.dreamedge.usewhatyouhave.presentation.components.UPrimaryButton
import com.dreamedge.usewhatyouhave.presentation.components.UProgressBar
import com.dreamedge.usewhatyouhave.presentation.components.UProjectCard
import com.dreamedge.usewhatyouhave.presentation.components.USectionHeader
import com.dreamedge.usewhatyouhave.presentation.components.UStatCard
import com.dreamedge.usewhatyouhave.presentation.components.UTextButton
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.components.decorative
import com.dreamedge.usewhatyouhave.presentation.components.pressScale
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme
import org.koin.androidx.compose.koinViewModel
import java.util.Calendar
import com.dreamedge.usewhatyouhave.presentation.components.projectDuration

/**
 * One LazyColumn with typed items — never a scrolling list nested in a scrolling column
 * (DESIGN PRD §3.4).
 */
@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onCombine: () -> Unit,
    onSurprise: () -> Unit,
    onZeroBuy: () -> Unit,
    onOneObject: (String) -> Unit,
    onWhatIf: () -> Unit,
    onAddItem: () -> Unit,
    onBeforeYouThrowIt: () -> Unit,
    /** Opens the photo picker for the throw-it card's slot. */
    onBrowsePhoto: () -> Unit,
    onProject: (String) -> Unit,
    onDiscover: () -> Unit,
    onChallenges: () -> Unit,
    onImpact: () -> Unit,
    onCreations: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(Spacing.s20),
    ) {
        item("header") {
            HomeHeader(
                name = state.displayName,
                ownedCount = state.ownedCount,
                streak = state.streakDays,
                onStreak = onChallenges,
                modifier = Modifier.padding(horizontal = Spacing.s20),
            )
        }

        item("hero") {
            HomeHero(
                pairIdeas = state.pairIdeas,
                onCombine = onCombine,
                onProject = onProject,
                modifier = Modifier.padding(horizontal = Spacing.s20),
            )
        }

        if (state.isEmpty) {
            item("empty") {
                UEmptyState(
                    title = stringResource(R.string.stuff_empty_title),
                    body = stringResource(R.string.stuff_empty_body),
                    ctaLabel = stringResource(R.string.stuff_add_item),
                    onCta = onAddItem,
                    modifier = Modifier.padding(top = Spacing.s32),
                )
            }
            return@LazyColumn
        }

        item("modes") {
            Column {
                USectionHeader(
                    title = stringResource(R.string.home_quick_modes),
                    modifier = Modifier.padding(horizontal = Spacing.s20),
                )
                val gradients = UwyhTheme.gradients.modes
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Spacing.s20),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
                ) {
                    item {
                        QuickModeCard(
                            title = stringResource(R.string.home_mode_surprise),
                            subtitle = stringResource(R.string.home_mode_surprise_sub),
                            icon = UwyhIcons.Sparkle,
                            brush = gradients[0],
                            onClick = onSurprise,
                        )
                    }
                    item {
                        QuickModeCard(
                            title = stringResource(R.string.home_mode_zero_buy),
                            subtitle = stringResource(R.string.home_mode_zero_buy_sub),
                            icon = UwyhIcons.Droplet,
                            brush = gradients[1],
                            onClick = onZeroBuy,
                        )
                    }
                    item {
                        QuickModeCard(
                            title = stringResource(R.string.home_mode_one_object),
                            subtitle = stringResource(R.string.home_mode_one_object_sub),
                            icon = UwyhIcons.Recycle,
                            brush = gradients[2],
                            onClick = { state.oneObjectItemId?.let(onOneObject) },
                            enabled = state.oneObjectItemId != null,
                        )
                    }
                    item {
                        QuickModeCard(
                            title = stringResource(R.string.home_mode_what_if),
                            subtitle = stringResource(R.string.home_mode_what_if_sub),
                            icon = UwyhIcons.Lightbulb,
                            brush = gradients[3],
                            onClick = onWhatIf,
                        )
                    }
                }
            }
        }

        item("add") {
            AddItemRow(
                onClick = onAddItem,
                modifier = Modifier.padding(horizontal = Spacing.s20),
            )
        }

        item("throw") {
            BeforeYouThrowItCard(
                onClick = onBeforeYouThrowIt,
                onBrowsePhoto = onBrowsePhoto,
                modifier = Modifier.padding(horizontal = Spacing.s20),
            )
        }

        state.todaysIdea?.let { idea ->
            item("today") {
                Column(Modifier.padding(horizontal = Spacing.s20)) {
                    USectionHeader(
                        title = stringResource(R.string.home_todays_idea),
                        actionLabel = stringResource(R.string.home_see_all),
                        onAction = onDiscover,
                    )
                    TodaysIdeaCard(
                        card = idea,
                        onOpen = { onProject(idea.id) },
                        onFavoriteToggle = { viewModel.toggleFavorite(idea.id) },
                    )
                }
            }
        }

        // Real pairings from the user's own shelf: two of their things, and what the two
        // become together. Placed straight under the hero because it is the hero's claim
        // made concrete — the headline asks the question, these answer it with their stuff.
        if (state.pairIdeas.isNotEmpty()) {
            item("pairs") {
                Column {
                    USectionHeader(
                        title = stringResource(R.string.home_pairs_title),
                        actionLabel = stringResource(R.string.home_see_all),
                        onAction = onCombine,
                        modifier = Modifier.padding(horizontal = Spacing.s20),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Spacing.s20),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
                    ) {
                        items(state.pairIdeas, key = { it.projectId }) { pair ->
                            PairIdeaCard(pair = pair, onOpen = { onProject(pair.projectId) })
                        }
                    }
                }
            }
        }

        state.activeChallenge?.let { challenge ->
            item("challenge") {
                ActiveChallengeCard(
                    challenge = challenge,
                    onClick = onChallenges,
                    modifier = Modifier.padding(horizontal = Spacing.s20),
                )
            }
        }

        item("impact") {
            val colors = UwyhTheme.colors
            Row(
                modifier = Modifier
                    .padding(horizontal = Spacing.s20)
                    // "From being wasted" wraps to two lines while "So far" does not, so
                    // left alone the three cards come out different heights. Measuring the
                    // row at its tallest child and stretching all three keeps them level
                    // without hard-coding a height that fontScale 1.5 would overflow.
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
            ) {
                UStatCard(
                    value = state.itemsSaved,
                    caption = stringResource(R.string.home_stat_items_saved),
                    subCaption = stringResource(R.string.home_stat_items_saved_sub),
                    accent = MaterialTheme.colorScheme.tertiary,
                    icon = UwyhIcons.Cube,
                    iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                    onClick = onImpact,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                UStatCard(
                    value = state.projectsMade,
                    caption = stringResource(R.string.home_stat_projects),
                    subCaption = stringResource(R.string.home_stat_projects_sub),
                    accent = MaterialTheme.colorScheme.primary,
                    icon = UwyhIcons.Star,
                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onCreations,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                UStatCard(
                    value = state.moneySaved,
                    caption = stringResource(R.string.home_stat_money),
                    subCaption = stringResource(R.string.home_stat_money_sub),
                    accent = MaterialTheme.colorScheme.secondary,
                    icon = UwyhIcons.Wallet,
                    iconContainer = colors.secondaryTint,
                    onClick = onImpact,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

/**
 * The full-width "Today's idea" card: artwork on the start edge, everything else stacked
 * beside it. The image column is a fixed slice and the copy takes the rest, so a long
 * title reflows instead of squeezing the picture.
 */
@Composable
private fun TodaysIdeaCard(
    card: ProjectCardUi,
    onOpen: () -> Unit,
    onFavoriteToggle: () -> Unit,
) {
    val colors = UwyhTheme.colors

    UCard(contentPadding = 0.dp, onClick = onOpen) {
        // IntrinsicSize.Min is what makes the artwork's fillMaxHeight() mean anything: in a
        // Row whose own height is unbounded, fillMaxHeight resolves to nothing and the
        // artwork collapsed to the height of its icon, leaving a hole under it.
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .heightIn(min = 150.dp)
        ) {
            // The generated artwork, same as every other project card: the project's own
            // glyph on its slot of the colour ramp. It used to be one fixed photo of
            // planters, which was wrong for every idea except that one.
            Box(
                modifier = Modifier
                    .padding(Spacing.s8)
                    .width(124.dp)
                    .fillMaxHeight()
                    .clip(Radius.r12)
                    .background(colors.containerFor(card.colorIndex)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(UwyhIcons.Sparkle),
                    contentDescription = null,
                    tint = colors.accentFor(card.colorIndex),
                    modifier = Modifier.size(52.dp),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = Spacing.s4, top = Spacing.s12, end = Spacing.s12, bottom = Spacing.s12),
                // Every gap in this column is explicit. The texts were running into each
                // other because the button was pushed up by `weight` against a fixed card
                // height; the spacing is now additive and the card grows instead.
                verticalArrangement = Arrangement.spacedBy(Spacing.s8),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UBadge(
                        text = stringResource(R.string.home_badge_todays_idea),
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(Modifier.weight(1f))
                    // The same control the cards below it use. Today's idea drew a
                    // bookmark while "Made from what you have" drew a heart, for the one
                    // action, on the one screen.
                    FavoriteButton(
                        isFavorite = card.isFavorite,
                        onToggle = onFavoriteToggle,
                        tint = colors.textTertiary,
                        background = Color.Transparent,
                    )
                }
                Text(
                    text = card.title,
                    style = UwyhTheme.type.titleS,
                    color = colors.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                MetaBits(card)
                UPrimaryButton(
                    text = stringResource(R.string.home_make_this),
                    onClick = onOpen,
                    trailingIcon = painterResource(UwyhIcons.ChevronRight),
                    modifier = Modifier
                        .padding(top = Spacing.s4)
                        .widthIn(max = 152.dp),
                )
            }
        }
    }
}

/** Duration, difficulty and item count as icon-and-label pairs that wrap as a group. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetaBits(card: ProjectCardUi) {
    val colors = UwyhTheme.colors

    @Composable
    fun Bit(icon: Int, label: String) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = UwyhTheme.type.bodyS,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
        verticalArrangement = Arrangement.spacedBy(Spacing.s4),
    ) {
        Bit(UwyhIcons.Clock, projectDuration(card.minutes))
        Bit(UwyhIcons.BarChart, stringResource(card.difficultyRes))
        Bit(UwyhIcons.Cube, pluralStringResource(R.plurals.home_item_count, card.itemCount, card.itemCount))
    }
}

/** The joined-challenge card: trophy medallion, progress and a Continue affordance. */
@Composable
private fun ActiveChallengeCard(
    challenge: ActiveChallengeUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = UwyhTheme.colors

    UCard(modifier = modifier, onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
        ) {
            Box(
                Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .decorative(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(UwyhIcons.Trophy),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = challenge.title,
                        style = UwyhTheme.type.titleS,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (challenge.isJoined) {
                        Spacer(Modifier.width(Spacing.s8))
                        UBadge(
                            text = stringResource(R.string.home_badge_active),
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            content = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.s8))
                UProgressBar(progress = challenge.progress, height = 8.dp)
                Spacer(Modifier.height(Spacing.s8))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = challenge.progressLabel,
                        style = UwyhTheme.type.bodyS,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(Spacing.s8))
                    // The card is the tap target; this is its label, not a second control.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
                    ) {
                        Text(
                            text = stringResource(
                                if (challenge.isJoined) R.string.home_continue else R.string.home_join
                            ),
                            style = UwyhTheme.type.label,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                        Icon(
                            painter = painterResource(UwyhIcons.ArrowRight),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Uppercase pill used for "Today's idea", "Zero buy", a saving and "Active". */
@Composable
private fun UBadge(text: String, container: Color, content: Color) {
    Text(
        text = text.uppercase(),
        style = UwyhTheme.type.labelS,
        color = content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(Radius.r8)
            .background(container)
            .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
    )
}

@Composable
private fun FavoriteButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    UIconButton(
        icon = painterResource(if (isFavorite) UwyhIcons.HeartFilled else UwyhIcons.Heart),
        contentDescription = stringResource(
            if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add
        ),
        onClick = onToggle,
        tint = if (isFavorite) MaterialTheme.colorScheme.error else tint,
        background = background,
        size = 28.dp,
        iconSize = 15.dp,
        modifier = modifier,
    )
}

@Composable
private fun HomeHeader(
    name: String,
    ownedCount: Int,
    streak: Int,
    onStreak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 0..11 -> R.string.home_greeting_morning
        in 12..17 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(greeting, name),
                style = UwyhTheme.type.titleM,
                color = UwyhTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = ownedCountText(ownedCount),
                style = UwyhTheme.type.bodyS,
                color = UwyhTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        StreakCard(streak = streak, onClick = onStreak)
    }
}

/**
 * "You have **14** items ready to use", with only the number emphasised.
 *
 * The span is found from the placeholder's position in the *unformatted* resource rather
 * than by searching the formatted string for the digits, so it still lands in the right
 * place in a locale whose digits are not ASCII, or whose word order differs.
 */
@Composable
private fun ownedCountText(count: Int): AnnotatedString {
    // `pluralStringResource` with no format argument returns the *unformatted* template for
    // this count's plural form, which is exactly what the span maths below needs — and it
    // picks the right form, so one item no longer reads "1 items".
    val template = pluralStringResource(R.plurals.home_subtitle, count)
    val emphasis = SpanStyle(
        fontWeight = FontWeight.Bold,
        color = UwyhTheme.colors.textPrimary,
    )
    return remember(template, count, emphasis) {
        val marker = "%1\$d"
        val at = template.indexOf(marker)
        buildAnnotatedString {
            if (at < 0) {
                append(String.format(template, count))
            } else {
                append(template.substring(0, at))
                withStyle(emphasis) { append(count.toString()) }
                append(template.substring(at + marker.length))
            }
        }
    }
}

/** The amber streak card: a tinted fill with a matching hairline, not a solid chip. */
@Composable
private fun StreakCard(streak: Int, onClick: () -> Unit) {
    val secondary = MaterialTheme.colorScheme.secondary
    val label = pluralStringResource(R.plurals.cd_home_streak, streak, streak)

    Row(
        modifier = Modifier
            .heightIn(min = 52.dp)
            .clip(Radius.r16)
            .background(secondary.copy(alpha = 0.10f))
            .border(1.dp, secondary.copy(alpha = 0.55f), Radius.r16)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.s12)
            .semantics(mergeDescendants = true) { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        Icon(
            painter = painterResource(UwyhIcons.Flame),
            contentDescription = null,
            tint = secondary,
            modifier = Modifier.size(20.dp),
        )
        Column {
            Text(
                text = "$streak",
                style = UwyhTheme.type.titleM,
                color = secondary,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.home_streak_unit),
                style = UwyhTheme.type.labelS,
                color = secondary,
                maxLines = 1,
            )
        }
    }
}

/** Dashed-square "Add Item" row — a tinted affordance, not a filled card. */
@Composable
private fun AddItemRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = UwyhTheme.colors
    val primary = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.r16)
            .background(colors.primaryTint)
            .border(1.dp, colors.primaryEdge, Radius.r16)
            .clickable(onClick = onClick)
            .padding(Spacing.s16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .dashedBorder(primary, Radius.r12)
                .decorative(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(UwyhIcons.Plus),
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_add_item),
                style = UwyhTheme.type.titleS,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.home_add_item_sub),
                style = UwyhTheme.type.bodyS,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(UwyhIcons.ChevronRight),
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** The bin-side nudge: accent tint, solid accent glyph tile, and an underlined link. */
@Composable
private fun BeforeYouThrowItCard(
    onClick: () -> Unit,
    onBrowsePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = UwyhTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 94.dp)
            .clip(Radius.r16)
            .background(colors.accentTint)
            .border(1.dp, colors.accentEdge, Radius.r16)
            .clickable(onClick = onClick)
            .padding(Spacing.s16),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s12),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(Radius.r12)
                .background(colors.accent)
                .decorative(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(UwyhIcons.Trash),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.home_throw_title),
                style = UwyhTheme.type.titleS,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.home_throw_body),
                style = UwyhTheme.type.bodyS,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                // The row is the tap target; this is the label for it, so it must not be
                // a second focusable control sitting inside an already-clickable row.
                text = stringResource(R.string.home_throw_cta),
                style = UwyhTheme.type.bodyS.copy(
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline,
                ),
                color = colors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // The design's image slot. It was never filled with artwork, so rather than ship
        // an empty grey rectangle it does the thing the placeholder describes: browse for
        // a picture of the item you are about to bin.
        BrowseFilesTile(onClick = onBrowsePhoto)
    }
}

/**
 * The design's artwork slot on this card. The source PNG was never available, and the
 * dashed "or browse files" placeholder that stood in for it read as an unfinished upload
 * widget rather than as art — so it is drawn instead, the same way every other illustration
 * in the app is (DESIGN PRD §1.2).
 *
 * It stays tappable: photographing the thing you are about to bin is the fastest way into
 * the check, so the photo picker keeps its entry point here.
 */
@Composable
private fun BrowseFilesTile(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(width = 78.dp, height = 66.dp)
            .pressScale(interaction)
            .clip(Radius.r12)
            .background(MaterialTheme.colorScheme.errorContainer)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = stringResource(R.string.home_throw_browse),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(UwyhIcons.Cube),
            contentDescription = stringResource(R.string.home_throw_slot),
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(34.dp),
        )
        // A second, offset glyph reads as "a box of things" rather than one empty carton,
        // which is what the card is actually about.
        Icon(
            painter = painterResource(UwyhIcons.Camera),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Spacing.s4)
                .size(16.dp),
        )
    }
}

/**
 * The design's `1.5px dashed` border. Compose has no dashed `Modifier.border`, so the
 * stroke is drawn directly with a dash effect.
 */
private fun Modifier.dashedBorder(color: Color, shape: CornerBasedShape): Modifier =
    this.drawBehind {
        val stroke = Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
            ),
        )
        val inset = stroke.width / 2f
        drawRoundRect(
            color = color,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke.width, size.height - stroke.width),
            cornerRadius = CornerRadius(
                shape.topStart.toPx(size, this) - inset,
            ),
            style = stroke,
        )
    }

/**
 * A gradient tile. The copy sits at the bottom via `weight(1f)` on the spacer above it, so
 * every card's text baseline lines up however tall the tallest title runs.
 */
private const val DISABLED_MODE_ALPHA = 0.45f

/**
 * The hero: the design's photograph of a real shelf, with the headline, the three promises
 * and the one action laid over it.
 *
 * A photograph rather than the old flat gradient because that is what the product is about —
 * things you already own, on a table, in a house. The flat purple card said "app"; this says
 * "your stuff". The scrim is what makes it usable: dark at the top so the headline holds,
 * lifted through the middle so the scene is actually visible, dark again at the foot so the
 * bar and its button read as controls rather than as more photograph.
 */
@Composable
private fun HomeHero(
    pairIdeas: ImmutableList<PairIdeaUi>,
    onCombine: () -> Unit,
    onProject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ink = HERO_INK
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(Radius.r20),
    ) {
        Image(
            painter = painterResource(R.drawable.img_hero_scene),
            contentDescription = stringResource(R.string.cd_home_basket),
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to ink.copy(alpha = 0.76f),
                        0.42f to ink.copy(alpha = 0.14f),
                        1f to ink.copy(alpha = 0.80f),
                    ),
                )
                .decorative(),
        )

        Column(Modifier.padding(Spacing.s20)) {
            // One string, two colours — the design paints "make today?" in the accent. A
            // vertical brush does that without splitting the sentence into two resources,
            // which would have meant guessing where the break falls in thirty languages.
            //
            // The width fraction is what makes the brush read as two colours instead of one:
            // across the full card the headline fits on a single line, and a vertical
            // gradient inside one line of type just looks like a muddy purple. Held to
            // ~72% it wraps where the design wraps, white above and violet below.
            Text(
                text = stringResource(R.string.home_hero_title),
                style = UwyhTheme.type.displayS.copy(
                    brush = Brush.verticalGradient(
                        0f to Color.White,
                        0.42f to Color.White,
                        0.62f to HERO_TITLE_ACCENT,
                        1f to HERO_TITLE_ACCENT,
                    ),
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(HERO_TITLE_WIDTH),
            )
            Spacer(Modifier.height(Spacing.s6))
            Text(
                text = stringResource(R.string.home_hero_body),
                style = UwyhTheme.type.bodyM,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // The tags the design pins to the photograph, except these are the user's own
            // pairings rather than printed props: two things off their shelf and the thing
            // those two make. Nothing shows when the shelf is too bare to pair anything.
            if (pairIdeas.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.s16))
                pairIdeas.take(HERO_PAIR_PREVIEWS).forEachIndexed { index, pair ->
                    if (index > 0) Spacer(Modifier.height(Spacing.s8))
                    HeroPairTag(pair = pair, onOpen = { onProject(pair.projectId) })
                }
            }

            Spacer(Modifier.height(Spacing.s20))

            // The design's bottom bar. Its own panel, not just text on the photo — the
            // promises and the button are chrome, and they need a surface to sit on or the
            // scene shows through the letterforms.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Radius.r20)
                    // Opaque enough that the scene stops competing with the words. At 0.62
                    // the handwritten note in the photograph read straight through
                    // "Use what you already have".
                    .background(ink.copy(alpha = 0.80f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), Radius.r20)
                    .padding(Spacing.s16),
            ) {
                HeroBadge(
                    icon = UwyhIcons.Lightbulb,
                    label = stringResource(R.string.home_badge_ideas),
                    detail = stringResource(R.string.home_badge_ideas_sub),
                    tint = UwyhTheme.colors.accentFor(4),
                )
                Spacer(Modifier.height(Spacing.s12))
                HeroBadge(
                    icon = UwyhIcons.Leaf,
                    label = stringResource(R.string.home_badge_save),
                    detail = stringResource(R.string.home_badge_save_sub),
                    tint = UwyhTheme.colors.accentFor(1),
                )
                Spacer(Modifier.height(Spacing.s12))
                HeroBadge(
                    icon = UwyhIcons.Heart,
                    label = stringResource(R.string.home_badge_love),
                    detail = stringResource(R.string.home_badge_love_sub),
                    tint = UwyhTheme.colors.accentFor(0),
                )
                Spacer(Modifier.height(Spacing.s16))
                HeroCta(onClick = onCombine)
            }
        }
    }
}

/**
 * The hero's one button: a gradient pill with the sparkle at the head and a white disc at
 * the tail, exactly as the design draws it.
 *
 * Not `UPrimaryButton` because of that disc — the shared button's `trailingIcon` is a bare
 * glyph, and the circle is the part that makes this read as the screen's main action rather
 * than as one more row of text.
 */
@Composable
private fun HeroCta(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(R.string.home_hero_cta)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = HERO_CTA_HEIGHT)
            .pressScale(interaction)
            .clip(Radius.rFull)
            .background(UwyhTheme.gradients.hero)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = label,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A blank the same width as the disc, so the label sits centred in the pill rather
        // than centred in what is left of it.
        Spacer(Modifier.width(HERO_CTA_DISC))
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(UwyhIcons.Sparkle),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(Spacing.s8))
            Text(
                text = label,
                style = UwyhTheme.type.titleS,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(HERO_CTA_DISC)
                .clip(Radius.rFull)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(UwyhIcons.ArrowRight),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * A paper tag on the photograph: two of your things on the label, what they make on the
 * pill underneath. Tapping it opens that project.
 *
 * Cream and ink rather than the app's own surface colours — it is meant to look like a card
 * lying on the table in the picture, not like a control floating above it.
 */
@Composable
private fun HeroPairTag(
    pair: PairIdeaUi,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .widthIn(max = HERO_TAG_MAX_WIDTH)
            .clip(Radius.r12)
            .background(HERO_TAG_PAPER)
            .clickable(onClickLabel = pair.projectTitle, onClick = onOpen)
            .padding(horizontal = Spacing.s12, vertical = Spacing.s8),
    ) {
        Text(
            text = stringResource(R.string.home_pair_inputs, pair.first.name, pair.second.name),
            style = UwyhTheme.type.label,
            color = HERO_TAG_INK,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s6))
        Text(
            text = pair.projectTitle,
            style = UwyhTheme.type.labelS,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(Radius.r8)
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = Spacing.s8, vertical = Spacing.s4),
        )
    }
}

/** The photograph's own darkest wood, so the scrim reads as shadow rather than as a panel. */
private val HERO_INK = Color(0xFF0B0710)

/** The violet the design paints the second line of the headline in. */
private val HERO_TITLE_ACCENT = Color(0xFFA855F7)

/** Narrow enough that the headline breaks into the design's two lines. */
private const val HERO_TITLE_WIDTH = 0.72f

private val HERO_CTA_HEIGHT = 56.dp
private val HERO_CTA_DISC = 40.dp
private val HERO_TAG_MAX_WIDTH = 190.dp
private val HERO_TAG_PAPER = Color(0xFFEFE3CC)
private val HERO_TAG_INK = Color(0xFF2A2233)

/**
 * One of the three promises under the hero headline: a tinted disc and a short label.
 *
 * The disc is tinted with the glyph's own colour now that these sit on a photograph rather
 * than a saturated gradient — on the dark bar a white disc read as a hole, and the tint is
 * what tells the three apart at a glance.
 */
@Composable
private fun HeroBadge(
    icon: Int,
    label: String,
    detail: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(HERO_BADGE_SIZE)
                .clip(RoundedCornerShape(percent = 50))
                .background(tint.copy(alpha = 0.20f))
                .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(percent = 50)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(Spacing.s8))
        Column {
            Text(
                text = label,
                style = UwyhTheme.type.label,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // The second line the design gives each promise. Dimmer and smaller so the
            // three names still scan as a list at a glance, with the reason underneath for
            // whoever stops to read.
            Text(
                text = detail,
                style = UwyhTheme.type.labelS,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val HERO_BADGE_SIZE = 36.dp

/**
 * Two tags is the most the photograph carries before it stops being a photograph. The engine
 * finds more; the rest are named in full in the "Two things, one idea" row below.
 */
private const val HERO_PAIR_PREVIEWS = 2

/**
 * "Old dress + Denim jeans → Braided rag rug", drawn from two things the user owns.
 *
 * The two inputs show the user's own photograph when they took one, and the category glyph
 * when they did not — a real picture of their real dress beats anything we could draw, and
 * is the whole reason the app lets them photograph things at all.
 */
@Composable
private fun PairIdeaCard(pair: PairIdeaUi, onOpen: () -> Unit) {
    UCard(modifier = Modifier.width(PAIR_CARD_WIDTH), onClick = onOpen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PairThumb(pair.first)
            Spacer(Modifier.size(Spacing.s4))
            Text(
                text = "+",
                style = UwyhTheme.type.titleS,
                color = UwyhTheme.colors.textTertiary,
                maxLines = 1,
            )
            Spacer(Modifier.size(Spacing.s4))
            PairThumb(pair.second)
            Spacer(Modifier.weight(1f))
            Icon(
                painter = painterResource(UwyhIcons.ChevronRight),
                contentDescription = null,
                tint = UwyhTheme.colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }

        Spacer(Modifier.height(Spacing.s8))
        Text(
            // Localisable, and it names both halves — the string carries the separator so a
            // language that joins differently is not stuck with a hardcoded "+".
            text = stringResource(R.string.home_pair_inputs, pair.first.name, pair.second.name),
            style = UwyhTheme.type.labelS,
            color = UwyhTheme.colors.textTertiary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.s4))
        Text(
            text = pair.projectTitle,
            style = UwyhTheme.type.titleS,
            color = UwyhTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PairThumb(item: PairItemUi) {
    val colors = UwyhTheme.colors
    Box(
        modifier = Modifier
            .size(PAIR_THUMB_SIZE)
            .clip(Radius.r12)
            .background(colors.containerFor(item.colorIndex)),
        contentAlignment = Alignment.Center,
    ) {
        if (item.photoUri != null) {
            AsyncImage(
                model = item.photoUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                // Falls back to the glyph if the file has gone, rather than an empty square.
                error = painterResource(UwyhIcons.forItem(item.iconKey)),
                fallback = painterResource(UwyhIcons.forItem(item.iconKey)),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painter = painterResource(UwyhIcons.forItem(item.iconKey)),
                contentDescription = null,
                tint = colors.accentFor(item.colorIndex),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private val PAIR_CARD_WIDTH = 210.dp
private val PAIR_THUMB_SIZE = 44.dp

/**
 * How much of the hero card the copy may use, leaving the rest for the basket.
 *
 * A fraction and not a fixed dp: the reserved gap has to hold at 320dp and at 840dp, and
 * a hard-coded column width only ever looks right on the phone it was measured on.
 */
private const val HERO_TEXT_WIDTH_FRACTION = 0.68f

/**
 * Narrow enough that the hero headline wraps to two lines rather than one long one, and
 * breaks where the design breaks it — after "What can I" rather than after "make".
 */
private const val HERO_TITLE_WIDTH_FRACTION = 0.58f

@Composable
private fun QuickModeCard(
    title: String,
    subtitle: String,
    icon: Int,
    brush: Brush,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(196.dp)
            .heightIn(min = 112.dp)
            .pressScale(interaction)
            .clip(Radius.r16)
            .background(brush)
            .alpha(if (enabled) 1f else DISABLED_MODE_ALPHA)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(Spacing.s12),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(Radius.r12)
                .background(Color.White.copy(alpha = 0.22f))
                .decorative(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.weight(1f).heightIn(min = Spacing.s8))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = UwyhTheme.type.titleS,
                    color = Color.White,
                    // "Surprise Me" is one line and "One Object, Many Lives" is two; the
                    // reserved second line keeps every tile the same height in the row.
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = UwyhTheme.type.bodyS,
                    color = Color.White.copy(alpha = 0.82f),
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Spacing.s8))
            Icon(
                painter = painterResource(UwyhIcons.ChevronRight),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .padding(bottom = Spacing.s2)
                    .size(16.dp),
            )
        }
    }
}


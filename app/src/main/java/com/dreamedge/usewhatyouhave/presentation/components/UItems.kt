package com.dreamedge.usewhatyouhave.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Dimens
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Motion
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Radius
import com.dreamedge.usewhatyouhave.presentation.ui.theme.Spacing
import com.dreamedge.usewhatyouhave.presentation.ui.theme.UwyhTheme

/**
 * Filter and selection chip. A selected chip gets a check as well as a colour, because
 * colour alone is not an accessible state (DESIGN PRD §7).
 */
@Composable
fun UChip(
    label: String,
    selected: Boolean,
    /**
     * Null makes the chip a label rather than a control.
     *
     * Half the chips in this app are read-only — the items a Surprise Me project needs, the
     * two things What If picked for you, the selection echoed back on the Combine results
     * screen. Those were all passing `{}`, which left them rippling under a finger, focusable
     * by keyboard, and announced to TalkBack as buttons that do nothing. A chip with nothing
     * to do should not look like it has something to do.
     */
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIcon: Int? = null,
    height: Dp = Dimens.chipHeight,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val container = if (selected) scheme.primaryContainer else scheme.surfaceVariant
    val content = if (selected) scheme.onPrimaryContainer else UwyhTheme.colors.textSecondary
    val borderColor = if (selected) scheme.primary else scheme.outline
    val borderWidth = if (selected) 1.5.dp else 1.dp

    Row(
        modifier = modifier
            .heightIn(min = height)
            .then(if (onClick != null) Modifier.pressScale(interaction) else Modifier)
            .clip(RoundedCornerShape(percent = 50))
            .background(container)
            .border(borderWidth, borderColor, RoundedCornerShape(percent = 50))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = ripple(),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = Spacing.s12, vertical = Spacing.s6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s6),
    ) {
        if (selected) {
            Icon(
                painter = painterResource(UwyhIcons.Check),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(16.dp),
            )
        } else if (leadingIcon != null) {
            Icon(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = label,
            style = UwyhTheme.type.label,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val DISABLED_TILE_ALPHA = 0.38f

/**
 * A thing you own. Selection announces its position ("Glass jar, selected, 1 of 5") and
 * shows the ordinal, so the Combine grid is usable without seeing colour.
 */
@Composable
fun UItemTile(
    name: String,
    @DrawableRes icon: Int,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
    quantity: Int? = null,
    /**
     * A `file://` uri under the app's own `filesDir`, taken with the camera. When present
     * it replaces the category glyph — the point of letting someone photograph a thing is
     * that they then recognise *their* thing in the grid.
     */
    photoUri: String? = null,
    selected: Boolean = false,
    /**
     * The user named this thing and has not said what it counts as, so no project can ask
     * for it. The tile says so instead of showing a stock count for something that will
     * never appear in a result.
     */
    needsKind: Boolean = false,
    /**
     * What the thing is made of, in the filter chips' own words ("Containers", "Fabric").
     *
     * Supplying it switches the tile to the detailed My Stuff layout: left-aligned, with
     * the stock count as a corner badge rather than a line of text. Combine passes null and
     * gets the plain centred tile, where the corner is the selection ordinal's.
     */
    categoryLabel: String? = null,
    /** Opens the overflow menu. Null hides the kebab entirely. */
    onMenu: (() -> Unit)? = null,
    /** 1-based position in the selection, shown instead of a plain tick. */
    selectionOrdinal: Int? = null,
    selectionTotal: Int? = null,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    /**
     * Unavailable, not merely inert — Combine caps a selection at five, and a tile that
     * still looks tappable but silently does nothing reads as a broken app.
     */
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }

    // The design's springy 1.0 → 1.04 → 1.0 on select.
    val target = if (selected && animationsEnabled()) 1.04f else 1f
    val bounce by animateFloatAsState(target, Motion.springy(), label = "tileSelect")

    val description = when {
        selected && selectionOrdinal != null && selectionTotal != null ->
            stringResource(R.string.cd_selected_position, name, selectionOrdinal, selectionTotal)

        selected -> stringResource(R.string.cd_selected_position, name, 1, 1)
        else -> stringResource(R.string.cd_not_selected, name)
    }
    val countDescription = if (quantity != null) itemCountLabel(quantity) else ""

    Box(
        modifier = modifier
            .widthIn(min = Dimens.itemTileMinWidth)
            .scale(bounce)
            .pressScale(interaction)
            .alpha(if (enabled) 1f else DISABLED_TILE_ALPHA)
            .clip(Radius.r16)
            .background(scheme.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) scheme.primary else scheme.outline,
                shape = Radius.r16,
            )
            // No click at all when disabled: a ripple on a tile that cannot be chosen is
            // the same broken feedback as the silent no-op it replaces.
            .then(
                if (enabled) {
                    Modifier.combinedClickableCompat(interaction, onClick, onLongClick)
                } else {
                    Modifier
                }
            )
            .semantics { contentDescription = description },
    ) {
        // Two layouts, one component. The detailed one is My Stuff: name, category badge,
        // stock count and an overflow menu, all left-aligned so the eye runs down a single
        // edge. The plain one is the Combine grid, where a tile is a target to tap and a
        // centred glyph is easier to hit than one pushed into a corner.
        val detailed = categoryLabel != null

        Column(
            modifier = Modifier.padding(Spacing.s12),
            horizontalAlignment = if (detailed) {
                Alignment.Start
            } else {
                Alignment.CenterHorizontally
            },
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(Radius.r14)
                    .background(container),
                contentAlignment = Alignment.Center,
            ) {
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        // The glyph stays behind it, so a deleted or unreadable file
                        // degrades to the category icon instead of an empty square.
                        error = painterResource(icon),
                        fallback = painterResource(icon),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(Dimens.iconL),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = name,
                style = UwyhTheme.type.bodyS,
                color = UwyhTheme.colors.textPrimary,
                // Two lines always in the detailed layout, even for a one-word name. A grid
                // row is as tall as its tallest tile, so a wrapping "Old kitchen chair" next
                // to "Glass bottle" left the shorter card floating with a band of background
                // under it and the category badges on different baselines.
                minLines = if (detailed) 2 else 1,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (detailed) TextAlign.Start else TextAlign.Center,
            )
            // "Tap to classify" outranks everything below, because until it is answered the
            // count and the category are beside the point: the item matches nothing whatever
            // the quantity and whatever it is made of.
            //
            // Shown while selected too. Hiding it there was a mistake: selection is the exact
            // moment it matters, and on the Combine grid a ticked "Old dress" looked settled
            // while quietly being the reason the results came back empty.
            if (needsKind) {
                Text(
                    text = stringResource(R.string.stuff_needs_kind),
                    style = UwyhTheme.type.labelS,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (detailed) TextAlign.Start else TextAlign.Center,
                )
            } else if (categoryLabel != null) {
                // What the thing is made of, in the same words as the filter chips.
                Spacer(Modifier.height(Spacing.s6))
                Box(
                    modifier = Modifier
                        .clip(Radius.rFull)
                        .background(container)
                        .padding(horizontal = Spacing.s8, vertical = 3.dp),
                ) {
                    Text(
                        text = categoryLabel,
                        style = UwyhTheme.type.labelS,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else if (quantity != null && !selected) {
                Text(
                    text = itemCountLabel(quantity),
                    style = UwyhTheme.type.labelS,
                    color = UwyhTheme.colors.textTertiary,
                    maxLines = 1,
                )
            }
        }

        // Stock count and overflow, stacked down the top-right corner as in the design.
        // Hidden while selected, where the corner belongs to the selection tick instead.
        if (detailed && !selected) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.s8),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (quantity != null) {
                    Box(
                        modifier = Modifier
                            .clip(Radius.r8)
                            .background(scheme.surfaceVariant)
                            .padding(horizontal = Spacing.s8, vertical = 2.dp)
                            // The number alone is meaningless read aloud, so the badge
                            // announces the full "3 items" the tile used to spell out.
                            .clearAndSetSemantics {
                                contentDescription = countDescription
                            },
                    ) {
                        Text(
                            text = quantity.toString(),
                            style = UwyhTheme.type.labelS,
                            color = UwyhTheme.colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
                if (onMenu != null) {
                    Spacer(Modifier.height(Spacing.s4))
                    UIconButton(
                        icon = painterResource(UwyhIcons.DotsVertical),
                        contentDescription = stringResource(R.string.action_more),
                        onClick = onMenu,
                        tint = UwyhTheme.colors.textTertiary,
                        size = 28.dp,
                        iconSize = 16.dp,
                    )
                }
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacing.s6)
                    .size(26.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(scheme.primary)
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                if (selectionOrdinal != null) {
                    Text(
                        text = selectionOrdinal.toString(),
                        style = UwyhTheme.type.labelS,
                        color = scheme.onPrimary,
                    )
                } else {
                    Icon(
                        painter = painterResource(UwyhIcons.Check),
                        contentDescription = null,
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

/**
 * "3 items" / "1 item" for a stock count.
 *
 * The tile got the singular right and the add sheet did not, because each wrote the
 * `quantity == 1` branch itself and only one of them remembered. One function, one
 * decision — a plural would be the textbook answer, but the two strings already exist,
 * already translated, in all thirty locales.
 */
@Composable
fun itemCountLabel(quantity: Int): String = if (quantity == 1) {
    stringResource(R.string.stuff_item_count_one)
} else {
    stringResource(R.string.stuff_item_count, quantity)
}

/**
 * A project card. The "illustration" is a flat category-coloured shape rather than a
 * photo — the design does the same, and it means a project needs no asset to ship.
 */
@Composable
fun UProjectCard(
    title: String,
    meta: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
    @DrawableRes glyph: Int = UwyhIcons.Sparkle,
    /**
     * Category photography from [ProjectArtwork], or null to draw the generated artwork.
     * Decorative only — see that class for why it carries no content description.
     */
    @DrawableRes photo: Int? = null,
    ribbon: (@Composable () -> Unit)? = null,
    footnote: String? = null,
    isFavorite: Boolean = false,
    onFavoriteToggle: (() -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    UCard(modifier = modifier, contentPadding = 0.dp, onClick = onClick) {
        // 4:3 is right in the two-column grids this card was designed for. The mode
        // screens stack the same card full width, where that ratio becomes a ~280 dp slab
        // of flat colour above two lines of text. The height is therefore derived from the
        // measured width and capped — `heightIn` + `aspectRatio` cannot express this,
        // because aspectRatio still reports the uncapped height and the title draws on top.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val imageHeight = (maxWidth / Dimens.projectCardImageRatio)
                .coerceAtMost(Dimens.projectCardImageMax)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(imageHeight)
                    .clip(Radius.r16)
                    .background(container),
                contentAlignment = Alignment.Center,
            ) {
                if (photo != null) {
                    // Inset on the category colour, not full-bleed. These are small cut-out
                    // product images — the smallest is 103x101 — so `Crop` across a 1080 px
                    // card upscaled them tenfold and they turned to mush.
                    //
                    // `fillMaxSize` and not `fillMaxHeight`: with only a height constraint
                    // the Image takes its intrinsic width, and `Fit` then scales to whichever
                    // axis binds first — the narrow one — so the picture came out at native
                    // size, marooned in the middle of the band. Sizing the layout box to the
                    // whole band lets Fit use the height.
                    Image(
                        painter = painterResource(photo),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(Spacing.s16),
                    )
                } else {
                    Icon(
                        painter = painterResource(glyph),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(64.dp),
                    )
                }
                if (onFavoriteToggle != null) {
                    // Heart, and *filled* when set. This drew the outline bookmark in both
                    // states and only changed its tint, so a favourited project on Discover
                    // or the Favourites screen itself looked exactly like an unfavourited
                    // one — a tint alone is not a state a person reads at a glance.
                    //
                    // Heart rather than bookmark because the feature, the screen and the
                    // Profile shortcut are all called Favourites; the bookmark was saying
                    // "saved for later", which is a different promise.
                    UIconButton(
                        icon = painterResource(
                            if (isFavorite) UwyhIcons.HeartFilled else UwyhIcons.Heart
                        ),
                        contentDescription = stringResource(
                            if (isFavorite) {
                                R.string.action_favorite_remove
                            } else {
                                R.string.action_favorite_add
                            }
                        ),
                        onClick = onFavoriteToggle,
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else Color.White,
                        background = Color.Black.copy(alpha = 0.18f),
                        size = 40.dp,
                        iconSize = 18.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Spacing.s8),
                    )
                }
            }
        }

        Column(Modifier.padding(Spacing.s16)) {
            if (ribbon != null) {
                ribbon()
                Spacer(Modifier.height(Spacing.s8))
            }
            // minLines == maxLines, so a one-word title reserves the same two lines a
            // wrapping one takes. Grid neighbours then end at the same y without anyone
            // pinning a dp height on text — DESIGN PRD §3 rule 1.
            Text(
                text = title,
                style = UwyhTheme.type.titleS,
                color = UwyhTheme.colors.textPrimary,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Spacing.s4))
            Text(
                text = meta,
                style = UwyhTheme.type.bodyS,
                color = UwyhTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (footnote != null) {
                Spacer(Modifier.height(Spacing.s4))
                Text(
                    text = footnote,
                    style = UwyhTheme.type.labelS,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Numbered step marker: active is Primary, done is Tertiary with a tick. */
@Composable
fun UStepper(
    index: Int,
    state: StepState,
    modifier: Modifier = Modifier,
    showConnector: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val (background, content) = when (state) {
        StepState.DONE -> scheme.tertiary to scheme.onTertiary
        StepState.ACTIVE -> scheme.primary to scheme.onPrimary
        StepState.PENDING -> scheme.surfaceVariant to UwyhTheme.colors.textTertiary
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(background),
            contentAlignment = Alignment.Center,
        ) {
            if (state == StepState.DONE) {
                Icon(
                    painter = painterResource(UwyhIcons.Check),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Text(
                    text = (index + 1).toString(),
                    style = UwyhTheme.type.labelS,
                    color = content,
                )
            }
        }
        if (showConnector) {
            Box(
                Modifier
                    .size(width = 2.dp, height = 24.dp)
                    .background(scheme.outline)
                    .decorative(),
            )
        }
    }
}

enum class StepState { PENDING, ACTIVE, DONE }

/**
 * The item "form" — a thing drawn as stacked coloured blocks rather than an icon, the way
 * the design's `FORMS` recipes do it. Used on the Combine selection grid, where a row of
 * identical outline glyphs would be hard to tell apart at a glance.
 */
@Composable
fun ItemForm(
    parts: List<FormPart>,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.decorative()) {
        parts.forEach { part ->
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = part.left.dp, bottom = part.bottom.dp)
                    .size(width = part.width.dp, height = part.height.dp)
                    .clip(RoundedCornerShape(part.radius.dp))
                    .background(part.color),
            )
        }
    }
}

/** One block of an [ItemForm], positioned from the bottom-start of a 56×58 stage. */
data class FormPart(
    val left: Int,
    val bottom: Int,
    val width: Int,
    val height: Int,
    val radius: Int,
    val color: Color,
)

/** Tiles are tap-to-select and long-press-to-enter-selection-mode. */
@Composable
private fun Modifier.combinedClickableCompat(
    interaction: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
): Modifier = if (onLongClick == null) {
    this.clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
} else {
    this.combinedClickable(
        interactionSource = interaction,
        indication = ripple(),
        onLongClick = onLongClick,
        onClick = onClick,
    )
}

/**
 * A project's artwork wherever it appears full width — the details header, the guide, and
 * Home's "Today's idea".
 *
 * Takes the same [photo] the cards take, so one project keeps one picture all the way
 * through: results → details → guide. Without a photo it falls back to the generated flat
 * art, which is what every project used before any imagery existed.
 */
@Composable
fun FlatProjectArt(
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
    @DrawableRes glyph: Int = UwyhIcons.Sparkle,
    @DrawableRes photo: Int? = null,
) {
    Box(
        modifier = modifier.background(container),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            // Inset, not full-bleed: these are small cut-out product images and stretching
            // one across a 260 dp header is what turned them to mush the first time.
            Image(
                painter = painterResource(photo),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.s24)
                    .decorative(),
            )
        } else {
            Icon(
                painter = painterResource(glyph),
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .fillMaxSize(0.42f)
                    .decorative(),
            )
        }
    }
}

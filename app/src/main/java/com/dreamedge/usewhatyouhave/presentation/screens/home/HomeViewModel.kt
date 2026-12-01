package com.dreamedge.usewhatyouhave.presentation.screens.home

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.engine.MatchEngine
import com.dreamedge.usewhatyouhave.domain.engine.StreakCalculator
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.Item
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.Match
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.repository.ChallengeRepository
import com.dreamedge.usewhatyouhave.domain.repository.CreationRepository
import com.dreamedge.usewhatyouhave.domain.repository.FavoriteRepository
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import androidx.annotation.StringRes
import com.dreamedge.usewhatyouhave.presentation.components.ProjectArtwork
import com.dreamedge.usewhatyouhave.presentation.components.labelRes
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * One immutable state object per screen. Every string is already formatted here — a
 * currency switch in Settings has to change Home without Home knowing anything about
 * currencies.
 */
@Immutable
data class HomeUiState(
    val loading: Boolean = true,
    val displayName: String = "",
    val ownedCount: Int = 0,
    val streakDays: Int = 0,
    val todaysIdea: ProjectCardUi? = null,
    /**
     * Which of the user's own things "One Object, Many Lives" should open on. The card
     * used to be wired to the literal id `"jar"`, so it showed a glass jar to someone who
     * owns none — the one screen in the app whose entire point is *your* object.
     */
    val oneObjectItemId: String? = null,
    /**
     * "This plus this becomes that", built from the user's own two things.
     *
     * The whole promise of the app is a pairing, and Home only ever showed the finished
     * project — never what went into it. Naming both halves is what makes an idea feel
     * possible: "Old dress + Denim jeans" is a sentence about your cupboard, where "Braided
     * rag rug" alone is a sentence about somebody else's.
     */
    val pairIdeas: ImmutableList<PairIdeaUi> = persistentListOf(),
    val activeChallenge: ActiveChallengeUi? = null,
    val itemsSaved: String = "0",
    val projectsMade: String = "0",
    val moneySaved: String = "",
) {
    /** Steps 3–8 of the design's Home collapse to an empty state until there is stock. */
    val isEmpty: Boolean get() = !loading && ownedCount == 0
}

/**
 * The meta line is pre-joined for the compact cards, but the parts are carried separately
 * too — Home's "Today's idea" shows them as three icon-and-label pairs, and re-splitting a
 * joined string to get them back would break the moment a locale used a different
 * separator.
 */
@Immutable
data class ProjectCardUi(
    val id: String,
    val title: String,
    /**
     * Raw minutes and a string id rather than finished words: a ViewModel has no locale, so
     * anything it formats by hand ships in English. The card resolves both — see
     * [com.dreamedge.usewhatyouhave.presentation.components.projectMeta].
     */
    val minutes: Int,
    @param:StringRes val difficultyRes: Int,
    val itemCount: Int,
    val colorIndex: Int,
    val savedLabel: String,
    /** Needs nothing bought, so it shows the "Zero buy" chip instead of a saving. */
    val isZeroBuy: Boolean = false,
    val isFavorite: Boolean = false,
    /**
     * The things this idea still needs, named, when the card is shown against a selection.
     *
     * One Object and Before You Throw It list every project that uses your thing — and said
     * nothing about what else each one takes. "10 lives found" over a list you cannot act on
     * is worse than five you can: the only way to learn a project needed garden twine was to
     * open it. Empty means you already have everything it asks for.
     */
    val missingNames: ImmutableList<String> = persistentListOf(),
    /**
     * Resolved once, here, so a project carries the same picture everywhere it appears —
     * Home, Discover, Combine results, Surprise Me. Null keeps the generated artwork.
     */
    @param:DrawableRes val photoRes: Int? = null,
)

/** One of the user's things, as it appears in a pairing. */
@Immutable
data class PairItemUi(
    val name: String,
    val iconKey: String,
    val colorIndex: Int,
    /** Their own photograph, when they took one. Beats any glyph we could draw. */
    val photoUri: String? = null,
)

@Immutable
data class PairIdeaUi(
    val projectId: String,
    val projectTitle: String,
    val colorIndex: Int,
    @param:DrawableRes val photoRes: Int? = null,
    val first: PairItemUi,
    val second: PairItemUi,
)

@Immutable
data class ActiveChallengeUi(
    val id: String,
    val title: String,
    val progressLabel: String,
    val progress: Float,
    /** Drives the "Active" badge and whether the action reads Continue or Join. */
    val isJoined: Boolean,
)

class HomeViewModel(
    itemRepository: ItemRepository,
    projectRepository: ProjectRepository,
    creationRepository: CreationRepository,
    challengeRepository: ChallengeRepository,
    impactRepository: ImpactRepository,
    preferencesRepository: PreferencesRepository,
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        itemRepository.observeOwned(),
        projectRepository.observeAll(),
        // combine tops out at five typed sources, and the impact block already spends one
        // of them on a nested combine — so challenges, favourites and the streak's input
        // travel together.
        combine(
            challengeRepository.observeAll(),
            favoriteRepository.observeIds(),
            impactRepository.observeActivityTimestamps(),
            ::Triple,
        ),
        creationRepository.observeCompletedCount(),
        combine(
            impactRepository.observeItemsSavedCount(),
            impactRepository.observeTotalSavedMinor(),
            preferencesRepository.observeCurrency(),
            preferencesRepository.observeUnits(),
            preferencesRepository.observeDisplayName(),
        ) { itemsSaved, savedMinor, currency, units, name ->
            Impact(itemsSaved, savedMinor, UnitFormatter(currency, units), name)
        },
    ) { owned, projects, progress, completed, impact ->
        val (challenges, favorites, activity) = progress
        val ownedIds: Set<ItemId> = owned.map { it.id }.toSet()
        val kinds = owned.mapNotNull { item -> item.kindOf?.let { item.id to it } }.toMap()
        val engine = MatchEngine(projects, kindOf = { kinds[it] })

        val matches = if (ownedIds.isEmpty()) {
            emptyList()
        } else {
            engine.match(ownedIds, owned.map { it.id }, MatchFilter(allowIncomplete = true))
                .matches
        }

        // "A + B becomes C", from what the user actually owns.
        //
        // Only projects that are fully makeable and use exactly two of their things: a pair
        // is the shape the promise is made in, and a card that quietly needed a third item
        // would be the same near-miss confusion Combine was just cleared of. `usedOwned`
        // carries the user's own ids, so a thing they named themselves keeps its own name
        // and its own photograph here.
        val byId = owned.associateBy { it.id }
        val pairs = matches
            .filter { it.missingCount == 0 && it.usedOwned.size == 2 }
            .mapNotNull { match ->
                val a = byId[match.usedOwned[0]] ?: return@mapNotNull null
                val b = byId[match.usedOwned[1]] ?: return@mapNotNull null
                PairIdeaUi(
                    projectId = match.project.id,
                    projectTitle = match.project.title,
                    colorIndex = match.project.colorIndex,
                    photoRes = ProjectArtwork.forTags(match.project.tags),
                    first = a.toPairUi(),
                    second = b.toPairUi(),
                )
            }
            .take(PAIR_IDEA_LIMIT)

        // Home always shows a challenge. Before anything is joined the card would simply
        // be absent, which reads as a hole in the layout rather than as "nothing to do" —
        // so it falls back to the first challenge still open, and the card says whether it
        // is running or waiting to be joined.
        val active = challenges.firstOrNull { it.isJoined && !it.isComplete }
            ?: challenges.firstOrNull { !it.isComplete }

        HomeUiState(
            loading = false,
            displayName = impact.displayName,
            ownedCount = owned.sumOf { it.quantity },
            // Consecutive days with activity — not the number of challenges joined, which
            // is what this used to count under a label that says "day streak".
            streakDays = StreakCalculator.currentStreak(activity, System.currentTimeMillis()),
            todaysIdea = matches.firstOrNull()
                ?.let { it.toCardUi(impact.formatter, it.project.id in favorites) },
            // The thing with the most second lives is the most interesting one to open on.
            oneObjectItemId = owned
                .maxByOrNull { item -> matches.count { item.id in it.project.requiredItemIds } }
                ?.id,
            pairIdeas = pairs.toImmutableList(),
            activeChallenge = active?.let {
                ActiveChallengeUi(
                    id = it.id,
                    title = it.title,
                    progressLabel = impact.formatter.ratio(it.daysDone.size, it.taskCount),
                    progress = it.progress(),
                    isJoined = it.isJoined,
                )
            },
            itemsSaved = impact.itemsSaved.toString(),
            projectsMade = completed.toString(),
            moneySaved = impact.formatter.money(impact.savedMinor),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun toggleFavorite(projectId: String) {
        viewModelScope.launch { favoriteRepository.toggle(projectId) }
    }

    private data class Impact(
        val itemsSaved: Int,
        val savedMinor: Long,
        val formatter: UnitFormatter,
        val displayName: String,
    )
}

/** Shared by Home, Discover and Combine — the same card, formatted the same way. */
internal fun Match.toCardUi(
    formatter: UnitFormatter,
    isFavorite: Boolean = false,
    /** Catalogue id -> display name, so a missing item can be named rather than slugged. */
    nameOf: Map<ItemId, String> = emptyMap(),
): ProjectCardUi = project.toCardUi(formatter, isFavorite).copy(
    missingNames = missing.mapNotNull { nameOf[it] }.toImmutableList(),
)

internal fun Project.toCardUi(
    formatter: UnitFormatter,
    isFavorite: Boolean = false,
): ProjectCardUi {
    return ProjectCardUi(
        id = id,
        title = title,
        minutes = minutes,
        difficultyRes = difficulty.labelRes(),
        itemCount = requiredItemIds.size,
        colorIndex = colorIndex,
        savedLabel = formatter.money(savedMinor),
        isZeroBuy = costMinor == 0L,
        isFavorite = isFavorite,
        photoRes = ProjectArtwork.forTags(tags),
    )
}

internal fun Item.displayQuantity(): Int = quantity

private fun Item.toPairUi() = PairItemUi(
    name = name,
    iconKey = iconKey,
    colorIndex = colorIndex,
    photoUri = photoUri,
)

/** Enough pairings to browse, few enough that Home stays a summary. */
private const val PAIR_IDEA_LIMIT = 6

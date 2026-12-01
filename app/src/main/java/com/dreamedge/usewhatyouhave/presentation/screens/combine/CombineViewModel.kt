package com.dreamedge.usewhatyouhave.presentation.screens.combine

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.engine.MatchEngine
import androidx.annotation.StringRes
import com.dreamedge.usewhatyouhave.domain.model.ItemSource
import com.dreamedge.usewhatyouhave.presentation.components.ProjectArtwork
import com.dreamedge.usewhatyouhave.presentation.components.labelRes
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.Ribbon
import com.dreamedge.usewhatyouhave.domain.model.Scenario
import com.dreamedge.usewhatyouhave.domain.model.Suggestion
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.CategoryFilter
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.ItemUi
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.toUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Segmented filter above the results list.
 *
 * "No extra items" used to live here. Every result is now complete by definition, so the
 * chip could only ever be a no-op — and a control that changes nothing is worse than no
 * control at all.
 */
enum class ResultFilter(val labelRes: Int, val scenario: Scenario? = null) {
    ALL(com.dreamedge.usewhatyouhave.R.string.combine_filter_all),
    EASY(com.dreamedge.usewhatyouhave.R.string.combine_filter_easy),
    QUICK(com.dreamedge.usewhatyouhave.R.string.combine_filter_quick),

    // The engine has carried these three predicates since the first build (PRD §5) and no
    // screen ever asked for them. EASY and QUICK stay expressed as difficulty/minutes
    // rather than as Scenario.QUICK, because as separate chips they can be picked apart —
    // "quick" and "easy" are not the same wish.
    LOW_BUDGET(com.dreamedge.usewhatyouhave.R.string.combine_filter_low_budget, Scenario.LOW_BUDGET),
    HOME(com.dreamedge.usewhatyouhave.R.string.combine_filter_home, Scenario.HOME),
    GARDEN(com.dreamedge.usewhatyouhave.R.string.combine_filter_garden, Scenario.GARDEN),
}

@Immutable
data class SelectedChipUi(val id: ItemId, val name: String, val colorIndex: Int)

@Immutable
data class CombineSelectUiState(
    val loading: Boolean = true,
    val items: ImmutableList<ItemUi> = persistentListOf(),
    val filter: CategoryFilter = CategoryFilter.ALL,
    val query: String = "",
    val selected: ImmutableList<SelectedChipUi> = persistentListOf(),
) {
    val canCombine: Boolean get() = selected.size >= SelectionRepository.MIN
    val selectionFull: Boolean get() = selected.size >= SelectionRepository.MAX

    fun ordinalOf(id: ItemId): Int? =
        selected.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.plus(1)
}

@Immutable
data class ResultCardUi(
    val id: String,
    val title: String,
    /** Raw, so the card can localise them — see [ProjectCardUi]. */
    val minutes: Int,
    @param:StringRes val difficultyRes: Int,
    val colorIndex: Int,
    val savedLabel: String,
    val ribbon: Ribbon,
    val usesCount: Int,
    // No `photoRes`: the results list draws the generated per-project artwork instead of a
    // shared category photo, so nothing here would read it. Carrying it anyway is how a
    // field quietly outlives the screen that wanted it.
    /** Empty on a complete result; the one thing still needed on a near miss. */
    val missingNames: ImmutableList<String> = persistentListOf(),
)

@Immutable
data class SwapChipUi(val id: ItemId, val name: String)

@Immutable
data class CombineResultsUiState(
    val loading: Boolean = true,
    val results: ImmutableList<ResultCardUi> = persistentListOf(),
    /**
     * Ideas that use what was picked and are one item short, shown only when nothing is
     * fully makeable.
     *
     * Combine answers "what do these become", and for most pairs the honest answer is
     * "almost this". Measured over the catalogue, 85% of two-item mixes complete no project
     * but sit one item away from one — so holding the line at complete-only meant an empty
     * screen almost every time, with the answer sitting just behind it. These never displace
     * a real result: they only appear when [results] is empty, and each names the one thing
     * still missing so it is an instruction, not a tease.
     */
    val nearResults: ImmutableList<ResultCardUi> = persistentListOf(),
    val selectedChips: ImmutableList<SelectedChipUi> = persistentListOf(),
    val filter: ResultFilter = ResultFilter.ALL,
    /**
     * Zero Buy Mode narrows these results to projects that cost nothing. It is surfaced on
     * the screen because a filter the user set on another screen, days ago, must never
     * quietly explain away missing results.
     */
    val zeroBuyOn: Boolean = false,
    /** Only populated when there is nothing to show — never a dead end. */
    val removeSuggestion: SwapChipUi? = null,
    val swapSuggestions: ImmutableList<SwapChipUi> = persistentListOf(),
    /**
     * Names of the picked items that never said what they are.
     *
     * Every bundled project asks for catalogue slugs, so an item with a `usr_` id and no
     * `kindOf` cannot appear in any result — no matter what it is combined with. When that
     * is the reason the screen is empty, "try removing one item, or swap in something
     * below" is advice that cannot work: the things it offers to swap in are usually
     * unclassified too, so the user follows it and gets the same empty screen again.
     */
    val unclassifiedNames: ImmutableList<String> = persistentListOf(),
) {
    /** Nothing at all to show — not even something a single item away. */
    val isEmpty: Boolean get() = !loading && results.isEmpty() && nearResults.isEmpty()

    /** No exact answer, but the near ones are worth reading. */
    val showingNearOnly: Boolean get() = !loading && results.isEmpty() && nearResults.isNotEmpty()

    /**
     * Nothing here can ever match, so the swap-and-remove advice would be a wild goose chase.
     *
     * Only claimed while the list is unfiltered. With a chip on, the empty screen is the
     * chip's doing — "nothing you own makes a garden thing" — and blaming the items for not
     * saying what they are would send the user off to classify things that are already fine.
     */
    val blockedByUnclassified: Boolean
        get() = isEmpty && filter == ResultFilter.ALL && unclassifiedNames.isNotEmpty()
}

class CombineViewModel(
    private val selectionRepository: SelectionRepository,
    itemRepository: ItemRepository,
    projectRepository: ProjectRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val categoryFilter = MutableStateFlow(CategoryFilter.ALL)
    private val query = MutableStateFlow("")
    private val resultFilter = MutableStateFlow(ResultFilter.ALL)

    private val ownedItems = itemRepository.observeOwned()

    val selectState: StateFlow<CombineSelectUiState> = combine(
        ownedItems,
        selectionRepository.selected,
        categoryFilter,
        query,
    ) { owned, selected, filter, activeQuery ->
        val byId = owned.associateBy { it.id }
        CombineSelectUiState(
            loading = false,
            items = owned
                .filter { it.category in filter.categories }
                .filter { activeQuery.isBlank() || it.name.contains(activeQuery, ignoreCase = true) }
                .map { it.toUi() }
                .toImmutableList(),
            filter = filter,
            query = activeQuery,
            selected = selected.mapNotNull { id ->
                byId[id]?.let { SelectedChipUi(it.id, it.name, it.colorIndex) }
            }.toImmutableList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CombineSelectUiState())

    val resultsState: StateFlow<CombineResultsUiState> = combine(
        // Paired because `combine` tops out at five typed sources and the formatter already
        // spends one on a nested combine.
        combine(ownedItems, itemRepository.observeCatalogue()) { o, c -> o to c },
        projectRepository.observeAll(),
        selectionRepository.selected,
        resultFilter,
        combine(
            preferencesRepository.observeCurrency(),
            preferencesRepository.observeUnits(),
            preferencesRepository.observeZeroBuyEnabled(),
        ) { c, u, zeroBuy -> UnitFormatter(c, u) to zeroBuy },
    ) { ownedAndCatalogue, projects, selected, filter, formatterAndMode ->
        val (owned, catalogue) = ownedAndCatalogue
        val (formatter, zeroBuyOn) = formatterAndMode
        // Names for the whole catalogue, not just what is owned: a *missing* item is by
        // definition one the user does not have.
        val nameOf = catalogue.associate { it.id to it.name }
        val byId = owned.associateBy { it.id }
        val ownedIds = owned.map { it.id }.toSet()
        val materials = owned.associate { it.id to it.material }
        // "Old dress" is only matchable because it declares what it counts as.
        val kinds = owned.mapNotNull { item -> item.kindOf?.let { item.id to it } }.toMap()

        val engine = MatchEngine(
            projects = projects,
            materialOf = { materials[it] },
            kindOf = { kinds[it] },
        )
        val outcome = engine.match(
            owned = ownedIds,
            selected = selected,
            filter = MatchFilter(
                scenarios = setOfNotNull(Scenario.ZERO_BUY.takeIf { zeroBuyOn }, filter.scenario),
                maxMinutes = if (filter == ResultFilter.QUICK) QUICK_MINUTES else null,
                difficulty = if (filter == ResultFilter.EASY) Difficulty.EASY else null,
                // Combine answers one question: what do *these* things become. A project
                // still short an item is not an answer to that — the user picked a specific
                // handful and cannot make it. This used to be opt-in behind a "No extra
                // items" chip, which meant the default view mixed in projects the selection
                // could not actually produce.
                //
                // Discover and the mode screens still pass `allowIncomplete`, because
                // browsing is exactly where "you are one jar away" is worth knowing.
                onlyComplete = true,
            ),
        )

        // Only when nothing is fully makeable. Re-running the engine rather than widening
        // the first pass keeps complete results strictly first-class: a near miss can never
        // outrank or dilute a real answer, it only fills a screen that would be blank.
        val near = if (outcome.matches.isNotEmpty()) {
            emptyList()
        } else {
            engine.match(
                owned = ownedIds,
                selected = selected,
                filter = MatchFilter(
                    scenarios = setOfNotNull(Scenario.ZERO_BUY.takeIf { zeroBuyOn }, filter.scenario),
                    maxMinutes = if (filter == ResultFilter.QUICK) QUICK_MINUTES else null,
                    difficulty = if (filter == ResultFilter.EASY) Difficulty.EASY else null,
                    allowIncomplete = true,
                ),
            ).matches
                // Exactly one thing short, and it has to actually use something that was
                // picked — otherwise the list fills with projects the selection never
                // touched, which is the "extra ideas" noise this screen was cleared of.
                .filter { it.missingCount == 1 && it.usedOwned.isNotEmpty() }
                .take(NEAR_MISS_LIMIT)
        }

        CombineResultsUiState(
            loading = false,
            nearResults = near.map { match ->
                ResultCardUi(
                    id = match.project.id,
                    title = match.project.title,
                    minutes = match.project.minutes,
                    difficultyRes = match.project.difficulty.labelRes(),
                    colorIndex = match.project.colorIndex,
                    savedLabel = formatter.money(match.project.savedMinor),
                    ribbon = match.ribbon,
                    usesCount = match.usedOwned.size,
                    missingNames = match.missing.mapNotNull { nameOf[it] }.toImmutableList(),
                )
            }.toImmutableList(),
            results = outcome.matches.map { match ->
                ResultCardUi(
                    id = match.project.id,
                    title = match.project.title,
                    minutes = match.project.minutes,
                    difficultyRes = match.project.difficulty.labelRes(),
                    colorIndex = match.project.colorIndex,
                    savedLabel = formatter.money(match.project.savedMinor),
                    ribbon = match.ribbon,
                    usesCount = match.usedOwned.size,
                )
            }.toImmutableList(),
            selectedChips = selected.mapNotNull { id ->
                byId[id]?.let { SelectedChipUi(it.id, it.name, it.colorIndex) }
            }.toImmutableList(),
            filter = filter,
            zeroBuyOn = zeroBuyOn,
            removeSuggestion = outcome.suggestions
                .filterIsInstance<Suggestion.RemoveItem>()
                .firstOrNull()
                ?.let { s -> byId[s.itemId]?.let { SwapChipUi(it.id, it.name) } },
            swapSuggestions = outcome.suggestions
                .filterIsInstance<Suggestion.SwapItem>()
                .flatMap { it.alternatives }
                .mapNotNull { id -> byId[id]?.let { SwapChipUi(it.id, it.name) } }
                .toImmutableList(),
            unclassifiedNames = selected
                .mapNotNull { byId[it] }
                .filter { it.source != ItemSource.CATALOGUE && it.kindOf == null }
                .map { it.name }
                .toImmutableList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CombineResultsUiState())

    fun toggle(id: ItemId) = selectionRepository.toggle(id)
    fun reset() = selectionRepository.clear()
    fun setAll(ids: List<ItemId>) = selectionRepository.setAll(ids)
    fun setCategoryFilter(filter: CategoryFilter) { categoryFilter.value = filter }
    fun setQuery(value: String) { query.value = value }
    fun setResultFilter(filter: ResultFilter) { resultFilter.value = filter }

    /** Turning the mode off from the results banner, where its effect is being felt. */
    fun setZeroBuyEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setZeroBuyEnabled(enabled)
    }

    private companion object {
        const val QUICK_MINUTES = 30

        /**
         * How many near misses to offer. Enough to be useful, few enough that the screen
         * still reads as "not quite" rather than as a full list of results.
         */
        const val NEAR_MISS_LIMIT = 6
    }
}

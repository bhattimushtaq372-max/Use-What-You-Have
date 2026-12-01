package com.dreamedge.usewhatyouhave.presentation.screens.discover

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.ProjectTags
import com.dreamedge.usewhatyouhave.domain.repository.FavoriteRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.presentation.components.UwyhIcons
import com.dreamedge.usewhatyouhave.presentation.screens.home.ProjectCardUi
import com.dreamedge.usewhatyouhave.presentation.screens.home.toCardUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The six browse tiles from DESIGN PRD §6.9, each a tag predicate. */
enum class DiscoverCategory(
    val labelRes: Int,
    val icon: Int,
    val colorIndex: Int,
    val tags: Set<String>,
) {
    STORAGE(R.string.discover_cat_storage, UwyhIcons.Cube, 0, setOf(ProjectTags.STORAGE, ProjectTags.ORGANISE)),
    GARDEN(R.string.discover_cat_garden, UwyhIcons.Leaf, 3, setOf(ProjectTags.GARDEN)),
    KIDS(R.string.discover_cat_kids, UwyhIcons.People, 5, setOf(ProjectTags.KIDS)),
    LIGHTING(R.string.discover_cat_lighting, UwyhIcons.Lamp, 2, setOf(ProjectTags.LIGHTING)),
    GIFTS(R.string.discover_cat_gifts, UwyhIcons.Gift, 1, setOf(ProjectTags.GIFT)),
    REPAIR(R.string.discover_cat_repair, UwyhIcons.Wand, 4, setOf(ProjectTags.REPAIR)),
}

/** Collections are computed, not tagged — see the note on [ProjectTags]. */
enum class DiscoverCollection(val labelRes: Int, val icon: Int, val colorIndex: Int) {
    ALL(R.string.discover_all, UwyhIcons.Grid, 0),
    POPULAR(R.string.discover_popular, UwyhIcons.Star, 2),
    ZERO_BUY(R.string.discover_zero_buy, UwyhIcons.Flame, 1),
    QUICK(R.string.discover_quick, UwyhIcons.Clock, 3),
}

/**
 * The search-field filter. Deliberately the same three axes Combine offers — effort, time
 * and cost — so a chip means the same thing wherever it appears.
 */
enum class ProjectFilter(val labelRes: Int) {
    ALL(R.string.combine_filter_all),
    EASY(R.string.combine_filter_easy),
    QUICK(R.string.combine_filter_quick),
    FREE(R.string.project_free),
}

@Immutable
data class CategoryTileUi(
    val category: DiscoverCategory,
    val count: Int,
)

@Immutable
data class CollectionTileUi(
    val collection: DiscoverCollection,
    val count: Int,
)

@Immutable
data class DiscoverUiState(
    val loading: Boolean = true,
    val query: String = "",
    val categories: ImmutableList<CategoryTileUi> = persistentListOf(),
    val collections: ImmutableList<CollectionTileUi> = persistentListOf(),
    val searchResults: ImmutableList<ProjectCardUi> = persistentListOf(),
    val filter: ProjectFilter = ProjectFilter.ALL,
    /** The tapped tile's own heading, and its projects. Empty until a tile is opened. */
    val listTitleRes: Int? = null,
    val listResults: ImmutableList<ProjectCardUi> = persistentListOf(),
) {
    val searching: Boolean get() = query.isNotBlank()
    val noMatches: Boolean get() = searching && searchResults.isEmpty()
}

class DiscoverViewModel(
    projectRepository: ProjectRepository,
    itemRepository: ItemRepository,
    preferencesRepository: PreferencesRepository,
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")

    /**
     * Set by the list screen from its route argument. Null on the Discover tab itself, so
     * the tab does not pay for a filter nobody asked for.
     */
    private val listFilter = MutableStateFlow<String?>(null)

    private val filter = MutableStateFlow(ProjectFilter.ALL)

    val state: StateFlow<DiscoverUiState> = combine(
        projectRepository.observeAll(),
        itemRepository.observeOwnedIds(),
        combine(query, listFilter, filter) { q, l, f -> Triple(q, l, f) },
        favoriteRepository.observeIds(),
        combine(preferencesRepository.observeCurrency(), preferencesRepository.observeUnits()) { c, u ->
            UnitFormatter(c, u)
        },
    ) { projects, ownedIds, (activeQuery, activeList, activeFilter), favorites, formatter ->
        val category = activeList?.let { name -> DiscoverCategory.entries.firstOrNull { it.name == name } }
        val collection = activeList?.let { name -> DiscoverCollection.entries.firstOrNull { it.name == name } }
        DiscoverUiState(
            loading = false,
            query = activeQuery,
            categories = DiscoverCategory.entries.map { category ->
                CategoryTileUi(category, projects.count { it.matches(category) })
            }.toImmutableList(),
            collections = DiscoverCollection.entries.map { collection ->
                CollectionTileUi(collection, projects.count { it.matches(collection, ownedIds) })
            }.toImmutableList(),
            searchResults = if (activeQuery.isBlank()) {
                persistentListOf()
            } else {
                projects
                    .filter {
                        it.title.contains(activeQuery, ignoreCase = true) ||
                            it.description.contains(activeQuery, ignoreCase = true) ||
                            // Tags too: someone searching "garden" expects the garden
                            // projects, not only the ones with the word in their title.
                            it.tags.any { tag -> tag.contains(activeQuery, ignoreCase = true) }
                    }
                    .filter { it.matches(activeFilter) }
                    .map { it.toCardUi(formatter, it.id in favorites) }
                    .toImmutableList()
            },
            filter = activeFilter,
            listTitleRes = category?.labelRes ?: collection?.labelRes,
            listResults = when {
                category != null -> projects.filter { it.matches(category) }
                collection != null -> projects.filter { it.matches(collection, ownedIds) }
                else -> emptyList()
            }
                .filter { it.matches(activeFilter) }
                .map { it.toCardUi(formatter, it.id in favorites) }
                .toImmutableList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiscoverUiState())

    fun setQuery(value: String) { query.value = value }

    fun setListFilter(name: String?) { listFilter.value = name }

    fun setFilter(value: ProjectFilter) { filter.value = value }

    fun toggleFavorite(projectId: String) {
        viewModelScope.launch { favoriteRepository.toggle(projectId) }
    }
}

private fun Project.matches(category: DiscoverCategory): Boolean =
    tags.any { it in category.tags }

/** The chip labels are promises: "Under 30 min" has to mean exactly that. */
private fun Project.matches(filter: ProjectFilter): Boolean = when (filter) {
    ProjectFilter.ALL -> true
    ProjectFilter.EASY -> difficulty == Difficulty.EASY
    ProjectFilter.QUICK -> minutes <= QUICK_MINUTES
    ProjectFilter.FREE -> costMinor == 0L
}

private const val QUICK_MINUTES = 30

/**
 * "Popular" has no analytics behind it, so it means "most of it you already own" —
 * an honest, offline definition rather than an invented ranking.
 */
private fun Project.matches(collection: DiscoverCollection, ownedIds: Set<String>): Boolean =
    when (collection) {
        DiscoverCollection.ALL -> true
        DiscoverCollection.POPULAR ->
            requiredItemIds.isNotEmpty() && requiredItemIds.count { it in ownedIds } >= 2
        DiscoverCollection.ZERO_BUY -> costMinor == 0L && requiredItemIds.size >= 2
        DiscoverCollection.QUICK -> tags.contains(ProjectTags.QUICK)
    }

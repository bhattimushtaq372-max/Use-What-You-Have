package com.dreamedge.usewhatyouhave.presentation.screens.stuff

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.engine.MatchEngine
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.Item
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.ItemSource
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.Room
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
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
 * The chips in the design collapse GLASS and PLASTIC into one "Containers" filter, so the
 * UI filter is its own type rather than [Category] directly.
 */
enum class CategoryFilter(val labelRes: Int, val categories: Set<Category>) {
    ALL(com.dreamedge.usewhatyouhave.R.string.cat_all, Category.entries.toSet()),
    CONTAINERS(
        com.dreamedge.usewhatyouhave.R.string.cat_containers,
        setOf(Category.GLASS, Category.PLASTIC),
    ),
    FABRIC(com.dreamedge.usewhatyouhave.R.string.cat_fabric, setOf(Category.FABRIC)),
    PAPER_CARD(com.dreamedge.usewhatyouhave.R.string.cat_paper_card, setOf(Category.PAPER_CARD)),
    PLASTIC(com.dreamedge.usewhatyouhave.R.string.cat_plastic, setOf(Category.PLASTIC)),
    GLASS(com.dreamedge.usewhatyouhave.R.string.cat_glass, setOf(Category.GLASS)),
    WOOD(com.dreamedge.usewhatyouhave.R.string.cat_wood, setOf(Category.WOOD)),
    MISC(com.dreamedge.usewhatyouhave.R.string.cat_misc, setOf(Category.MISC)),
}

/**
 * The room chips on Add Item.
 *
 * A separate type from [Room] because the UI has one option the domain does not: "whole
 * home", which is the absence of a filter rather than a room. [Room.ANY] is not that — it
 * is an item that genuinely lives everywhere, and those show up under every chip.
 */
enum class RoomFilter(val labelRes: Int, val room: Room?) {
    ALL(com.dreamedge.usewhatyouhave.R.string.room_all, null),
    KITCHEN(com.dreamedge.usewhatyouhave.R.string.room_kitchen, Room.KITCHEN),
    LIVING(com.dreamedge.usewhatyouhave.R.string.room_living, Room.LIVING),
    BEDROOM(com.dreamedge.usewhatyouhave.R.string.room_bedroom, Room.BEDROOM),
    BATHROOM(com.dreamedge.usewhatyouhave.R.string.room_bathroom, Room.BATHROOM),
    UTILITY(com.dreamedge.usewhatyouhave.R.string.room_utility, Room.UTILITY),
    OUTDOOR(com.dreamedge.usewhatyouhave.R.string.room_outdoor, Room.OUTDOOR),
}

enum class ItemSort(val labelRes: Int) {
    RECENT(com.dreamedge.usewhatyouhave.R.string.stuff_sort_recent),
    MOST(com.dreamedge.usewhatyouhave.R.string.stuff_sort_most),
    ALPHA(com.dreamedge.usewhatyouhave.R.string.stuff_sort_alpha),
}

@Immutable
data class ItemUi(
    val id: ItemId,
    val name: String,
    val iconKey: String,
    val colorIndex: Int,
    val quantity: Int,
    /** Set once the user photographs the thing; the tile then shows it instead of a glyph. */
    val photoUri: String? = null,
    /** True for anything the user named or scanned themselves rather than picked from the seed. */
    val isCustom: Boolean = false,
    /** The catalogue slug this counts as — see [com.dreamedge.usewhatyouhave.domain.model.Item.kindOf]. */
    val kindOf: ItemId? = null,
    val category: Category = Category.MISC,
) {
    /**
     * The label on the tile's category badge.
     *
     * The same names as the filter chips, on purpose: a tile badged "Containers" and a chip
     * reading "Containers" have to be the same word, or the chip looks broken when it hides
     * a tile that clearly belongs to it. That is why GLASS and PLASTIC both read
     * "Containers" here — see [CategoryFilter], which collapses them for the same reason.
     */
    val categoryLabelRes: Int
        get() = when (category) {
            Category.GLASS, Category.PLASTIC -> com.dreamedge.usewhatyouhave.R.string.cat_containers
            Category.PAPER_CARD -> com.dreamedge.usewhatyouhave.R.string.cat_paper_card
            Category.FABRIC -> com.dreamedge.usewhatyouhave.R.string.cat_fabric
            Category.WOOD -> com.dreamedge.usewhatyouhave.R.string.cat_wood
            Category.MISC -> com.dreamedge.usewhatyouhave.R.string.cat_misc
        }

    /**
     * An item of the user's own that no project can ever ask for.
     *
     * Projects name catalogue slugs, so until this is answered the thing is visible stock
     * that matches nothing — which reads as the app being broken rather than as a question
     * left unanswered. The tile says so, and tapping it asks.
     */
    val needsKind: Boolean get() = isCustom && kindOf == null
}

@Immutable
data class MyStuffUiState(
    val loading: Boolean = true,
    val items: ImmutableList<ItemUi> = persistentListOf(),
    val filter: CategoryFilter = CategoryFilter.ALL,
    val sort: ItemSort = ItemSort.RECENT,
    val query: String = "",
    val totalItems: Int = 0,
    val categoryCount: Int = 0,
    /** Projects whose every required item is already owned — the "you can make" stat. */
    val projectCount: Int = 0,
    val wasteLabel: String = "",
    /** Long-press selection, for bulk delete or "combine these". */
    val selectionMode: Boolean = false,
    val selectedIds: Set<ItemId> = emptySet(),
) {
    val isEmpty: Boolean get() = !loading && items.isEmpty() && query.isBlank() &&
        filter == CategoryFilter.ALL
}

sealed interface MyStuffEvent {
    data class SetFilter(val filter: CategoryFilter) : MyStuffEvent
    data object CycleSort : MyStuffEvent
    data class SetSort(val sort: ItemSort) : MyStuffEvent
    data class SetQuery(val query: String) : MyStuffEvent
    data class Tap(val id: ItemId) : MyStuffEvent
    data class LongPress(val id: ItemId) : MyStuffEvent
    data object ExitSelection : MyStuffEvent
    data object DeleteSelected : MyStuffEvent
    data class ChangeQuantity(val id: ItemId, val delta: Int) : MyStuffEvent

    /** Answers "what is this like?" for an item the user named. Null clears the answer. */
    data class SetKind(val id: ItemId, val kindOf: ItemId?) : MyStuffEvent
}

class MyStuffViewModel(
    private val itemRepository: ItemRepository,
    projectRepository: ProjectRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(CategoryFilter.ALL)
    private val sort = MutableStateFlow(ItemSort.RECENT)
    private val query = MutableStateFlow("")
    private val selection = MutableStateFlow<Set<ItemId>>(emptySet())
    private val selectionMode = MutableStateFlow(false)

    /**
     * Catalogue entries offered when answering "what is this like?", best first — ranked by
     * how many bundled projects ask for the thing, so the kinds that unlock the most ideas
     * come first. Kept out of [state] so the 5-way combine there stays readable.
     */
    val kindOptions: StateFlow<ImmutableList<ItemUi>> = combine(
        itemRepository.observeCatalogue(),
        projectRepository.observeAll(),
    ) { catalogue, projects ->
        val demand = projects.flatMap { it.requiredItemIds + it.optionalItemIds }
            .groupingBy { it }
            .eachCount()
        catalogue
            .filter { it.source == ItemSource.CATALOGUE }
            .sortedWith(compareByDescending<Item> { demand[it.id] ?: 0 }.thenBy { it.name })
            .map { it.toUi() }
            .toImmutableList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), persistentListOf())

    val state: StateFlow<MyStuffUiState> = combine(
        itemRepository.observeOwned(),
        projectRepository.observeAll(),
        combine(filter, sort, query) { f, s, q -> Triple(f, s, q) },
        combine(selection, selectionMode) { sel, mode -> sel to mode },
        preferencesRepository.observeUnits(),
    ) { owned, projects, (activeFilter, activeSort, activeQuery), (selected, mode), units ->
        val formatter = UnitFormatter(units = units)

        // "Projects you can make" means exactly that — nothing still to find. Anything with
        // a missing item belongs on Combine, where the user is told what is missing.
        val ownedIds = owned.map { it.id }.toSet()
        val makeable = if (ownedIds.isEmpty()) {
            0
        } else {
            val kinds = owned.mapNotNull { item -> item.kindOf?.let { item.id to it } }.toMap()
            MatchEngine(projects, kindOf = { kinds[it] })
                .match(ownedIds, ownedIds.toList(), MatchFilter())
                .matches
                .count { it.missingCount == 0 }
        }

        val visible = owned
            .filter { it.category in activeFilter.categories }
            .filter { activeQuery.isBlank() || it.name.contains(activeQuery, ignoreCase = true) }
            .sortedWith(
                when (activeSort) {
                    ItemSort.RECENT -> compareByDescending { it.updatedAt }
                    ItemSort.MOST -> compareByDescending<Item> { it.quantity }.thenBy { it.name }
                    ItemSort.ALPHA -> compareBy { it.name.lowercase() }
                }
            )

        MyStuffUiState(
            loading = false,
            items = visible.map { it.toUi() }.toImmutableList(),
            filter = activeFilter,
            sort = activeSort,
            query = activeQuery,
            totalItems = owned.sumOf { it.quantity },
            categoryCount = owned.map { it.category }.distinct().size,
            projectCount = makeable,
            // A rough, local estimate — never uploaded, and labelled as an estimate in the UI.
            wasteLabel = formatter.mass(owned.sumOf { it.quantity } * GRAMS_PER_ITEM_ESTIMATE),
            selectionMode = mode,
            selectedIds = selected,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyStuffUiState())

    fun onEvent(event: MyStuffEvent) {
        when (event) {
            is MyStuffEvent.SetFilter -> filter.value = event.filter

            is MyStuffEvent.SetSort -> sort.value = event.sort

            MyStuffEvent.CycleSort -> {
                val entries = ItemSort.entries
                sort.value = entries[(entries.indexOf(sort.value) + 1) % entries.size]
            }

            is MyStuffEvent.SetQuery -> query.value = event.query

            is MyStuffEvent.Tap -> if (selectionMode.value) toggleSelected(event.id)

            is MyStuffEvent.LongPress -> {
                selectionMode.value = true
                toggleSelected(event.id)
            }

            MyStuffEvent.ExitSelection -> {
                selectionMode.value = false
                selection.value = emptySet()
            }

            MyStuffEvent.DeleteSelected -> {
                val ids = selection.value
                viewModelScope.launch {
                    // Catalogue rows drop to quantity 0; user-made rows go entirely.
                    ids.forEach { itemRepository.setQuantity(it, 0) }
                }
                selectionMode.value = false
                selection.value = emptySet()
            }

            is MyStuffEvent.ChangeQuantity -> viewModelScope.launch {
                val current = itemRepository.byId(event.id)?.quantity ?: return@launch
                itemRepository.setQuantity(event.id, (current + event.delta).coerceAtLeast(0))
            }

            // The chosen kind's material comes with it: the engine gates combinations on
            // material, so a "dress" left as MIXED would still fail the coherence check
            // after being classified — classified and still matching nothing.
            is MyStuffEvent.SetKind -> viewModelScope.launch {
                itemRepository.classify(event.id, event.kindOf)
            }
        }
    }

    private fun toggleSelected(id: ItemId) {
        selection.value = selection.value.let { if (id in it) it - id else it + id }
        if (selection.value.isEmpty()) selectionMode.value = false
    }

    private companion object {
        /** Deliberately conservative; the Impact screen footnote says these are estimates. */
        const val GRAMS_PER_ITEM_ESTIMATE = 240
    }
}

internal fun Item.toUi() = ItemUi(
    id = id,
    name = name,
    iconKey = iconKey,
    colorIndex = colorIndex,
    quantity = quantity,
    photoUri = photoUri,
    isCustom = source != ItemSource.CATALOGUE,
    kindOf = kindOf,
    category = category,
)

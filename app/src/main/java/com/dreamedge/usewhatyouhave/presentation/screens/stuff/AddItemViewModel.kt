package com.dreamedge.usewhatyouhave.presentation.screens.stuff

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.engine.KindGuesser
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.ImpactEvent
import com.dreamedge.usewhatyouhave.domain.model.ImpactKind
import com.dreamedge.usewhatyouhave.domain.model.Item
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.ItemSource
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Room
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import java.util.UUID
import kotlin.math.abs
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class AddItemUiState(
    val query: String = "",
    val results: ImmutableList<ItemUi> = persistentListOf(),
    /** Whether the typed text can be added as a brand-new item — see [AddItemViewModel]. */
    val canCreate: Boolean = false,
    /**
     * Catalogue entries offered as "what is it like?" when creating a new item, best first.
     *
     * Ranked by how many bundled projects actually ask for the thing, so the kinds that
     * unlock the most ideas are the ones the user sees without scrolling.
     */
    val kinds: ImmutableList<ItemUi> = persistentListOf(),
    /** Which part of the home the list is narrowed to. Null means the whole house. */
    val room: Room? = null,
)

/**
 * Searches the whole bundled catalogue, not just what is owned — that is the point of
 * seeding every item at quantity 0.
 */
class AddItemViewModel(
    private val itemRepository: ItemRepository,
    private val impactRepository: ImpactRepository,
    projectRepository: ProjectRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val room = MutableStateFlow<Room?>(null)

    /** How many bundled projects ask for each catalogue slug. Ranks the "what is it like?" row. */
    private val demand: Flow<Map<ItemId, Int>> = projectRepository.observeAll()
        .map { projects ->
            projects.flatMap { it.requiredItemIds + it.optionalItemIds }
                .groupingBy { it }
                .eachCount()
        }

    val state: StateFlow<AddItemUiState> = combine(
        itemRepository.observeCatalogue(),
        query,
        demand,
        room,
    ) { catalogue, activeQuery, demandById, activeRoom ->
        val trimmed = activeQuery.trim()
        AddItemUiState(
            query = activeQuery,
            room = activeRoom,
            // Anything the user typed that happens to name a catalogue thing floats to the
            // front — "old shoe box" should offer Shoe box first — and everything else is
            // ordered by how many projects it unlocks.
            kinds = catalogue
                .filter { it.source == ItemSource.CATALOGUE }
                .sortedWith(
                    compareByDescending<Item> { candidate ->
                        trimmed.isNotEmpty() &&
                            trimmed.contains(candidate.name, ignoreCase = true)
                    }
                        .thenByDescending { demandById[it.id] ?: 0 }
                        .thenBy { it.name }
                )
                .map { it.toUi() }
                .toImmutableList(),
            // The catalogue is 120 things and a household is not. Offering the typed text
            // as a new item is what stops "my thing is not in the list" from being a dead
            // end — but not when the name already exists, or adding "Jam jar" a second time
            // would fork the user's stock into two rows that never match each other.
            canCreate = trimmed.isNotEmpty() &&
                catalogue.none { it.name.equals(trimmed, ignoreCase = true) },
            results = catalogue
                // ANY belongs to every room, not to none: string, boxes and elastic bands
                // turn up in the kitchen and the shed alike, and hiding them behind a room
                // filter would be a lie about where they live.
                .filter { activeRoom == null || it.room == activeRoom || it.room == Room.ANY }
                .filter { activeQuery.isBlank() || it.name.contains(activeQuery, ignoreCase = true) }
                .sortedWith(compareByDescending<Item> { it.quantity }.thenBy { it.name })
                // Only the wide-open list is capped. Once the user has narrowed by room or
                // typed something, cutting the tail off hides things they asked to see:
                // the kitchen holds 59 entries, so a flat cap of 40 made everything from
                // "Scratched frying pan" onwards unreachable by browsing — present in the
                // catalogue, findable only by guessing enough of its name to type. The list
                // is lazy; sixty rows cost nothing.
                .let { if (activeRoom == null && trimmed.isEmpty()) it.take(RESULT_LIMIT) else it }
                .map { it.toUi() }
                .toImmutableList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddItemUiState())

    fun setQuery(value: String) { query.value = value }

    /** Narrows the list to one part of the home. Null is the whole house. */
    fun setRoom(value: Room?) { room.value = value }

    /**
     * @param photoUri a file already written under the app's own `filesDir`. It is
     *   attached after the increment rather than passed into it, because the row may
     *   already exist from the seed and only its photo is changing.
     */
    fun add(id: ItemId, quantity: Int, photoUri: String? = null) = viewModelScope.launch {
        itemRepository.addOrIncrement(id, quantity)
        if (photoUri != null) itemRepository.setPhoto(id, photoUri)
        impactRepository.record(
            ImpactEvent(
                kind = ImpactKind.ITEMS_ADDED,
                itemId = id,
                at = System.currentTimeMillis(),
            )
        )
    }

    /**
     * Adds something the catalogue has never heard of, named by the user.
     *
     * The schema has always allowed this — `usr_<uuid>` ids and [ItemSource.MANUAL] are
     * what the scanner writes for a label it could not place — but the only way in was
     * through the camera. Typing a name is the same thing without the camera.
     *
     * @param kindOf the catalogue slug this counts as, picked by the user. Without one the
     *   item is inert: every bundled project asks for catalogue slugs, so a `usr_` id
     *   appears in no project's requirements and "old dress" can never combine into
     *   anything. With one, it makes everything that kind makes — under its own name.
     *
     * When the user does not pick one, the name is asked instead — see [KindGuesser].
     * The picker is optional and easy to walk past, so the ordinary path was producing
     * items that could never match anything, and Combine dead-ended on "First, what are
     * these?". "Old table" and "Old chair" are already in the catalogue under
     * `side_table` and `kitchen_chair`; there is no reason to make someone say so twice.
     *
     * Category, material and icon are inherited from the resolved kind rather than guessed
     * from the name. The engine gates combinations on material, so MISC/MIXED would have
     * meant a classified item still failed the coherence check. With no kind at all they
     * stay MISC/MIXED, which is the honest answer when the name means nothing to us either.
     */
    fun addNew(
        name: String,
        quantity: Int,
        photoUri: String? = null,
        kindOf: ItemId? = null,
    ) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isEmpty()) return@launch

        val chosen = kindOf ?: KindGuesser.guess(clean, itemRepository.observeCatalogue().first())
        val kind = chosen?.let { itemRepository.byId(it) }
        val now = System.currentTimeMillis()
        val id = "usr_${UUID.randomUUID()}"
        itemRepository.add(
            Item(
                id = id,
                name = clean,
                category = kind?.category ?: Category.MISC,
                material = kind?.material ?: Material.MIXED,
                // Stable per name, so the same thing keeps its colour if it is re-added.
                colorIndex = abs(clean.lowercase().hashCode()) % COLOR_RAMP_SIZE,
                iconKey = kind?.iconKey ?: "box",
                quantity = quantity,
                photoUri = photoUri,
                source = ItemSource.MANUAL,
                kindOf = kind?.id,
                // Only a guess when the user left the picker alone. Recording which it was
                // is what lets a later catalogue update revise a bad guess without ever
                // touching an answer they gave.
                kindAuto = kindOf == null && kind != null,
                createdAt = now,
                updatedAt = now,
            )
        )
        impactRepository.record(
            ImpactEvent(kind = ImpactKind.ITEMS_ADDED, itemId = id, at = now)
        )
    }

    private companion object {
        /** The sheet's list is capped so a blank query does not render 121 rows. */
        const val RESULT_LIMIT = 40
        const val COLOR_RAMP_SIZE = 6
    }
}

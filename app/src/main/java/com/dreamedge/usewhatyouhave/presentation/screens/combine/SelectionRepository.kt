package com.dreamedge.usewhatyouhave.presentation.screens.combine

import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The Combine selection lives here, not in a screen, so it survives navigating out to a
 * project and back (CODE PRD §7). Application-scoped singleton in Koin.
 *
 * It is also written through to DataStore on every change, because §7 and §13 ask for more
 * than navigation: the selection has to come back after *process death*. A `MutableStateFlow`
 * in a singleton dies with the process, so a user who picked four things, took a call, and
 * came back to a restarted app used to find an empty screen and no explanation.
 *
 * The flow stays the source of truth for reads — every screen reads it synchronously and
 * `ordinalOf` is called per tile during layout, so a suspending read was never an option.
 * Persistence is a one-way mirror: hydrate once at startup, write after each change.
 *
 * Order matters: the design shows a numbered badge per tile, so the selection is a list,
 * not a set.
 */
class SelectionRepository(
    private val preferences: PreferencesRepository,
    /**
     * Application-lifetime, like the singleton itself. Injected so a test can supply its
     * own scheduler and assert on what was written without a real clock.
     */
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {

    private val _selected = MutableStateFlow<List<ItemId>>(emptyList())
    val selected: StateFlow<List<ItemId>> = _selected.asStateFlow()

    init {
        // One read at startup. After this the in-memory flow leads and the store follows,
        // so a later write from anywhere else cannot clobber a selection in progress.
        scope.launch {
            val restored = preferences.combineSelection()
            if (restored.isNotEmpty() && _selected.value.isEmpty()) {
                _selected.value = restored.take(MAX)
            }
        }
    }

    /** Toggles, capped at [MAX]. Selecting a sixth item is a no-op, not a silent swap. */
    fun toggle(id: ItemId) {
        update { current ->
            when {
                id in current -> current - id
                current.size >= MAX -> current
                else -> current + id
            }
        }
    }

    fun clear() = update { emptyList() }

    fun setAll(ids: List<ItemId>) = update { ids.take(MAX) }

    fun ordinalOf(id: ItemId): Int? =
        _selected.value.indexOf(id).takeIf { it >= 0 }?.plus(1)

    private fun update(transform: (List<ItemId>) -> List<ItemId>) {
        val next = transform(_selected.value)
        if (next == _selected.value) return
        _selected.value = next
        scope.launch { preferences.setCombineSelection(next) }
    }

    companion object {
        const val MIN = 2
        const val MAX = 5
    }
}

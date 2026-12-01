package com.dreamedge.usewhatyouhave.presentation.screens.impact

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.repository.CreationRepository
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

@Immutable
data class MonthBarUi(val label: String, val value: Int, val colorIndex: Int)

@Immutable
data class MaterialRowUi(
    val label: String,
    val count: Int,
    val percentLabel: String,
    val colorIndex: Int,
)

@Immutable
data class ImpactUiState(
    val loading: Boolean = true,
    val itemsSaved: Int = 0,
    val projectsCompleted: Int = 0,
    val moneyLabel: String = "",
    val wasteLabel: String = "",
    val months: ImmutableList<MonthBarUi> = persistentListOf(),
    val materials: ImmutableList<MaterialRowUi> = persistentListOf(),
    val topMaterial: String? = null,
)

class ImpactViewModel(
    impactRepository: ImpactRepository,
    itemRepository: ItemRepository,
    creationRepository: CreationRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val state: StateFlow<ImpactUiState> = combine(
        impactRepository.observeAll(),
        itemRepository.observeOwned(),
        creationRepository.observeCompletedCount(),
        combine(
            preferencesRepository.observeCurrency(),
            preferencesRepository.observeUnits(),
        ) { c, u -> UnitFormatter(c, u) },
    ) { events, owned, completed, formatter ->
        val now = Calendar.getInstance()

        // Six buckets, oldest first, keyed by calendar month.
        val buckets = IntArray(MONTHS)
        val labels = ArrayList<String>(MONTHS)
        val calendar = Calendar.getInstance()
        for (offset in MONTHS - 1 downTo 0) {
            calendar.timeInMillis = now.timeInMillis
            calendar.add(Calendar.MONTH, -offset)
            labels += MONTH_LABELS[calendar.get(Calendar.MONTH)]
        }
        events.forEach { event ->
            calendar.timeInMillis = event.at
            val monthsAgo = (now.get(Calendar.YEAR) - calendar.get(Calendar.YEAR)) * 12 +
                (now.get(Calendar.MONTH) - calendar.get(Calendar.MONTH))
            if (monthsAgo in 0 until MONTHS) buckets[MONTHS - 1 - monthsAgo]++
        }

        val byCategory = owned.groupBy { it.category }
        val totalOwned = owned.sumOf { it.quantity }.coerceAtLeast(1)
        val materials = byCategory
            .map { (category, items) ->
                val count = items.sumOf { it.quantity }
                MaterialRowUi(
                    label = CATEGORY_LABELS[category].orEmpty(),
                    count = count,
                    percentLabel = formatter.percent(count.toDouble() / totalOwned),
                    colorIndex = items.firstOrNull()?.colorIndex ?: 0,
                )
            }
            .sortedByDescending { it.count }
            .toImmutableList()

        ImpactUiState(
            loading = false,
            itemsSaved = events.count { it.kind.name == "ITEMS_ADDED" } + owned.size,
            projectsCompleted = completed,
            moneyLabel = formatter.money(events.sumOf { it.savedMinor }),
            wasteLabel = formatter.mass(events.sumOf { it.wasteGrams }),
            months = labels.mapIndexed { index, label ->
                MonthBarUi(label, buckets[index], index % 6)
            }.toImmutableList(),
            materials = materials,
            topMaterial = materials.firstOrNull()?.label,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ImpactUiState())

    private companion object {
        const val MONTHS = 6

        /** Local-independent short labels; the chart axis is not translated copy. */
        val MONTH_LABELS = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
        )

        val CATEGORY_LABELS = mapOf(
            Category.GLASS to "Glass",
            Category.PLASTIC to "Plastic",
            Category.PAPER_CARD to "Paper & card",
            Category.FABRIC to "Fabric",
            Category.WOOD to "Wood",
            Category.MISC to "Misc",
        )
    }
}

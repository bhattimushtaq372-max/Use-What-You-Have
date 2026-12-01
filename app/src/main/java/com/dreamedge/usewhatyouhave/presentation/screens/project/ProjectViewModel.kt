package com.dreamedge.usewhatyouhave.presentation.screens.project

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.dreamedge.usewhatyouhave.presentation.components.ProjectArtwork
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.Creation
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.repository.CreationRepository
import com.dreamedge.usewhatyouhave.domain.repository.FavoriteRepository
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.domain.model.ImpactEvent
import com.dreamedge.usewhatyouhave.domain.model.ImpactKind
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.annotation.StringRes
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.presentation.components.labelRes

@Immutable
data class NeededItemUi(
    val id: ItemId,
    val name: String,
    val owned: Boolean,
    val optional: Boolean,
    val colorIndex: Int,
    val iconKey: String,
    /** Populated when the user does not own it but owns a listed alternative. */
    val substituteName: String? = null,
)

@Immutable
data class StepUi(
    val index: Int,
    val instruction: String,
    val detail: String,
    val tip: String?,
    val done: Boolean,
)

@Immutable
data class ProjectUiState(
    val loading: Boolean = true,
    val id: String = "",
    val title: String = "",
    val description: String = "",
    /** Raw, so the screen can localise them — a ViewModel has no locale. */
    val minutes: Int = 0,
    @param:StringRes val difficultyRes: Int = R.string.difficulty_easy,
    /** Null means free; the screen substitutes the localised word. */
    val costLabel: String? = null,
    val savedLabel: String = "",
    val wasteLabel: String = "",
    val colorIndex: Int = 0,
    /** Same picture the card showed, so the flow does not change image mid-journey. */
    @param:DrawableRes val photoRes: Int? = null,
    val tip: String? = null,
    val needed: ImmutableList<NeededItemUi> = persistentListOf(),
    val steps: ImmutableList<StepUi> = persistentListOf(),
    val isFavorite: Boolean = false,
    val creation: Creation? = null,
) {
    val ownedCount: Int get() = needed.count { it.owned }
    val stepCount: Int get() = steps.size
    val currentStep: Int
        get() = steps.indexOfFirst { !it.done }.takeIf { it >= 0 } ?: steps.lastIndex.coerceAtLeast(0)
}

class ProjectViewModel(
    savedStateHandle: SavedStateHandle,
    private val projectRepository: ProjectRepository,
    private val itemRepository: ItemRepository,
    private val favoriteRepository: FavoriteRepository,
    private val creationRepository: CreationRepository,
    private val impactRepository: ImpactRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    /**
     * The route argument is the only thing this screen is given; everything else is
     * derived, so process death restores it exactly.
     */
    private val projectId: String = savedStateHandle.get<String>(ARG_PROJECT_ID).orEmpty()

    val state: StateFlow<ProjectUiState> = combine(
        projectRepository.observeById(projectId),
        projectRepository.observeSteps(projectId),
        itemRepository.observeCatalogue(),
        favoriteRepository.observeIsFavorite(projectId),
        combine(
            preferencesRepository.observeCurrency(),
            preferencesRepository.observeUnits(),
        ) { c, u -> UnitFormatter(c, u) },
    ) { project, steps, catalogue, favorite, formatter ->
        if (project == null) return@combine ProjectUiState(loading = false)

        val byId = catalogue.associateBy { it.id }
        val owned = catalogue.filter { it.quantity > 0 }.map { it.id }.toSet()
        val creation = creationRepository.forProject(projectId)
        val done = creation?.stepsDone.orEmpty()

        fun needed(id: ItemId, optional: Boolean): NeededItemUi? {
            val item = byId[id] ?: return null
            val hasIt = id in owned
            val substitute = if (hasIt) {
                null
            } else {
                project.substitutes[id].orEmpty().firstOrNull { it in owned }?.let { byId[it]?.name }
            }
            return NeededItemUi(
                id = id,
                name = item.name,
                owned = hasIt,
                optional = optional,
                colorIndex = item.colorIndex,
                iconKey = item.iconKey,
                substituteName = substitute,
            )
        }

        ProjectUiState(
            loading = false,
            id = project.id,
            title = project.title,
            description = project.description,
            minutes = project.minutes,
            difficultyRes = project.difficulty.labelRes(),
            costLabel = project.costMinor.takeIf { it > 0L }?.let(formatter::money),
            savedLabel = formatter.money(project.savedMinor),
            wasteLabel = formatter.mass(project.wasteGrams),
            colorIndex = project.colorIndex,
            photoRes = ProjectArtwork.forTags(project.tags),
            tip = project.tip,
            needed = (
                project.requiredItemIds.mapNotNull { needed(it, optional = false) } +
                    project.optionalItemIds.mapNotNull { needed(it, optional = true) }
                ).toImmutableList(),
            steps = steps.map { step ->
                StepUi(
                    index = step.index,
                    instruction = step.instruction,
                    detail = step.detail,
                    tip = step.tip,
                    done = step.index in done,
                )
            }.toImmutableList(),
            isFavorite = favorite,
            creation = creation,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProjectUiState())

    fun toggleFavorite() = viewModelScope.launch { favoriteRepository.toggle(projectId) }

    fun startMaking() = viewModelScope.launch { creationRepository.startOrResume(projectId) }

    fun setStepDone(index: Int, done: Boolean) = viewModelScope.launch {
        creationRepository.startOrResume(projectId)
        creationRepository.markStepDone(projectId, index, done)
    }

    /**
     * Completing a make is the only place impact numbers move. Recorded once, from the
     * project's own bundled estimates — nothing is measured or uploaded.
     */
    fun complete() = viewModelScope.launch {
        creationRepository.complete(projectId)
        val project = projectRepository.byId(projectId) ?: return@launch
        impactRepository.record(
            ImpactEvent(
                kind = ImpactKind.PROJECT_COMPLETED,
                projectId = projectId,
                savedMinor = project.savedMinor,
                wasteGrams = project.wasteGrams,
                at = System.currentTimeMillis(),
            )
        )
    }

    companion object {
        const val ARG_PROJECT_ID = "projectId"
    }
}

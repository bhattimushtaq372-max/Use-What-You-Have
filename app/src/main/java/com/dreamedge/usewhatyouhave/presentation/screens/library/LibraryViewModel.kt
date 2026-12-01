package com.dreamedge.usewhatyouhave.presentation.screens.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.CreationStatus
import com.dreamedge.usewhatyouhave.domain.repository.CreationRepository
import com.dreamedge.usewhatyouhave.domain.repository.FavoriteRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.presentation.screens.home.ProjectCardUi
import com.dreamedge.usewhatyouhave.presentation.screens.home.toCardUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class CreationRowUi(
    /** The creation, not the project — one project can be started, finished and restarted. */
    val id: String,
    val projectId: String,
    val title: String,
    val colorIndex: Int,
    val progress: Float,
    val progressLabel: String,
    val done: Boolean,
)

@Immutable
data class CreationsUiState(
    val loading: Boolean = true,
    val inProgress: ImmutableList<CreationRowUi> = persistentListOf(),
    val completed: ImmutableList<CreationRowUi> = persistentListOf(),
)

@Immutable
data class FavoritesUiState(
    val loading: Boolean = true,
    val items: ImmutableList<ProjectCardUi> = persistentListOf(),
)

/** Creations and Favourites are two views of the same joined data, so they share a VM. */
class LibraryViewModel(
    private val creationRepository: CreationRepository,
    private val favoriteRepository: FavoriteRepository,
    projectRepository: ProjectRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val formatterFlow = combine(
        preferencesRepository.observeCurrency(),
        preferencesRepository.observeUnits(),
    ) { c, u -> UnitFormatter(c, u) }

    val creations: StateFlow<CreationsUiState> = combine(
        creationRepository.observeByStatus(CreationStatus.IN_PROGRESS),
        creationRepository.observeByStatus(CreationStatus.DONE),
        projectRepository.observeAll(),
        formatterFlow,
    ) { inProgress, done, projects, formatter ->
        val byId = projects.associateBy { it.id }

        fun rows(source: List<com.dreamedge.usewhatyouhave.domain.model.Creation>, finished: Boolean) =
            source.mapNotNull { creation ->
                val project = byId[creation.projectId] ?: return@mapNotNull null
                CreationRowUi(
                    id = creation.id,
                    projectId = project.id,
                    title = project.title,
                    colorIndex = project.colorIndex,
                    progress = if (finished) 1f else creation.progress(project.stepCount),
                    progressLabel = formatter.ratio(creation.stepsDone.size, project.stepCount),
                    done = finished,
                )
            }.toImmutableList()

        CreationsUiState(
            loading = false,
            inProgress = rows(inProgress, finished = false),
            completed = rows(done, finished = true),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CreationsUiState())

    val favorites: StateFlow<FavoritesUiState> = combine(
        favoriteRepository.observeIds(),
        projectRepository.observeAll(),
        formatterFlow,
    ) { ids, projects, formatter ->
        FavoritesUiState(
            loading = false,
            items = projects.filter { it.id in ids }.map { it.toCardUi(formatter) }.toImmutableList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState())

    fun toggleFavorite(projectId: String) =
        viewModelScope.launch { favoriteRepository.toggle(projectId) }

    fun deleteCreation(creationId: String) =
        viewModelScope.launch { creationRepository.delete(creationId) }
}

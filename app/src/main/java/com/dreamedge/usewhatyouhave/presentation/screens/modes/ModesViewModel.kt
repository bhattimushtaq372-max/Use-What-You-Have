package com.dreamedge.usewhatyouhave.presentation.screens.modes

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.annotation.StringRes
import com.dreamedge.usewhatyouhave.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.engine.MatchEngine
import com.dreamedge.usewhatyouhave.domain.format.UnitFormatter
import com.dreamedge.usewhatyouhave.domain.model.DetectedItem
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.Scenario
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.domain.repository.ScanRepository
import com.dreamedge.usewhatyouhave.domain.scan.DetectionMapper
import com.dreamedge.usewhatyouhave.presentation.screens.home.ProjectCardUi
import com.dreamedge.usewhatyouhave.presentation.screens.home.toCardUi
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.ItemUi
import com.dreamedge.usewhatyouhave.presentation.screens.stuff.toUi
import com.dreamedge.usewhatyouhave.scan.Recogniser
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

@Immutable
data class SurpriseUiState(
    val loading: Boolean = true,
    val project: ProjectCardUi? = null,
    val description: String = "",
    val needed: ImmutableList<ItemUi> = persistentListOf(),
    val seed: Int = 0,
)

@Immutable
data class ScenarioIdeasUiState(
    val loading: Boolean = true,
    val scenario: Scenario = Scenario.ZERO_BUY,
    val ideas: ImmutableList<ProjectCardUi> = persistentListOf(),
    val avoidedCount: Int = 0,
)

@Immutable
data class OneObjectUiState(
    val loading: Boolean = true,
    val itemName: String = "",
    val itemIconKey: String = "",
    val colorIndex: Int = 0,
    val ideas: ImmutableList<ProjectCardUi> = persistentListOf(),
    val ownedItems: ImmutableList<ItemUi> = persistentListOf(),
)

/**
 * The lens over a What If pairing — "what if these two, but it has to be a garden thing".
 *
 * Every one of these is a [Scenario] the engine has always been able to apply (PRD §5); this
 * enum is only the list of the ones worth offering here, in the order they are worth trying.
 */
enum class WhatIfLens(@param:StringRes val labelRes: Int, val scenario: Scenario?) {
    ANY(R.string.combine_filter_all, null),
    ZERO_BUY(R.string.combine_filter_zero_buy, Scenario.ZERO_BUY),
    LOW_BUDGET(R.string.combine_filter_low_budget, Scenario.LOW_BUDGET),
    QUICK(R.string.combine_filter_quick, Scenario.QUICK),
    HOME(R.string.combine_filter_home, Scenario.HOME),
    GARDEN(R.string.combine_filter_garden, Scenario.GARDEN),
}

@Immutable
data class WhatIfUiState(
    val loading: Boolean = true,
    val itemA: ItemUi? = null,
    val itemB: ItemUi? = null,
    val lens: WhatIfLens = WhatIfLens.ANY,
    /** Everything the user owns, so the pairing can be chosen rather than only rerolled. */
    val ownedItems: ImmutableList<ItemUi> = persistentListOf(),
    val idea: ProjectCardUi? = null,
    val feasibility: Float = 0f,
    val feasibilityLabel: String = "",
    val ideas: ImmutableList<ProjectCardUi> = persistentListOf(),
)

@Immutable
data class ThrowItUiState(
    val loading: Boolean = true,
    val ownedItems: ImmutableList<ItemUi> = persistentListOf(),
    val selected: ItemUi? = null,
    val useCount: Int = 0,
    val ideas: ImmutableList<ProjectCardUi> = persistentListOf(),
    /** The picture the user chose, when they arrived here from the gallery. */
    val photoUri: String? = null,
    val identifying: Boolean = false,
    /** The photo was read but nothing in the catalogue matched it. */
    val photoUnrecognised: Boolean = false,
)

/** Where the throw-it subject came from, which decides what the screen explains. */
private data class PhotoState(
    val uri: String? = null,
    val identifying: Boolean = false,
    val unrecognised: Boolean = false,
)

/**
 * The five special modes are all the same question asked differently — "what can this
 * make?" — so they share one ViewModel over one engine instance.
 */
class ModesViewModel(
    private val itemRepository: ItemRepository,
    projectRepository: ProjectRepository,
    private val preferencesRepository: PreferencesRepository,
    private val scanRepository: ScanRepository,
) : ViewModel() {

    /**
     * Zero Buy Mode is a *setting*, not just a browse list: while it is on, Combine only
     * recommends projects that cost nothing. The preference has been persisted and
     * exported since the first build, but nothing ever wrote it — the mode screen listed
     * zero-buy projects and the switch it implied did not exist.
     */
    val zeroBuyEnabled: StateFlow<Boolean> = preferencesRepository.observeZeroBuyEnabled()

    fun setZeroBuyEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setZeroBuyEnabled(enabled)
    }

    private val surpriseSeed = MutableStateFlow(0)
    private val oneObjectId = MutableStateFlow<ItemId?>(null)
    private val whatIfPair = MutableStateFlow<Pair<ItemId, ItemId>?>(null)
    private val whatIfSeed = MutableStateFlow(0)
    private val whatIfLens = MutableStateFlow(WhatIfLens.ANY)
    private val throwItId = MutableStateFlow<ItemId?>(null)
    private val throwItPhoto = MutableStateFlow(PhotoState())
    private val scenario = MutableStateFlow(Scenario.ZERO_BUY)

    /**
     * Only built when a photo actually arrives — Before You Throw It is normally driven by
     * the chips, and loading two ML Kit models for a screen nobody photographed into would
     * be several megabytes of native memory for nothing.
     */
    private var recogniser: Recogniser? = null

    private val formatterFlow = combine(
        preferencesRepository.observeCurrency(),
        preferencesRepository.observeUnits(),
    ) { c, u -> UnitFormatter(c, u) }

    private val engineFlow = combine(
        itemRepository.observeOwned(),
        projectRepository.observeAll(),
        // The whole catalogue, not just what is owned: a *missing* item is by definition one
        // the user does not have, so its name can only come from here.
        itemRepository.observeCatalogue(),
    ) { owned, projects, catalogue ->
        val materials = owned.associate { it.id to it.material }
        val kinds = owned.mapNotNull { item -> item.kindOf?.let { item.id to it } }.toMap()
        Engine(
            owned.map { it.toUi() },
            owned.map { it.id }.toSet(),
            MatchEngine(projects, materialOf = { materials[it] }, kindOf = { kinds[it] }),
            catalogue.associate { it.id to it.name },
        )
    }

    val surprise: StateFlow<SurpriseUiState> = combine(
        engineFlow,
        surpriseSeed,
        formatterFlow,
    ) { engine, seed, formatter ->
        val match = engine.engine.surprise(
            owned = engine.ownedIds,
            selected = engine.ownedIds.toList(),
            filter = MatchFilter(allowIncomplete = true),
            seed = seed,
        )
        SurpriseUiState(
            loading = false,
            project = match?.project?.toCardUi(formatter),
            description = match?.project?.description.orEmpty(),
            needed = engine.items
                .filter { item -> match?.usedOwned?.contains(item.id) == true }
                .toImmutableList(),
            seed = seed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SurpriseUiState())

    val scenarioIdeas: StateFlow<ScenarioIdeasUiState> = combine(
        engineFlow,
        scenario,
        formatterFlow,
    ) { engine, activeScenario, formatter ->
        val result = engine.engine.match(
            owned = engine.ownedIds,
            selected = engine.ownedIds.toList(),
            filter = MatchFilter(scenarios = setOf(activeScenario), allowIncomplete = true),
        )
        ScenarioIdeasUiState(
            loading = false,
            scenario = activeScenario,
            ideas = result.matches.map { it.toCardUi(formatter) }.toImmutableList(),
            avoidedCount = result.matches.count { it.missing.isEmpty() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScenarioIdeasUiState())

    val oneObject: StateFlow<OneObjectUiState> = combine(
        engineFlow,
        oneObjectId,
        formatterFlow,
    ) { engine, id, formatter ->
        val item = engine.items.firstOrNull { it.id == id } ?: engine.items.firstOrNull()
        val ideas = if (item == null) {
            emptyList()
        } else {
            // Every project that uses this one thing, ranked as usual.
            engine.engine
                .match(engine.ownedIds, listOf(item.id), MatchFilter(allowIncomplete = true))
                .matches
                // `usedOwned`, not `requiredItemIds`. A project asks for catalogue slugs, so
                // an item the user named themselves — "old shoes", classified as denim —
                // never appears in a requirement list under its own id, and these screens
                // reported zero uses for a thing with a dozen. `usedOwned` is the engine's
                // own answer to "did this project use the thing you picked", already mapped
                // back to the user's ids, and it counts stand-ins too.
                .filter { it.usedOwned.contains(item.id) }
                .map { it.toCardUi(formatter, nameOf = engine.nameOf) }
        }
        OneObjectUiState(
            loading = false,
            itemName = item?.name.orEmpty(),
            itemIconKey = item?.iconKey.orEmpty(),
            colorIndex = item?.colorIndex ?: 0,
            ideas = ideas.toImmutableList(),
            ownedItems = engine.items.toImmutableList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OneObjectUiState())

    val whatIf: StateFlow<WhatIfUiState> = combine(
        engineFlow,
        whatIfPair,
        formatterFlow,
        whatIfLens,
    ) { engine, pair, formatter, lens ->
        val a = engine.items.firstOrNull { it.id == pair?.first } ?: engine.items.getOrNull(0)
        val b = engine.items.firstOrNull { it.id == pair?.second } ?: engine.items.getOrNull(1)
        val selected = listOfNotNull(a?.id, b?.id)

        val matches = if (selected.size < 2) {
            emptyList()
        } else {
            engine.engine
                .match(
                    engine.ownedIds,
                    selected,
                    // "Try different scenarios" — the screen's own heading, and the second
                    // half of PRD §5's "Combine + What If filters". The predicates were
                    // written with the engine; nothing had ever asked for them here.
                    MatchFilter(
                        scenarios = setOfNotNull(lens.scenario),
                        allowIncomplete = true,
                    ),
                )
                .matches
        }
        val best = matches.firstOrNull()

        WhatIfUiState(
            loading = false,
            itemA = a,
            itemB = b,
            lens = lens,
            ownedItems = engine.items.toImmutableList(),
            idea = best?.toCardUi(formatter),
            // The engine's own score is the honest feasibility number.
            feasibility = best?.score?.toFloat() ?: 0f,
            feasibilityLabel = formatter.percent(best?.score ?: 0.0),
            ideas = matches.drop(1).take(6).map { it.toCardUi(formatter) }.toImmutableList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WhatIfUiState())

    fun setWhatIfLens(lens: WhatIfLens) { whatIfLens.value = lens }

    /**
     * Puts one of the user's own things into the pairing.
     *
     * The screen asks "what if I combine these two" and the only way to answer used to be
     * the dice — you could reroll until the pair you had in mind came up, or give up. The
     * question is the user's to ask, so the items have to be theirs to choose.
     *
     * Newest choice goes into the first slot and the old first slot slides into the second,
     * so tapping two items in a row gives exactly those two. Tapping something already in
     * the pair swaps the sides rather than pairing a thing with itself.
     */
    fun chooseWhatIfItem(id: ItemId) = viewModelScope.launch {
        val current = whatIfPair.value
        whatIfPair.value = when {
            // Nothing chosen yet, so the partner is whatever the screen was already
            // showing — read from the engine rather than assumed, exactly as the dice does.
            current == null -> {
                val partner = engineFlow.first().items
                    .firstOrNull { it.id != id }
                    ?.id
                    ?: return@launch
                id to partner
            }
            current.first == id -> current.second to current.first
            current.second == id -> current.second to current.first
            else -> id to current.first
        }
    }

    val throwIt: StateFlow<ThrowItUiState> = combine(
        engineFlow,
        throwItId,
        formatterFlow,
        throwItPhoto,
    ) { engine, id, formatter, photo ->
        val item = engine.items.firstOrNull { it.id == id }
        val ideas = if (item == null) {
            emptyList()
        } else {
            engine.engine
                .match(engine.ownedIds, listOf(item.id), MatchFilter(allowIncomplete = true))
                .matches
                // `usedOwned`, not `requiredItemIds`. A project asks for catalogue slugs, so
                // an item the user named themselves — "old shoes", classified as denim —
                // never appears in a requirement list under its own id, and these screens
                // reported zero uses for a thing with a dozen. `usedOwned` is the engine's
                // own answer to "did this project use the thing you picked", already mapped
                // back to the user's ids, and it counts stand-ins too.
                .filter { it.usedOwned.contains(item.id) }
                .map { it.toCardUi(formatter, nameOf = engine.nameOf) }
        }
        ThrowItUiState(
            loading = false,
            ownedItems = engine.items.toImmutableList(),
            selected = item,
            useCount = ideas.size,
            ideas = ideas.toImmutableList(),
            photoUri = photo.uri,
            identifying = photo.identifying,
            photoUnrecognised = photo.unrecognised,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThrowItUiState())

    /** Reproducible: the same seed always reveals the same project. */
    fun shuffle() { surpriseSeed.value = surpriseSeed.value + 1 }
    fun setScenario(value: Scenario) { scenario.value = value }
    fun setOneObject(id: ItemId) { oneObjectId.value = id }
    fun setThrowIt(id: ItemId) {
        throwItId.value = id
        // A deliberate chip pick supersedes whatever the photo guessed.
        throwItPhoto.value = throwItPhoto.value.copy(unrecognised = false)
    }

    /**
     * Reads a picture the user chose from their gallery and, if the catalogue recognises
     * what is in it, selects that item so the verdict below is about *their* thing.
     *
     * Nothing is written and the picture is not copied anywhere — the uri is only held for
     * as long as the screen shows it. A photo that matches nothing is not an error; the
     * chips stay available and the screen says so.
     */
    fun identifyFromPhoto(uri: String, bitmap: Bitmap) {
        throwItPhoto.value = PhotoState(uri = uri, identifying = true)
        viewModelScope.launch {
            val matched = runCatching { bestCatalogueMatch(bitmap) }.getOrNull()
            if (matched != null) throwItId.value = matched
            throwItPhoto.value = PhotoState(uri = uri, identifying = false, unrecognised = matched == null)
        }
    }

    fun clearThrowItPhoto() { throwItPhoto.value = PhotoState() }

    private suspend fun bestCatalogueMatch(bitmap: Bitmap): ItemId? {
        val engine = recogniser ?: Recogniser().also { recogniser = it }
        engine.initialise(streamMode = false)
        if (!engine.isReady) return null

        val labels = runCatching { scanRepository.labelMap() }.getOrDefault(emptyMap())
        if (labels.isEmpty()) return null

        val names = itemRepository.observeCatalogue().first().associate { it.id to it.name }
        val mapper = DetectionMapper(labelToItemId = labels, nameOf = { names[it] })
        val raw = runCatching { engine.analyseStill(bitmap) }.getOrDefault(emptyList())

        return mapper.map(raw)
            .filterIsInstance<DetectedItem.Known>()
            .maxByOrNull { it.confidence }
            ?.itemId
    }

    override fun onCleared() {
        // Native detector handles; the screen may be long gone by now.
        recogniser?.close()
        super.onCleared()
    }

    /**
     * Picks a new pair to ask "what if" about.
     *
     * Takes no list: the old signature wanted one the What If screen never had, which is
     * why the dice button was wired to an empty lambda. The pair comes from the engine's
     * own owned items instead.
     *
     * Seeded off a counter rather than the clock so the Nth reroll is reproducible in a
     * test, the same way Surprise Me is (CODE PRD §5).
     */
    fun rerollWhatIf() {
        val seed = whatIfSeed.value + 1
        whatIfSeed.value = seed
        viewModelScope.launch {
            val items = engineFlow.first().items
            if (items.size < 2) return@launch
            val random = Random(seed)
            val a = items.random(random)
            val b = items.filterNot { it.id == a.id }.randomOrNull(random) ?: return@launch
            whatIfPair.value = a.id to b.id
        }
    }

    private data class Engine(
        val items: List<ItemUi>,
        val ownedIds: Set<ItemId>,
        val engine: MatchEngine,
        /** Catalogue id -> display name, for naming the items an idea is still short of. */
        val nameOf: Map<ItemId, String>,
    )
}

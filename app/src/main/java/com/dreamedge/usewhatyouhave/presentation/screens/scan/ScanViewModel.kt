package com.dreamedge.usewhatyouhave.presentation.screens.scan

import android.graphics.Bitmap
import androidx.camera.core.ImageProxy
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamedge.usewhatyouhave.domain.engine.KindGuesser
import com.dreamedge.usewhatyouhave.domain.engine.MatchEngine
import com.dreamedge.usewhatyouhave.domain.model.DetectedItem
import com.dreamedge.usewhatyouhave.domain.model.ImpactEvent
import com.dreamedge.usewhatyouhave.domain.model.ImpactKind
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.ScanRecord
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.domain.repository.ScanRepository
import com.dreamedge.usewhatyouhave.domain.scan.DetectionMapper
import com.dreamedge.usewhatyouhave.domain.scan.RawDetection
import com.dreamedge.usewhatyouhave.scan.Recogniser
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/** One row in the review list. */
@Immutable
data class DetectedRowUi(
    val key: String,
    val itemId: ItemId?,
    val displayName: String,
    val rawLabel: String?,
    val confidence: Float,
    val included: Boolean,
    val iconKey: String,
    val colorIndex: Int,
) {
    /** Below the auto-select bar the user has to confirm or rename before it counts. */
    val needsName: Boolean get() = itemId == null || confidence < DetectionMapper.AUTO_SELECT_AT
    val confidencePercent: Int get() = (confidence * 100).toInt()
}

@Immutable
data class ScanUiState(
    // `cameraReady` lived here too, set to exactly `!detectorFailed` and read by nobody.
    // One fact, one field: two of them only ever drift apart.
    val detectorFailed: Boolean = false,
    val liveLabels: ImmutableList<String> = persistentListOf(),
    val lowLight: Boolean = false,
    /**
     * "Shoot it on its own" sent the user back to the viewfinder. The next shutter is
     * judged at [DetectionMapper.SINGLE_OBJECT_THRESHOLD] instead of the usual bar,
     * because one object filling the frame should be a surer call (CODE PRD §6.2).
     */
    val singleObject: Boolean = false,
)

@Immutable
data class ScanReviewUiState(
    /** The still the detections came from, so the review can show what was shot. */
    val photoUri: String? = null,
    val rows: ImmutableList<DetectedRowUi> = persistentListOf(),
    /** Free-text additions the recogniser missed. */
    val extras: ImmutableList<String> = persistentListOf(),
    val draftName: String = "",
    /**
     * Catalogue hits for what is being typed. Picking one links the addition to a real
     * item instead of creating a loose MISC row that no project can ever use.
     */
    val draftMatches: ImmutableList<DetectedRowUi> = persistentListOf(),
    val bestMatchTitle: String? = null,
    val bestMatchQuery: String? = null,
    val committing: Boolean = false,
    /**
     * The last commit was attempted and the write failed.
     *
     * This used to be `committed: Boolean`, set to whether the write succeeded and then
     * read by nobody — so a failed commit re-enabled the button and said nothing at all.
     * From the user's side that is a button that does nothing when pressed. Stated as the
     * failure rather than the success because "false" then means "nothing has gone wrong",
     * which is the honest starting state; `committed = false` also meant "not tried yet".
     */
    val commitFailed: Boolean = false,
) {
    val keptCount: Int get() = rows.count { it.included } + extras.size

    /**
     * Everything the scan turned up, named or not. The headline used [keptCount] — the
     * ticked subset — so a shot that detected three unnamed things announced "We found 0
     * things" directly above a list of three of them.
     */
    val detectedCount: Int get() = rows.size + extras.size
    val recognisedCount: Int get() = rows.count { !it.needsName }
    val needsNameCount: Int get() = rows.count { it.needsName }
    val isEmpty: Boolean get() = rows.isEmpty() && extras.isEmpty()
}

/**
 * What has to come back if Android kills the app while the user is halfway through
 * correcting a scan (CODE PRD §7, §13).
 *
 * Only the review is saved, never the live viewfinder: the camera has to be rebuilt from
 * scratch after process death anyway, and the analysis frames were never anywhere but
 * memory. The photograph itself is already on disk under `filesDir/scans/`, so this carries
 * the path rather than the bytes.
 */
@Serializable
private data class ReviewSnapshot(
    val photoUri: String? = null,
    val rows: List<RowSnapshot> = emptyList(),
    val extras: List<String> = emptyList(),
    val draftName: String = "",
)

@Serializable
private data class RowSnapshot(
    val key: String,
    val itemId: String?,
    val displayName: String,
    val rawLabel: String?,
    val confidence: Float,
    val included: Boolean,
    val iconKey: String,
    val colorIndex: Int,
)

class ScanViewModel(
    private val itemRepository: ItemRepository,
    private val projectRepository: ProjectRepository,
    private val scanRepository: ScanRepository,
    private val impactRepository: ImpactRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    val recogniser = Recogniser()

    private val _scan = MutableStateFlow(ScanUiState())
    val scan: StateFlow<ScanUiState> = _scan.asStateFlow()

    private val _review = MutableStateFlow(restoreReview())
    val review: StateFlow<ScanReviewUiState> = _review.asStateFlow()

    private var mapper: DetectionMapper? = null
    private var capturedPhotoUri: String? = _review.value.photoUri

    init {
        // Mirror the review into saved state on every change rather than at each of the
        // dozen places that mutate it — a single write-through cannot be forgotten when a
        // new correction affordance is added later.
        viewModelScope.launch {
            _review.collect { state ->
                savedState[KEY_REVIEW] = SNAPSHOT_JSON.encodeToString(state.toSnapshot())
            }
        }
    }

    private fun restoreReview(): ScanReviewUiState {
        val encoded = savedState.get<String>(KEY_REVIEW) ?: return ScanReviewUiState()
        val snapshot = runCatching {
            SNAPSHOT_JSON.decodeFromString<ReviewSnapshot>(encoded)
        }.getOrNull() ?: return ScanReviewUiState()

        return ScanReviewUiState(
            photoUri = snapshot.photoUri,
            rows = snapshot.rows.map {
                DetectedRowUi(
                    key = it.key,
                    itemId = it.itemId,
                    displayName = it.displayName,
                    rawLabel = it.rawLabel,
                    confidence = it.confidence,
                    included = it.included,
                    iconKey = it.iconKey,
                    colorIndex = it.colorIndex,
                )
            }.toImmutableList(),
            extras = snapshot.extras.toImmutableList(),
            draftName = snapshot.draftName,
        )
    }

    private fun ScanReviewUiState.toSnapshot() = ReviewSnapshot(
        photoUri = photoUri,
        rows = rows.map {
            RowSnapshot(
                key = it.key,
                itemId = it.itemId,
                displayName = it.displayName,
                rawLabel = it.rawLabel,
                confidence = it.confidence,
                included = it.included,
                iconKey = it.iconKey,
                colorIndex = it.colorIndex,
            )
        },
        extras = extras.toList(),
        draftName = draftName,
    )

    init {
        viewModelScope.launch {
            val labels = runCatching { scanRepository.labelMap() }.getOrDefault(emptyMap())
            // Resolve names lazily against the catalogue rather than holding a snapshot.
            mapper = DetectionMapper(
                labelToItemId = labels,
                nameOf = { id -> cachedNames[id] },
            )
            // The collection, not just the call, has to be guarded: this coroutine lives
            // as long as the screen does, and a database error surfacing mid-stream would
            // reach viewModelScope's uncaught handler and take the app down. Without the
            // cache the scanner still works — detections just show their raw label.
            runCatching {
                itemRepository.observeCatalogue().collect { items ->
                    cachedNames.clear()
                    cachedIcons.clear()
                    items.forEach {
                        cachedNames[it.id] = it.name
                        cachedIcons[it.id] = it.iconKey to it.colorIndex
                    }
                    // Kept whole as well as split, because guessing what an unplaced label
                    // counts as needs the category, material and icon too, not just the name.
                    cachedCatalogue = items
                }
            }
        }
    }

    private var cachedCatalogue: List<com.dreamedge.usewhatyouhave.domain.model.Item> = emptyList()
    private val cachedNames = mutableMapOf<ItemId, String>()
    private val cachedIcons = mutableMapOf<ItemId, Pair<String, Int>>()
    private val frameInFlight = AtomicBoolean(false)

    /** Cancelled on every keystroke so only the newest query's result can land. */
    private var draftSearch: Job? = null

    fun startCamera(streamMode: Boolean = true) {
        recogniser.initialise(streamMode)
        _scan.update {
            it.copy(detectorFailed = !recogniser.isReady)
        }
    }

    /**
     * Live frame. Nothing is written; the labels only drive the on-screen boxes.
     *
     * This runs several times a second for as long as the viewfinder is open, which makes
     * it the one place in the app where an unhandled throw is fatal rather than annoying —
     * `viewModelScope` has no exception handler, so a single failed ML Kit task would take
     * the process down. Every frame is therefore swallowed to an empty result: a scan that
     * recognises nothing is a bad frame, not a crash.
     */
    fun onFrame(proxy: ImageProxy) {
        // The labeller can take longer than a frame interval. Without this guard the
        // per-frame coroutines pile up on the main thread while the preview stutters.
        if (!frameInFlight.compareAndSet(false, true)) {
            proxy.close()
            return
        }
        viewModelScope.launch {
            try {
                val raw = runCatching { recogniser.analyse(proxy) }.getOrDefault(emptyList())
                val mapped = runCatching { mapper?.map(raw).orEmpty() }.getOrDefault(emptyList())
                _scan.update { state ->
                    state.copy(
                        liveLabels = mapped.take(MAX_LIVE_BOXES).map { it.displayLabel() }.toImmutableList(),
                        lowLight = proxy.isLowLight(),
                    )
                }
            } finally {
                proxy.close()
                frameInFlight.set(false)
            }
        }
    }

    /**
     * Shutter. Re-runs at full resolution in single-image mode and moves to review.
     * Still nothing is written — the commit step is the only thing that touches Room.
     */
    fun onCaptured(bitmap: Bitmap, photoUri: String?) {
        capturedPhotoUri = photoUri
        _review.update { it.copy(photoUri = photoUri) }
        viewModelScope.launch {
            recogniser.initialise(streamMode = false)
            val raw = runCatching { recogniser.analyseStill(bitmap) }.getOrDefault(emptyList())
            applyDetections(raw)
        }
    }

    /** "Shoot it on its own" — one object, so the bar is higher. */
    fun onSingleObjectCaptured(bitmap: Bitmap, photoUri: String?) {
        capturedPhotoUri = photoUri
        _review.update { it.copy(photoUri = photoUri) }
        viewModelScope.launch {
            recogniser.initialise(streamMode = false)
            val raw = runCatching { recogniser.analyseStill(bitmap) }.getOrDefault(emptyList())
            applyDetections(raw, threshold = DetectionMapper.SINGLE_OBJECT_THRESHOLD)
            // One shot only: the next visit to the viewfinder is a normal scan again.
            _scan.update { it.copy(singleObject = false) }
        }
    }

    /** Arms the higher-confidence single-object shot before returning to the viewfinder. */
    fun armSingleObject() = _scan.update { it.copy(singleObject = true) }

    private suspend fun applyDetections(
        raw: List<RawDetection>,
        threshold: Float = DetectionMapper.DISCARD_BELOW,
    ) {
        val mapped = mapper?.map(raw, threshold).orEmpty()
        val rows = mapped.mapIndexed { index, detected -> detected.toRow(index) }.toImmutableList()
        _review.update { it.copy(rows = rows) }
        refreshBestMatch()
    }

    fun toggleRow(key: String) {
        _review.update { state ->
            state.copy(
                rows = state.rows.map { row ->
                    if (row.key == key) row.copy(included = !row.included) else row
                }.toImmutableList(),
            )
        }
        viewModelScope.launch { refreshBestMatch() }
    }

    /**
     * Renaming to a catalogue name links the row to that item; anything else stays a
     * user-created SCAN item with Category.MISC.
     */
    fun renameRow(key: String, newName: String) {
        val match = cachedNames.entries.firstOrNull { it.value.equals(newName, ignoreCase = true) }
        _review.update { state ->
            state.copy(
                rows = state.rows.map { row ->
                    if (row.key != key) {
                        row
                    } else {
                        val icon = match?.key?.let { cachedIcons[it] }
                        row.copy(
                            itemId = match?.key,
                            displayName = match?.value ?: newName,
                            // A confirmed rename is certain by definition.
                            confidence = 1f,
                            included = true,
                            iconKey = icon?.first ?: row.iconKey,
                            colorIndex = icon?.second ?: row.colorIndex,
                        )
                    }
                }.toImmutableList(),
            )
        }
        viewModelScope.launch { refreshBestMatch() }
    }

    /**
     * CODE PRD §6.2: the free-text field searches the catalogue as you type, so "glass j…"
     * offers the real Glass jar rather than silently creating a second, unusable one.
     */
    fun setDraftName(value: String) {
        _review.update { it.copy(draftName = value) }
        draftSearch?.cancel()
        val query = value.trim()
        if (query.length < MIN_SEARCH_CHARS) {
            _review.update { it.copy(draftMatches = persistentListOf()) }
            return
        }
        draftSearch = viewModelScope.launch {
            val hits = runCatching { itemRepository.search(query).first() }.getOrDefault(emptyList())
            _review.update { state ->
                // The field may have moved on while the query ran.
                if (state.draftName.trim() != query) {
                    state
                } else {
                    state.copy(
                        draftMatches = hits.take(MAX_SUGGESTIONS)
                            .mapIndexed { index, item ->
                                DetectedRowUi(
                                    key = "sugg-${item.id}",
                                    itemId = item.id,
                                    displayName = item.name,
                                    rawLabel = null,
                                    confidence = 1f,
                                    included = true,
                                    iconKey = item.iconKey,
                                    colorIndex = item.colorIndex,
                                )
                            }
                            .toImmutableList(),
                    )
                }
            }
        }
    }

    /** Adds a catalogue suggestion as a proper linked row, not a loose name. */
    fun addSuggestion(row: DetectedRowUi) {
        _review.update {
            it.copy(
                rows = (it.rows + row).toImmutableList(),
                draftName = "",
                draftMatches = persistentListOf(),
            )
        }
        viewModelScope.launch { refreshBestMatch() }
    }

    fun addExtra() {
        val name = _review.value.draftName.trim()
        if (name.isEmpty()) return
        _review.update {
            it.copy(
                extras = (it.extras + name).toImmutableList(),
                draftName = "",
                draftMatches = persistentListOf(),
            )
        }
    }

    fun removeExtra(name: String) = _review.update {
        it.copy(extras = it.extras.filterNot { extra -> extra == name }.toImmutableList())
    }

    /**
     * The only write in the whole flow. One transaction: upsert each kept item
     * (incrementing when it already exists), record the scan, emit the impact event.
     */
    fun commit(onDone: () -> Unit) {
        val state = _review.value
        if (state.committing || state.keptCount == 0) return
        _review.update { it.copy(committing = true, commitFailed = false) }

        viewModelScope.launch {
            // A failed write must leave the button usable again rather than crashing the
            // app and losing the whole review.
            val wrote = runCatching {
                val kept = state.rows.filter { it.included }
                kept.forEach { row ->
                    val id = row.itemId
                    if (id != null) {
                        itemRepository.addOrIncrement(id, 1)
                    } else {
                        itemRepository.add(newScanItem(row.displayName))
                    }
                }
                state.extras.forEach { name -> itemRepository.add(newScanItem(name)) }

                scanRepository.record(
                    ScanRecord(
                        id = UUID.randomUUID().toString(),
                        createdAt = System.currentTimeMillis(),
                        photoUri = capturedPhotoUri,
                        detected = kept.map { it.toDetected() },
                    )
                )
                impactRepository.record(
                    ImpactEvent(kind = ImpactKind.ITEMS_ADDED, at = System.currentTimeMillis())
                )
            }.isSuccess

            _review.update { it.copy(committing = false, commitFailed = !wrote) }
            if (wrote) onDone()
        }
    }

    /**
     * The tutorial query may only ever name things the user actually scanned —
     * `required ∩ kept`, never anything else (CODE PRD §6.3).
     */
    private suspend fun refreshBestMatch() {
        val keptIds = _review.value.rows.filter { it.included }.mapNotNull { it.itemId }
        if (keptIds.isEmpty()) {
            _review.update { it.copy(bestMatchTitle = null, bestMatchQuery = null) }
            return
        }

        val projects = runCatching { projectRepository.all() }.getOrDefault(emptyList())
        val best = MatchEngine(projects)
            .match(keptIds.toSet(), keptIds, MatchFilter(allowIncomplete = true))
            .matches
            .firstOrNull()

        if (best == null) {
            _review.update { it.copy(bestMatchTitle = null, bestMatchQuery = null) }
            return
        }

        // usedOwned, not cited: a query naming a substitute the user actually scanned is
        // more use to them than one that omits it.
        val citedNames = best.usedOwned.mapNotNull { cachedNames[it] }
        _review.update {
            it.copy(
                bestMatchTitle = best.project.title,
                bestMatchQuery = buildQuery(best.project.title, citedNames),
            )
        }
    }

    private fun buildQuery(title: String, citedNames: List<String>): String =
        if (citedNames.isEmpty()) {
            "DIY $title"
        } else {
            "DIY $title from ${citedNames.joinToString(" and ")}"
        }

    /**
     * A row the recogniser named but the label map could not place, or one the user typed in
     * themselves.
     *
     * The name is put to [KindGuesser] for the same reason Add Item does it: without a
     * `kindOf` the row is inert, because every bundled project asks for catalogue slugs and
     * a `usr_` id appears in none of them. Committing a scan and finding the results screen
     * empty is the worst possible reward for having just used the camera.
     */
    private fun newScanItem(name: String): com.dreamedge.usewhatyouhave.domain.model.Item {
        val kind = KindGuesser.guess(name, cachedCatalogue)?.let { id -> cachedCatalogue.firstOrNull { it.id == id } }
        return com.dreamedge.usewhatyouhave.domain.model.Item(
            id = "usr_${UUID.randomUUID()}",
            name = name,
            category = kind?.category ?: com.dreamedge.usewhatyouhave.domain.model.Category.MISC,
            material = kind?.material ?: com.dreamedge.usewhatyouhave.domain.model.Material.MIXED,
            colorIndex = kotlin.math.abs(name.hashCode()) % 6,
            iconKey = kind?.iconKey ?: "box",
            quantity = 1,
            source = com.dreamedge.usewhatyouhave.domain.model.ItemSource.SCAN,
            kindOf = kind?.id,
            // Always a guess here — nobody chose it, the name came off a camera.
            kindAuto = kind != null,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
        )
    }

    private fun DetectedItem.toRow(index: Int): DetectedRowUi = when (this) {
        is DetectedItem.Known -> {
            val icon = cachedIcons[itemId]
            DetectedRowUi(
                key = "$itemId-$index",
                itemId = itemId,
                displayName = name,
                rawLabel = null,
                confidence = confidence,
                included = confidence >= DetectionMapper.AUTO_SELECT_AT,
                iconKey = icon?.first ?: "box",
                colorIndex = icon?.second ?: 0,
            )
        }

        is DetectedItem.Unknown -> DetectedRowUi(
            key = "unknown-$rawLabel-$index",
            itemId = null,
            displayName = rawLabel,
            rawLabel = rawLabel,
            confidence = confidence,
            included = false,
            iconKey = "box",
            colorIndex = kotlin.math.abs(rawLabel.hashCode()) % 6,
        )
    }

    private fun DetectedRowUi.toDetected(): DetectedItem =
        if (itemId != null) {
            DetectedItem.Known(itemId, displayName, confidence)
        } else {
            DetectedItem.Unknown(displayName, confidence)
        }

    override fun onCleared() {
        // Leak-tested: the detector holds native resources and must not outlive the screen.
        recogniser.close()
        super.onCleared()
    }

    private companion object {
        const val MAX_LIVE_BOXES = 4

        /** One or two letters match half the catalogue; the list is noise below this. */
        const val MIN_SEARCH_CHARS = 2
        const val MAX_SUGGESTIONS = 4
    }
}

private fun DetectedItem.displayLabel(): String = when (this) {
    is DetectedItem.Known -> name
    is DetectedItem.Unknown -> rawLabel
}

/**
 * Cheap luminance check on the Y plane, used only to show an inline "a bit dark" hint —
 * never an error.
 */
private fun ImageProxy.isLowLight(): Boolean = runCatching {
    val plane = planes.firstOrNull() ?: return false
    val buffer = plane.buffer
    var total = 0L
    var samples = 0
    val step = (buffer.remaining() / 64).coerceAtLeast(1)
    var i = 0
    while (i < buffer.remaining()) {
        total += (buffer.get(i).toInt() and 0xFF)
        samples++
        i += step
    }
    samples > 0 && (total / samples) < LOW_LIGHT_LUMA
}.getOrDefault(false)

/** Where the in-progress scan review is parked across process death. */
private const val KEY_REVIEW = "scan_review"

/**
 * Lenient on unknown keys so a snapshot written by an older build cannot crash a new one —
 * a stale correction is worth less than a launch.
 */
private val SNAPSHOT_JSON = Json { ignoreUnknownKeys = true; encodeDefaults = true }

private const val LOW_LIGHT_LUMA = 55

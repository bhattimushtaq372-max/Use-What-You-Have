package com.dreamedge.usewhatyouhave.data.repository

import com.dreamedge.usewhatyouhave.data.db.AchievementDao
import com.dreamedge.usewhatyouhave.data.db.ChallengeDao
import com.dreamedge.usewhatyouhave.data.db.CreationDao
import com.dreamedge.usewhatyouhave.data.db.CreationEntity
import com.dreamedge.usewhatyouhave.data.db.CreationState
import com.dreamedge.usewhatyouhave.data.db.FavoriteDao
import com.dreamedge.usewhatyouhave.data.db.FavoriteEntity
import com.dreamedge.usewhatyouhave.data.db.ImpactDao
import com.dreamedge.usewhatyouhave.data.db.ItemDao
import com.dreamedge.usewhatyouhave.data.db.ProjectDao
import com.dreamedge.usewhatyouhave.data.db.ScanDao
import com.dreamedge.usewhatyouhave.data.db.ScanEntity
import com.dreamedge.usewhatyouhave.data.db.StepDao
import com.dreamedge.usewhatyouhave.data.seed.CatalogueSeeder
import com.dreamedge.usewhatyouhave.domain.model.Achievement
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.Challenge
import com.dreamedge.usewhatyouhave.domain.model.Creation
import com.dreamedge.usewhatyouhave.domain.model.CreationStatus
import com.dreamedge.usewhatyouhave.domain.model.DetectedItem
import com.dreamedge.usewhatyouhave.domain.model.ImpactEvent
import com.dreamedge.usewhatyouhave.domain.model.Item
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.ProjectId
import com.dreamedge.usewhatyouhave.domain.model.ScanRecord
import com.dreamedge.usewhatyouhave.domain.model.Step
import com.dreamedge.usewhatyouhave.domain.repository.ChallengeRepository
import com.dreamedge.usewhatyouhave.domain.repository.CreationRepository
import com.dreamedge.usewhatyouhave.domain.repository.FavoriteRepository
import com.dreamedge.usewhatyouhave.domain.repository.ImpactRepository
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.domain.repository.ScanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

internal class ItemRepositoryImpl(
    private val dao: ItemDao,
    private val context: android.content.Context,
) : ItemRepository {

    /** Item photos live here, alongside the scan stills. Never in MediaStore. */
    private val photoDir get() = java.io.File(context.filesDir, "items")

    override fun observeOwned(): Flow<List<Item>> =
        dao.observeOwned().map { list -> list.map { it.toModel() } }

    override fun observeOwnedByCategory(category: Category): Flow<List<Item>> =
        dao.observeOwnedByCategory(category).map { list -> list.map { it.toModel() } }

    override fun observeOwnedIds(): Flow<Set<ItemId>> = dao.observeOwnedIds().map { it.toSet() }

    override fun observeCatalogue(): Flow<List<Item>> =
        dao.observeCatalogue().map { list -> list.map { it.toModel() } }

    override fun observeOwnedCount(): Flow<Int> = dao.observeOwnedCount()

    override fun observeOwnedCategoryCount(): Flow<Int> = dao.observeOwnedCategoryCount()

    override fun search(query: String): Flow<List<Item>> =
        dao.search(sanitiseFts(query)).map { list -> list.map { it.toModel() } }

    override suspend fun byId(id: ItemId): Item? = dao.byId(id)?.toModel()

    override suspend fun add(item: Item) {
        val now = System.currentTimeMillis()
        dao.addOrIncrement(item.copy(createdAt = now, updatedAt = now).toEntity(), now)
    }

    override suspend fun addOrIncrement(id: ItemId, by: Int) {
        dao.incrementQuantity(id, by, System.currentTimeMillis())
    }

    /**
     * Only ever called from the kind picker, so the answer is the user's own — which is what
     * `kindAuto = false` records. From here on no re-seed will revise it, however much a
     * later catalogue thinks it knows better.
     */
    override suspend fun classify(id: ItemId, kindOf: ItemId?) {
        val existing = dao.byId(id) ?: return
        val kind = kindOf?.let { dao.byId(it) }
        dao.upsert(
            existing.copy(
                kindOf = kind?.id,
                kindAuto = false,
                category = kind?.category ?: Category.MISC,
                material = kind?.material ?: Material.MIXED,
                iconKey = kind?.iconKey ?: existing.iconKey,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    override suspend fun setQuantity(id: ItemId, quantity: Int) {
        val existing = dao.byId(id) ?: return
        dao.upsert(
            existing.copy(
                quantity = quantity.coerceAtLeast(0),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    override suspend fun setPhoto(id: ItemId, photoUri: String?) {
        val existing = dao.byId(id) ?: return
        // Replacing a photo orphans the old file, so it goes with the row's reference to
        // it rather than being left behind in filesDir.
        if (existing.photoUri != null && existing.photoUri != photoUri) {
            deletePhoto(existing.photoUri)
        }
        dao.upsert(existing.copy(photoUri = photoUri, updatedAt = System.currentTimeMillis()))
    }

    override suspend fun remove(id: ItemId) {
        dao.byId(id)?.photoUri?.let(::deletePhoto)
        dao.delete(id)
    }

    override suspend fun clearOwned() {
        dao.deleteUserItems()
        dao.clearOwned(System.currentTimeMillis())
        // The DAO nulls the photoUri column; the files it pointed at have to go too, or
        // "Clear my items" leaves the pictures behind on disk.
        runCatching { photoDir.deleteRecursively() }
    }

    private fun deletePhoto(uri: String) {
        runCatching { java.io.File(java.net.URI(uri)).delete() }
    }

    /**
     * FTS MATCH treats punctuation as syntax, so a stray quote in a search box would
     * throw rather than simply find nothing.
     */
    private fun sanitiseFts(query: String): String =
        query.trim().replace(Regex("[^\\p{L}\\p{N} ]"), " ").ifBlank { "\u0000" }
}

internal class ProjectRepositoryImpl(
    private val projectDao: ProjectDao,
    private val stepDao: StepDao,
) : ProjectRepository {

    override fun observeAll(): Flow<List<Project>> =
        projectDao.observeAll().map { list -> list.map { it.toModel() } }

    override fun observeById(id: ProjectId): Flow<Project?> =
        projectDao.observeById(id).map { it?.toModel() }

    override fun observeSteps(id: ProjectId): Flow<List<Step>> =
        stepDao.observeForProject(id).map { list -> list.map { it.toModel() } }

    override fun search(query: String): Flow<List<Project>> =
        projectDao.search(query.trim().replace(Regex("[^\\p{L}\\p{N} ]"), " ").ifBlank { "\u0000" })
            .map { list -> list.map { it.toModel() } }

    override suspend fun all(): List<Project> = projectDao.all().map { it.toModel() }

    override suspend fun byId(id: ProjectId): Project? = projectDao.byId(id)?.toModel()

    override suspend fun steps(id: ProjectId): List<Step> =
        stepDao.forProject(id).map { it.toModel() }
}

internal class FavoriteRepositoryImpl(private val dao: FavoriteDao) : FavoriteRepository {

    override fun observeIds(): Flow<Set<ProjectId>> = dao.observeIds().map { it.toSet() }

    override fun observeIsFavorite(id: ProjectId): Flow<Boolean> = dao.observeIsFavorite(id)

    override suspend fun toggle(id: ProjectId) = dao.toggle(id, System.currentTimeMillis())

    override suspend fun clear() = dao.deleteAll()
}

internal class CreationRepositoryImpl(
    private val dao: CreationDao,
    private val projectDao: ProjectDao,
) : CreationRepository {

    override fun observeByStatus(status: CreationStatus): Flow<List<Creation>> =
        dao.observeByState(status.toEntityState()).map { list -> list.map { it.toModel() } }

    override fun observeCompletedCount(): Flow<Int> = dao.observeCompletedCount()

    override fun observeInProgressCount(): Flow<Int> = dao.observeInProgressCount()

    override suspend fun forProject(id: ProjectId): Creation? = dao.forProject(id)?.toModel()

    override suspend fun startOrResume(id: ProjectId): Creation {
        dao.forProject(id)?.let { return it.toModel() }
        val creation = CreationEntity(
            id = UUID.randomUUID().toString(),
            projectId = id,
            state = CreationState.IN_PROGRESS,
            stepsDone = emptySet(),
            startedAt = System.currentTimeMillis(),
            completedAt = null,
        )
        dao.upsert(creation)
        return creation.toModel()
    }

    override suspend fun markStepDone(id: ProjectId, stepIndex: Int, done: Boolean) {
        val existing = dao.forProject(id) ?: return
        val updated = if (done) existing.stepsDone + stepIndex else existing.stepsDone - stepIndex
        dao.upsert(existing.copy(stepsDone = updated))
    }

    override suspend fun complete(id: ProjectId) {
        val existing = dao.forProject(id) ?: startOrResume(id).let { dao.forProject(id) } ?: return
        val stepCount = projectDao.byId(id)?.stepCount ?: 0
        dao.upsert(
            existing.copy(
                state = CreationState.DONE,
                stepsDone = (0 until stepCount).toSet(),
                completedAt = System.currentTimeMillis(),
            )
        )
    }

    override suspend fun delete(creationId: String) = dao.delete(creationId)

    override suspend fun clear() = dao.deleteAll()
}

internal class ChallengeRepositoryImpl(
    private val challengeDao: ChallengeDao,
    private val achievementDao: AchievementDao,
) : ChallengeRepository {

    override fun observeAll(): Flow<List<Challenge>> =
        challengeDao.observeAll().map { list -> list.map { it.toModel() } }

    override fun observeAchievements(): Flow<List<Achievement>> =
        achievementDao.observeAll().map { list -> list.map { it.toModel() } }

    override suspend fun join(id: String) {
        val existing = challengeDao.byId(id) ?: return
        if (existing.joinedAt != null) return
        challengeDao.upsert(existing.copy(joinedAt = System.currentTimeMillis()))
    }

    override suspend fun markDay(id: String, day: Int, done: Boolean) {
        val existing = challengeDao.byId(id) ?: return
        val updated = if (done) existing.daysDone + day else existing.daysDone - day
        challengeDao.upsert(existing.copy(daysDone = updated))
    }

    override suspend fun unlockAchievement(id: String) =
        achievementDao.unlock(id, System.currentTimeMillis())

    override suspend fun clear() {
        challengeDao.deleteAll()
        achievementDao.deleteAll()
    }
}

internal class ImpactRepositoryImpl(private val dao: ImpactDao) : ImpactRepository {

    override fun observeAll(): Flow<List<ImpactEvent>> =
        dao.observeAll().map { list -> list.map { it.toModel() } }

    override fun observeItemsSavedCount(): Flow<Int> = dao.observeItemsSavedCount()

    override fun observeTotalSavedMinor(): Flow<Long> = dao.observeTotalSavedMinor()

    override fun observeTotalWasteGrams(): Flow<Int> = dao.observeTotalWasteGrams()

    override fun observeSince(sinceEpochMillis: Long): Flow<List<ImpactEvent>> =
        dao.observeSince(sinceEpochMillis).map { list -> list.map { it.toModel() } }

    override fun observeActivityTimestamps(): Flow<List<Long>> = dao.observeActivityTimestamps()

    override suspend fun record(event: ImpactEvent) = dao.insert(event.toEntity())

    override suspend fun clear() = dao.deleteAll()
}

internal class ScanRepositoryImpl(
    private val dao: ScanDao,
    private val seeder: CatalogueSeeder,
    private val context: android.content.Context,
) : ScanRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private var cachedLabels: Map<String, ItemId>? = null

    override fun observeAll(): Flow<List<ScanRecord>> =
        dao.observeAll().map { list ->
            list.map { entity ->
                ScanRecord(
                    id = entity.id,
                    createdAt = entity.createdAt,
                    photoUri = entity.photoUri,
                    detected = decodeDetected(entity.detectedJson),
                )
            }
        }

    override suspend fun record(scan: ScanRecord) {
        dao.insert(
            ScanEntity(
                id = scan.id,
                createdAt = scan.createdAt,
                photoUri = scan.photoUri,
                detectedJson = encodeDetected(scan.detected),
            )
        )
    }

    override suspend fun delete(id: String) = dao.delete(id)

    /** Rows and stills together — a deleted scan must leave nothing on disk. */
    override suspend fun clear() {
        dao.deleteAll()
        runCatching {
            java.io.File(context.filesDir, SCAN_PHOTO_DIR)
                .listFiles()
                ?.forEach { it.delete() }
        }
    }

    override suspend fun labelMap(): Map<String, ItemId> =
        cachedLabels ?: seeder.loadLabelMap().also { cachedLabels = it }

    /**
     * The audit trail only needs to survive a round trip for display, so the detections
     * are stored as a compact JSON array rather than a normalised table.
     */
    private fun encodeDetected(items: List<DetectedItem>): String =
        json.encodeToString(items.map(DetectedDto::from))

    private fun decodeDetected(raw: String): List<DetectedItem> = runCatching {
        json.decodeFromString<List<DetectedDto>>(raw).mapNotNull { it.toModel() }
    }.getOrDefault(emptyList())
}

/** App-private only; stills are never written to MediaStore. */
private const val SCAN_PHOTO_DIR = "scans"

/** On-disk shape of a single detection inside `scans.detectedJson`. */
@Serializable
private data class DetectedDto(
    val kind: String,
    val itemId: String? = null,
    val name: String? = null,
    val label: String? = null,
    val confidence: Float,
) {
    fun toModel(): DetectedItem? = when (kind) {
        KNOWN -> itemId?.let { DetectedItem.Known(it, name.orEmpty(), confidence) }
        UNKNOWN -> DetectedItem.Unknown(label.orEmpty(), confidence)
        else -> null
    }

    companion object {
        const val KNOWN = "known"
        const val UNKNOWN = "unknown"

        fun from(item: DetectedItem): DetectedDto = when (item) {
            is DetectedItem.Known -> DetectedDto(
                kind = KNOWN,
                itemId = item.itemId,
                name = item.name,
                confidence = item.confidence,
            )

            is DetectedItem.Unknown -> DetectedDto(
                kind = UNKNOWN,
                label = item.rawLabel,
                confidence = item.confidence,
            )
        }
    }
}

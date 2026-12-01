package com.dreamedge.usewhatyouhave.domain.repository

import com.dreamedge.usewhatyouhave.domain.model.Achievement
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.Challenge
import com.dreamedge.usewhatyouhave.domain.model.Creation
import com.dreamedge.usewhatyouhave.domain.model.CreationStatus
import com.dreamedge.usewhatyouhave.domain.model.ImpactEvent
import com.dreamedge.usewhatyouhave.domain.model.Item
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.ProjectId
import com.dreamedge.usewhatyouhave.domain.model.ScanRecord
import com.dreamedge.usewhatyouhave.domain.model.Step
import kotlinx.coroutines.flow.Flow

/**
 * `owned` means quantity > 0. The catalogue holds every kind of thing the app knows
 * about; owning one is a separate question, which is what lets Add Item search 120
 * things while My Stuff starts empty.
 */
interface ItemRepository {
    fun observeOwned(): Flow<List<Item>>
    fun observeOwnedByCategory(category: Category): Flow<List<Item>>
    fun observeOwnedIds(): Flow<Set<ItemId>>
    fun observeCatalogue(): Flow<List<Item>>
    fun observeOwnedCount(): Flow<Int>
    fun observeOwnedCategoryCount(): Flow<Int>
    fun search(query: String): Flow<List<Item>>

    suspend fun byId(id: ItemId): Item?
    suspend fun add(item: Item)
    suspend fun addOrIncrement(id: ItemId, by: Int = 1)
    suspend fun setQuantity(id: ItemId, quantity: Int)
    suspend fun setPhoto(id: ItemId, photoUri: String?)
    suspend fun remove(id: ItemId)

    /**
     * Records what a user-named item counts as — see [Item.kindOf].
     *
     * The category and material of the chosen kind come with it, because the match engine
     * gates combinations on material: an "old dress" classified as a shirt but left at
     * MIXED would pass the requirement check and then fail the coherence one, which is
     * indistinguishable from not being classified at all. Passing null clears all three
     * back to MISC/MIXED.
     *
     * Deliberately narrower than a general update: it reads and writes in one place, so
     * there is no window for a caller to write back a stale quantity.
     */
    suspend fun classify(id: ItemId, kindOf: ItemId?)

    /** "Clear my items": everything drops to quantity 0 and user-made rows are deleted. */
    suspend fun clearOwned()
}

interface ProjectRepository {
    fun observeAll(): Flow<List<Project>>
    fun observeById(id: ProjectId): Flow<Project?>
    fun observeSteps(id: ProjectId): Flow<List<Step>>
    fun search(query: String): Flow<List<Project>>

    suspend fun all(): List<Project>
    suspend fun byId(id: ProjectId): Project?
    suspend fun steps(id: ProjectId): List<Step>
}

interface FavoriteRepository {
    fun observeIds(): Flow<Set<ProjectId>>
    fun observeIsFavorite(id: ProjectId): Flow<Boolean>
    suspend fun toggle(id: ProjectId)
    suspend fun clear()
}

interface CreationRepository {
    fun observeByStatus(status: CreationStatus): Flow<List<Creation>>
    fun observeCompletedCount(): Flow<Int>
    fun observeInProgressCount(): Flow<Int>

    suspend fun forProject(id: ProjectId): Creation?
    suspend fun startOrResume(id: ProjectId): Creation
    suspend fun markStepDone(id: ProjectId, stepIndex: Int, done: Boolean)
    suspend fun complete(id: ProjectId)
    suspend fun delete(creationId: String)
    suspend fun clear()
}

interface ChallengeRepository {
    fun observeAll(): Flow<List<Challenge>>
    fun observeAchievements(): Flow<List<Achievement>>
    suspend fun join(id: String)
    suspend fun markDay(id: String, day: Int, done: Boolean)
    suspend fun unlockAchievement(id: String)
    suspend fun clear()
}

interface ImpactRepository {
    fun observeAll(): Flow<List<ImpactEvent>>
    fun observeItemsSavedCount(): Flow<Int>
    fun observeTotalSavedMinor(): Flow<Long>
    fun observeTotalWasteGrams(): Flow<Int>
    fun observeSince(sinceEpochMillis: Long): Flow<List<ImpactEvent>>

    /**
     * Just the instants, newest first — what [com.dreamedge.usewhatyouhave.domain.engine.StreakCalculator]
     * needs. Home and Profile read this on every emission, and neither has any use for the
     * rest of the row.
     */
    fun observeActivityTimestamps(): Flow<List<Long>>

    suspend fun record(event: ImpactEvent)
    suspend fun clear()
}

interface ScanRepository {
    fun observeAll(): Flow<List<ScanRecord>>
    suspend fun record(scan: ScanRecord)
    suspend fun delete(id: String)

    /**
     * Clears the audit rows **and** the captured stills on disk. Deleting the rows alone
     * would leave the photos behind, which is exactly the residue PRD §10 forbids.
     */
    suspend fun clear()

    /** Recogniser label -> catalogue id. Loaded once from the bundled asset. */
    suspend fun labelMap(): Map<String, ItemId>
}

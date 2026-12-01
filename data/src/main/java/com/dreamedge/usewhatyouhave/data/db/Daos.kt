package com.dreamedge.usewhatyouhave.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.dreamedge.usewhatyouhave.domain.model.Category
import kotlinx.coroutines.flow.Flow

/**
 * `items` holds the whole bundled catalogue **plus** anything the user added. A row with
 * `quantity = 0` is a known kind of thing the user does not currently own — that is what
 * makes Add Item's search cover 120 things while My Stuff starts empty. Owning something
 * is `quantity > 0`, and every "my stuff" query filters on it.
 */
@Dao
interface ItemDao {

    @Query("SELECT * FROM items WHERE quantity > 0 ORDER BY updatedAt DESC")
    fun observeOwned(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE quantity > 0 AND category = :category ORDER BY updatedAt DESC")
    fun observeOwnedByCategory(category: Category): Flow<List<ItemEntity>>

    @Query("SELECT id FROM items WHERE quantity > 0")
    fun observeOwnedIds(): Flow<List<String>>

    /** Everything the app knows about, owned or not. Drives the Add Item catalogue. */
    @Query("SELECT * FROM items ORDER BY name ASC")
    fun observeCatalogue(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items")
    suspend fun allItems(): List<ItemEntity>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun byId(id: String): ItemEntity?

    @Query("SELECT COUNT(*) FROM items WHERE quantity > 0")
    fun observeOwnedCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT category) FROM items WHERE quantity > 0")
    fun observeOwnedCategoryCount(): Flow<Int>

    /** FTS-backed search for My Stuff and the Add Item sheet. */
    @Query(
        """
        SELECT items.* FROM items
        JOIN items_fts ON items.id = items_fts.id
        WHERE items_fts MATCH :query || '*'
        ORDER BY items.quantity DESC, items.name ASC
        """
    )
    fun search(query: String): Flow<List<ItemEntity>>

    /** The same FTS query as a one-shot, so its cost can be timed without Flow plumbing. */
    @Query(
        """
        SELECT items.* FROM items
        JOIN items_fts ON items.id = items_fts.id
        WHERE items_fts MATCH :query || '*'
        ORDER BY items.quantity DESC, items.name ASC
        """
    )
    suspend fun searchOnce(query: String): List<ItemEntity>

    @Upsert
    suspend fun upsert(item: ItemEntity)

    @Upsert
    suspend fun upsertAll(items: List<ItemEntity>)

    /**
     * Re-scanning something you already have bumps the count rather than creating a
     * duplicate row.
     */
    @Query("UPDATE items SET quantity = quantity + :by, updatedAt = :now WHERE id = :id")
    suspend fun incrementQuantity(id: String, by: Int, now: Long): Int

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun delete(id: String)

    /** "Clear my items": catalogue rows survive, but nothing is owned any more. */
    @Query("UPDATE items SET quantity = 0, photoUri = NULL, updatedAt = :now WHERE quantity > 0")
    suspend fun clearOwned(now: Long)

    /** User-created and scanned items are deleted outright; catalogue rows are kept. */
    @Query("DELETE FROM items WHERE source != 'CATALOGUE'")
    suspend fun deleteUserItems()

    @Query("DELETE FROM items")
    suspend fun deleteAll()

    /**
     * Adds the item, or increments it if it is already there. One transaction so a
     * concurrent scan commit cannot interleave.
     */
    @Transaction
    suspend fun addOrIncrement(item: ItemEntity, now: Long) {
        val updated = incrementQuantity(item.id, item.quantity, now)
        if (updated == 0) upsert(item)
    }
}

@Dao
interface ProjectDao {

    @Query("SELECT * FROM projects")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects")
    suspend fun all(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun byId(id: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeById(id: String): Flow<ProjectEntity?>

    @Query(
        """
        SELECT projects.* FROM projects
        JOIN projects_fts ON projects.id = projects_fts.id
        WHERE projects_fts MATCH :query || '*'
        """
    )
    fun search(query: String): Flow<List<ProjectEntity>>

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(projects: List<ProjectEntity>)

    @Query("DELETE FROM projects")
    suspend fun deleteAll()
}

@Dao
interface StepDao {

    @Query("SELECT * FROM project_steps WHERE projectId = :projectId ORDER BY stepIndex ASC")
    fun observeForProject(projectId: String): Flow<List<StepEntity>>

    @Query("SELECT * FROM project_steps WHERE projectId = :projectId ORDER BY stepIndex ASC")
    suspend fun forProject(projectId: String): List<StepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(steps: List<StepEntity>)

    @Query("DELETE FROM project_steps")
    suspend fun deleteAll()
}

@Dao
interface CreationDao {

    @Query("SELECT * FROM creations WHERE state = :state ORDER BY startedAt DESC")
    fun observeByState(state: CreationState): Flow<List<CreationEntity>>

    @Query("SELECT * FROM creations WHERE projectId = :projectId LIMIT 1")
    suspend fun forProject(projectId: String): CreationEntity?

    @Query("SELECT COUNT(*) FROM creations WHERE state = 'DONE'")
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM creations WHERE state = 'IN_PROGRESS'")
    fun observeInProgressCount(): Flow<Int>

    @Upsert
    suspend fun upsert(creation: CreationEntity)

    @Query("DELETE FROM creations WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM creations")
    suspend fun deleteAll()
}

@Dao
interface FavoriteDao {

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT projectId FROM favorites")
    fun observeIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE projectId = :projectId)")
    fun observeIsFavorite(projectId: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE projectId = :projectId)")
    suspend fun isFavorite(projectId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE projectId = :projectId")
    suspend fun remove(projectId: String)

    @Query("DELETE FROM favorites")
    suspend fun deleteAll()

    /** Read and write in one transaction so a double tap cannot leave it half-toggled. */
    @Transaction
    suspend fun toggle(projectId: String, now: Long) {
        if (isFavorite(projectId)) remove(projectId) else add(FavoriteEntity(projectId, now))
    }
}

@Dao
interface ChallengeDao {

    @Query("SELECT * FROM challenges")
    fun observeAll(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges WHERE id = :id")
    suspend fun byId(id: String): ChallengeEntity?

    @Query("SELECT COUNT(*) FROM challenges")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(challenge: ChallengeEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(challenges: List<ChallengeEntity>)

    @Query("DELETE FROM challenges")
    suspend fun deleteAll()
}

@Dao
interface AchievementDao {

    @Query("SELECT * FROM achievements")
    fun observeAll(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(achievements: List<AchievementEntity>)

    @Query("UPDATE achievements SET unlockedAt = :at WHERE id = :id AND unlockedAt IS NULL")
    suspend fun unlock(id: String, at: Long)

    @Query("DELETE FROM achievements")
    suspend fun deleteAll()
}

@Dao
interface ScanDao {

    @Query("SELECT * FROM scans ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ScanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(scan: ScanEntity)

    @Query("DELETE FROM scans WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM scans")
    suspend fun deleteAll()
}

@Dao
interface ImpactDao {

    @Query("SELECT * FROM impact_events ORDER BY at DESC")
    fun observeAll(): Flow<List<ImpactEventEntity>>

    @Query("SELECT COALESCE(SUM(savedMinor), 0) FROM impact_events")
    fun observeTotalSavedMinor(): Flow<Long>

    @Query("SELECT COALESCE(SUM(wasteGrams), 0) FROM impact_events")
    fun observeTotalWasteGrams(): Flow<Int>

    @Query("SELECT COUNT(*) FROM impact_events WHERE type = 'ITEMS_ADDED'")
    fun observeItemsSavedCount(): Flow<Int>

    @Query("SELECT * FROM impact_events WHERE at >= :since ORDER BY at ASC")
    fun observeSince(since: Long): Flow<List<ImpactEventEntity>>

    /** Streak input. Reads one indexed column instead of hydrating every row. */
    @Query("SELECT at FROM impact_events ORDER BY at DESC")
    fun observeActivityTimestamps(): Flow<List<Long>>

    @Insert
    suspend fun insert(event: ImpactEventEntity)

    @Query("DELETE FROM impact_events")
    suspend fun deleteAll()
}

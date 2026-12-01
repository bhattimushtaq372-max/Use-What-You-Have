package com.dreamedge.usewhatyouhave.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.ItemSource
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Room

/**
 * Room schema v3. Everything the app knows lives here — Room is the single source of
 * truth and nothing is fetched at runtime.
 */

@Entity(tableName = "items", indices = [Index("category"), Index("source"), Index("room")])
data class ItemEntity(
    /** Catalogue slug (`"jar"`) or `"usr_<uuid>"` for something the user made or scanned. */
    @PrimaryKey val id: String,
    val name: String,
    val category: Category,
    val material: Material,
    val colorIndex: Int,
    val iconKey: String,
    val quantity: Int,
    /** `content://` copied into app-private storage. Never a MediaStore reference. */
    val photoUri: String?,
    val source: ItemSource,
    /**
     * For a user-created item, the catalogue slug it counts as during matching. Null for
     * catalogue items, and null for a user item they never classified. Added in v2.
     */
    val kindOf: String? = null,
    /**
     * True when [kindOf] was worked out from the name rather than chosen by the user.
     * Added in v4; defaults to false, which treats every pre-existing kind as the user's
     * own answer — the safe reading, since a wrong guess left alone is recoverable and an
     * overwritten answer is not.
     */
    val kindAuto: Boolean = false,
    /** Which part of the home to go looking in. Added in v3; defaults to ANY. */
    val room: Room = Room.ANY,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Full-text search over item names, so My Stuff and Add Item search without a service. */
@Fts4(contentEntity = ItemEntity::class)
@Entity(tableName = "items_fts")
data class ItemFts(
    val id: String,
    val name: String,
)

/** Seeded and read-only at runtime. Re-seeding replaces these without touching `items`. */
@Entity(tableName = "projects", indices = [Index("difficulty"), Index("minutes")])
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val requiredItemIds: List<String>,
    val optionalItemIds: List<String>,
    /** itemId -> alternates. */
    val substitutes: Map<String, List<String>>,
    val minutes: Int,
    val difficulty: Difficulty,
    /** Minor units (paise). 0 means Free. */
    val costMinor: Long,
    val savedMinor: Long,
    val wasteGrams: Int,
    val tags: List<String>,
    val colorIndex: Int,
    val stepCount: Int,
    val tip: String?,
)

@Fts4(contentEntity = ProjectEntity::class)
@Entity(tableName = "projects_fts")
data class ProjectFts(
    val id: String,
    val title: String,
    val description: String,
)

@Entity(
    tableName = "project_steps",
    primaryKeys = ["projectId", "stepIndex"],
    indices = [Index("projectId")],
)
data class StepEntity(
    val projectId: String,
    @ColumnInfo(name = "stepIndex") val index: Int,
    val instruction: String,
    val detail: String,
    val tip: String?,
)

enum class CreationState { IN_PROGRESS, DONE }

@Entity(tableName = "creations", indices = [Index("projectId"), Index("state")])
data class CreationEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val state: CreationState,
    /** Indices of steps ticked off, so a half-finished guide restores exactly. */
    val stepsDone: Set<Int>,
    val startedAt: Long,
    val completedAt: Long?,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val projectId: String,
    val addedAt: Long,
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val days: Int,
    val taskCount: Int,
    val colorIndex: Int,
    val iconKey: String,
    /** Null until the user joins. */
    val joinedAt: Long?,
    val daysDone: Set<Int>,
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val iconKey: String,
    val colorIndex: Int,
    val unlockedAt: Long?,
)

/** Audit trail of scans, so the user can see and delete what was recognised. */
@Entity(tableName = "scans")
data class ScanEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    /** App-private `filesDir/scans/…`. Only written if the user keeps the still. */
    val photoUri: String?,
    val detectedJson: String,
)

enum class ImpactType { ITEMS_ADDED, PROJECT_COMPLETED, PURCHASE_AVOIDED }

@Entity(tableName = "impact_events", indices = [Index("at"), Index("type")])
data class ImpactEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: ImpactType,
    val itemId: String?,
    val projectId: String?,
    val savedMinor: Long,
    val wasteGrams: Int,
    val at: Long,
)

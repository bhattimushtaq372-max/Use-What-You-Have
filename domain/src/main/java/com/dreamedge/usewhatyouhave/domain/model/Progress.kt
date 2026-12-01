package com.dreamedge.usewhatyouhave.domain.model

/** Where a make has got to. */
enum class CreationStatus { IN_PROGRESS, DONE }

data class Creation(
    val id: String,
    val projectId: ProjectId,
    val status: CreationStatus,
    /** Indices of steps ticked off, so a half-finished guide restores exactly. */
    val stepsDone: Set<Int>,
    val startedAt: Long,
    val completedAt: Long?,
) {
    fun progress(stepCount: Int): Float =
        if (stepCount <= 0) 0f else stepsDone.size.toFloat() / stepCount
}

data class Challenge(
    val id: String,
    val title: String,
    val description: String,
    val days: Int,
    val taskCount: Int,
    val colorIndex: Int,
    val iconKey: String,
    val joinedAt: Long?,
    val daysDone: Set<Int>,
) {
    val isJoined: Boolean get() = joinedAt != null
    val isComplete: Boolean get() = daysDone.size >= taskCount
    fun progress(): Float = if (taskCount <= 0) 0f else daysDone.size.toFloat() / taskCount
}

data class Achievement(
    val id: String,
    val title: String,
    val iconKey: String,
    val colorIndex: Int,
    val unlockedAt: Long?,
) {
    val isUnlocked: Boolean get() = unlockedAt != null
}

/** What kind of thing moved the impact numbers. */
enum class ImpactKind { ITEMS_ADDED, PROJECT_COMPLETED, PURCHASE_AVOIDED }

data class ImpactEvent(
    val id: Long = 0,
    val kind: ImpactKind,
    val itemId: ItemId? = null,
    val projectId: ProjectId? = null,
    val savedMinor: Long = 0,
    val wasteGrams: Int = 0,
    val at: Long,
)

/** One thing the recogniser found, before the user has confirmed it. */
sealed interface DetectedItem {
    val confidence: Float

    /** Mapped to a catalogue entry. Auto-ticked above the high-confidence threshold. */
    data class Known(
        val itemId: ItemId,
        val name: String,
        override val confidence: Float,
    ) : DetectedItem

    /** Recognised something, but the label is not in the map — the user names it. */
    data class Unknown(
        val rawLabel: String,
        override val confidence: Float,
    ) : DetectedItem
}

/** Audit trail entry, user-deletable from Settings. */
data class ScanRecord(
    val id: String,
    val createdAt: Long,
    val photoUri: String?,
    val detected: List<DetectedItem>,
)

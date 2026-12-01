package com.dreamedge.usewhatyouhave.data.repository

import com.dreamedge.usewhatyouhave.data.db.AchievementEntity
import com.dreamedge.usewhatyouhave.data.db.ChallengeEntity
import com.dreamedge.usewhatyouhave.data.db.CreationEntity
import com.dreamedge.usewhatyouhave.data.db.CreationState
import com.dreamedge.usewhatyouhave.data.db.ImpactEventEntity
import com.dreamedge.usewhatyouhave.data.db.ImpactType
import com.dreamedge.usewhatyouhave.data.db.ItemEntity
import com.dreamedge.usewhatyouhave.data.db.ProjectEntity
import com.dreamedge.usewhatyouhave.data.db.StepEntity
import com.dreamedge.usewhatyouhave.domain.model.Achievement
import com.dreamedge.usewhatyouhave.domain.model.Challenge
import com.dreamedge.usewhatyouhave.domain.model.Creation
import com.dreamedge.usewhatyouhave.domain.model.CreationStatus
import com.dreamedge.usewhatyouhave.domain.model.ImpactEvent
import com.dreamedge.usewhatyouhave.domain.model.ImpactKind
import com.dreamedge.usewhatyouhave.domain.model.Item
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.Step

/**
 * Entity ↔ model at the layer boundary, so `:domain` never sees a Room type and Room
 * never sees a domain invariant it cannot express.
 */

internal fun ItemEntity.toModel() = Item(
    id = id,
    name = name,
    category = category,
    material = material,
    colorIndex = colorIndex.coerceIn(0, 5),
    iconKey = iconKey,
    quantity = quantity,
    photoUri = photoUri,
    source = source,
    kindOf = kindOf,
    kindAuto = kindAuto,
    room = room,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun Item.toEntity() = ItemEntity(
    id = id,
    name = name,
    category = category,
    material = material,
    colorIndex = colorIndex,
    iconKey = iconKey,
    quantity = quantity,
    photoUri = photoUri,
    source = source,
    kindOf = kindOf,
    kindAuto = kindAuto,
    room = room,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun ProjectEntity.toModel() = Project(
    id = id,
    title = title,
    description = description,
    requiredItemIds = requiredItemIds,
    optionalItemIds = optionalItemIds,
    substitutes = substitutes,
    minutes = minutes,
    difficulty = difficulty,
    costMinor = costMinor,
    savedMinor = savedMinor,
    wasteGrams = wasteGrams,
    tags = tags,
    colorIndex = colorIndex.coerceIn(0, 5),
    stepCount = stepCount,
    tip = tip,
)

internal fun StepEntity.toModel() = Step(
    projectId = projectId,
    index = index,
    instruction = instruction,
    detail = detail,
    tip = tip,
)

internal fun CreationEntity.toModel() = Creation(
    id = id,
    projectId = projectId,
    status = when (state) {
        CreationState.IN_PROGRESS -> CreationStatus.IN_PROGRESS
        CreationState.DONE -> CreationStatus.DONE
    },
    stepsDone = stepsDone,
    startedAt = startedAt,
    completedAt = completedAt,
)

internal fun CreationStatus.toEntityState() = when (this) {
    CreationStatus.IN_PROGRESS -> CreationState.IN_PROGRESS
    CreationStatus.DONE -> CreationState.DONE
}

internal fun ChallengeEntity.toModel() = Challenge(
    id = id,
    title = title,
    description = description,
    days = days,
    taskCount = taskCount,
    colorIndex = colorIndex.coerceIn(0, 5),
    iconKey = iconKey,
    joinedAt = joinedAt,
    daysDone = daysDone,
)

internal fun AchievementEntity.toModel() = Achievement(
    id = id,
    title = title,
    iconKey = iconKey,
    colorIndex = colorIndex.coerceIn(0, 5),
    unlockedAt = unlockedAt,
)

internal fun ImpactEventEntity.toModel() = ImpactEvent(
    id = id,
    kind = when (type) {
        ImpactType.ITEMS_ADDED -> ImpactKind.ITEMS_ADDED
        ImpactType.PROJECT_COMPLETED -> ImpactKind.PROJECT_COMPLETED
        ImpactType.PURCHASE_AVOIDED -> ImpactKind.PURCHASE_AVOIDED
    },
    itemId = itemId,
    projectId = projectId,
    savedMinor = savedMinor,
    wasteGrams = wasteGrams,
    at = at,
)

internal fun ImpactEvent.toEntity() = ImpactEventEntity(
    id = id,
    type = when (kind) {
        ImpactKind.ITEMS_ADDED -> ImpactType.ITEMS_ADDED
        ImpactKind.PROJECT_COMPLETED -> ImpactType.PROJECT_COMPLETED
        ImpactKind.PURCHASE_AVOIDED -> ImpactType.PURCHASE_AVOIDED
    },
    itemId = itemId,
    projectId = projectId,
    savedMinor = savedMinor,
    wasteGrams = wasteGrams,
    at = at,
)

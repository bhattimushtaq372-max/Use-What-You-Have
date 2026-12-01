package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.ProjectTags
import com.dreamedge.usewhatyouhave.domain.model.Scenario

/**
 * The Combine and What If scenario filters, as pure predicates. Kept apart from the
 * engine so each one can be unit-tested on its own.
 */
object Scenarios {

    /** Containers that imply a garden project even when the tag is missing. */
    private val GARDEN_ITEMS = setOf("jar", "bottle", "carton", "egg", "can")

    private val HOME_TAGS = setOf(ProjectTags.STORAGE, ProjectTags.ORGANISE)

    /** ₹300, in paise. */
    private const val LOW_BUDGET_MINOR = 30_000L

    private const val QUICK_MINUTES = 30

    fun matches(project: Project, scenario: Scenario): Boolean = when (scenario) {
        Scenario.ALL -> true

        // Free *and* actually a combination — a single-item project is not a "zero buy" win.
        Scenario.ZERO_BUY -> project.costMinor == 0L && project.requiredItemIds.size >= 2

        Scenario.LOW_BUDGET -> project.costMinor < LOW_BUDGET_MINOR

        Scenario.QUICK -> project.minutes <= QUICK_MINUTES && project.difficulty == Difficulty.EASY

        Scenario.HOME -> project.tags.any { it in HOME_TAGS }

        Scenario.GARDEN ->
            project.tags.contains(ProjectTags.GARDEN) ||
                project.requiredItemIds.any { it in GARDEN_ITEMS }
    }
}

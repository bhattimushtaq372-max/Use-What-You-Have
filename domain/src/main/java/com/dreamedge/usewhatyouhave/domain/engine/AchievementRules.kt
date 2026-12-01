package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.ImpactEvent
import com.dreamedge.usewhatyouhave.domain.model.ImpactKind

/**
 * When each badge in `challenges.json` is earned.
 *
 * The five achievements were seeded, rendered and exported from the first build, and
 * `unlockAchievement` was wired all the way down to a DAO — but nothing ever decided that
 * one had been earned, so every badge read "Locked" forever no matter what the user did.
 * The decision lives here rather than in a ViewModel so it is pure, testable, and stated
 * in exactly one place.
 *
 * Thresholds are deliberately reachable: the first make lands on the very first completed
 * project, and the rest follow ordinary use rather than grinding.
 */
object AchievementRules {

    const val FIRST_MAKE = "a_first_make"
    const val REUSE_LOVER = "a_reuse_lover"
    const val ZERO_WASTE = "a_zero_waste"
    const val MONEY_SAVER = "a_money_saver"
    const val THIRTY_DAY = "a_thirty_day"

    /** Ten of your own things given a second life. */
    const val REUSE_LOVER_ITEMS = 10

    /** A kilogram kept out of the bin. */
    const val ZERO_WASTE_GRAMS = 1_000

    /** In minor units — ₹1,000, $10.00, and so on, whatever the user's currency. */
    const val MONEY_SAVER_MINOR = 100_000L

    const val THIRTY_DAY_STREAK = 30

    /**
     * Every badge the history in [events] has earned. Idempotent and monotonic: the same
     * history always yields the same set, and the set only ever grows as events are added,
     * so re-running it can never take a badge away.
     */
    fun earned(events: Collection<ImpactEvent>, streakDays: Int): Set<String> {
        val completed = events.count { it.kind == ImpactKind.PROJECT_COMPLETED }
        val itemsReused = events.count { it.kind == ImpactKind.ITEMS_ADDED }
        val waste = events.sumOf { it.wasteGrams }
        val saved = events.sumOf { it.savedMinor }

        return buildSet {
            if (completed >= 1) add(FIRST_MAKE)
            if (itemsReused >= REUSE_LOVER_ITEMS) add(REUSE_LOVER)
            if (waste >= ZERO_WASTE_GRAMS) add(ZERO_WASTE)
            if (saved >= MONEY_SAVER_MINOR) add(MONEY_SAVER)
            if (streakDays >= THIRTY_DAY_STREAK) add(THIRTY_DAY)
        }
    }
}

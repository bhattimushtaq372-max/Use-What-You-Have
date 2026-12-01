package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.ImpactEvent
import com.dreamedge.usewhatyouhave.domain.model.ImpactKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementRulesTest {

    private fun event(
        kind: ImpactKind,
        savedMinor: Long = 0,
        wasteGrams: Int = 0,
    ) = ImpactEvent(kind = kind, savedMinor = savedMinor, wasteGrams = wasteGrams, at = 0L)

    @Test
    fun `no history earns nothing`() {
        assertTrue(AchievementRules.earned(emptyList(), streakDays = 0).isEmpty())
    }

    @Test
    fun `the first completed project earns First Make`() {
        val earned = AchievementRules.earned(
            listOf(event(ImpactKind.PROJECT_COMPLETED)),
            streakDays = 1,
        )
        assertEquals(setOf(AchievementRules.FIRST_MAKE), earned)
    }

    @Test
    fun `reuse lover needs ten added items`() {
        val nine = List(9) { event(ImpactKind.ITEMS_ADDED) }
        assertTrue(AchievementRules.REUSE_LOVER !in AchievementRules.earned(nine, 0))
        assertTrue(
            AchievementRules.REUSE_LOVER in
                AchievementRules.earned(nine + event(ImpactKind.ITEMS_ADDED), 0)
        )
    }

    @Test
    fun `waste and money badges read cumulative totals, not single events`() {
        val events = List(4) {
            event(
                ImpactKind.PROJECT_COMPLETED,
                savedMinor = AchievementRules.MONEY_SAVER_MINOR / 4,
                wasteGrams = AchievementRules.ZERO_WASTE_GRAMS / 4,
            )
        }
        val earned = AchievementRules.earned(events, streakDays = 0)
        assertTrue(AchievementRules.ZERO_WASTE in earned)
        assertTrue(AchievementRules.MONEY_SAVER in earned)
    }

    @Test
    fun `the thirty day badge tracks the streak, not the history length`() {
        val one = listOf(event(ImpactKind.PROJECT_COMPLETED))
        assertTrue(AchievementRules.THIRTY_DAY !in AchievementRules.earned(one, streakDays = 29))
        assertTrue(AchievementRules.THIRTY_DAY in AchievementRules.earned(one, streakDays = 30))
    }

    /** Re-running over a longer history must never retract a badge. */
    @Test
    fun `earning is monotonic as events accumulate`() {
        var events = listOf(event(ImpactKind.PROJECT_COMPLETED))
        var previous = AchievementRules.earned(events, streakDays = 1)
        repeat(12) {
            events = events + event(ImpactKind.ITEMS_ADDED, savedMinor = 10_000, wasteGrams = 200)
            val next = AchievementRules.earned(events, streakDays = 1)
            assertTrue("badge set shrank", next.containsAll(previous))
            previous = next
        }
    }
}

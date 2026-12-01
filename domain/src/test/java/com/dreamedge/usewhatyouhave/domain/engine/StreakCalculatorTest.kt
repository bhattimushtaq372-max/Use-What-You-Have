package com.dreamedge.usewhatyouhave.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

/**
 * A fixed zone with no daylight saving keeps the arithmetic in these cases obvious; the one
 * DST case names its zone explicitly.
 */
class StreakCalculatorTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val day = 86_400_000L

    /** Midday on the given day index, so no case is sitting on a midnight boundary. */
    private fun noon(dayIndex: Long) = dayIndex * day + 12 * 60 * 60 * 1000L

    // --- activeDays / dayOf: what the week strip and the daily tip are built on ---------

    @Test
    fun `activeDays collapses several events on one day to one`() {
        val events = listOf(noon(100), noon(100) + 1_000, noon(102))
        assertEquals(setOf(100L, 102L), StreakCalculator.activeDays(events, utc))
    }

    @Test
    fun `activeDays is empty when nothing happened`() {
        assertEquals(emptySet<Long>(), StreakCalculator.activeDays(emptyList(), utc))
    }

    /**
     * The daily tip is `dayOf(now) % tipCount`. That is only "daily" if the day number moves
     * exactly once per calendar day — so this pins the two properties the tip relies on:
     * it holds from one local midnight to the next, and it advances by one across the
     * boundary rather than jumping or repeating.
     */
    @Test
    fun `dayOf holds all day and advances once at local midnight`() {
        val startOfDay = 100 * day
        val endOfDay = 101 * day - 1

        assertEquals(100L, StreakCalculator.dayOf(startOfDay, utc))
        assertEquals(100L, StreakCalculator.dayOf(noon(100), utc))
        assertEquals(100L, StreakCalculator.dayOf(endOfDay, utc))
        assertEquals(101L, StreakCalculator.dayOf(endOfDay + 1, utc))
    }

    /** Two phones in different zones roll the tip over on their own midnight, not UTC's. */
    @Test
    fun `dayOf follows the viewer's zone`() {
        val karachi = TimeZone.getTimeZone("Asia/Karachi")
        // 20:00 UTC is already the next day in Karachi (+05:00).
        val instant = 100 * day + 20 * 60 * 60 * 1000L
        assertEquals(100L, StreakCalculator.dayOf(instant, utc))
        assertEquals(101L, StreakCalculator.dayOf(instant, karachi))
    }

    @Test
    fun `no activity is no streak`() {
        assertEquals(0, StreakCalculator.currentStreak(emptyList(), noon(100), utc))
    }

    @Test
    fun `activity today alone is one day`() {
        assertEquals(1, StreakCalculator.currentStreak(listOf(noon(100)), noon(100), utc))
    }

    @Test
    fun `three consecutive days ending today`() {
        val activity = listOf(noon(98), noon(99), noon(100))
        assertEquals(3, StreakCalculator.currentStreak(activity, noon(100), utc))
    }

    @Test
    fun `nothing today yet keeps yesterday's run alive`() {
        // The user has not opened the app today. Their run is intact until the day is over.
        val activity = listOf(noon(97), noon(98), noon(99))
        assertEquals(3, StreakCalculator.currentStreak(activity, noon(100), utc))
    }

    @Test
    fun `a whole empty day breaks the run`() {
        // Last activity was the day before yesterday, so yesterday was a full blank day.
        val activity = listOf(noon(97), noon(98))
        assertEquals(0, StreakCalculator.currentStreak(activity, noon(100), utc))
    }

    @Test
    fun `only the run ending now counts, not the longest ever`() {
        // A five-day run last month does not add to this week's three.
        val old = listOf(noon(60), noon(61), noon(62), noon(63), noon(64))
        val current = listOf(noon(98), noon(99), noon(100))
        assertEquals(3, StreakCalculator.currentStreak(old + current, noon(100), utc))
    }

    @Test
    fun `several events on one day count once`() {
        val sameDay = listOf(noon(100), noon(100) + 1000, noon(100) + 2 * 60 * 60 * 1000L)
        assertEquals(1, StreakCalculator.currentStreak(sameDay, noon(100), utc))
    }

    @Test
    fun `order does not matter`() {
        val shuffled = listOf(noon(100), noon(98), noon(99))
        assertEquals(3, StreakCalculator.currentStreak(shuffled, noon(100), utc))
    }

    @Test
    fun `just before local midnight still counts as that day`() {
        // 23:59 local in a +05:30 zone is 18:29 UTC — bucketing on UTC would put it on the
        // wrong day and silently drop a day from the run.
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val offset = 5 * 60 + 30
        fun localNoon(d: Long) = d * day + (12 * 60 - offset) * 60 * 1000L
        fun localLate(d: Long) = d * day + (23 * 60 + 59 - offset) * 60 * 1000L

        val activity = listOf(localNoon(99), localLate(100))
        assertEquals(2, StreakCalculator.currentStreak(activity, localLate(100), ist))
    }

    @Test
    fun `a run spanning a daylight-saving change does not lose a day`() {
        // Europe/London goes to BST on 30 March 2025 at 01:00 UTC. A fixed offset would put
        // one of these on the wrong side of a midnight; the per-instant offset does not.
        val london = TimeZone.getTimeZone("Europe/London")
        val mar29Noon = 1_743_249_600_000L // 2025-03-29 12:00 UTC
        val activity = listOf(mar29Noon, mar29Noon + day, mar29Noon + 2 * day)
        assertEquals(3, StreakCalculator.currentStreak(activity, mar29Noon + 2 * day, london))
    }
}

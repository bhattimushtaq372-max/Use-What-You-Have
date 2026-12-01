package com.dreamedge.usewhatyouhave.domain.engine

import java.util.TimeZone

/**
 * How many consecutive days, ending today, the user did something the app counts.
 *
 * Home, Profile and Challenges each used to work this out differently — joined-challenge
 * count, and the sum of ticked days across every challenge — and none of the three was a
 * streak. A number labelled "6 day streak" that means "you joined 6 challenges" is worse
 * than no number, so this is now the single definition and all three read it.
 *
 * Activity means an [com.dreamedge.usewhatyouhave.domain.model.ImpactEvent]: adding items,
 * finishing a project, avoiding a purchase. That is deliberately broader than "completed a
 * challenge task" — the streak is about showing up, not about one feature.
 */
object StreakCalculator {

    private const val MILLIS_PER_DAY = 86_400_000L

    /**
     * @param activityMillis when anything countable happened, in any order, duplicates fine.
     * @param nowMillis the clock — passed in rather than read, so this is testable.
     * @param zone the viewer's zone. A day ends at local midnight, not UTC midnight.
     */
    fun currentStreak(
        activityMillis: Collection<Long>,
        nowMillis: Long,
        zone: TimeZone = TimeZone.getDefault(),
    ): Int {
        if (activityMillis.isEmpty()) return 0

        val activeDays = activityMillis.mapTo(HashSet()) { localDay(it, zone) }
        val today = localDay(nowMillis, zone)

        // An empty today must not end the run: it is still today, and the user has the rest
        // of it. The streak only breaks once a whole day has passed with nothing in it —
        // which is why the walk may start on yesterday.
        var cursor = when {
            today in activeDays -> today
            today - 1 in activeDays -> today - 1
            else -> return 0
        }

        var days = 0
        while (cursor in activeDays) {
            days++
            cursor--
        }
        return days
    }

    /**
     * Which local days had any activity at all, as day numbers since the epoch.
     *
     * [currentStreak] answers "how long is the run"; the week strip needs "which of these
     * seven squares are filled", which is a different question and cannot be derived from a
     * single count — a streak of 3 says nothing about whether last Tuesday was a good day.
     */
    fun activeDays(
        activityMillis: Collection<Long>,
        zone: TimeZone = TimeZone.getDefault(),
    ): Set<Long> = activityMillis.mapTo(HashSet()) { localDay(it, zone) }

    /** The day number [epochMillis] falls on, for callers building a calendar around it. */
    fun dayOf(epochMillis: Long, zone: TimeZone = TimeZone.getDefault()): Long =
        localDay(epochMillis, zone)

    /**
     * Days since the epoch as the viewer's calendar counts them. The zone offset is read
     * per instant, so a run spanning a daylight-saving change still lines up with the days
     * on their wall calendar instead of drifting an hour and losing one.
     */
    private fun localDay(epochMillis: Long, zone: TimeZone): Long =
        (epochMillis + zone.getOffset(epochMillis)).floorDiv(MILLIS_PER_DAY)
}

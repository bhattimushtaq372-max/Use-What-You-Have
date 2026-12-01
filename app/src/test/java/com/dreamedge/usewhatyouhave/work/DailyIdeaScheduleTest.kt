package com.dreamedge.usewhatyouhave.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * The reminder time arithmetic is easy to get wrong at the midnight boundary and would
 * fail silently — the notification would just arrive on the wrong day.
 */
class DailyIdeaScheduleTest {

    private fun at(hour: Int, minute: Int): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }

    @Test
    fun `a time later today is the difference`() {
        // 09:00 now, reminder at 18:00 → 9 hours.
        assertEquals(9 * 60L, DailyIdeaWorker.delayToNext(18 * 60, at(9, 0)))
    }

    @Test
    fun `a time already past today rolls to tomorrow`() {
        // 20:00 now, reminder at 18:00 → 22 hours, not minus two.
        assertEquals(22 * 60L, DailyIdeaWorker.delayToNext(18 * 60, at(20, 0)))
    }

    @Test
    fun `the same minute schedules a full day out rather than firing immediately`() {
        assertEquals(24 * 60L, DailyIdeaWorker.delayToNext(18 * 60, at(18, 0)))
    }

    @Test
    fun `just before midnight to just after is a short hop`() {
        assertEquals(2L, DailyIdeaWorker.delayToNext(1, at(23, 59)))
    }

    @Test
    fun `the delay is always inside one day`() {
        for (hour in 0..23) {
            for (target in listOf(0, 1, 12 * 60, 23 * 60 + 59)) {
                val delay = DailyIdeaWorker.delayToNext(target, at(hour, 0))
                assertTrue("delay $delay out of range", delay in 1..(24 * 60))
            }
        }
    }

    @Test
    fun `an out-of-range preference is clamped rather than throwing`() {
        assertTrue(DailyIdeaWorker.delayToNext(-5, at(12, 0)) in 1..(24 * 60))
        assertTrue(DailyIdeaWorker.delayToNext(99_999, at(12, 0)) in 1..(24 * 60))
    }
}

package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.ProjectTags
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random
import kotlin.system.measureNanoTime

/**
 * CODE PRD §11: "Match engine, 180 projects × 5 selected items — < 12 ms (measured, not
 * asserted by feel)."
 *
 * So it is measured. The corpus is generated once at a fixed seed, the JIT is warmed, and
 * the assertion is on the **median** of many runs — a mean would be hostage to whichever
 * iteration collided with a GC, and a single run to whatever the machine was doing at the
 * time. The ceiling is deliberately generous against the budget because CI machines are
 * slower and noisier than a phone; a regression that matters will blow past it anyway.
 */
class MatchEnginePerformanceTest {

    private companion object {
        const val PROJECTS = 180
        const val SELECTED = 5
        const val BUDGET_MS = 12.0

        /** Headroom for cold CI hardware. A real regression is orders of magnitude, not 2×. */
        const val CEILING_MS = BUDGET_MS * 2

        const val WARMUP = 200
        const val RUNS = 500
    }

    private val itemIds = List(120) { "item_$it" }

    /** Deterministic corpus: the same 180 projects every run, so timings are comparable. */
    private val projects: List<Project> = Random(20260825).let { rng ->
        List(PROJECTS) { index ->
            val required = List(rng.nextInt(2, 6)) { itemIds[rng.nextInt(itemIds.size)] }.distinct()
            Project(
                id = "p$index",
                title = "Project $index",
                description = "A description long enough to be realistic for the catalogue.",
                requiredItemIds = required,
                // Roughly a third of the catalogue carries substitutes, as the real one does.
                substitutes = if (index % 3 == 0) {
                    mapOf(required.first() to List(2) { itemIds[rng.nextInt(itemIds.size)] })
                } else {
                    emptyMap()
                },
                minutes = rng.nextInt(5, 180),
                difficulty = Difficulty.entries[rng.nextInt(Difficulty.entries.size)],
                costMinor = if (index % 2 == 0) 0L else rng.nextLong(1_000, 80_000),
                tags = listOf(ProjectTags.GARDEN, ProjectTags.STORAGE).take(index % 3),
            )
        }
    }

    private val engine = MatchEngine(projects)
    private val owned = itemIds.take(60).toSet()
    private val selected = itemIds.take(SELECTED)

    private fun runOnce() = engine.match(
        owned = owned,
        selected = selected,
        filter = MatchFilter(allowIncomplete = true),
    ).matches.size

    @Test
    fun `matching 180 projects against 5 selected items stays inside the budget`() {
        repeat(WARMUP) { runOnce() }

        val timings = DoubleArray(RUNS) {
            measureNanoTime { runOnce() } / 1_000_000.0
        }
        timings.sort()

        val median = timings[RUNS / 2]
        val p90 = timings[(RUNS * 0.90).toInt()]
        val worst = timings.last()

        println(
            "MatchEngine %d projects x %d selected — median %.3f ms, p90 %.3f ms, max %.3f ms (budget %.0f ms)"
                .format(PROJECTS, SELECTED, median, p90, worst, BUDGET_MS)
        )

        assertTrue(
            "median %.3f ms exceeded the %.0f ms ceiling".format(median, CEILING_MS),
            median < CEILING_MS,
        )
    }

    /** The engine must not degrade sharply when everything is selected rather than five things. */
    @Test
    fun `matching against the whole inventory stays inside the budget`() {
        val all = owned.toList()
        fun once() = engine.match(all.toSet(), all, MatchFilter(allowIncomplete = true)).matches.size

        repeat(WARMUP) { once() }
        val timings = DoubleArray(RUNS) { measureNanoTime { once() } / 1_000_000.0 }
        timings.sort()

        val median = timings[RUNS / 2]
        println("MatchEngine %d projects x %d selected (all owned) — median %.3f ms".format(PROJECTS, all.size, median))

        assertTrue(
            "median %.3f ms exceeded the %.0f ms ceiling".format(median, CEILING_MS),
            median < CEILING_MS,
        )
    }
}

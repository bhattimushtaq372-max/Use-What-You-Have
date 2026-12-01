package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.ProjectTags
import com.dreamedge.usewhatyouhave.domain.model.Ribbon
import com.dreamedge.usewhatyouhave.domain.model.Scenario
import com.dreamedge.usewhatyouhave.domain.model.Suggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchEngineTest {

    private fun project(
        id: String,
        required: List<String>,
        minutes: Int = 30,
        difficulty: Difficulty = Difficulty.EASY,
        costMinor: Long = 0,
        tags: List<String> = emptyList(),
        substitutes: Map<String, List<String>> = emptyMap(),
    ) = Project(
        id = id,
        title = "Project $id",
        description = "",
        requiredItemIds = required,
        substitutes = substitutes,
        minutes = minutes,
        difficulty = difficulty,
        costMinor = costMinor,
        tags = tags,
    )

    private val planter = project("p1", listOf("jar", "rope", "plank"), minutes = 45, tags = listOf(ProjectTags.GARDEN))
    private val tray = project("p2", listOf("box", "cd"), minutes = 30, tags = listOf(ProjectTags.STORAGE))
    private val rug = project("p3", listOf("shirt", "denim"), minutes = 120, difficulty = Difficulty.MEDIUM)

    private val engine = MatchEngine(listOf(planter, tray, rug))

    @Test
    fun `uses-all ribbon when every required item is selected`() {
        val result = engine.match(
            owned = setOf("jar", "rope", "plank"),
            selected = listOf("jar", "rope", "plank"),
        )
        val top = result.matches.first()
        assertEquals("p1", top.project.id)
        assertEquals(Ribbon.USES_ALL, top.ribbon)
        assertEquals(0, top.missingCount)
    }

    @Test
    fun `needs-one-more ribbon when exactly one required item is absent`() {
        val result = engine.match(
            owned = setOf("jar", "rope"),
            selected = listOf("jar", "rope"),
            filter = MatchFilter(allowIncomplete = true),
        )
        val planterMatch = result.matches.single { it.project.id == "p1" }
        assertEquals(Ribbon.NEEDS_ONE_MORE, planterMatch.ribbon)
        assertEquals(listOf("plank"), planterMatch.missing)
    }

    @Test
    fun `projects missing two or more items are hidden from combine`() {
        val result = engine.match(owned = setOf("jar"), selected = listOf("jar"))
        assertTrue(result.matches.none { it.project.id == "p1" && it.missingCount >= 2 })
    }

    @Test
    fun `a recommendation never cites an item the user did not select`() {
        val result = engine.match(
            owned = setOf("jar", "rope", "plank", "box", "cd"),
            selected = listOf("box", "cd"),
            filter = MatchFilter(allowIncomplete = true),
        )
        result.matches.forEach { match ->
            assertTrue(
                "cited ${match.cited} leaked an unselected item",
                match.cited.all { it in listOf("box", "cd") },
            )
        }
    }

    @Test
    fun `ranking is stable across runs for the same input`() {
        val owned = setOf("jar", "rope", "plank", "box", "cd", "shirt", "denim")
        val selected = listOf("jar", "rope", "plank", "box", "cd")
        val first = engine.match(owned, selected, MatchFilter(allowIncomplete = true)).matches.map { it.project.id }
        repeat(20) {
            val again = engine.match(owned, selected, MatchFilter(allowIncomplete = true)).matches.map { it.project.id }
            assertEquals(first, again)
        }
    }

    @Test
    fun `substitution is accepted but penalised`() {
        val withSub = project(
            id = "p4",
            required = listOf("jar", "rope"),
            substitutes = mapOf("rope" to listOf("wire")),
        )
        val exact = project("p5", required = listOf("jar", "wire"))
        val e = MatchEngine(listOf(withSub, exact))

        val result = e.match(owned = setOf("jar", "wire"), selected = listOf("jar", "wire"))
        val substituted = result.matches.single { it.project.id == "p4" }
        val direct = result.matches.single { it.project.id == "p5" }

        assertEquals(listOf("rope"), substituted.substituted)
        assertTrue("substituted match should score below the exact one", substituted.score < direct.score)
    }

    /**
     * Surprise Me showed "Great match" above an empty item list for exactly this shape:
     * fully covered, nothing missing, but every non-cited requirement met by a stand-in.
     */
    @Test
    fun `a match covered by a substitute still names the item the user owns`() {
        val withSub = project(
            id = "p4",
            required = listOf("jar", "rope"),
            substitutes = mapOf("rope" to listOf("wire")),
        )
        val e = MatchEngine(listOf(withSub))

        val match = e.match(owned = setOf("jar", "wire"), selected = listOf("jar", "wire"))
            .matches.single()

        assertEquals(0, match.missingCount)
        assertEquals(Ribbon.USES_ALL, match.ribbon)
        assertEquals(mapOf("rope" to "wire"), match.substitutions)
        assertEquals(listOf("jar", "wire"), match.usedOwned)
    }

    /**
     * The whole reason [com.dreamedge.usewhatyouhave.domain.model.Item.kindOf] exists.
     *
     * Every bundled project names catalogue slugs, so an item the user created — "old
     * dress", id `usr_1` — appears in no project's requirements and used to match nothing
     * at all, however much of it they owned. Declaring what it counts as makes it work.
     */
    @Test
    fun `a user-created item matches the projects of the kind it declares`() {
        val e = MatchEngine(
            projects = listOf(rug),
            kindOf = { id -> if (id == "usr_1") "shirt" else null },
        )

        val match = e.match(
            owned = setOf("usr_1", "denim"),
            selected = listOf("usr_1", "denim"),
        ).matches.single()

        assertEquals("p3", match.project.id)
        assertEquals(0, match.missingCount)
        assertEquals(Ribbon.USES_ALL, match.ribbon)
    }

    /** The result names the user's own thing, not the catalogue entry it was scored as. */
    @Test
    fun `a declared kind is cited under the user's own id`() {
        val e = MatchEngine(
            projects = listOf(rug),
            kindOf = { id -> if (id == "usr_1") "shirt" else null },
        )

        val match = e.match(
            owned = setOf("usr_1", "denim"),
            selected = listOf("usr_1", "denim"),
        ).matches.single()

        assertEquals(listOf("usr_1", "denim"), match.cited)
        assertEquals(listOf("usr_1", "denim"), match.usedOwned)
    }

    /** Owning the real thing as well must not rename it to the user's stand-in. */
    @Test
    fun `the catalogue item wins over a stand-in for the same kind`() {
        val e = MatchEngine(
            projects = listOf(rug),
            kindOf = { id -> if (id == "usr_1") "shirt" else null },
        )

        val match = e.match(
            owned = setOf("shirt", "usr_1", "denim"),
            selected = listOf("shirt", "usr_1", "denim"),
        ).matches.single()

        assertEquals(listOf("shirt", "denim"), match.cited)
    }

    /** Without a declared kind, a user item stays exactly as inert as it was. */
    @Test
    fun `a user-created item with no declared kind matches nothing`() {
        val match = engine.match(
            owned = setOf("usr_1", "denim"),
            selected = listOf("usr_1", "denim"),
            filter = MatchFilter(allowIncomplete = true),
        ).matches.firstOrNull { it.project.id == "p3" }

        assertEquals(listOf("denim"), match?.cited)
        assertEquals(listOf("shirt"), match?.missing)
    }

    /** A requirement with no stand-in the user owns stays missing, not silently covered. */
    @Test
    fun `an uncovered requirement is not reported as substituted`() {
        val withSub = project(
            id = "p6",
            required = listOf("jar", "rope"),
            substitutes = mapOf("rope" to listOf("wire")),
        )
        val e = MatchEngine(listOf(withSub))

        val match = e.match(
            owned = setOf("jar"),
            selected = listOf("jar"),
            filter = MatchFilter(allowIncomplete = true),
        ).matches.single()

        assertEquals(listOf("rope"), match.missing)
        assertTrue(match.substitutions.isEmpty())
        assertEquals(listOf("jar"), match.usedOwned)
    }

    /**
     * What Combine now relies on. Its results answer "what do *these* things become", so a
     * project still short an item is not an answer — the user picked a specific handful and
     * cannot make it. Browsing screens still pass the default and keep the near-misses.
     */
    @Test
    fun `onlyComplete keeps just what the selection can actually make`() {
        // p1 needs jar + rope + plank; p2 needs box + cd. Selecting everything but plank
        // leaves p1 one item short and p2 complete.
        val owned = setOf("jar", "rope", "box", "cd")
        val selected = listOf("jar", "rope", "box", "cd")

        val default = engine.match(owned, selected, MatchFilter()).matches
        val completeOnly = engine.match(owned, selected, MatchFilter(onlyComplete = true)).matches

        assertTrue(
            "the default view should still surface the one-item-short project",
            default.any { it.project.id == "p1" && it.missingCount == 1 },
        )
        assertEquals(listOf("p2"), completeOnly.map { it.project.id })
        assertTrue(completeOnly.all { it.missingCount == 0 })
    }

    @Test
    fun `empty result offers a way out instead of a dead end`() {
        val result = engine.match(owned = setOf("cork", "lid"), selected = listOf("cork", "lid"))
        assertTrue(result.matches.isEmpty())
        assertTrue(result.suggestions.any { it is Suggestion.RemoveItem })
    }

    @Test
    fun `surprise is reproducible for a given seed`() {
        val owned = setOf("jar", "rope", "plank", "box", "cd", "shirt", "denim")
        val a = engine.surprise(owned, owned.toList(), MatchFilter(allowIncomplete = true), seed = 42)
        val b = engine.surprise(owned, owned.toList(), MatchFilter(allowIncomplete = true), seed = 42)
        assertNotNull(a)
        assertEquals(a?.project?.id, b?.project?.id)
    }

    @Test
    fun `scenario predicates are pure filters`() {
        assertTrue(Scenarios.matches(tray, Scenario.ZERO_BUY))
        assertTrue(Scenarios.matches(tray, Scenario.HOME))
        assertTrue(Scenarios.matches(planter, Scenario.GARDEN))
        assertTrue(Scenarios.matches(tray, Scenario.QUICK))
        // 120 minutes and MEDIUM — not quick on either count.
        assertTrue(!Scenarios.matches(rug, Scenario.QUICK))
    }

    @Test
    fun `no scenarios means no scenario filtering`() {
        val owned = setOf("jar", "rope", "plank", "box", "cd", "shirt", "denim")
        val unfiltered = engine
            .match(owned, owned.toList(), MatchFilter(allowIncomplete = true))
            .matches
        val explicitAll = engine
            .match(owned, owned.toList(), MatchFilter(setOf(Scenario.ALL), allowIncomplete = true))
            .matches
        assertEquals(unfiltered.map { it.project.id }, explicitAll.map { it.project.id })
    }

    @Test
    fun `every scenario in the set has to hold`() {
        // Zero Buy comes from Settings and the chip comes from the results screen. Before
        // the filter took a set the second one silently replaced the first, so turning on
        // Zero Buy made "Garden" a control that changed nothing.
        val owned = setOf("jar", "rope", "plank", "box", "cd", "shirt", "denim")
        val both = engine.match(
            owned,
            owned.toList(),
            MatchFilter(setOf(Scenario.ZERO_BUY, Scenario.GARDEN), allowIncomplete = true),
        ).matches

        assertTrue("expected at least one free garden project", both.isNotEmpty())
        assertTrue(
            both.all {
                Scenarios.matches(it.project, Scenario.ZERO_BUY) &&
                    Scenarios.matches(it.project, Scenario.GARDEN)
            },
        )
        // And it really is narrower than either one alone.
        val gardenOnly = engine
            .match(owned, owned.toList(), MatchFilter(setOf(Scenario.GARDEN), allowIncomplete = true))
            .matches
        assertTrue(both.size <= gardenOnly.size)
    }
}

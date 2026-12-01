package com.dreamedge.usewhatyouhave.data.seed

import com.dreamedge.usewhatyouhave.domain.engine.MatchEngine
import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.Ribbon
import com.dreamedge.usewhatyouhave.domain.model.Scenario
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The unit tests prove the engine is correct against fixtures, and the seed tests prove
 * the content is well formed. Neither catches the case where both are fine but the two
 * together produce nothing useful — a catalogue whose items never combine, say. This
 * runs the real engine over the real shipped content.
 */
class SeedMatchIntegrationTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val assets = File("src/main/assets")

    private val catalogue =
        json.decodeFromString<CatalogueDto>(File(assets, "catalogue.json").readText())
    private val projectsDto =
        json.decodeFromString<ProjectsDto>(File(assets, "projects.json").readText())

    private val materials: Map<String, Material> = catalogue.items.associate { item ->
        item.id to runCatching { Material.valueOf(item.material) }.getOrDefault(Material.MIXED)
    }

    private val projects: List<Project> = projectsDto.projects.map { dto ->
        Project(
            id = dto.id,
            title = dto.title,
            description = dto.description,
            requiredItemIds = dto.required,
            optionalItemIds = dto.optional,
            substitutes = dto.substitutes,
            minutes = dto.minutes,
            difficulty = Difficulty.valueOf(dto.difficulty),
            costMinor = dto.costMinor,
            savedMinor = dto.savedMinor,
            wasteGrams = dto.wasteGrams,
            tags = dto.tags,
            colorIndex = dto.colorIndex,
            stepCount = dto.steps.size,
            tip = dto.tip,
        )
    }

    private val engine = MatchEngine(projects, materialOf = { materials[it] })
    private val everything = catalogue.items.map { it.id }.toSet()

    @Test
    fun `the prototype's own selection still returns the herb planter first`() {
        val selected = listOf("jar", "rope", "plank")
        val result = engine.match(everything, selected)
        assertTrue("no matches for the headline selection", result.matches.isNotEmpty())
        assertEquals("p1", result.matches.first().project.id)
        assertEquals(Ribbon.USES_ALL, result.matches.first().ribbon)
    }

    @Test
    fun `the material gate does not reject any shipped project`() {
        // Every project must survive its own compatibility check, or it is unreachable.
        val reachable = engine.match(everything, everything.toList(), MatchFilter(allowIncomplete = true))
        assertEquals(
            "the material gate makes some projects unreachable",
            projects.size,
            reachable.matches.size,
        )
    }

    @Test
    fun `a modest inventory still produces something to make`() {
        // Ten common things — roughly what someone has after one afternoon of adding.
        val owned = setOf("jar", "bottle", "box", "shirt", "can", "cork", "string", "newspaper", "egg", "shoebox")
        val result = engine.match(owned, owned.toList())
        assertTrue("a ten-item inventory produced nothing", result.matches.isNotEmpty())
        assertTrue(
            "nothing is fully makeable from ten common items",
            result.matches.any { it.ribbon == Ribbon.USES_ALL },
        )
    }

    @Test
    fun `every scenario has something to show`() {
        Scenario.entries.forEach { scenario ->
            val result = engine.match(
                owned = everything,
                selected = everything.toList(),
                filter = MatchFilter(scenarios = setOf(scenario), allowIncomplete = true),
            )
            assertTrue("scenario $scenario is empty", result.matches.isNotEmpty())
        }
    }

    @Test
    fun `surprise returns something for a modest inventory and stays reproducible`() {
        val owned = setOf("jar", "can", "box", "shirt", "cork", "rope")
        val first = engine.surprise(owned, owned.toList(), MatchFilter(allowIncomplete = true), seed = 7)
        val second = engine.surprise(owned, owned.toList(), MatchFilter(allowIncomplete = true), seed = 7)
        assertNotNull("Surprise Me found nothing", first)
        assertEquals(first?.project?.id, second?.project?.id)
    }

    /**
     * The whole point of the catalogue is that anything old in the house leads somewhere.
     * An item no project asks for is a dead end the user cannot see coming: it sits in My
     * Stuff looking usable and contributes nothing to any result, forever.
     */
    @Test
    fun `every catalogue item is asked for by at least one project`() {
        val asked = projectsDto.projects.flatMapTo(mutableSetOf()) { project ->
            project.required + project.optional + project.substitutes.values.flatten()
        }
        val orphans = catalogue.items.map { it.id }.filterNot { it in asked }
        assertEquals("catalogue items no project can use: $orphans", emptyList<String>(), orphans)
    }

    /** Every project must name things that exist, or it can never be completed. */
    @Test
    fun `every project only asks for items the catalogue has`() {
        val unknown = projectsDto.projects.flatMap { project ->
            (project.required + project.optional + project.substitutes.keys +
                project.substitutes.values.flatten())
                .filterNot { it in everything }
                .map { "${project.id} -> $it" }
        }
        assertEquals("projects reference items that do not exist", emptyList<String>(), unknown)
    }

    /**
     * "Whole home" has to mean it. Every room needs enough stock that someone standing in
     * that room can pick two things and get an answer — a room with three items in it is a
     * filter that always comes back empty.
     */
    @Test
    fun `every room has enough items to combine`() {
        val byRoom = catalogue.items.filter { it.room != "ANY" }.groupBy { it.room }
        val expected = setOf("KITCHEN", "LIVING", "BEDROOM", "BATHROOM", "UTILITY", "OUTDOOR")
        assertEquals("a room is missing from the catalogue", expected, byRoom.keys)
        byRoom.forEach { (room, items) ->
            assertTrue("$room has only ${items.size} items", items.size >= 8)
        }
    }

    /**
     * The furniture content update, checked end to end: a chair and a pot are the example
     * the whole thing was built for, and they have to produce something makeable.
     */
    @Test
    fun `a broken chair and a cracked pot make something`() {
        val owned = setOf("kitchen_chair", "flower_pot")
        val result = engine.match(owned, owned.toList())
        assertTrue("a chair and a pot produced nothing", result.matches.isNotEmpty())
        assertTrue(
            "nothing is fully makeable from a chair and a pot",
            result.matches.any { it.ribbon == Ribbon.USES_ALL },
        )
    }

    /** A dustbin is the other example, and it must not be a dead end either. */
    @Test
    fun `a kitchen bin leads somewhere`() {
        val owned = setOf("kitchen_bin", "dustbin_lid")
        val result = engine.match(owned, owned.toList())
        assertTrue("a bin and its lid produced nothing", result.matches.isNotEmpty())
    }

    @Test
    fun `ranking over the full catalogue is stable`() {
        val selected = listOf("jar", "rope", "plank", "can", "cork")
        val first = engine.match(everything, selected, MatchFilter(allowIncomplete = true))
            .matches.map { it.project.id }
        repeat(10) {
            val again = engine.match(everything, selected, MatchFilter(allowIncomplete = true))
                .matches.map { it.project.id }
            assertEquals(first, again)
        }
    }
}

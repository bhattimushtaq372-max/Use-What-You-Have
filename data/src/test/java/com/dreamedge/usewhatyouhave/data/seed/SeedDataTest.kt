package com.dreamedge.usewhatyouhave.data.seed

import com.dreamedge.usewhatyouhave.domain.model.COLOR_RAMP_SIZE
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.ProjectTags
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The bundled JSON is content, not code, so nothing else would catch a typo in it — a
 * project pointing at an item id that does not exist would simply never match, silently.
 * These run on the JVM with no device, so they gate every build.
 */
class SeedDataTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val assets = File("src/main/assets")

    private fun read(name: String): String {
        val file = File(assets, name)
        assertTrue("missing asset: ${file.absolutePath}", file.exists())
        return file.readText()
    }

    private val catalogue by lazy { json.decodeFromString<CatalogueDto>(read("catalogue.json")) }
    private val projects by lazy { json.decodeFromString<ProjectsDto>(read("projects.json")) }
    private val challenges by lazy { json.decodeFromString<ChallengesDto>(read("challenges.json")) }
    private val labelMap by lazy { json.decodeFromString<LabelMapDto>(read("label_map.json")) }

    private val itemIds by lazy { catalogue.items.map { it.id }.toSet() }

    @Test
    fun `catalogue ids are unique`() {
        val duplicates = catalogue.items.groupBy { it.id }.filterValues { it.size > 1 }.keys
        assertEquals("duplicate catalogue ids", emptySet<String>(), duplicates)
    }

    @Test
    fun `catalogue enums and colour indices are valid`() {
        catalogue.items.forEach { item ->
            runCatching { Category.valueOf(item.category) }
                .onFailure { fail("${item.id}: unknown category '${item.category}'") }
            runCatching { Material.valueOf(item.material) }
                .onFailure { fail("${item.id}: unknown material '${item.material}'") }
            assertTrue(
                "${item.id}: colour ${item.colorIndex} outside the accent ramp",
                item.colorIndex in 0 until COLOR_RAMP_SIZE,
            )
            assertTrue("${item.id}: blank name", item.name.isNotBlank())
            assertTrue("${item.id}: blank icon", item.icon.isNotBlank())
        }
    }

    @Test
    fun `project ids are unique`() {
        val duplicates = projects.projects.groupBy { it.id }.filterValues { it.size > 1 }.keys
        assertEquals("duplicate project ids", emptySet<String>(), duplicates)
    }

    @Test
    fun `every project item reference exists in the catalogue`() {
        val unresolved = mutableListOf<String>()
        projects.projects.forEach { project ->
            project.required.filterNot { it in itemIds }
                .forEach { unresolved += "${project.id}.required -> $it" }
            project.optional.filterNot { it in itemIds }
                .forEach { unresolved += "${project.id}.optional -> $it" }
            project.substitutes.forEach { (key, alternates) ->
                if (key !in itemIds) unresolved += "${project.id}.substitutes key -> $key"
                alternates.filterNot { it in itemIds }
                    .forEach { unresolved += "${project.id}.substitutes[$key] -> $it" }
            }
        }
        assertEquals("unresolved item references", emptyList<String>(), unresolved)
    }

    @Test
    fun `every project is well formed`() {
        projects.projects.forEach { project ->
            assertTrue("${project.id}: no required items", project.required.isNotEmpty())
            assertTrue("${project.id}: no steps", project.steps.isNotEmpty())
            assertTrue("${project.id}: minutes must be positive", project.minutes > 0)
            assertTrue(
                "${project.id}: colour ${project.colorIndex} outside the accent ramp",
                project.colorIndex in 0 until COLOR_RAMP_SIZE,
            )
            runCatching { Difficulty.valueOf(project.difficulty) }
                .onFailure { fail("${project.id}: unknown difficulty '${project.difficulty}'") }
            project.steps.forEachIndexed { i, step ->
                assertTrue("${project.id} step $i: blank instruction", step.instruction.isNotBlank())
            }
            // A substitute that is also required makes the substitution meaningless.
            project.substitutes.forEach { (key, alternates) ->
                assertTrue(
                    "${project.id}: substitute key '$key' is not a required item",
                    key in project.required,
                )
                alternates.forEach { alternate ->
                    assertTrue(
                        "${project.id}: '$alternate' substitutes for itself",
                        alternate != key,
                    )
                }
            }
        }
    }

    /** PRD §12: every mapped id must exist in the catalogue, asserted in CI. */
    @Test
    fun `label map round trips to real catalogue ids`() {
        val unresolved = labelMap.labels
            .filterValues { it !in itemIds }
            .map { (label, id) -> "$label -> $id" }
        assertEquals("label map points at unknown items", emptyList<String>(), unresolved)
    }

    @Test
    fun `label map keys are unique when lower-cased`() {
        val duplicates = labelMap.labels.keys
            .groupBy { it.lowercase() }
            .filterValues { it.size > 1 }
            .keys
        assertEquals("case-insensitive duplicate labels", emptySet<String>(), duplicates)
    }

    @Test
    fun `challenges and achievements are well formed`() {
        val challengeDuplicates =
            challenges.challenges.groupBy { it.id }.filterValues { it.size > 1 }.keys
        assertEquals("duplicate challenge ids", emptySet<String>(), challengeDuplicates)

        challenges.challenges.forEach {
            assertTrue("${it.id}: days must be positive", it.days > 0)
            assertTrue("${it.id}: tasks must be positive", it.tasks > 0)
            assertTrue(
                "${it.id}: colour ${it.colorIndex} outside the accent ramp",
                it.colorIndex in 0 until COLOR_RAMP_SIZE,
            )
        }
        challenges.achievements.forEach {
            assertTrue(
                "${it.id}: colour ${it.colorIndex} outside the accent ramp",
                it.colorIndex in 0 until COLOR_RAMP_SIZE,
            )
        }
    }

    /** Guards against a re-seed that silently drops half the catalogue. */
    @Test
    fun `seed content is substantial`() {
        assertTrue("catalogue is suspiciously small", catalogue.items.size >= 120)
        assertTrue("too few projects", projects.projects.size >= 180)
    }

    /** A typo'd tag would silently disappear from every Discover collection. */
    @Test
    fun `every project tag is a known tag`() {
        val unknown = projects.projects
            .flatMap { project -> project.tags.map { project.id to it } }
            .filterNot { (_, tag) -> tag in ProjectTags.ALL }
            .map { (id, tag) -> "$id -> $tag" }
        assertEquals("unknown tags", emptyList<String>(), unknown)
    }

    /**
     * Every catalogue item should be reachable from at least one project — an item that
     * nothing can be made from is dead weight in the Add Item list.
     *
     * Standing in counts. `MatchEngine.score` covers a required item the user lacks with a
     * substitute they have, so an old dress offered as a stand-in for a t-shirt genuinely
     * produces results; it just carries the substitution penalty. Counting only `required`
     * called those items orphans while the app was matching them perfectly well.
     */
    @Test
    fun `every catalogue item is used by at least one project`() {
        val reachable = projects.projects
            .flatMap { it.required + it.substitutes.values.flatten() }
            .toSet()
        val orphans = itemIds - reachable
        assertEquals("catalogue items no project uses", emptySet<String>(), orphans)
    }

    /**
     * A stand-in has to stand in for something the project actually asks for, or it is
     * silently unreachable — the engine only consults `substitutes[required]`.
     */
    @Test
    fun `every substitute key is a required item of its own project`() {
        val stray = projects.projects
            .flatMap { project ->
                project.substitutes.keys
                    .filterNot { it in project.required }
                    .map { "${project.id} -> $it" }
            }
        assertEquals("substitutes keyed on non-required items", emptyList<String>(), stray)
    }

    /** The whole product falls over if nothing qualifies for the headline scenario. */
    @Test
    fun `enough projects qualify for zero buy mode`() {
        val zeroBuy = projects.projects.count { it.costMinor == 0L && it.required.size >= 2 }
        assertTrue("only $zeroBuy projects qualify for Zero Buy", zeroBuy >= 50)
    }

    private fun fail(message: String): Nothing = throw AssertionError(message)
}

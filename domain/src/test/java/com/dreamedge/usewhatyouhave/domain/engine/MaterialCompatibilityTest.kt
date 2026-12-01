package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Project
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialCompatibilityTest {

    private fun project(vararg required: String) = Project(
        id = "p",
        title = "p",
        description = "",
        requiredItemIds = required.toList(),
        minutes = 10,
        difficulty = Difficulty.EASY,
    )

    private val materials = mapOf(
        "jar" to Material.GLASS,
        "cork" to Material.CORK,
        "screw" to Material.METAL,
        "bag" to Material.SOFT_PLASTIC,
        "plank" to Material.WOOD,
        "cable" to Material.MIXED,
    )

    private val lookup: (String) -> Material? = { materials[it] }

    @Test
    fun `the shipped table is empty so nothing real is ever filtered out`() {
        assertTrue(
            "a non-empty default table will silently hide catalogue content",
            MaterialCompatibility.INCOMPATIBLE.isEmpty(),
        )
    }

    @Test
    fun `everything pairs by default`() {
        assertTrue(MaterialCompatibility.pairsWith(Material.CORK, Material.METAL))
        assertTrue(MaterialCompatibility.pairsWith(Material.PAPER, Material.METAL))
        assertTrue(MaterialCompatibility.pairsWith(Material.SOFT_PLASTIC, Material.WOOD))
    }

    @Test
    fun `a declared constraint is honoured and is symmetric`() {
        val table = setOf(Material.GLASS to Material.SOFT_PLASTIC)
        assertFalse(MaterialCompatibility.pairsWith(Material.GLASS, Material.SOFT_PLASTIC, table))
        assertFalse(MaterialCompatibility.pairsWith(Material.SOFT_PLASTIC, Material.GLASS, table))
        assertTrue(MaterialCompatibility.pairsWith(Material.GLASS, Material.WOOD, table))
    }

    @Test
    fun `a project is rejected only when a declared pair actually appears`() {
        val table = setOf(Material.GLASS to Material.SOFT_PLASTIC)
        assertFalse(MaterialCompatibility.isCoherent(project("jar", "bag"), lookup, table))
        assertTrue(MaterialCompatibility.isCoherent(project("jar", "plank"), lookup, table))
    }

    @Test
    fun `MIXED joins anything and a single material is always coherent`() {
        val table = setOf(Material.GLASS to Material.SOFT_PLASTIC)
        assertTrue(MaterialCompatibility.pairsWith(Material.MIXED, Material.SOFT_PLASTIC, table))
        assertTrue(MaterialCompatibility.isCoherent(project("jar"), lookup, table))
        assertTrue(MaterialCompatibility.isCoherent(project("jar", "cable"), lookup, table))
    }

    @Test
    fun `an unresolvable item id is skipped rather than failing the project`() {
        val table = setOf(Material.GLASS to Material.SOFT_PLASTIC)
        assertTrue(MaterialCompatibility.isCoherent(project("jar", "unknown_id"), lookup, table))
    }
}

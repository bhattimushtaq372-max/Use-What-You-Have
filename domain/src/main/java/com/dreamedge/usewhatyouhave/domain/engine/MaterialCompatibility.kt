package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Material.MIXED
import com.dreamedge.usewhatyouhave.domain.model.Project

/**
 * A guard rail against a seeding mistake producing a project that cannot physically be
 * made. It is symmetric — declaring a pair once is enough — and permissive by default:
 * anything not explicitly listed is allowed.
 *
 * **The default table is empty, deliberately.** The first draft of it banned
 * `CORK + METAL`, `PAPER + METAL` and `SOFT_PLASTIC + CORK`, which silently hid eleven
 * perfectly ordinary projects — a screw eye into a cork, a tin can wrapped in paper,
 * elastic bands wound round a cork. Household making has almost no material pairing that
 * is genuinely impossible; the constraint the PRD had in mind (`GLASS + POWER_TOOL_ONLY`)
 * is about *tools*, and the model carries no tool dimension.
 *
 * So the mechanism stays — a future content update can encode a real constraint without a
 * schema change — but it starts empty, and `SeedMatchIntegrationTest` asserts it never
 * rejects anything that ships.
 */
object MaterialCompatibility {

    /** Pairs that cannot be joined. Empty by default; see the class comment. */
    val INCOMPATIBLE: Set<Pair<Material, Material>> = emptySet()

    private fun key(a: Material, b: Material) =
        if (a.ordinal <= b.ordinal) a to b else b to a

    /** True when [a] and [b] can plausibly be joined with household tools. */
    fun pairsWith(
        a: Material,
        b: Material,
        incompatible: Set<Pair<Material, Material>> = INCOMPATIBLE,
    ): Boolean {
        if (a == b || a == MIXED || b == MIXED) return true
        val normalised = incompatible.mapTo(mutableSetOf()) { (x, y) -> key(x, y) }
        return key(a, b) !in normalised
    }

    /**
     * A project is coherent when every pair of materials it asks for can be joined.
     * Projects carry item ids, not materials, so the caller supplies the lookup; an id the
     * lookup cannot resolve is skipped rather than failing the project.
     */
    fun isCoherent(
        project: Project,
        materialOf: (String) -> Material?,
        incompatible: Set<Pair<Material, Material>> = INCOMPATIBLE,
    ): Boolean {
        if (incompatible.isEmpty()) return true
        val materials = project.requiredItemIds.mapNotNull(materialOf).distinct()
        if (materials.size < 2) return true
        for (i in materials.indices) {
            for (j in i + 1 until materials.size) {
                if (!pairsWith(materials[i], materials[j], incompatible)) return false
            }
        }
        return true
    }
}

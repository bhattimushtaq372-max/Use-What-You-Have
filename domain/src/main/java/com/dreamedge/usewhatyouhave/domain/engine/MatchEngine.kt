package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.ItemId
import com.dreamedge.usewhatyouhave.domain.model.Match
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.model.MatchResult
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Project
import com.dreamedge.usewhatyouhave.domain.model.Ribbon
import com.dreamedge.usewhatyouhave.domain.model.Suggestion
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Scores every bundled project against what the user selected and owns.
 *
 * Pure and deterministic: the same input always produces the same output, in the same
 * order. That is a testability requirement, not a preference — a scan that is re-run
 * must not reshuffle its results. The only randomness in the whole engine is the
 * explicitly seeded [surprise].
 */
class MatchEngine(
    private val projects: List<Project>,
    /**
     * Resolves a catalogue id to its material for the compatibility gate. Defaults to
     * "unknown", which makes the gate a no-op — callers that have the catalogue to hand
     * should pass a real lookup.
     */
    private val materialOf: (ItemId) -> Material? = { null },
    /**
     * Resolves a user-created item to the catalogue slug it counts as — see [Item.kindOf].
     * Defaults to "itself", which is correct for catalogue items and means callers without
     * the inventory to hand behave exactly as before.
     */
    private val kindOf: (ItemId) -> ItemId? = { null },
) {

    fun match(
        owned: Set<ItemId>,
        selected: List<ItemId>,
        filter: MatchFilter = MatchFilter(),
    ): MatchResult {
        // Projects only ever name catalogue slugs, so matching happens in catalogue terms:
        // "old dress" is scored as the `shirt` it was created as. The reverse map carries
        // the user's own id back out, so a result still says it uses *their* old dress
        // rather than renaming it to the catalogue's entry.
        val asKind: (ItemId) -> ItemId = { kindOf(it) ?: it }
        val ownedAsKinds = owned.mapTo(HashSet(), asKind)
        val selectedAsKinds = selected.mapTo(LinkedHashSet(), asKind)

        // Only stand-ins go in the reverse map, and the real catalogue item always wins:
        // selecting a jar *and* a user item classified as a jar must still say "Jar".
        val direct = selected.toSet()
        val backToOwn = selected
            .filter { asKind(it) != it && asKind(it) !in direct }
            .associateBy(asKind)

        val scored = projects
            .filter { project -> filter.scenarios.all { Scenarios.matches(project, it) } }
            .filter { passesFilter(it, ownedAsKinds, filter) }
            .filter { MaterialCompatibility.isCoherent(it, materialOf) }
            .map { score(it, ownedAsKinds, selectedAsKinds, backToOwn) }
            .filter { filter.allowIncomplete || it.ribbon != Ribbon.INCOMPLETE }
            .filter { !filter.onlyComplete || it.missingCount == 0 }
            .sortedWith(RANKING)

        val suggestions = if (scored.isEmpty()) suggest(selected, owned) else emptyList()
        return MatchResult(scored, suggestions)
    }

    /**
     * "Shuffle again". Picks from the top [SURPRISE_POOL] matches with a caller-supplied
     * seed, so a test can assert the same seed always reveals the same project.
     */
    fun surprise(
        owned: Set<ItemId>,
        selected: List<ItemId> = owned.toList(),
        filter: MatchFilter = MatchFilter(),
        seed: Int,
    ): Match? {
        val pool = match(owned, selected, filter).matches.take(SURPRISE_POOL)
        if (pool.isEmpty()) return null
        return pool[Random(seed).nextInt(pool.size)]
    }

    // --- scoring -------------------------------------------------------------------

    /**
     * @param owned    the user's stock, already resolved to catalogue slugs
     * @param selected the current pick, likewise resolved
     * @param backToOwn maps a slug back to the user's own item id, so a citation names
     *   "old dress" rather than the `shirt` it was matched as
     */
    private fun score(
        project: Project,
        owned: Set<ItemId>,
        selected: Set<ItemId>,
        backToOwn: Map<ItemId, ItemId> = emptyMap(),
    ): Match {
        val required = project.requiredItemIds
        if (required.isEmpty()) {
            return Match(project, emptyList(), emptyList(), emptyList(), 0.0, Ribbon.INCOMPLETE)
        }

        fun own(id: ItemId): ItemId = backToOwn[id] ?: id

        // Only items the user actually picked may ever be cited.
        val cited = required.filter { it in selected }.map(::own)

        // A required item the user lacks can still be covered by a substitute they have,
        // at a price: every substitution multiplies the score by SUBSTITUTION_PENALTY.
        // The stand-in is kept, not just the fact of standing in, so the UI can name the
        // thing the user will actually pick up.
        val substitutions: Map<ItemId, ItemId> = required.filter { it !in selected }
            .mapNotNull { req ->
                project.substitutes[req].orEmpty()
                    .firstOrNull { it in selected }
                    ?.let { req to own(it) }
            }
            .toMap()
        val substituted = substitutions.keys.toList()
        val missing = required.filter { it !in selected && it !in substitutions }

        val coverage = (cited.size + substituted.size).toDouble() / required.size
        val ownership = required.count { it in owned }.toDouble() / required.size
        val effort = 1.0 - normalise(project.minutes, MIN_MINUTES, MAX_MINUTES)
        val ease = 1.0 - (project.difficulty.ordinal / (Difficulty.entries.size - 1).toDouble())

        val weighted = coverage * W_COVERAGE +
            ownership * W_OWNERSHIP +
            effort * W_EFFORT +
            ease * W_DIFFICULTY

        var penalty = 1.0
        repeat(substituted.size) { penalty *= SUBSTITUTION_PENALTY }

        return Match(
            project = project,
            cited = cited,
            missing = missing,
            substituted = substituted,
            score = weighted * penalty,
            ribbon = ribbonFor(missing.size),
            substitutions = substitutions,
        )
    }

    /** Derived from the counts alone, so the badge can never contradict the checklist. */
    private fun ribbonFor(missingCount: Int): Ribbon = when (missingCount) {
        0 -> Ribbon.USES_ALL
        1 -> Ribbon.NEEDS_ONE_MORE
        else -> Ribbon.INCOMPLETE
    }

    private fun passesFilter(project: Project, owned: Set<ItemId>, filter: MatchFilter): Boolean {
        if (filter.maxMinutes != null && project.minutes > filter.maxMinutes) return false
        if (filter.difficulty != null && project.difficulty != filter.difficulty) return false
        if (filter.onlyOwned && !project.requiredItemIds.all { it in owned }) return false
        return true
    }

    // --- empty result --------------------------------------------------------------

    /**
     * An empty result is a first-class state. Point at the item carrying the least
     * marginal coverage: dropping it is the cheapest way back to a real answer.
     */
    private fun suggest(selected: List<ItemId>, owned: Set<ItemId>): List<Suggestion> {
        if (selected.size < 2) return listOf(Suggestion.None)

        val weakest = selected.minByOrNull { candidate ->
            projects.count { candidate in it.requiredItemIds }
        } ?: return listOf(Suggestion.None)

        val alternatives = owned
            .asSequence()
            .filter { it !in selected }
            .sortedByDescending { candidate -> projects.count { candidate in it.requiredItemIds } }
            .take(SWAP_SUGGESTIONS)
            .toList()

        return buildList {
            add(Suggestion.RemoveItem(weakest))
            if (alternatives.isNotEmpty()) add(Suggestion.SwapItem(weakest, alternatives))
        }
    }

    private fun normalise(value: Int, from: Int, to: Int): Double {
        if (to <= from) return 0.0
        val clamped = min(max(value, from), to)
        return (clamped - from).toDouble() / (to - from)
    }

    private companion object {
        const val W_COVERAGE = 0.55
        const val W_OWNERSHIP = 0.25
        const val W_EFFORT = 0.10
        const val W_DIFFICULTY = 0.10

        const val SUBSTITUTION_PENALTY = 0.85
        const val MIN_MINUTES = 5
        const val MAX_MINUTES = 180
        const val SURPRISE_POOL = 12
        const val SWAP_SUGGESTIONS = 3

        /**
         * Score first, then fewest missing, then quickest, then id. The final id tiebreak
         * is what makes the order total — without it two equally scored projects could
         * swap places between runs.
         */
        val RANKING: Comparator<Match> = compareByDescending<Match> { it.score }
            .thenBy { it.missingCount }
            .thenBy { it.project.minutes }
            .thenBy { it.project.id }
    }
}

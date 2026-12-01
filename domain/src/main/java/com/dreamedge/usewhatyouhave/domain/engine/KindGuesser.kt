package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.Item
import com.dreamedge.usewhatyouhave.domain.model.ItemId

/**
 * Works out what a typed-in item counts as, from its name alone.
 *
 * Adding something by name used to produce an inert row. Every bundled project asks for
 * catalogue slugs, so a `usr_<uuid>` id appears in no requirement list — "Old table" and
 * "Old chair" could be combined all day and the engine had nothing to say, and Combine
 * dead-ended on "First, what are these?". The kind picker in the Add sheet was optional and
 * easy to walk past, which meant the common path produced items that could never match.
 *
 * The catalogue already contains `side_table`, `kitchen_chair`, `wooden_stool` and so on, so
 * for most household things the answer is sitting right there under a slightly different
 * name. This finds it.
 *
 * Deliberately conservative: it only answers when every meaningful word the user typed also
 * appears in the candidate's name. "Old table" resolves against "Old side table"; "Zorblat"
 * resolves against nothing and the user still gets asked. A wrong kind would silently make
 * an item behave like something it is not, which is worse than being asked one question.
 *
 * Pure and Android-free, so the whole guess is unit-testable without a database.
 */
object KindGuesser {

    /**
     * Words that describe the *condition* or *ownership* of a thing rather than the thing.
     *
     * Both sides need this. Users type "old table"; the catalogue itself says "Old side
     * table", "Wobbly coffee table", "Sagging bookshelf". Without stripping these, a perfect
     * match would score no better than a wrong one.
     */
    private val QUALIFIERS = setOf(
        "old", "older", "used", "unused", "spare", "extra", "another", "second",
        "broken", "cracked", "chipped", "bent", "worn", "torn", "frayed", "faded",
        "sagging", "wobbly", "dead", "loose", "leaky", "rusty", "stained", "empty",
        "my", "our", "a", "an", "the", "some", "this", "that", "of", "and", "with", "from",
    )

    /**
     * Everyday words for a *class* of thing, mapped to the catalogue member that best
     * stands for it.
     *
     * People do not write inventory labels. Asked what they have, they type "old clothes",
     * "old furniture", "old utensils" — words the catalogue has no entry for, because a
     * catalogue lists jars and t-shirts, not categories. Matching on words alone left every
     * one of those unclassified and therefore unusable.
     *
     * Each target is chosen for what it can be *made into*, not for tidiness: clothes
     * behave like a t-shirt (cut into strips or panels), furniture like a side table
     * (flat timber to unscrew), crockery like a steel plate.
     */
    private val ALIASES = mapOf(
        "clothes" to "shirt",
        "clothing" to "shirt",
        "garment" to "shirt",
        "garments" to "shirt",
        "outfit" to "shirt",
        "furniture" to "side_table",
        "utensils" to "cutlery",
        "utensil" to "cutlery",
        "crockery" to "steel_plate",
        "dishes" to "steel_plate",
        "linen" to "bedsheet",
        "bedding" to "bedsheet",
        "curtains" to "curtain",
        "newspapers" to "newspaper",
        "cardboard" to "crate_wood",
        "tins" to "can",
        "jars" to "jar",
        "bottles" to "bottle",
    )

    /**
     * The catalogue id [typedName] should count as, or null when nothing is a confident fit.
     *
     * @param catalogue every catalogue item, not just what is owned — the user is naming
     *   something they have just acquired, which by definition is not in their stuff yet.
     */
    fun guess(typedName: String, catalogue: List<Item>): ItemId? {
        val typed = contentTokens(typedName)
        if (typed.isEmpty()) return null

        // A class word beats a name match: someone who writes "old clothes" means the whole
        // pile, and the alias says what a pile of clothes behaves like. Checked against the
        // real catalogue so a removed id degrades to "ask the user", never to a broken link.
        typed.firstNotNullOfOrNull { word -> ALIASES[word] }
            ?.let { aliased -> catalogue.firstOrNull { it.id == aliased } }
            ?.let { return it.id }

        return catalogue
            .asSequence()
            .mapNotNull { item ->
                val candidate = contentTokens(item.name)
                // Every word the user typed has to be accounted for. Sharing *some* words is
                // how "Plastic bottle" ends up standing in for "plastic stool".
                val covered = typed.all { word -> candidate.any { matches(it, word) } }
                if (covered && candidate.isNotEmpty()) item to candidate.size else null
            }
            // Fewest surplus words wins, so a plain "table" prefers the most generic table
            // on offer rather than the first one in the file. Then shortest name, then id —
            // the last two only to make the answer stable, never arbitrary between runs.
            .sortedWith(
                compareBy(
                    { (_, size) -> size },
                    { (item, _) -> item.name.length },
                    { (item, _) -> item.id },
                )
            )
            .firstOrNull()
            ?.first
            ?.id
    }

    /** Lowercased words with the qualifiers removed. */
    private fun contentTokens(name: String): List<String> = name
        .lowercase()
        .split(*SEPARATORS)
        .filter { it.isNotBlank() && it !in QUALIFIERS }

    /**
     * Word equality that forgives a plural. Users type "old chairs" and the catalogue says
     * "Old kitchen chair"; refusing that match would fail on nothing but an "s".
     */
    private fun matches(a: String, b: String): Boolean =
        a == b || a == b + "s" || b == a + "s" || a == b + "es" || b == a + "es"

    private val SEPARATORS = charArrayOf(' ', '-', '_', ',', '.', '/', '(', ')', '\'')
}

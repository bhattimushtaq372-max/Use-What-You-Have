package com.dreamedge.usewhatyouhave.domain.model

/**
 * What the ribbon on a result card says. Derived from counts only — never from the
 * score — so the badge can never disagree with the checklist underneath it.
 */
enum class Ribbon {
    /** Every required item is in the selection. */
    USES_ALL,

    /** Exactly one required item is missing. */
    NEEDS_ONE_MORE,

    /** Two or more missing. Filtered out of Combine unless [MatchFilter.allowIncomplete]. */
    INCOMPLETE,
}

/**
 * One ranked result. [cited] is the only set a recommendation may ever name: it is
 * `required ∩ selected`, so the UI and any generated search query can never mention
 * something the user does not have.
 */
data class Match(
    val project: Project,
    val cited: List<ItemId>,
    val missing: List<ItemId>,
    val substituted: List<ItemId>,
    val score: Double,
    val ribbon: Ribbon,
    /**
     * Required id → the selected item standing in for it. [substituted] names the
     * requirement, which the user by definition does *not* have; this names what they will
     * actually reach for.
     */
    val substitutions: Map<ItemId, ItemId> = emptyMap(),
) {
    val missingCount: Int get() = missing.size

    /**
     * Every one of the user's own things this project consumes — cited items plus the
     * stand-ins. Listing only [cited] made a fully-covered project whose coverage came from
     * substitutes render as "uses all your items" above an empty list.
     */
    val usedOwned: List<ItemId> get() = cited + substitutions.values
}

/**
 * What the engine offers when a mix yields nothing, so the empty state is never a dead end.
 */
sealed interface Suggestion {
    /** Drop this item — it contributes the least coverage — and try again. */
    data class RemoveItem(val itemId: ItemId) : Suggestion

    /** Swap [itemId] for one of [alternatives]. */
    data class SwapItem(val itemId: ItemId, val alternatives: List<ItemId>) : Suggestion

    /** Nothing useful to say; the UI falls back to "Surprise Me". */
    data object None : Suggestion
}

/** Result of a combine run: ranked matches plus, when empty, what to try next. */
data class MatchResult(
    val matches: List<Match>,
    val suggestions: List<Suggestion> = emptyList(),
)

/**
 * The Combine and What If scenario filters. Every one is a pure predicate over a
 * [Project] — no repository access, no clock, no randomness.
 */
enum class Scenario {
    /** No filter. */
    ALL,

    /** Costs nothing and genuinely combines things. */
    ZERO_BUY,

    /** Under ₹300. */
    LOW_BUDGET,

    /** Half an hour or less, and easy. */
    QUICK,

    /** Storage and organising. */
    HOME,

    /** Garden, or built from the usual garden containers. */
    GARDEN,
}

data class MatchFilter(
    /**
     * Every scenario here must hold. A set rather than one value because two of them come
     * from different places and both are real: Zero Buy is a switch in Settings that stays
     * on across screens, while the chip above the results is a choice about this list. With
     * a single slot one silently cancelled the other, so turning Zero Buy on made the
     * "Garden" chip do nothing.
     *
     * Empty means unfiltered.
     */
    val scenarios: Set<Scenario> = emptySet(),
    val maxMinutes: Int? = null,
    val difficulty: Difficulty? = null,
    /** "No extra items" — only projects whose every required item is selected. */
    val onlyComplete: Boolean = false,
    /**
     * Combine hides projects missing two or more items. Discover and What If set this
     * true so browsing still shows things you cannot make yet.
     */
    val allowIncomplete: Boolean = false,
    /** Discover's "only things I own" switch. */
    val onlyOwned: Boolean = false,
)

package com.dreamedge.usewhatyouhave.domain.model

/** Catalogue slug (`"jar"`) for seeded items, or `"usr_<uuid>"` for user-created ones. */
typealias ItemId = String

/** Seeded project slug, e.g. `"p1"`. */
typealias ProjectId = String

/**
 * Coarse grouping shown as filter chips. The design collapses GLASS and PLASTIC into a
 * single "Containers" chip — see [CategoryFilter] — so this stays the storage-level truth.
 */
enum class Category {
    GLASS,
    PLASTIC,
    PAPER_CARD,
    FABRIC,
    WOOD,
    MISC,
}

/**
 * What the thing is actually made of. Drives the compatibility gate in the match engine,
 * which is a finer question than [Category]: a cork and a wooden plank are both "soft
 * enough to pierce", but only one of them belongs to WOOD.
 */
enum class Material {
    GLASS,
    RIGID_PLASTIC,
    SOFT_PLASTIC,
    PAPER,
    CARDBOARD,
    TEXTILE,
    DENIM,
    WOOD,
    CORK,
    METAL,
    ROPE,
    MIXED,
}

/**
 * Where in the home the thing normally lives.
 *
 * [Category] answers "what is it made of", which is what the match engine needs. This
 * answers "where would I go to find one", which is what a person needs: someone looking at
 * a broken kitchen chair thinks "kitchen", not "wood". Both are true of the same item and
 * neither substitutes for the other.
 *
 * ANY is the honest answer for things that live everywhere — string, elastic bands, a
 * cardboard box — rather than filing them under a room they only sometimes belong to.
 */
enum class Room {
    KITCHEN,
    LIVING,
    BEDROOM,
    BATHROOM,
    UTILITY,
    OUTDOOR,
    ANY,
}

/** Where an item came from. Seeded items are CATALOGUE; the rest the user made or scanned. */
enum class ItemSource {
    CATALOGUE,
    MANUAL,
    SCAN,
}

/** Ordinal order matters — the match engine scores `1 - (ordinal / 2)`. */
enum class Difficulty {
    EASY,
    MEDIUM,
    HARD,
}

/**
 * The six-colour accent ramp. The same index always maps to the same colour app-wide:
 * item tiles, project cards, avatars and chart segments all read from it.
 */
const val COLOR_RAMP_SIZE = 6

/** A thing the user owns. */
data class Item(
    val id: ItemId,
    val name: String,
    val category: Category,
    val material: Material,
    val colorIndex: Int,
    val iconKey: String,
    val quantity: Int,
    val photoUri: String? = null,
    val source: ItemSource = ItemSource.CATALOGUE,
    /** Which part of the home to go looking in — see [Room]. */
    val room: Room = Room.ANY,
    /**
     * For something the user named themselves: the catalogue slug it counts as.
     *
     * Every one of the 180 bundled projects asks for catalogue slugs, so an item with a
     * `usr_<uuid>` id appears in no project's requirements and can never be matched. Left
     * at null, "old dress" is inventory the engine cannot use; pointed at `shirt`, it makes
     * every t-shirt project. The item keeps its own name and photo either way — this only
     * tells the engine what to count it as.
     *
     * Always null for catalogue items: they are already the thing.
     */
    val kindOf: ItemId? = null,
    /**
     * Whether [kindOf] is the app's own guess rather than the user's answer.
     *
     * The two are not equally revisable. A guess is the best we could do from a name against
     * whatever the catalogue held that day, and a later content update may simply know
     * better — "old shoes" resolved to `shoe_rack` until a `shoes` entry existed. An answer
     * the user gave is a fact about their thing, and no update is entitled to overwrite it.
     *
     * Without this flag the two were indistinguishable, so the seeder could only ever fill
     * blanks: every early wrong guess was frozen in place for good.
     */
    val kindAuto: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    init {
        require(colorIndex in 0 until COLOR_RAMP_SIZE) {
            "colorIndex $colorIndex is outside the accent ramp"
        }
    }
}

/** One instruction in a project's guide. */
data class Step(
    val projectId: ProjectId,
    val index: Int,
    val instruction: String,
    val detail: String = "",
    val tip: String? = null,
)

/**
 * A seeded, read-only make. Money is stored in minor units (paise) so no rounding
 * error accumulates; [com.dreamedge.usewhatyouhave.domain.format.UnitFormatter] renders it.
 */
data class Project(
    val id: ProjectId,
    val title: String,
    val description: String,
    val requiredItemIds: List<ItemId>,
    val optionalItemIds: List<ItemId> = emptyList(),
    /** itemId -> alternates that can stand in for it. */
    val substitutes: Map<ItemId, List<ItemId>> = emptyMap(),
    val minutes: Int,
    val difficulty: Difficulty,
    /** 0 means Free. */
    val costMinor: Long = 0L,
    val savedMinor: Long = 0L,
    val wasteGrams: Int = 0,
    val tags: List<String> = emptyList(),
    val colorIndex: Int = 0,
    val stepCount: Int = 0,
    val tip: String? = null,
)

/**
 * Tag values used by the scenario predicates and the Discover collections.
 *
 * There is deliberately no "popular" tag. With no analytics and no backend there is
 * nothing to make a hand-authored popularity claim true, so Discover's "Popular
 * projects" collection is derived at runtime — ranked by how much of it the user already
 * owns — rather than baked into the seed data.
 */
object ProjectTags {
    const val STORAGE = "storage"
    const val ORGANISE = "organise"
    const val GARDEN = "garden"
    const val KIDS = "kids"
    const val GIFT = "gift"
    const val LIGHTING = "lighting"
    const val ZERO_BUY = "zero_buy"
    const val QUICK = "quick"
    const val REPAIR = "repair"

    /** Every tag that may legitimately appear in `projects.json`. */
    val ALL = setOf(STORAGE, ORGANISE, GARDEN, KIDS, GIFT, LIGHTING, ZERO_BUY, QUICK, REPAIR)
}

package com.dreamedge.usewhatyouhave.data.seed

import android.content.Context
import androidx.room.withTransaction
import com.dreamedge.usewhatyouhave.data.db.AchievementEntity
import com.dreamedge.usewhatyouhave.data.db.ChallengeEntity
import com.dreamedge.usewhatyouhave.data.db.ItemEntity
import com.dreamedge.usewhatyouhave.data.db.ProjectEntity
import com.dreamedge.usewhatyouhave.data.db.StepEntity
import com.dreamedge.usewhatyouhave.data.db.UwyhDatabase
import com.dreamedge.usewhatyouhave.data.repository.toModel
import com.dreamedge.usewhatyouhave.domain.engine.KindGuesser
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.ItemSource
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Room
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Imports the bundled catalogue on first run, and again whenever [SEED_VERSION] is
 * bumped by a content update.
 *
 * Two guarantees matter here:
 *
 * 1. **Re-seeding never touches what the user owns.** Projects, steps and the catalogue
 *    rows are replaced wholesale, but an item's `quantity`, `photoUri` and `source` are
 *    carried across from the existing row. Someone who owns four jars still owns four
 *    jars after an update that renames the jar.
 * 2. **It is all one transaction.** A kill mid-import leaves the previous seed intact
 *    rather than half a catalogue.
 */
internal class CatalogueSeeder(
    private val context: Context,
    private val db: UwyhDatabase,
    private val preferences: PreferencesRepository,
) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun seedIfNeeded(force: Boolean = false) = withContext(Dispatchers.IO) {
        if (!force && preferences.seedVersion() >= SEED_VERSION) return@withContext
        seed()
        preferences.setSeedVersion(SEED_VERSION)
    }

    private suspend fun seed() {
        val catalogue = json.decodeFromString<CatalogueDto>(asset(CATALOGUE))
        val projects = json.decodeFromString<ProjectsDto>(asset(PROJECTS))
        val challenges = json.decodeFromString<ChallengesDto>(asset(CHALLENGES))

        val now = System.currentTimeMillis()

        db.withTransaction {
            // Preserve ownership across a re-seed.
            val existing = db.itemDao().allItems().associateBy { it.id }

            db.itemDao().upsertAll(
                catalogue.items.map { dto ->
                    val prior = existing[dto.id]
                    ItemEntity(
                        id = dto.id,
                        name = dto.name,
                        category = enumOrDefault(dto.category, Category.MISC),
                        material = enumOrDefault(dto.material, Material.MIXED),
                        colorIndex = dto.colorIndex,
                        iconKey = dto.icon,
                        quantity = prior?.quantity ?: 0,
                        photoUri = prior?.photoUri,
                        source = prior?.source ?: ItemSource.CATALOGUE,
                        // Carried across for the same reason as quantity and photo: it is
                        // the user's answer, not the catalogue's. Always null on a seeded
                        // row, but the row may have been reclassified by hand.
                        kindOf = prior?.kindOf,
                        kindAuto = prior?.kindAuto ?: false,
                        room = enumOrDefault(dto.room, Room.ANY),
                        createdAt = prior?.createdAt ?: now,
                        updatedAt = prior?.updatedAt ?: now,
                    )
                }
            )

            db.projectDao().deleteAll()
            db.stepDao().deleteAll()

            db.projectDao().insertAll(
                projects.projects.map { dto ->
                    ProjectEntity(
                        id = dto.id,
                        title = dto.title,
                        description = dto.description,
                        requiredItemIds = dto.required,
                        optionalItemIds = dto.optional,
                        substitutes = dto.substitutes,
                        minutes = dto.minutes,
                        difficulty = enumOrDefault(dto.difficulty, Difficulty.EASY),
                        costMinor = dto.costMinor,
                        savedMinor = dto.savedMinor,
                        wasteGrams = dto.wasteGrams,
                        tags = dto.tags,
                        colorIndex = dto.colorIndex,
                        stepCount = dto.steps.size,
                        tip = dto.tip,
                    )
                }
            )

            db.stepDao().insertAll(
                projects.projects.flatMap { project ->
                    project.steps.mapIndexed { index, step ->
                        StepEntity(
                            projectId = project.id,
                            index = index,
                            instruction = step.instruction,
                            detail = step.detail,
                            tip = step.tip,
                        )
                    }
                }
            )

            // Challenges and achievements are inserted only if absent — re-seeding must
            // not wipe a streak the user is halfway through.
            db.challengeDao().insertAllIfAbsent(
                challenges.challenges.map { dto ->
                    ChallengeEntity(
                        id = dto.id,
                        title = dto.title,
                        description = dto.description,
                        days = dto.days,
                        taskCount = dto.tasks,
                        colorIndex = dto.colorIndex,
                        iconKey = dto.icon,
                        joinedAt = null,
                        daysDone = emptySet(),
                    )
                }
            )
            db.achievementDao().insertAllIfAbsent(
                challenges.achievements.map { dto ->
                    AchievementEntity(
                        id = dto.id,
                        title = dto.title,
                        iconKey = dto.icon,
                        colorIndex = dto.colorIndex,
                        unlockedAt = null,
                    )
                }
            )

            backfillKinds()
        }
    }

    /**
     * Works out what already-added items count as, for rows created before the app started
     * doing this at the point of adding.
     *
     * Anything named by hand or by the scanner without a kind is inert — no bundled project
     * asks for a `usr_` id — so Combine could only ever answer "First, what are these?".
     * Items added from now on are resolved by [KindGuesser] as they are created; these ones
     * predate that and would otherwise stay dead until the user classified each by hand.
     *
     * Two kinds of row are in scope: those with no kind at all, and those the app guessed
     * for itself (`kindAuto`). A kind the *user* picked is never touched — that distinction
     * is the whole reason the flag exists. A name the guesser is not confident about is left
     * alone for them to answer, which is the right outcome when the catalogue genuinely has
     * no equivalent.
     *
     * It runs on every re-seed rather than once, and that is the point: a content update
     * that adds a garment finally gives the "Old dress" someone typed months ago something
     * to be, and the update that adds `shoes` corrects the "old shoes" that had to settle
     * for `shoe_rack` — neither costing the user a second trip through the picker.
     */
    private suspend fun backfillKinds() {
        val all = db.itemDao().allItems()
        val catalogue = all
            .filter { it.source == ItemSource.CATALOGUE }
            .map { it.toModel() }
        if (catalogue.isEmpty()) return

        val byId = catalogue.associateBy { it.id }
        all.asSequence()
            // Blanks, and the app's own earlier guesses. Never a kind the user chose:
            // `kindAuto` is false for those, and this is the line that keeps their answer
            // theirs. Re-guessing our own work is the whole point — "old shoes" resolved to
            // `shoe_rack` until a `shoes` entry existed, and only a revisable guess can be
            // put right by the update that adds it.
            .filter { it.source != ItemSource.CATALOGUE && (it.kindOf == null || it.kindAuto) }
            .mapNotNull { row ->
                val kind = KindGuesser.guess(row.name, catalogue)?.let { byId[it] }
                when {
                    kind == null -> null
                    // Nothing to write, and writing anyway would bump updatedAt and reorder
                    // "Recently added" for every user on every content update.
                    kind.id == row.kindOf -> null
                    else -> row.copy(
                        // Category, material and icon follow the kind for the same reason
                        // they do on a fresh add: the engine gates combinations on
                        // material, so a classified row left at MIXED would still fail
                        // the coherence check and stay just as dead.
                        category = kind.category,
                        material = kind.material,
                        iconKey = kind.iconKey,
                        kindOf = kind.id,
                        kindAuto = true,
                    )
                }
            }
            .toList()
            .forEach { db.itemDao().upsertAll(listOf(it)) }
    }

    /** Loaded once and cached by [com.dreamedge.usewhatyouhave.data.scan.DetectionMapper]. */
    suspend fun loadLabelMap(): Map<String, String> = withContext(Dispatchers.IO) {
        json.decodeFromString<LabelMapDto>(asset(LABEL_MAP)).labels
            .mapKeys { it.key.lowercase() }
    }

    private fun asset(name: String): String =
        context.assets.open(name).bufferedReader().use { it.readText() }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(default)

    companion object {
        /**
         * Bump when the bundled JSON changes so installed apps re-seed.
         *
         * 2: the whole-home content update — 70 furniture and fitting items across every
         * room, 72 projects that use them, and a `room` on every catalogue entry.
         */
        const val SEED_VERSION = 7

        const val CATALOGUE = "catalogue.json"
        const val PROJECTS = "projects.json"
        const val CHALLENGES = "challenges.json"
        const val LABEL_MAP = "label_map.json"
    }
}

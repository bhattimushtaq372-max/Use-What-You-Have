package com.dreamedge.usewhatyouhave.data.export

import android.content.Context
import androidx.room.withTransaction
import com.dreamedge.usewhatyouhave.data.db.AchievementEntity
import com.dreamedge.usewhatyouhave.data.db.ChallengeEntity
import com.dreamedge.usewhatyouhave.data.db.CreationEntity
import com.dreamedge.usewhatyouhave.data.db.CreationState
import com.dreamedge.usewhatyouhave.data.db.FavoriteEntity
import com.dreamedge.usewhatyouhave.data.db.ImpactEventEntity
import com.dreamedge.usewhatyouhave.data.db.ImpactType
import com.dreamedge.usewhatyouhave.data.db.ItemEntity
import com.dreamedge.usewhatyouhave.data.db.ScanEntity
import com.dreamedge.usewhatyouhave.data.db.UwyhDatabase
import com.dreamedge.usewhatyouhave.data.prefs.UwyhPreferences
import com.dreamedge.usewhatyouhave.data.prefs.UwyhPreferences.Defaults
import com.dreamedge.usewhatyouhave.data.prefs.UwyhPreferences.Keys
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.ItemSource
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Room
import com.dreamedge.usewhatyouhave.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes everything the app knows about the user into one file they can keep, read or
 * take elsewhere, and reads it back again.
 *
 * The export lands in `cacheDir/exports/` — the only directory the FileProvider exposes —
 * and is shared with an explicit `ACTION_SEND` chooser. Nothing is uploaded; the app has
 * no INTERNET permission, so the receiving app is entirely the user's choice.
 *
 * When there are scan photos the output is a `.zip` containing the JSON plus the images;
 * with no photos it is a plain `.json`, because handing someone a zip containing one file
 * is a small unkindness.
 */
class MyDataExporter internal constructor(
    private val context: Context,
    private val db: UwyhDatabase,
    private val prefs: UwyhPreferences,
) {

    /**
     * Stamped into the file so a future importer can tell which build wrote it. Read from
     * the package rather than a BuildConfig, because `:data` is a library and its own
     * BuildConfig carries the library's version, not the app's.
     */
    private val appVersion: String by lazy {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: UNKNOWN_VERSION
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** @return the file to share, or null if the export could not be written. */
    suspend fun export(): File? = withContext(Dispatchers.IO) {
        runCatching {
            val bundle = buildBundle()
            val dir = File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }

            // Old exports are stale copies of personal data; do not leave them lying about.
            dir.listFiles()?.forEach { it.delete() }

            val stamp = FILE_STAMP.format(Date(bundle.exportedAt))
            val jsonText = json.encodeToString(bundle)

            val photos = collectPhotos(bundle)
            if (photos.isEmpty()) {
                File(dir, "$BASE_NAME-$stamp.json").apply { writeText(jsonText) }
            } else {
                File(dir, "$BASE_NAME-$stamp.zip").apply {
                    ZipOutputStream(FileOutputStream(this)).use { zip ->
                        zip.putNextEntry(ZipEntry(JSON_ENTRY))
                        zip.write(jsonText.toByteArray())
                        zip.closeEntry()
                        photos.forEach { photo ->
                            zip.putNextEntry(ZipEntry("$PHOTO_DIR/${photo.name}"))
                            photo.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
            }
        }.getOrNull()
    }

    /**
     * Reads an export back in.
     *
     * Deliberately additive rather than destructive: it restores what the file contains
     * without wiping what is already there, and it only re-links items and projects whose
     * ids still exist in the bundled catalogue. An import can therefore never leave the
     * database referencing something that is not installed.
     *
     * @return the number of records restored, or null if the file could not be read.
     */
    suspend fun import(file: File): ImportResult? = withContext(Dispatchers.IO) {
        runCatching {
            val text = if (file.extension.equals("zip", ignoreCase = true)) {
                java.util.zip.ZipFile(file).use { zip ->
                    val entry = zip.getEntry(JSON_ENTRY)
                        ?: zip.entries().asSequence().firstOrNull { it.name.endsWith(".json") }
                        ?: return@runCatching null
                    zip.getInputStream(entry).bufferedReader().readText()
                }
            } else {
                file.readText()
            } ?: return@runCatching null

            val bundle = json.decodeFromString<ExportBundle>(text)
            restore(bundle)
        }.getOrNull()
    }

    // --- building ------------------------------------------------------------------

    private suspend fun buildBundle(): ExportBundle {
        val preferences = prefs.data.first()

        return ExportBundle(
            appVersion = appVersion,
            exportedAt = System.currentTimeMillis(),
            settings = ExportSettings(
                language = preferences[Keys.LANGUAGE_CODE] ?: Defaults.LANGUAGE_CODE,
                theme = (preferences[Keys.THEME_MODE]?.let { night ->
                    ThemeMode.entries.firstOrNull { it.nightMode == night }
                } ?: Defaults.THEME_MODE).name,
                currency = preferences[Keys.CURRENCY] ?: Defaults.CURRENCY,
                units = preferences[Keys.UNITS] ?: Defaults.UNITS,
                displayName = preferences[Keys.DISPLAY_NAME] ?: Defaults.DISPLAY_NAME,
                reminderEnabled = preferences[Keys.REMINDER_ENABLED] ?: false,
                reminderMinuteOfDay = preferences[Keys.REMINDER_MINUTE_OF_DAY]
                    ?: Defaults.REMINDER_MINUTE_OF_DAY,
                zeroBuyEnabled = preferences[Keys.ZERO_BUY_ENABLED] ?: false,
                makerSince = preferences[Keys.MAKER_SINCE] ?: 0L,
            ),
            // Only what the user actually owns or made — a row at quantity 0 is just
            // catalogue, and every copy of the app already has it.
            items = db.itemDao().allItems()
                .filter { it.quantity > 0 || it.source != ItemSource.CATALOGUE }
                .map { it.toExport() },
            creations = db.creationDao().observeByState(CreationState.IN_PROGRESS).first()
                .plus(db.creationDao().observeByState(CreationState.DONE).first())
                .map { it.toExport() },
            favorites = db.favoriteDao().observeAll().first().map { it.toExport() },
            challenges = db.challengeDao().observeAll().first()
                .filter { it.joinedAt != null || it.daysDone.isNotEmpty() }
                .map { it.toExport() },
            achievements = db.achievementDao().observeAll().first()
                .filter { it.unlockedAt != null }
                .map { it.toExport() },
            impactEvents = db.impactDao().observeAll().first().map { it.toExport() },
            scans = db.scanDao().observeAll().first().map { it.toExport() },
        )
    }

    private fun collectPhotos(bundle: ExportBundle): List<File> {
        val names = (bundle.items.mapNotNull { it.photo } + bundle.scans.mapNotNull { it.photo })
            .distinct()
        if (names.isEmpty()) return emptyList()
        val scansDir = File(context.filesDir, PHOTO_DIR)
        return names.mapNotNull { name -> File(scansDir, name).takeIf { it.exists() } }
    }

    // --- restoring -----------------------------------------------------------------

    private suspend fun restore(bundle: ExportBundle): ImportResult {
        var items = 0
        var creations = 0
        var favorites = 0
        var challenges = 0
        var achievements = 0
        var impact = 0
        var scans = 0

        db.withTransaction {
            val knownItemIds = db.itemDao().allItems().associateBy { it.id }
            val knownProjectIds = db.projectDao().all().map { it.id }.toSet()
            val knownChallengeIds = db.challengeDao().observeAll().first().associateBy { it.id }

            bundle.items.forEach { exported ->
                val existing = knownItemIds[exported.id]
                if (existing != null) {
                    db.itemDao().upsert(
                        existing.copy(
                            quantity = exported.quantity,
                            photoUri = exported.photo,
                            updatedAt = exported.updatedAt,
                        )
                    )
                } else {
                    // A user-created or scanned item: it never existed in the catalogue,
                    // so recreate it wholesale.
                    db.itemDao().upsert(exported.toEntity())
                }
                items++
            }

            bundle.creations
                .filter { it.projectId in knownProjectIds }
                .forEach { db.creationDao().upsert(it.toEntity()); creations++ }

            bundle.favorites
                .filter { it.projectId in knownProjectIds }
                .forEach { db.favoriteDao().add(FavoriteEntity(it.projectId, it.addedAt)); favorites++ }

            bundle.challenges.forEach { exported ->
                val existing = knownChallengeIds[exported.id] ?: return@forEach
                db.challengeDao().upsert(
                    existing.copy(
                        joinedAt = exported.joinedAt,
                        daysDone = exported.daysDone.toSet(),
                    )
                )
                challenges++
            }

            bundle.achievements.forEach { exported ->
                exported.unlockedAt?.let {
                    db.achievementDao().unlock(exported.id, it)
                    achievements++
                }
            }

            bundle.impactEvents.forEach { db.impactDao().insert(it.toEntity()); impact++ }
            bundle.scans.forEach { db.scanDao().insert(it.toEntity()); scans++ }
        }

        return ImportResult(items, creations, favorites, challenges, achievements, impact, scans)
    }

    companion object {
        const val EXPORT_DIR = "exports"
        const val PHOTO_DIR = "scans"
        const val JSON_ENTRY = "use-what-you-have.json"
        private const val BASE_NAME = "use-what-you-have"
        private const val UNKNOWN_VERSION = "unknown"
        private val FILE_STAMP = SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US)
    }
}

/** What an import actually restored, so the UI can say something specific. */
data class ImportResult(
    val items: Int,
    val creations: Int,
    val favorites: Int,
    val challenges: Int,
    val achievements: Int,
    val impactEvents: Int,
    val scans: Int,
) {
    val total: Int
        get() = items + creations + favorites + challenges + achievements + impactEvents + scans
}

// --- mapping ------------------------------------------------------------------------

private fun ItemEntity.toExport() = ExportItem(
    id = id,
    name = name,
    category = category.name,
    material = material.name,
    quantity = quantity,
    source = source.name,
    colorIndex = colorIndex,
    iconKey = iconKey,
    photo = photoUri?.substringAfterLast('/'),
    kindOf = kindOf,
    room = room.name,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun ExportItem.toEntity() = ItemEntity(
    id = id,
    name = name,
    category = runCatching { Category.valueOf(category) }.getOrDefault(Category.MISC),
    material = runCatching { Material.valueOf(material) }.getOrDefault(Material.MIXED),
    colorIndex = colorIndex.coerceIn(0, 5),
    iconKey = iconKey,
    quantity = quantity,
    photoUri = photo,
    source = runCatching { ItemSource.valueOf(source) }.getOrDefault(ItemSource.MANUAL),
    kindOf = kindOf,
    room = runCatching { Room.valueOf(room) }.getOrDefault(Room.ANY),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun CreationEntity.toExport() = ExportCreation(
    id = id,
    projectId = projectId,
    state = state.name,
    stepsDone = stepsDone.sorted(),
    startedAt = startedAt,
    completedAt = completedAt,
)

private fun ExportCreation.toEntity() = CreationEntity(
    id = id,
    projectId = projectId,
    state = runCatching { CreationState.valueOf(state) }.getOrDefault(CreationState.IN_PROGRESS),
    stepsDone = stepsDone.toSet(),
    startedAt = startedAt,
    completedAt = completedAt,
)

private fun FavoriteEntity.toExport() = ExportFavorite(projectId, addedAt)

private fun ChallengeEntity.toExport() = ExportChallenge(id, joinedAt, daysDone.sorted())

private fun AchievementEntity.toExport() = ExportAchievement(id, unlockedAt)

private fun ImpactEventEntity.toExport() = ExportImpactEvent(
    type = type.name,
    itemId = itemId,
    projectId = projectId,
    savedMinor = savedMinor,
    wasteGrams = wasteGrams,
    at = at,
)

private fun ExportImpactEvent.toEntity() = ImpactEventEntity(
    type = runCatching { ImpactType.valueOf(type) }.getOrDefault(ImpactType.ITEMS_ADDED),
    itemId = itemId,
    projectId = projectId,
    savedMinor = savedMinor,
    wasteGrams = wasteGrams,
    at = at,
)

private fun ScanEntity.toExport() = ExportScan(
    id = id,
    createdAt = createdAt,
    photo = photoUri?.substringAfterLast('/'),
    detectedJson = detectedJson,
)

private fun ExportScan.toEntity() = ScanEntity(
    id = id,
    createdAt = createdAt,
    photoUri = photo,
    detectedJson = detectedJson,
)

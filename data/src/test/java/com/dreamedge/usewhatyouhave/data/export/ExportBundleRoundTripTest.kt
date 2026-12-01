package com.dreamedge.usewhatyouhave.data.export

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * CODE PRD §13: "Export produces a file that re-imports cleanly."
 *
 * The database half of that needs a device, but the part most likely to break silently is
 * the serialisation contract — a renamed field would produce a file that looks fine and
 * imports as empty. These run on the JVM so every build checks it.
 */
class ExportBundleRoundTripTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun sample() = ExportBundle(
        appVersion = "1.0",
        exportedAt = 1_755_000_000_000,
        settings = ExportSettings(
            language = "en",
            theme = "DARK",
            currency = "INR",
            units = "METRIC",
            displayName = "Maker",
            reminderEnabled = true,
            reminderMinuteOfDay = 1080,
            zeroBuyEnabled = false,
            makerSince = 1_750_000_000_000,
        ),
        items = listOf(
            ExportItem(
                id = "jar", name = "Glass jar", category = "GLASS", material = "GLASS",
                quantity = 4, source = "CATALOGUE", colorIndex = 3, iconKey = "jar",
                photo = null, createdAt = 1, updatedAt = 2,
            ),
            ExportItem(
                id = "usr_abc", name = "Biscuit tin", category = "MISC", material = "METAL",
                quantity = 1, source = "SCAN", colorIndex = 2, iconKey = "can",
                photo = "scan_1.jpg", createdAt = 3, updatedAt = 4,
            ),
        ),
        creations = listOf(
            ExportCreation("c1", "p1", "IN_PROGRESS", listOf(0, 1, 2), 10, null),
            ExportCreation("c2", "p3", "DONE", listOf(0, 1, 2, 3, 4, 5, 6, 7), 20, 30),
        ),
        favorites = listOf(ExportFavorite("p7", 40)),
        challenges = listOf(ExportChallenge("c_cardboard_week", 50, listOf(1, 2, 3))),
        achievements = listOf(ExportAchievement("a_first_make", 60)),
        impactEvents = listOf(
            ExportImpactEvent("PROJECT_COMPLETED", null, "p1", 118_000, 900, 70),
        ),
        scans = listOf(ExportScan("s1", 80, "scan_1.jpg", "[]")),
    )

    @Test
    fun `a bundle survives encode and decode unchanged`() {
        val original = sample()
        val restored = json.decodeFromString<ExportBundle>(json.encodeToString(original))
        assertEquals(original, restored)
    }

    @Test
    fun `every collection survives with the same size`() {
        val original = sample()
        val restored = json.decodeFromString<ExportBundle>(json.encodeToString(original))
        assertEquals(original.items.size, restored.items.size)
        assertEquals(original.creations.size, restored.creations.size)
        assertEquals(original.favorites.size, restored.favorites.size)
        assertEquals(original.challenges.size, restored.challenges.size)
        assertEquals(original.achievements.size, restored.achievements.size)
        assertEquals(original.impactEvents.size, restored.impactEvents.size)
        assertEquals(original.scans.size, restored.scans.size)
    }

    @Test
    fun `an empty export is still valid and re-imports as empty`() {
        val empty = sample().copy(
            items = emptyList(),
            creations = emptyList(),
            favorites = emptyList(),
            challenges = emptyList(),
            achievements = emptyList(),
            impactEvents = emptyList(),
            scans = emptyList(),
        )
        val restored = json.decodeFromString<ExportBundle>(json.encodeToString(empty))
        assertEquals(empty, restored)
        assertTrue(restored.items.isEmpty())
    }

    /** A future build adding a field must not make today's file unreadable. */
    @Test
    fun `unknown fields are ignored rather than failing the import`() {
        val encoded = json.encodeToString(sample())
        val withExtra = encoded.replaceFirst(
            "\"format_version\": 1",
            "\"format_version\": 1,\n  \"something_new\": \"from a later build\"",
        )
        val restored = json.decodeFromString<ExportBundle>(withExtra)
        assertEquals(sample(), restored)
    }

    @Test
    fun `nullable fields round-trip as null rather than disappearing`() {
        val original = sample().copy(
            creations = listOf(ExportCreation("c1", "p1", "IN_PROGRESS", emptyList(), 1, null)),
            challenges = listOf(ExportChallenge("c1", null, emptyList())),
            achievements = listOf(ExportAchievement("a1", null)),
            scans = listOf(ExportScan("s1", 1, null, "[]")),
        )
        val restored = json.decodeFromString<ExportBundle>(json.encodeToString(original))
        assertNull(restored.creations.single().completedAt)
        assertNull(restored.challenges.single().joinedAt)
        assertNull(restored.achievements.single().unlockedAt)
        assertNull(restored.scans.single().photo)
    }

    @Test
    fun `the file is human-readable and says where it came from`() {
        val encoded = json.encodeToString(sample())
        assertTrue("should be pretty-printed", encoded.contains("\n  "))
        assertTrue("should name the app", encoded.contains("Use What You Have"))
        assertTrue(
            "should state that nothing was uploaded",
            encoded.contains("never uploaded"),
        )
        assertTrue("should carry a format version", encoded.contains("format_version"))
    }

    /** Absolute paths are meaningless on another device, and leak the sandbox layout. */
    @Test
    fun `photos are referenced by filename only`() {
        val encoded = json.encodeToString(sample())
        assertTrue(encoded.contains("scan_1.jpg"))
        assertTrue("no absolute paths in the export", !encoded.contains("/data/"))
        assertTrue("no content uris in the export", !encoded.contains("content://"))
    }

    @Test
    fun `the format version is pinned so a reader can branch on it`() {
        assertEquals(1, ExportBundle.FORMAT_VERSION)
        assertNotNull(json.decodeFromString<ExportBundle>(json.encodeToString(sample())).formatVersion)
    }
}

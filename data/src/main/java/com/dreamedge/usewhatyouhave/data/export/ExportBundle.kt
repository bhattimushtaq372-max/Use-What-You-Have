package com.dreamedge.usewhatyouhave.data.export

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The on-disk shape of "Export my data".
 *
 * Deliberately a plain, readable JSON document rather than a database dump — someone
 * should be able to open it in a text editor and understand what the app knows about
 * them. That is the whole point of the feature.
 *
 * Only user-authored state is exported. The bundled catalogue and the 180 projects are
 * not: they ship inside every copy of the app, so including them would bloat the file
 * with something the user never created. Items are exported by id with their quantity,
 * and the importer re-links them.
 */
@Serializable
internal data class ExportBundle(
    @SerialName("format_version") val formatVersion: Int = FORMAT_VERSION,
    @SerialName("app_version") val appVersion: String,
    @SerialName("exported_at") val exportedAt: Long,
    val note: String = NOTE,
    val settings: ExportSettings,
    val items: List<ExportItem>,
    val creations: List<ExportCreation>,
    val favorites: List<ExportFavorite>,
    val challenges: List<ExportChallenge>,
    val achievements: List<ExportAchievement>,
    @SerialName("impact_events") val impactEvents: List<ExportImpactEvent>,
    val scans: List<ExportScan>,
) {
    companion object {
        const val FORMAT_VERSION = 1
        const val NOTE =
            "Exported from Use What You Have. This file was created on your device and " +
                "was never uploaded anywhere. Photos, if any, sit alongside this file in " +
                "the same archive and are referenced by filename."
    }
}

@Serializable
internal data class ExportSettings(
    val language: String,
    val theme: String,
    val currency: String,
    val units: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("reminder_enabled") val reminderEnabled: Boolean,
    @SerialName("reminder_minute_of_day") val reminderMinuteOfDay: Int,
    @SerialName("zero_buy_enabled") val zeroBuyEnabled: Boolean,
    @SerialName("maker_since") val makerSince: Long,
)

@Serializable
internal data class ExportItem(
    val id: String,
    val name: String,
    val category: String,
    val material: String,
    val quantity: Int,
    val source: String,
    @SerialName("color_index") val colorIndex: Int,
    @SerialName("icon_key") val iconKey: String,
    /** Filename only, never an absolute path — the path is meaningless off-device. */
    val photo: String? = null,
    /** Catalogue slug this user-named item counts as. Defaulted, so v1 bundles still read. */
    @SerialName("kind_of") val kindOf: String? = null,
    /** Which part of the home it lives in. Defaulted for the same reason. */
    val room: String = "ANY",
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
)

@Serializable
internal data class ExportCreation(
    val id: String,
    @SerialName("project_id") val projectId: String,
    val state: String,
    @SerialName("steps_done") val stepsDone: List<Int>,
    @SerialName("started_at") val startedAt: Long,
    @SerialName("completed_at") val completedAt: Long? = null,
)

@Serializable
internal data class ExportFavorite(
    @SerialName("project_id") val projectId: String,
    @SerialName("added_at") val addedAt: Long,
)

@Serializable
internal data class ExportChallenge(
    val id: String,
    @SerialName("joined_at") val joinedAt: Long? = null,
    @SerialName("days_done") val daysDone: List<Int>,
)

@Serializable
internal data class ExportAchievement(
    val id: String,
    @SerialName("unlocked_at") val unlockedAt: Long? = null,
)

@Serializable
internal data class ExportImpactEvent(
    val type: String,
    @SerialName("item_id") val itemId: String? = null,
    @SerialName("project_id") val projectId: String? = null,
    @SerialName("saved_minor") val savedMinor: Long,
    @SerialName("waste_grams") val wasteGrams: Int,
    val at: Long,
)

@Serializable
internal data class ExportScan(
    val id: String,
    @SerialName("created_at") val createdAt: Long,
    val photo: String? = null,
    @SerialName("detected_json") val detectedJson: String,
)

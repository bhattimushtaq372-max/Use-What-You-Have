package com.dreamedge.usewhatyouhave.data.seed

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire shapes for the bundled JSON in `data/src/main/assets`. Kept separate from the
 * entities so the on-disk format can gain a field without touching the schema, and so a
 * seeding typo shows up as a parse error rather than a corrupt row.
 */

@Serializable
internal data class CatalogueDto(
    val version: Int,
    val items: List<CatalogueItemDto>,
)

@Serializable
internal data class CatalogueItemDto(
    val id: String,
    val name: String,
    val category: String,
    val material: String,
    @SerialName("color") val colorIndex: Int,
    /** Vector key in `res/drawable`, without the `ic_item_` prefix. */
    val icon: String,
    /**
     * Where in the home it lives, as a [com.dreamedge.usewhatyouhave.domain.model.Room]
     * name. Defaulted so a catalogue file written before rooms existed still parses.
     */
    val room: String = "ANY",
)

@Serializable
internal data class ProjectsDto(
    val version: Int,
    val projects: List<ProjectDto>,
)

@Serializable
internal data class ProjectDto(
    val id: String,
    val title: String,
    val description: String,
    val required: List<String>,
    val optional: List<String> = emptyList(),
    val substitutes: Map<String, List<String>> = emptyMap(),
    val minutes: Int,
    val difficulty: String,
    /** Minor units (paise). Absent means free. */
    val costMinor: Long = 0,
    val savedMinor: Long = 0,
    val wasteGrams: Int = 0,
    val tags: List<String> = emptyList(),
    @SerialName("color") val colorIndex: Int = 0,
    val tip: String? = null,
    val steps: List<StepDto>,
)

@Serializable
internal data class StepDto(
    val instruction: String,
    val detail: String = "",
    val tip: String? = null,
)

@Serializable
internal data class ChallengesDto(
    val version: Int,
    val challenges: List<ChallengeDto>,
    val achievements: List<AchievementDto> = emptyList(),
)

@Serializable
internal data class ChallengeDto(
    val id: String,
    val title: String,
    val description: String,
    val days: Int,
    val tasks: Int,
    @SerialName("color") val colorIndex: Int,
    val icon: String,
)

@Serializable
internal data class AchievementDto(
    val id: String,
    val title: String,
    val icon: String,
    @SerialName("color") val colorIndex: Int,
)

/**
 * ML Kit emits free-text labels; the app needs catalogue ids. Many-to-one, so
 * "Bottle", "Plastic bottle" and "Water bottle" all land on `bottle`.
 */
@Serializable
internal data class LabelMapDto(
    val version: Int,
    /** label (lower-cased) -> catalogue item id. */
    val labels: Map<String, String>,
)

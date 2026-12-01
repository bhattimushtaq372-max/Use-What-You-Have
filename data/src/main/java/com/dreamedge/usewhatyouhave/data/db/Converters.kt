package com.dreamedge.usewhatyouhave.data.db

import androidx.room.TypeConverter
import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.Difficulty
import com.dreamedge.usewhatyouhave.domain.model.ItemSource
import com.dreamedge.usewhatyouhave.domain.model.Material
import com.dreamedge.usewhatyouhave.domain.model.Room
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

/**
 * Enums are stored by **name**, never by ordinal — reordering an enum must not silently
 * repoint every existing row. Collections go through JSON rather than a comma list so an
 * item id containing a comma can never corrupt a column.
 */
internal class Converters {

    private val json = Json { ignoreUnknownKeys = true }

    // --- enums ---------------------------------------------------------------------

    @TypeConverter fun categoryToString(value: Category): String = value.name

    @TypeConverter fun stringToCategory(value: String): Category =
        CATEGORIES[value] ?: Category.MISC

    @TypeConverter fun materialToString(value: Material): String = value.name

    @TypeConverter fun stringToMaterial(value: String): Material =
        MATERIALS[value] ?: Material.MIXED

    @TypeConverter fun sourceToString(value: ItemSource): String = value.name

    @TypeConverter fun stringToSource(value: String): ItemSource =
        SOURCES[value] ?: ItemSource.MANUAL

    @TypeConverter fun roomToString(value: Room): String = value.name

    @TypeConverter fun stringToRoom(value: String): Room = ROOMS[value] ?: Room.ANY

    @TypeConverter fun difficultyToString(value: Difficulty): String = value.name

    @TypeConverter fun stringToDifficulty(value: String): Difficulty =
        DIFFICULTIES[value] ?: Difficulty.EASY

    @TypeConverter fun creationStateToString(value: CreationState): String = value.name

    @TypeConverter fun stringToCreationState(value: String): CreationState =
        CREATION_STATES[value] ?: CreationState.IN_PROGRESS

    @TypeConverter fun impactTypeToString(value: ImpactType): String = value.name

    @TypeConverter fun stringToImpactType(value: String): ImpactType =
        IMPACT_TYPES[value] ?: ImpactType.ITEMS_ADDED

    // --- collections ---------------------------------------------------------------

    @TypeConverter fun stringListToJson(value: List<String>): String =
        json.encodeToString(STRING_LIST, value)

    @TypeConverter fun jsonToStringList(value: String): List<String> =
        runCatching { json.decodeFromString(STRING_LIST, value) }.getOrDefault(emptyList())

    @TypeConverter fun intSetToJson(value: Set<Int>): String =
        json.encodeToString(INT_LIST, value.sorted())

    @TypeConverter fun jsonToIntSet(value: String): Set<Int> =
        runCatching { json.decodeFromString(INT_LIST, value).toSet() }.getOrDefault(emptySet())

    @TypeConverter fun substitutesToJson(value: Map<String, List<String>>): String =
        json.encodeToString(SUBSTITUTES, value)

    @TypeConverter fun jsonToSubstitutes(value: String): Map<String, List<String>> =
        runCatching { json.decodeFromString(SUBSTITUTES, value) }.getOrDefault(emptyMap())

    /**
     * Built once for the process, not once per row.
     *
     * These run inside Room's generated mapping loop, so anything allocated here is
     * allocated per row: reading the 180-project catalogue used to construct four
     * serializers per row, and every item row used to pay a `runCatching` frame plus a
     * reflection-backed `Enum.valueOf` three times over. A name→constant map is a plain
     * hash lookup that cannot throw, so the fallbacks below stay exactly as forgiving as
     * the `getOrDefault` they replace — an unknown name still lands on the default rather
     * than taking the read down.
     */
    private companion object {
        val CATEGORIES = Category.entries.associateBy { it.name }
        val MATERIALS = Material.entries.associateBy { it.name }
        val SOURCES = ItemSource.entries.associateBy { it.name }
        val ROOMS = Room.entries.associateBy { it.name }
        val DIFFICULTIES = Difficulty.entries.associateBy { it.name }
        val CREATION_STATES = CreationState.entries.associateBy { it.name }
        val IMPACT_TYPES = ImpactType.entries.associateBy { it.name }

        val STRING_LIST = ListSerializer(String.serializer())
        val INT_LIST = ListSerializer(Int.serializer())
        val SUBSTITUTES = MapSerializer(String.serializer(), ListSerializer(String.serializer()))
    }
}

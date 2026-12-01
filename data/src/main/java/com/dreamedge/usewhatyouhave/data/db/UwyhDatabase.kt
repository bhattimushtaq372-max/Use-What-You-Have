package com.dreamedge.usewhatyouhave.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * The single source of truth. `exportSchema = true` and the generated JSON is committed
 * to `data/schemas/`, so every future version pair has a schema to migrate from and a
 * migration test to prove it.
 */
@Database(
    entities = [
        ItemEntity::class,
        ItemFts::class,
        ProjectEntity::class,
        ProjectFts::class,
        StepEntity::class,
        CreationEntity::class,
        FavoriteEntity::class,
        ChallengeEntity::class,
        AchievementEntity::class,
        ScanEntity::class,
        ImpactEventEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class UwyhDatabase : RoomDatabase() {

    abstract fun itemDao(): ItemDao
    abstract fun projectDao(): ProjectDao
    abstract fun stepDao(): StepDao
    abstract fun creationDao(): CreationDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun achievementDao(): AchievementDao
    abstract fun scanDao(): ScanDao
    abstract fun impactDao(): ImpactDao

    companion object {
        const val NAME = "uwyh.db"

        /**
         * v1 → v2: `items.kindOf`, which lets an item the user named themselves ("old
         * dress") declare the catalogue slug it counts as, so the match engine can use it.
         *
         * Nullable with no default, so every existing row simply gets NULL and behaves
         * exactly as it did before. `items_fts` is untouched — it indexes name only.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE items ADD COLUMN kindOf TEXT")
            }
        }

        /**
         * v2 → v3: `items.room`, so the catalogue can be browsed the way a person
         * actually looks for something — by where in the home it lives — rather than only
         * by what it is made of.
         *
         * NOT NULL with a default of ANY, which is what an unclassified row honestly is:
         * "could be anywhere". The re-seed that follows fills in the real room for every
         * catalogue item; a row the user created keeps ANY until they say otherwise.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE items ADD COLUMN room TEXT NOT NULL DEFAULT 'ANY'"
                )
                connection.execSQL("CREATE INDEX IF NOT EXISTS index_items_room ON items (room)")
            }
        }

        /**
         * v3 → v4: `items.kindAuto`, telling the app's own guess apart from the user's
         * answer.
         *
         * Defaults to 0, so every kind that already exists is treated as the user's. That
         * is deliberately the conservative reading: some of those really were guesses and
         * will stay slightly wrong until someone corrects them, but the alternative —
         * defaulting to 1 — would hand the seeder permission to overwrite answers people
         * actually gave. A wrong guess is a nuisance; a silently rewritten answer is a
         * betrayal of the one piece of data the user typed.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "ALTER TABLE items ADD COLUMN kindAuto INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun build(context: Context): UwyhDatabase =
            Room.databaseBuilder(context.applicationContext, UwyhDatabase::class.java, NAME)
                // No fallbackToDestructiveMigration: losing a user's inventory on an
                // upgrade is not an acceptable failure mode. Every version bump ships a
                // real Migration.
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}

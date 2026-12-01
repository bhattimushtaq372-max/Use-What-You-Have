package com.dreamedge.usewhatyouhave.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The database ships no `fallbackToDestructiveMigration`, so an upgrade that gets its
 * migration wrong crashes on launch and takes the user's inventory with it. Every version
 * pair is proved here against the committed schema JSON before it ships.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        UwyhDatabase::class.java,
    )

    /**
     * v2 adds `items.kindOf`. A row written by v1 must survive with its quantity and photo
     * intact and the new column simply NULL — an item nobody classified behaves exactly as
     * it did before.
     */
    @Test
    fun migrate1To2_keepsExistingItemsAndDefaultsKindOfToNull() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO items
                    (id, name, category, material, colorIndex, iconKey, quantity,
                     photoUri, source, createdAt, updatedAt)
                VALUES
                    ('jar', 'Glass jar', 'GLASS', 'GLASS', 0, 'jar', 3,
                     '/data/photo.jpg', 'CATALOGUE', 100, 100)
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(TEST_DB, 2, true, UwyhDatabase.MIGRATION_1_2).use { db ->
            db.query("SELECT quantity, photoUri, kindOf FROM items WHERE id = 'jar'").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals(3, c.getInt(0))
                assertEquals("/data/photo.jpg", c.getString(1))
                assertNull(c.getString(2))
            }
        }
    }

    /** A user item classified after the upgrade round-trips through the new column. */
    @Test
    fun migrate1To2_acceptsAKindOnAUserItem() {
        helper.createDatabase(TEST_DB, 1).close()

        helper.runMigrationsAndValidate(TEST_DB, 2, true, UwyhDatabase.MIGRATION_1_2).use { db ->
            db.execSQL(
                """
                INSERT INTO items
                    (id, name, category, material, colorIndex, iconKey, quantity,
                     photoUri, source, kindOf, createdAt, updatedAt)
                VALUES
                    ('usr_1', 'Old dress', 'FABRIC', 'TEXTILE', 2, 'shirt', 1,
                     NULL, 'MANUAL', 'shirt', 200, 200)
                """.trimIndent()
            )
            db.query("SELECT kindOf FROM items WHERE id = 'usr_1'").use { c ->
                c.moveToFirst()
                assertEquals("shirt", c.getString(0))
            }
        }
    }

    /**
     * v3 adds `items.room`. A row written by v1 must come all the way through both
     * migrations intact, with the new column defaulting to ANY — "could be anywhere",
     * which is the honest answer until the re-seed fills in the real room.
     */
    @Test
    fun migrate1To3_keepsExistingItemsAndDefaultsRoomToAny() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO items
                    (id, name, category, material, colorIndex, iconKey, quantity,
                     photoUri, source, createdAt, updatedAt)
                VALUES
                    ('jar', 'Glass jar', 'GLASS', 'GLASS', 0, 'jar', 3,
                     '/data/photo.jpg', 'CATALOGUE', 100, 100)
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            3,
            true,
            UwyhDatabase.MIGRATION_1_2,
            UwyhDatabase.MIGRATION_2_3,
        ).use { db ->
            db.query("SELECT quantity, photoUri, kindOf, room FROM items WHERE id = 'jar'").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals(3, c.getInt(0))
                assertEquals("/data/photo.jpg", c.getString(1))
                assertNull(c.getString(2))
                assertEquals("ANY", c.getString(3))
            }
        }
    }

    /** A row inserted at v3 keeps whichever room it was given. */
    @Test
    fun migrate2To3_storesTheRoomItWasGiven() {
        helper.createDatabase(TEST_DB, 2).close()

        helper.runMigrationsAndValidate(TEST_DB, 3, true, UwyhDatabase.MIGRATION_2_3).use { db ->
            db.execSQL(
                """
                INSERT INTO items
                    (id, name, category, material, colorIndex, iconKey, quantity,
                     photoUri, source, kindOf, room, createdAt, updatedAt)
                VALUES
                    ('kitchen_chair', 'Old kitchen chair', 'WOOD', 'WOOD', 4, 'chair', 1,
                     NULL, 'CATALOGUE', NULL, 'KITCHEN', 200, 200)
                """.trimIndent()
            )
            db.query("SELECT room FROM items WHERE id = 'kitchen_chair'").use { c ->
                c.moveToFirst()
                assertEquals("KITCHEN", c.getString(0))
            }
        }
    }

    /**
     * v4 adds `items.kindAuto`. Every row that already had a kind must come through with
     * the flag at 0 — read as "the user chose this" — because the seeder is allowed to
     * revise its own guesses and must never touch an answer somebody gave. Defaulting the
     * other way would let one content update quietly rewrite the whole inventory.
     */
    @Test
    fun migrate1To4_treatsEveryExistingKindAsTheUsersOwn() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO items
                    (id, name, category, material, colorIndex, iconKey, quantity,
                     photoUri, source, createdAt, updatedAt)
                VALUES
                    ('usr_1', 'Old shoes', 'MISC', 'METAL', 2, 'clip', 1,
                     NULL, 'MANUAL', 100, 100)
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            4,
            true,
            UwyhDatabase.MIGRATION_1_2,
            UwyhDatabase.MIGRATION_2_3,
            UwyhDatabase.MIGRATION_3_4,
        ).use { db ->
            db.query("SELECT quantity, room, kindAuto FROM items WHERE id = 'usr_1'").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals(1, c.getInt(0))
                assertEquals("ANY", c.getString(1))
                assertEquals(0, c.getInt(2))
            }
        }
    }

    /** A row inserted at v4 keeps the flag it was given, both ways round. */
    @Test
    fun migrate3To4_storesTheFlagItWasGiven() {
        helper.createDatabase(TEST_DB, 3).close()

        helper.runMigrationsAndValidate(TEST_DB, 4, true, UwyhDatabase.MIGRATION_3_4).use { db ->
            db.execSQL(
                """
                INSERT INTO items
                    (id, name, category, material, colorIndex, iconKey, quantity,
                     photoUri, source, kindOf, kindAuto, room, createdAt, updatedAt)
                VALUES
                    ('usr_guessed', 'Old shoes', 'MISC', 'TEXTILE', 1, 'shoebox', 1,
                     NULL, 'MANUAL', 'shoes', 1, 'BEDROOM', 200, 200),
                    ('usr_chosen', 'Old dress', 'FABRIC', 'TEXTILE', 4, 'shirt', 1,
                     NULL, 'MANUAL', 'dress', 0, 'BEDROOM', 200, 200)
                """.trimIndent()
            )
            db.query("SELECT id, kindAuto FROM items ORDER BY id").use { c ->
                assertEquals(2, c.count)
                c.moveToFirst()
                assertEquals("usr_chosen", c.getString(0))
                assertEquals(0, c.getInt(1))
                c.moveToNext()
                assertEquals("usr_guessed", c.getString(0))
                assertEquals(1, c.getInt(1))
            }
        }
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}

package contexpo.croppedia.app.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the real SQL migrations against the exported schemas (`app/schemas`). */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        CropPediaDatabase::class.java,
    )

    private fun insertVarietyV1(db: androidx.sqlite.db.SupportSQLiteDatabase, id: Int, name: String) {
        db.execSQL(
            "INSERT INTO varieties (id, name, sowingMonths, transplantMonths, harvestMonths, createdAt, updatedAt) " +
                "VALUES ($id, '$name', '3,4', '', '', 0, 0)",
        )
    }

    @Test
    fun migrate1To2_fillsNormalizedNamesKeepsDataAndAddsUniqueIndex() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            insertVarietyV1(db, 1, "Pomodoro Cuore di Bué")
            insertVarietyV1(db, 2, "Basilico")
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 2, true, Migrations.MIGRATION_1_2)

        migrated.query("SELECT id, name, nameNormalized, sowingMonths FROM varieties ORDER BY id").use { cursor ->
            assertEquals(2, cursor.count)
            cursor.moveToFirst()
            assertEquals("Pomodoro Cuore di Bué", cursor.getString(1))
            assertEquals("pomodoro cuore di bue", cursor.getString(2))
            assertEquals("3,4", cursor.getString(3))
            cursor.moveToNext()
            assertEquals("basilico", cursor.getString(2))
        }

        assertThrows(SQLiteConstraintException::class.java) {
            migrated.execSQL(
                "INSERT INTO varieties (name, nameNormalized, sowingMonths, transplantMonths, harvestMonths, createdAt, updatedAt) " +
                    "VALUES ('BASILICO', 'basilico', '', '', '', 0, 0)",
            )
        }
    }

    @Test
    fun migrate1To2_withCollidingNamesKeepsBothVarieties() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            insertVarietyV1(db, 1, "Basilico")
            insertVarietyV1(db, 2, "basilico")
        }

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 2, true, Migrations.MIGRATION_1_2)

        migrated.query("SELECT nameNormalized FROM varieties ORDER BY id").use { cursor ->
            assertEquals(2, cursor.count)
            cursor.moveToFirst()
            assertEquals("basilico", cursor.getString(0))
            cursor.moveToNext()
            assertEquals("basilico#2", cursor.getString(0))
        }
    }

    private companion object {
        const val TEST_DB = "migration-test"
    }
}

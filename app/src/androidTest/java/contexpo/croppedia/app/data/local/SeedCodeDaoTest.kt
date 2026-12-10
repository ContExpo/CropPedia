package contexpo.croppedia.app.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.Variety
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SeedCodeDaoTest : DatabaseTestBase() {

    private val seedCodeDao get() = db.seedCodeDao()
    private val varietyDao get() = db.varietyDao()

    @Test
    fun getByCode_isCaseInsensitive() = runTest {
        seedCodeDao.insert(SeedCode(code = "P3", label = "Pomodoro S. Marzano"))

        assertEquals("P3", seedCodeDao.getByCode("p3")?.code)
        assertEquals("P3", seedCodeDao.getByCode("P3")?.code)
        assertNull(seedCodeDao.getByCode("P4"))
    }

    @Test
    fun insert_rejectsSameCodeInDifferentCase() = runTest {
        seedCodeDao.insert(SeedCode(code = "P3", label = "Pomodoro"))

        val result = runCatching { seedCodeDao.insert(SeedCode(code = "p3", label = "Duplicato")) }

        assertTrue(
            "Expected SQLiteConstraintException but was ${result.exceptionOrNull()}",
            result.exceptionOrNull() is SQLiteConstraintException,
        )
        assertEquals(1, seedCodeDao.getAll().size)
    }

    @Test
    fun search_matchesCodePrefixAndLabelSubstring() = runTest {
        seedCodeDao.insert(SeedCode(code = "P3", label = "Pomodoro S. Marzano"))
        seedCodeDao.insert(SeedCode(code = "B1", label = "Basilico genovese"))

        assertEquals(listOf("P3"), seedCodeDao.search("p").first().map { it.code })
        assertEquals(listOf("B1"), seedCodeDao.search("genovese").first().map { it.code })
    }

    @Test
    fun deletingVariety_setsVarietyIdToNull_andKeepsTheCode() = runTest {
        val varietyId = varietyDao.insert(Variety(name = "Pomodoro S. Marzano"))
        seedCodeDao.insert(SeedCode(code = "P3", varietyId = varietyId, label = "Pomodoro S. Marzano"))

        varietyDao.delete(varietyDao.getById(varietyId)!!)

        val code = seedCodeDao.getByCode("P3")
        assertNotNull(code)
        assertNull(code!!.varietyId)
        assertEquals("Pomodoro S. Marzano", code.label)
    }

    @Test
    fun multipleCodes_canPointToTheSameVariety() = runTest {
        val varietyId = varietyDao.insert(Variety(name = "Pomodoro Cuore di Bue"))
        seedCodeDao.insert(SeedCode(code = "P1", varietyId = varietyId, label = "Cuore di Bue 2025"))
        seedCodeDao.insert(SeedCode(code = "P2", varietyId = varietyId, label = "Cuore di Bue 2026"))

        val codes = seedCodeDao.observeByVariety(varietyId).first().map { it.code }

        assertEquals(listOf("P1", "P2"), codes)
    }

    @Test
    fun insert_withUnknownVarietyId_violatesForeignKey() = runTest {
        val result = runCatching {
            seedCodeDao.insert(SeedCode(code = "X1", varietyId = 999L, label = "Orfano"))
        }

        assertTrue(result.exceptionOrNull() is SQLiteConstraintException)
    }
}

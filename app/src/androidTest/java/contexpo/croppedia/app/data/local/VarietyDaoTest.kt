package contexpo.croppedia.app.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import contexpo.croppedia.app.data.model.Variety
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VarietyDaoTest : DatabaseTestBase() {

    private val dao get() = db.varietyDao()

    @Test
    fun insertAndRead_roundTripsMonthsAndFields() = runTest {
        val id = dao.insert(
            Variety(
                name = "Pomodoro Cuore di Bue",
                species = "Solanum lycopersicum",
                sowingMonths = setOf(2, 3),
                transplantMonths = setOf(5),
                harvestMonths = setOf(7, 8, 9),
                sowingDepthCm = 0.5f,
                spacingPlantCm = 50,
            ),
        )

        val loaded = dao.getById(id)

        assertNotNull(loaded)
        assertEquals("Pomodoro Cuore di Bue", loaded!!.name)
        assertEquals(setOf(2, 3), loaded.sowingMonths)
        assertEquals(setOf(5), loaded.transplantMonths)
        assertEquals(setOf(7, 8, 9), loaded.harvestMonths)
        assertEquals(0.5f, loaded.sowingDepthCm)
        assertEquals(50, loaded.spacingPlantCm)
        assertNull(loaded.family)
    }

    @Test
    fun emptyMonthSets_areStoredAndReadBackEmpty() = runTest {
        val id = dao.insert(Variety(name = "Basilico"))

        val loaded = dao.getById(id)!!

        assertEquals(emptySet<Int>(), loaded.sowingMonths)
        assertEquals(emptySet<Int>(), loaded.transplantMonths)
        assertEquals(emptySet<Int>(), loaded.harvestMonths)
    }

    @Test
    fun observeAll_isOrderedByNameIgnoringCase() = runTest {
        dao.insert(Variety(name = "zucchina"))
        dao.insert(Variety(name = "Carota"))
        dao.insert(Variety(name = "basilico"))

        val names = dao.observeAll().first().map { it.name }

        assertEquals(listOf("basilico", "Carota", "zucchina"), names)
    }

    @Test
    fun searchByName_matchesSubstringIgnoringCase() = runTest {
        dao.insert(Variety(name = "Pomodoro San Marzano"))
        dao.insert(Variety(name = "Pomodoro Cuore di Bue"))
        dao.insert(Variety(name = "Carota"))

        val result = dao.searchByName("marzano").first().map { it.name }

        assertEquals(listOf("Pomodoro San Marzano"), result)
    }

    @Test
    fun update_changesStoredValues() = runTest {
        val id = dao.insert(Variety(name = "Lattuga"))
        val original = dao.getById(id)!!

        dao.update(original.copy(category = "ortaggio", harvestMonths = setOf(5, 6)))

        val loaded = dao.getById(id)!!
        assertEquals("ortaggio", loaded.category)
        assertEquals(setOf(5, 6), loaded.harvestMonths)
    }

    @Test
    fun delete_removesVariety() = runTest {
        val id = dao.insert(Variety(name = "Rapa"))
        val variety = dao.getById(id)!!

        dao.delete(variety)

        assertNull(dao.getById(id))
    }
}

package contexpo.croppedia.app.feature.seedcodes

import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.Variety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedCodeFiltersTest {

    private fun item(code: String, label: String, variety: String? = null, notes: String? = null) =
        SeedCodeItem(SeedCode(code, if (variety != null) 1L else null, label, notes), variety)

    private fun codes(items: List<SeedCodeItem>) = items.map { it.seedCode.code }

    @Test
    fun blankQuery_returnsEverythingInTheGivenOrder() {
        val all = listOf(item("B1", "Basilico"), item("P3", "Pomodoro"))
        assertEquals(codes(all), codes(filterSeedCodes(all, "  ")))
    }

    @Test
    fun exactCodeFirst_thenPrefix_thenOtherMatches() {
        val all = listOf(
            item("B1", "Basilico come P3"),
            item("P30", "Pomodoro ciliegino"),
            item("P3", "Pomodoro S. Marzano"),
            item("C2", "Carota"),
        )
        assertEquals(listOf("P3", "P30", "B1"), codes(filterSeedCodes(all, "p3")))
    }

    @Test
    fun ignoresCaseAndAccents() {
        val all = listOf(item("C1", "Cipolla di Tròpea"))
        assertEquals(listOf("C1"), codes(filterSeedCodes(all, "TROPEA")))
    }

    @Test
    fun matchesVarietyNameAndNotes() {
        val all = listOf(
            item("P3", "Pomodoro", variety = "Cuore di Bue"),
            item("Z9", "Zucca", notes = "semi del nonno"),
        )
        assertEquals(listOf("P3"), codes(filterSeedCodes(all, "cuore")))
        assertEquals(listOf("Z9"), codes(filterSeedCodes(all, "nonno")))
    }

    @Test
    fun noMatch_returnsEmpty() {
        assertTrue(filterSeedCodes(listOf(item("P3", "Pomodoro")), "xyz").isEmpty())
    }

    @Test
    fun buildItems_attachesTheVarietyName() {
        val items = buildSeedCodeItems(
            codes = listOf(SeedCode("P3", 1, "Pomodoro"), SeedCode("B1", null, "Basilico"), SeedCode("X", 99, "Orfana")),
            varieties = listOf(Variety(id = 1, name = "Pomodoro Cuore di Bue")),
        )
        assertEquals("Pomodoro Cuore di Bue", items[0].varietyName)
        assertNull(items[1].varietyName)
        assertNull(items[2].varietyName)
    }
}

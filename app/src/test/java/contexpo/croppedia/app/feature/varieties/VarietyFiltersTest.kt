package contexpo.croppedia.app.feature.varieties

import contexpo.croppedia.app.data.model.Variety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VarietyFiltersTest {

    private val tomato = Variety(
        id = 1,
        name = "Pomodoro Cuore di Bue",
        species = "Solanum lycopersicum",
        family = "Solanaceae",
        category = "ortaggio",
        sowingMonths = setOf(2, 3),
        tags = "tradizionale|grosso",
    )
    private val basil = Variety(
        id = 2,
        name = "Basilico genovese",
        species = "Ocimum basilicum",
        category = "Aromatica",
        sowingMonths = setOf(3, 4, 5),
        tags = "estate",
    )
    private val onion = Variety(
        id = 3,
        name = "Cipolla di Tropea",
        category = "ortaggio",
        sowingMonths = setOf(9, 10),
        tags = "Tradizionale",
    )
    private val all = listOf(tomato, basil, onion)

    private fun names(filters: VarietyFilters) = all.applyFilters(filters).map { it.id }

    @Test
    fun noFilters_returnsEverything() {
        assertEquals(listOf(1L, 2L, 3L), names(VarietyFilters()))
        assertFalse(VarietyFilters().isActive)
    }

    @Test
    fun query_matchesNameIgnoringCaseAndAccents() {
        assertEquals(listOf(3L), names(VarietyFilters(query = "TRÓPEA")))
        assertEquals(listOf(1L), names(VarietyFilters(query = "cuore")))
    }

    @Test
    fun query_alsoSearchesSpeciesFamilyAndTags() {
        assertEquals(listOf(2L), names(VarietyFilters(query = "ocimum")))
        assertEquals(listOf(1L), names(VarietyFilters(query = "solanaceae")))
        assertEquals(listOf(2L), names(VarietyFilters(query = "estate")))
    }

    @Test
    fun blankQuery_isIgnored() {
        assertEquals(listOf(1L, 2L, 3L), names(VarietyFilters(query = "   ")))
    }

    @Test
    fun category_isCaseInsensitive() {
        assertEquals(listOf(2L), names(VarietyFilters(category = "aromatica")))
        assertEquals(listOf(1L, 3L), names(VarietyFilters(category = "Ortaggio")))
    }

    @Test
    fun sowingMonth_keepsVarietiesSownInThatMonth() {
        assertEquals(listOf(1L, 2L), names(VarietyFilters(sowingMonth = 3)))
        assertEquals(listOf(3L), names(VarietyFilters(sowingMonth = 10)))
        assertEquals(emptyList<Long>(), names(VarietyFilters(sowingMonth = 12)))
    }

    @Test
    fun tag_matchesWholeTagIgnoringCase() {
        assertEquals(listOf(1L, 3L), names(VarietyFilters(tag = "tradizionale")))
        // "grosso" is a tag of the tomato only; a partial tag must not match.
        assertEquals(emptyList<Long>(), names(VarietyFilters(tag = "gross")))
    }

    @Test
    fun filters_combineWithAnd() {
        assertEquals(listOf(1L), names(VarietyFilters(category = "ortaggio", sowingMonth = 3)))
        assertEquals(emptyList<Long>(), names(VarietyFilters(category = "ortaggio", sowingMonth = 5)))
        assertTrue(VarietyFilters(category = "ortaggio").isActive)
    }

    @Test
    fun availableCategories_areDistinctAndSorted() {
        assertEquals(listOf("Aromatica", "ortaggio"), all.availableCategories())
    }

    @Test
    fun availableTags_areDistinctAndSorted() {
        assertEquals(listOf("estate", "grosso", "tradizionale"), all.availableTags())
    }
}

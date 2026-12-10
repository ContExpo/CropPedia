package contexpo.croppedia.app.feature.varieties

import contexpo.croppedia.app.data.model.Variety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VarietyFormTest {

    private val validForm = VarietyFormState(name = "Pomodoro Cuore di Bue")

    // --- validation ---

    @Test
    fun validate_minimalFormIsValid() {
        assertTrue(validForm.validate(nameTaken = false).isEmpty())
    }

    @Test
    fun validate_blankNameIsRequired() {
        val errors = validForm.copy(name = "   ").validate(nameTaken = false)
        assertEquals(FormError.REQUIRED, errors[FormField.NAME])
    }

    @Test
    fun validate_takenNameIsDuplicate() {
        val errors = validForm.validate(nameTaken = true)
        assertEquals(FormError.DUPLICATE, errors[FormField.NAME])
    }

    @Test
    fun validate_invalidNumbersAreReportedPerField() {
        val errors = validForm.copy(
            sowingDepthCm = "abc",
            spacingPlantCm = "5.5",
            spacingRowCm = "-3",
            germinationDaysMin = "x",
        ).validate(nameTaken = false)

        assertEquals(FormError.INVALID_NUMBER, errors[FormField.SOWING_DEPTH])
        assertEquals(FormError.INVALID_NUMBER, errors[FormField.SPACING_PLANT])
        assertEquals(FormError.INVALID_NUMBER, errors[FormField.SPACING_ROW])
        assertEquals(FormError.INVALID_NUMBER, errors[FormField.GERMINATION_MIN])
    }

    @Test
    fun validate_decimalCommaIsAccepted() {
        assertTrue(validForm.copy(sowingDepthCm = "0,5").validate(nameTaken = false).isEmpty())
    }

    @Test
    fun validate_minGreaterThanMaxIsARangeError() {
        val errors = validForm.copy(harvestDaysMin = "120", harvestDaysMax = "90").validate(nameTaken = false)
        assertEquals(FormError.RANGE, errors[FormField.HARVEST_MAX])
    }

    @Test
    fun validate_onlyOneEndOfTheRangeIsFine() {
        assertTrue(validForm.copy(germinationDaysMin = "6").validate(nameTaken = false).isEmpty())
    }

    // --- mapping to the entity ---

    @Test
    fun toVariety_blankTextBecomesNullAndNumbersAreParsed() {
        val variety = validForm.copy(
            species = "  ",
            sowingDepthCm = "0,5",
            spacingPlantCm = "50",
            harvestDaysMin = "90",
        ).toVariety(base = null, now = 1000L)

        assertEquals("Pomodoro Cuore di Bue", variety.name)
        assertNull(variety.species)
        assertEquals(0.5f, variety.sowingDepthCm)
        assertEquals(50, variety.spacingPlantCm)
        assertEquals(90, variety.harvestDaysMin)
        assertNull(variety.harvestDaysMax)
        assertEquals(1000L, variety.createdAt)
        assertEquals(1000L, variety.updatedAt)
    }

    @Test
    fun toVariety_multiValueFieldsAreStoredWithPipe() {
        val variety = validForm.copy(companions = "basilico, carota", tags = "").toVariety(base = null)
        assertEquals("basilico|carota", variety.companions)
        assertNull(variety.tags)
    }

    @Test
    fun toVariety_whenEditingKeepsIdAndCreationTime() {
        val base = Variety(id = 7, name = "Old", createdAt = 500L, updatedAt = 600L)
        val variety = validForm.toVariety(base = base, now = 2000L)
        assertEquals(7L, variety.id)
        assertEquals(500L, variety.createdAt)
        assertEquals(2000L, variety.updatedAt)
    }

    @Test
    fun formRoundTrip_keepsTheData() {
        val original = Variety(
            id = 3,
            name = "Basilico",
            species = "Ocimum basilicum",
            sowingMonths = setOf(3, 4),
            sowingDepthCm = 0.5f,
            spacingPlantCm = 20,
            companions = "pomodoro|peperone",
            tags = "estate",
            createdAt = 1L,
            updatedAt = 1L,
        )
        val rebuilt = original.toFormState().toVariety(base = original, now = 1L)
        assertEquals(original, rebuilt)
    }
}

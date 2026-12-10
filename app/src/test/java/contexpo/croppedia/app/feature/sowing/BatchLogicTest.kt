package contexpo.croppedia.app.feature.sowing

import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SowingBatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BatchLogicTest {

    private val today = LocalDate.of(2026, 4, 10)
    private val sown = SowingBatch(id = 1, varietyId = 1, sowingDate = LocalDate.of(2026, 3, 1))

    @Test
    fun next_followsTheLifecycleAndStopsAtTheEnd() {
        assertEquals(BatchStatus.GERMINATED, BatchStatus.SOWN.next())
        assertEquals(BatchStatus.TRANSPLANTED, BatchStatus.GERMINATED.next())
        assertEquals(BatchStatus.HARVESTED, BatchStatus.TRANSPLANTED.next())
        assertNull(BatchStatus.HARVESTED.next())
        assertNull(BatchStatus.FAILED.next())
    }

    @Test
    fun advance_stampsTodayOnTheStageEntered() {
        val germinated = sown.advance(today)
        assertEquals(BatchStatus.GERMINATED, germinated.status)
        assertEquals(today, germinated.germinationDate)

        val transplanted = germinated.advance(today.plusDays(10))
        assertEquals(BatchStatus.TRANSPLANTED, transplanted.status)
        assertEquals(today.plusDays(10), transplanted.transplantDate)
        assertEquals(today, transplanted.germinationDate)
    }

    @Test
    fun advance_neverOverwritesAnExistingDate() {
        val known = LocalDate.of(2026, 3, 20)
        assertEquals(known, sown.copy(germinationDate = known).advance(today).germinationDate)
    }

    @Test
    fun advance_finishedBatchesDoNotChange() {
        val failed = sown.copy(status = BatchStatus.FAILED)
        assertEquals(failed, failed.advance(today))
    }

    @Test
    fun ageDays_countsFromSowing_neverNegative() {
        assertEquals(40, sown.ageDays(today))
        assertEquals(0, sown.copy(sowingDate = today.plusDays(3)).ageDays(today))
    }

    @Test
    fun daysInStage_usesTheStageDateOrFallsBackToSowing() {
        val germinated = sown.copy(status = BatchStatus.GERMINATED, germinationDate = LocalDate.of(2026, 4, 1))
        assertEquals(9, germinated.daysInStage(today))
        assertEquals(40, germinated.copy(germinationDate = null).daysInStage(today))
        assertEquals(40, sown.daysInStage(today))
    }

    @Test
    fun validate_varietyIsRequired() {
        assertEquals(mapOf(BatchField.VARIETY to BatchError.REQUIRED), BatchFormState(sowingDate = today).validate())
        assertTrue(BatchFormState(varietyId = 1, sowingDate = today).validate().isEmpty())
    }

    @Test
    fun validate_numbers() {
        val base = BatchFormState(varietyId = 1, sowingDate = today)
        assertEquals(BatchError.INVALID_NUMBER, base.copy(quantity = "abc").validate()[BatchField.QUANTITY])
        assertEquals(BatchError.INVALID_NUMBER, base.copy(quantity = "-2").validate()[BatchField.QUANTITY])
        assertEquals(
            BatchError.ABOVE_QUANTITY,
            base.copy(quantity = "10", germinatedCount = "11").validate()[BatchField.GERMINATED_COUNT],
        )
        assertTrue(base.copy(quantity = "10", germinatedCount = "10").validate().isEmpty())
        assertTrue(base.copy(germinatedCount = "50").validate().isEmpty())
    }

    @Test
    fun validate_dates() {
        val base = BatchFormState(varietyId = 1, sowingDate = today)
        assertEquals(
            BatchError.BEFORE_SOWING,
            base.copy(germinationDate = today.minusDays(1)).validate()[BatchField.GERMINATION_DATE],
        )
        assertEquals(
            BatchError.BEFORE_SOWING,
            base.copy(transplantDate = today.minusDays(1)).validate()[BatchField.TRANSPLANT_DATE],
        )
        assertEquals(
            BatchError.BEFORE_GERMINATION,
            base.copy(germinationDate = today.plusDays(5), transplantDate = today.plusDays(2))
                .validate()[BatchField.TRANSPLANT_DATE],
        )
    }

    @Test
    fun toBatch_trimsKeepsIdAndDropsBlanks() {
        val form = BatchFormState(
            varietyId = 3, seedCode = " P3 ", sowingDate = today, quantity = " 12 ", location = " ", notes = "",
        )
        val batch = form.toBatch(original = sown.copy(id = 9))
        assertEquals(9L, batch.id)
        assertEquals("P3", batch.seedCode)
        assertEquals(12, batch.quantity)
        assertNull(batch.location)
        assertNull(batch.notes)
    }

    @Test
    fun formRoundTrip() {
        val batch = sown.copy(
            seedCode = "P3", quantity = 20, location = "vassoio 2", status = BatchStatus.GERMINATED,
            germinationDate = LocalDate.of(2026, 3, 12), germinatedCount = 15, notes = "ok",
        )
        assertEquals(batch, batch.toFormState().toBatch(batch))
    }

    @Test
    fun withStatus_fillsTodayForTheEnteredStageOnly() {
        val form = BatchFormState(varietyId = 1, sowingDate = today.minusDays(30))
        val germinated = form.withStatus(BatchStatus.GERMINATED, today)
        assertEquals(today, germinated.germinationDate)
        assertNull(germinated.transplantDate)

        val earlier = today.minusDays(3)
        assertEquals(earlier, germinated.copy(germinationDate = earlier).withStatus(BatchStatus.GERMINATED, today).germinationDate)
        assertEquals(today, germinated.withStatus(BatchStatus.TRANSPLANTED, today).transplantDate)
    }

    @Test
    fun visibility_ofStageFields() {
        val form = BatchFormState(sowingDate = today)
        assertFalse(form.showGermination)
        assertFalse(form.showTransplant)
        assertTrue(form.copy(status = BatchStatus.GERMINATED).showGermination)
        assertTrue(form.copy(germinatedCount = "3").showGermination)
        assertTrue(form.copy(status = BatchStatus.TRANSPLANTED).showTransplant)
    }
}

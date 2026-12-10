package contexpo.croppedia.app.feature.calendar

import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SowingBatch
import contexpo.croppedia.app.data.model.Variety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CultivationCalendarTest {

    private val april = LocalDate.of(2026, 4, 10)

    private fun variety(id: Long, name: String, sow: Set<Int> = emptySet(), transplant: Set<Int> = emptySet(), harvest: Set<Int> = emptySet()) =
        Variety(id = id, name = name, sowingMonths = sow, transplantMonths = transplant, harvestMonths = harvest)

    private fun names(entries: List<WindowEntry>) = entries.map { it.variety.name }

    @Test
    fun windowsContainOnlyVarietiesOpenThisMonth() {
        val tomato = variety(1, "Pomodoro", sow = setOf(2, 3, 4), transplant = setOf(5))
        val basil = variety(2, "Basilico", sow = setOf(4, 5))
        val lettuce = variety(3, "Lattuga", sow = setOf(9))
        val report = buildCalendarReport(april, listOf(tomato, basil, lettuce), emptyList())

        assertEquals(listOf("Basilico", "Pomodoro"), names(report.sow).sorted())
        assertTrue(report.transplant.isEmpty())
        assertTrue(report.harvest.isEmpty())
    }

    @Test
    fun windowsClosingThisMonthComeFirst() {
        val closing = variety(1, "Zucca", sow = setOf(3, 4))
        val staying = variety(2, "Basilico", sow = setOf(4, 5))
        val sow = buildCalendarReport(april, listOf(staying, closing), emptyList()).sow

        assertEquals(listOf("Zucca", "Basilico"), names(sow))
        assertEquals(listOf(true, false), sow.map { it.lastMonth })
    }

    @Test
    fun decemberWindowWrapsToJanuary() {
        val december = LocalDate.of(2026, 12, 10)
        val garlic = variety(1, "Aglio", sow = setOf(12, 1))
        val onion = variety(2, "Cipolla", sow = setOf(12))
        val sow = buildCalendarReport(december, listOf(garlic, onion), emptyList()).sow
        assertEquals(mapOf("Aglio" to false, "Cipolla" to true), sow.associate { it.variety.name to it.lastMonth })
    }

    @Test
    fun upcomingListsWindowsOpeningNextMonth_notThoseAlreadyOpen() {
        val opening = variety(1, "Peperone", sow = setOf(5))
        val open = variety(2, "Pomodoro", sow = setOf(4, 5))
        val upcoming = buildCalendarReport(april, listOf(opening, open), emptyList()).upcoming
        assertEquals(listOf(UpcomingEntry(opening, Phase.SOW)), upcoming)
    }

    @Test
    fun varietiesWithoutAnyMonthAreCounted() {
        val report = buildCalendarReport(april, listOf(variety(1, "A"), variety(2, "B", sow = setOf(1))), emptyList())
        assertEquals(1, report.varietiesWithoutMonths)
    }

    @Test
    fun emptyReport() {
        assertTrue(buildCalendarReport(april, emptyList(), emptyList()).isEmpty)
    }

    // --- batch alerts ---

    private fun batch(status: BatchStatus, sown: LocalDate, germinated: LocalDate? = null, transplanted: LocalDate? = null, varietyId: Long = 1) =
        SowingBatch(
            id = 1, varietyId = varietyId, sowingDate = sown, status = status,
            germinationDate = germinated, transplantDate = transplanted,
        )

    private fun alerts(v: Variety?, b: SowingBatch) =
        buildCalendarReport(april, listOfNotNull(v), listOf(b)).batchAlerts

    @Test
    fun sownBatch_overdueAfterTheVarietyGerminationMax() {
        val v = Variety(id = 1, name = "Pomodoro", germinationDaysMax = 10)
        assertTrue(alerts(v, batch(BatchStatus.SOWN, april.minusDays(10))).isEmpty())
        val alert = alerts(v, batch(BatchStatus.SOWN, april.minusDays(11))).single()
        assertEquals(BatchAlertKind.GERMINATION_OVERDUE, alert.kind)
        assertEquals(11, alert.days)
    }

    @Test
    fun sownBatch_withoutVarietyData_usesTheDefault() {
        val v = Variety(id = 1, name = "Pomodoro")
        assertTrue(alerts(v, batch(BatchStatus.SOWN, april.minusDays(DEFAULT_GERMINATION_DAYS.toLong()))).isEmpty())
        assertEquals(
            BatchAlertKind.GERMINATION_OVERDUE,
            alerts(v, batch(BatchStatus.SOWN, april.minusDays(DEFAULT_GERMINATION_DAYS + 1L))).single().kind,
        )
    }

    @Test
    fun germinatedBatch_waitingTooLong() {
        val v = Variety(id = 1, name = "Pomodoro")
        val alert = alerts(
            v,
            batch(BatchStatus.GERMINATED, april.minusDays(60), germinated = april.minusDays(WAITING_TRANSPLANT_DAYS + 1L)),
        ).single()
        assertEquals(BatchAlertKind.WAITING_TOO_LONG, alert.kind)
    }

    @Test
    fun germinatedBatch_readyWhenItsTransplantSeason() {
        val inSeason = Variety(id = 1, name = "Pomodoro", transplantMonths = setOf(4, 5))
        val alert = alerts(inSeason, batch(BatchStatus.GERMINATED, april.minusDays(20), germinated = april.minusDays(5))).single()
        assertEquals(BatchAlertKind.READY_TO_TRANSPLANT, alert.kind)
        assertEquals(5, alert.days)

        val offSeason = Variety(id = 1, name = "Pomodoro", transplantMonths = setOf(6))
        assertTrue(alerts(offSeason, batch(BatchStatus.GERMINATED, april.minusDays(20), germinated = april.minusDays(5))).isEmpty())
    }

    @Test
    fun transplantedBatch_harvestDueAfterTheMinimumDays() {
        val v = Variety(id = 1, name = "Pomodoro", harvestDaysMin = 60)
        assertTrue(alerts(v, batch(BatchStatus.TRANSPLANTED, april.minusDays(90), transplanted = april.minusDays(59))).isEmpty())
        val alert = alerts(v, batch(BatchStatus.TRANSPLANTED, april.minusDays(90), transplanted = april.minusDays(60))).single()
        assertEquals(BatchAlertKind.HARVEST_DUE, alert.kind)
    }

    @Test
    fun finishedBatchesNeverAlert() {
        val v = Variety(id = 1, name = "Pomodoro", germinationDaysMax = 1, harvestDaysMin = 1)
        assertTrue(alerts(v, batch(BatchStatus.HARVESTED, april.minusDays(200))).isEmpty())
        assertTrue(alerts(v, batch(BatchStatus.FAILED, april.minusDays(200))).isEmpty())
    }

    @Test
    fun batchWithMissingVariety_stillGetsTheGenericAlerts() {
        val alert = alerts(null, batch(BatchStatus.SOWN, april.minusDays(40), varietyId = 99)).single()
        assertEquals(null, alert.variety)
        assertEquals(BatchAlertKind.GERMINATION_OVERDUE, alert.kind)
    }
}

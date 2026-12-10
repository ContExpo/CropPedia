package contexpo.croppedia.app.feature.calendar

import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SowingBatch
import contexpo.croppedia.app.data.model.Variety
import contexpo.croppedia.app.feature.sowing.ageDays
import contexpo.croppedia.app.feature.sowing.daysInStage
import java.time.LocalDate

/**
 * "What to do now", computed locally and deterministically from the varieties' month windows and
 * the state of the sowing batches. The AI assistant only explains this result: it never has to guess it.
 */
enum class Phase { SOW, TRANSPLANT, HARVEST }

/** A variety whose [phase] window includes the current month. [lastMonth]: it closes at month end. */
data class WindowEntry(val variety: Variety, val phase: Phase, val lastMonth: Boolean)

/** A variety whose [phase] window opens next month. */
data class UpcomingEntry(val variety: Variety, val phase: Phase)

enum class BatchAlertKind {
    /** Germinated for too long without being transplanted. */
    WAITING_TOO_LONG,

    /** Sown more days ago than the variety needs to germinate, and still not germinated. */
    GERMINATION_OVERDUE,

    /** Transplanted for at least the variety's minimum days to harvest. */
    HARVEST_DUE,

    /** Germinated, and it is the variety's transplant season. */
    READY_TO_TRANSPLANT,
}

/** A batch that needs attention; [days] is the number the message is about (see [BatchAlertKind]). */
data class BatchAlert(val batch: SowingBatch, val variety: Variety?, val kind: BatchAlertKind, val days: Int)

data class CalendarReport(
    val today: LocalDate,
    val sow: List<WindowEntry>,
    val transplant: List<WindowEntry>,
    val harvest: List<WindowEntry>,
    val upcoming: List<UpcomingEntry>,
    val batchAlerts: List<BatchAlert>,
    /** Varieties with no month set at all: they can never appear in the calendar. */
    val varietiesWithoutMonths: Int,
) {
    val isEmpty: Boolean
        get() = sow.isEmpty() && transplant.isEmpty() && harvest.isEmpty() && upcoming.isEmpty() && batchAlerts.isEmpty()
}

/** Without a known germination time (`germinationDaysMax`), a batch is "late" after this many days. */
const val DEFAULT_GERMINATION_DAYS = 21

/** A germinated batch is "waiting too long" for transplant after this many days. */
const val WAITING_TRANSPLANT_DAYS = 28

fun Variety.monthsFor(phase: Phase): Set<Int> = when (phase) {
    Phase.SOW -> sowingMonths
    Phase.TRANSPLANT -> transplantMonths
    Phase.HARVEST -> harvestMonths
}

private fun nextMonth(month: Int) = month % 12 + 1

fun buildCalendarReport(
    today: LocalDate,
    varieties: List<Variety>,
    batches: List<SowingBatch>,
): CalendarReport {
    val month = today.monthValue
    val next = nextMonth(month)

    fun windowsNow(phase: Phase): List<WindowEntry> = varieties
        .filter { month in it.monthsFor(phase) }
        .map { WindowEntry(it, phase, lastMonth = next !in it.monthsFor(phase)) }
        // Windows that close this month first, then alphabetical.
        .sortedWith(compareByDescending<WindowEntry> { it.lastMonth }.thenBy { it.variety.name.lowercase() })

    val upcoming = Phase.entries.flatMap { phase ->
        varieties
            .filter { next in it.monthsFor(phase) && month !in it.monthsFor(phase) }
            .sortedBy { it.name.lowercase() }
            .map { UpcomingEntry(it, phase) }
    }

    return CalendarReport(
        today = today,
        sow = windowsNow(Phase.SOW),
        transplant = windowsNow(Phase.TRANSPLANT),
        harvest = windowsNow(Phase.HARVEST),
        upcoming = upcoming,
        batchAlerts = batchAlerts(today, varieties, batches),
        varietiesWithoutMonths = varieties.count { v -> Phase.entries.all { v.monthsFor(it).isEmpty() } },
    )
}

private fun batchAlerts(today: LocalDate, varieties: List<Variety>, batches: List<SowingBatch>): List<BatchAlert> {
    val varietyById = varieties.associateBy { it.id }

    val alerts = batches.mapNotNull { batch ->
        val variety = varietyById[batch.varietyId]
        when (batch.status) {
            BatchStatus.SOWN -> {
                val age = batch.ageDays(today)
                val limit = variety?.germinationDaysMax ?: DEFAULT_GERMINATION_DAYS
                if (age > limit) BatchAlert(batch, variety, BatchAlertKind.GERMINATION_OVERDUE, age) else null
            }
            BatchStatus.GERMINATED -> {
                val waiting = batch.daysInStage(today)
                when {
                    waiting > WAITING_TRANSPLANT_DAYS ->
                        BatchAlert(batch, variety, BatchAlertKind.WAITING_TOO_LONG, waiting)
                    variety != null && today.monthValue in variety.transplantMonths ->
                        BatchAlert(batch, variety, BatchAlertKind.READY_TO_TRANSPLANT, waiting)
                    else -> null
                }
            }
            BatchStatus.TRANSPLANTED -> {
                val since = batch.daysInStage(today)
                val minimum = variety?.harvestDaysMin
                if (minimum != null && since >= minimum) {
                    BatchAlert(batch, variety, BatchAlertKind.HARVEST_DUE, since)
                } else {
                    null
                }
            }
            BatchStatus.HARVESTED, BatchStatus.FAILED -> null
        }
    }
    return alerts.sortedWith(compareBy<BatchAlert> { it.kind.ordinal }.thenByDescending { it.days })
}

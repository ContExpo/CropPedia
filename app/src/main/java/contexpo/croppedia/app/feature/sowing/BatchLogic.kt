package contexpo.croppedia.app.feature.sowing

import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SowingBatch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** What the list shows: the batches still in the nursery by default. */
enum class BatchFilter(val statuses: Set<BatchStatus>) {
    ACTIVE(setOf(BatchStatus.SOWN, BatchStatus.GERMINATED)),
    TRANSPLANTED(setOf(BatchStatus.TRANSPLANTED)),
    HARVESTED(setOf(BatchStatus.HARVESTED)),
    FAILED(setOf(BatchStatus.FAILED)),
    ALL(BatchStatus.entries.toSet()),
}

/** The status the quick action moves to; `null` when the batch is finished. */
fun BatchStatus.next(): BatchStatus? = when (this) {
    BatchStatus.SOWN -> BatchStatus.GERMINATED
    BatchStatus.GERMINATED -> BatchStatus.TRANSPLANTED
    BatchStatus.TRANSPLANTED -> BatchStatus.HARVESTED
    BatchStatus.HARVESTED, BatchStatus.FAILED -> null
}

/** Moves the batch to its next status, stamping [today] on the stage it enters (never overwriting a date). */
fun SowingBatch.advance(today: LocalDate): SowingBatch = when (status) {
    BatchStatus.SOWN -> copy(status = BatchStatus.GERMINATED, germinationDate = germinationDate ?: today)
    BatchStatus.GERMINATED -> copy(status = BatchStatus.TRANSPLANTED, transplantDate = transplantDate ?: today)
    BatchStatus.TRANSPLANTED -> copy(status = BatchStatus.HARVESTED)
    BatchStatus.HARVESTED, BatchStatus.FAILED -> this
}

/** Days since sowing (never negative, even if the date is in the future). */
fun SowingBatch.ageDays(today: LocalDate): Int =
    ChronoUnit.DAYS.between(sowingDate, today).toInt().coerceAtLeast(0)

/** Days since the batch entered its current stage; falls back to the sowing date when that date is unknown. */
fun SowingBatch.daysInStage(today: LocalDate): Int {
    val since = when (status) {
        BatchStatus.GERMINATED -> germinationDate
        BatchStatus.TRANSPLANTED -> transplantDate
        else -> null
    } ?: sowingDate
    return ChronoUnit.DAYS.between(since, today).toInt().coerceAtLeast(0)
}

// --- Form -----------------------------------------------------------------------------

data class BatchFormState(
    val varietyId: Long? = null,
    val seedCode: String = "",
    val sowingDate: LocalDate = LocalDate.now(),
    val quantity: String = "",
    val location: String = "",
    val status: BatchStatus = BatchStatus.SOWN,
    val germinationDate: LocalDate? = null,
    val germinatedCount: String = "",
    val transplantDate: LocalDate? = null,
    val notes: String = "",
) {
    /** Germination fields are shown from that stage on, or earlier if they already hold something. */
    val showGermination: Boolean
        get() = status in GERMINATED_OR_LATER || germinationDate != null || germinatedCount.isNotBlank()

    val showTransplant: Boolean
        get() = status == BatchStatus.TRANSPLANTED || status == BatchStatus.HARVESTED || transplantDate != null
}

private val GERMINATED_OR_LATER = setOf(BatchStatus.GERMINATED, BatchStatus.TRANSPLANTED, BatchStatus.HARVESTED)

enum class BatchField { VARIETY, QUANTITY, GERMINATED_COUNT, GERMINATION_DATE, TRANSPLANT_DATE }

enum class BatchError { REQUIRED, INVALID_NUMBER, BEFORE_SOWING, BEFORE_GERMINATION, ABOVE_QUANTITY }

fun BatchFormState.validate(): Map<BatchField, BatchError> = buildMap {
    if (varietyId == null) put(BatchField.VARIETY, BatchError.REQUIRED)

    val quantityValue = quantity.trim().toIntOrNull()
    if (quantity.isNotBlank() && (quantityValue == null || quantityValue < 0)) {
        put(BatchField.QUANTITY, BatchError.INVALID_NUMBER)
    }
    val germinatedValue = germinatedCount.trim().toIntOrNull()
    if (germinatedCount.isNotBlank() && (germinatedValue == null || germinatedValue < 0)) {
        put(BatchField.GERMINATED_COUNT, BatchError.INVALID_NUMBER)
    } else if (germinatedValue != null && quantityValue != null && germinatedValue > quantityValue) {
        put(BatchField.GERMINATED_COUNT, BatchError.ABOVE_QUANTITY)
    }

    if (germinationDate != null && germinationDate.isBefore(sowingDate)) {
        put(BatchField.GERMINATION_DATE, BatchError.BEFORE_SOWING)
    }
    if (transplantDate != null) {
        when {
            transplantDate.isBefore(sowingDate) -> put(BatchField.TRANSPLANT_DATE, BatchError.BEFORE_SOWING)
            germinationDate != null && transplantDate.isBefore(germinationDate) ->
                put(BatchField.TRANSPLANT_DATE, BatchError.BEFORE_GERMINATION)
        }
    }
}

fun SowingBatch.toFormState() = BatchFormState(
    varietyId = varietyId,
    seedCode = seedCode.orEmpty(),
    sowingDate = sowingDate,
    quantity = quantity?.toString().orEmpty(),
    location = location.orEmpty(),
    status = status,
    germinationDate = germinationDate,
    germinatedCount = germinatedCount?.toString().orEmpty(),
    transplantDate = transplantDate,
    notes = notes.orEmpty(),
)

/** Builds the batch to store (keeping the id of [original]); assumes [validate] found no errors. */
fun BatchFormState.toBatch(original: SowingBatch?): SowingBatch = SowingBatch(
    id = original?.id ?: 0,
    varietyId = checkNotNull(varietyId) { "Variety is required" },
    seedCode = seedCode.trim().ifEmpty { null },
    sowingDate = sowingDate,
    quantity = quantity.trim().toIntOrNull(),
    location = location.trim().ifEmpty { null },
    status = status,
    germinationDate = germinationDate,
    germinatedCount = germinatedCount.trim().toIntOrNull(),
    transplantDate = transplantDate,
    notes = notes.trim().ifEmpty { null },
)

/**
 * Changing the status in the form fills in today's date for the stage entered,
 * so the batch does not end up "germinated" with no germination date.
 */
fun BatchFormState.withStatus(newStatus: BatchStatus, today: LocalDate): BatchFormState = copy(
    status = newStatus,
    germinationDate = if (newStatus == BatchStatus.GERMINATED) germinationDate ?: today else germinationDate,
    transplantDate = if (newStatus == BatchStatus.TRANSPLANTED) transplantDate ?: today else transplantDate,
)

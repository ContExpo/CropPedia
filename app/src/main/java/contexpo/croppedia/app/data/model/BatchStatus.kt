package contexpo.croppedia.app.data.model

/** Lifecycle of a [SowingBatch]. Stored by enum name. */
enum class BatchStatus {
    SOWN,
    GERMINATED,
    TRANSPLANTED,
    HARVESTED,
    FAILED,
}

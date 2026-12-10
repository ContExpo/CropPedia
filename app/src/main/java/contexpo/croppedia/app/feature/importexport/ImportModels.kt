package contexpo.croppedia.app.feature.importexport

/** The two CSV formats the app reads and writes. */
enum class ImportKind { VARIETIES, SEED_CODES }

/** One line of the preview: what the import will do with that row. */
data class PreviewRow(val line: Int, val label: String, val action: ImportAction)

/** What the preview screen shows, whatever the file format: nothing has been written yet. */
data class ImportPreview(
    val kind: ImportKind,
    val fileName: String?,
    val delimiter: Char,
    val dataRowCount: Int,
    val unknownColumns: List<String>,
    val insertCount: Int,
    val updateCount: Int,
    val skippedCount: Int,
    /** First rows of the file. */
    val sampleRows: List<PreviewRow>,
    /** Every problem found: rows that will be skipped and warnings about rows that will be imported. */
    val issues: List<CsvIssue>,
) {
    val importableCount: Int get() = insertCount + updateCount
}

data class ImportReport(
    val kind: ImportKind,
    val inserted: Int,
    val updated: Int,
    val skipped: Int,
    val issues: List<CsvIssue>,
)

/** A validated import waiting for the user's confirmation. */
interface PendingImport {
    /** Writes everything in a single transaction: all valid rows, or nothing on a database error. */
    suspend fun execute(): ImportReport
}

sealed interface PrepareResult {
    data class Ready(val preview: ImportPreview, val pending: PendingImport) : PrepareResult

    /** The whole file cannot be imported (empty, required column missing). */
    data class Rejected(val error: CsvFileError) : PrepareResult
}

data class CsvExport(val text: String, val count: Int)

/** Import, export and template for one CSV format. */
interface CsvImporter {
    /** Parses and validates [text] against the database, without writing anything. */
    suspend fun prepare(text: String, fileName: String?): PrepareResult

    suspend fun export(): CsvExport

    fun template(): String
}

internal const val PREVIEW_ROWS = 5

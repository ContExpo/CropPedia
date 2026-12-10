package contexpo.croppedia.app.feature.importexport

import contexpo.croppedia.app.core.csv.Csv
import contexpo.croppedia.app.core.text.normalizeForSearch
import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.Variety
import java.util.Locale

/**
 * `seedcodes.csv` format: `code;label;varietyName;notes`. Natural key: `code`, case-insensitive.
 * `varietyName` is matched on the normalized variety name; when no variety has that name the code
 * is still imported, without a link, and the row is reported.
 */
object SeedCodeCsvColumns {
    const val CODE = "code"
    const val LABEL = "label"
    const val VARIETY_NAME = "varietyName"
    const val NOTES = "notes"
    val ALL = listOf(CODE, LABEL, VARIETY_NAME, NOTES)
}

/** Same comparison the database does on the primary key (case-insensitive). */
internal fun seedCodeKey(code: String): String = code.trim().lowercase(Locale.ROOT)

// --- Export ---------------------------------------------------------------------------

fun seedCodesToCsv(codes: List<SeedCode>, varieties: List<Variety>): String {
    val nameById = varieties.associate { it.id to it.name }
    return Csv.write(
        header = SeedCodeCsvColumns.ALL,
        rows = codes.map { code ->
            listOf(code.code, code.label, code.varietyId?.let(nameById::get).orEmpty(), code.notes.orEmpty())
        },
    )
}

/** Header plus one example row. */
fun seedCodeCsvTemplate(): String = Csv.write(
    header = SeedCodeCsvColumns.ALL,
    rows = listOf(listOf("P3", "Pomodoro Cuore di Bue", "Pomodoro Cuore di Bue", "semi 2025")),
)

// --- Parsing ---------------------------------------------------------------------------

/** Values of one row; `null` = column absent or cell empty, so an update leaves that field alone. */
data class SeedCodePatch(
    val code: String,
    val label: String? = null,
    val varietyName: String? = null,
    val notes: String? = null,
)

data class ParsedSeedCodeRow(
    val line: Int,
    val code: String,
    /** `null` when the row has [issues] and will be skipped. */
    val patch: SeedCodePatch?,
    val issues: List<CsvIssue>,
)

data class ParsedSeedCodeCsv(
    val delimiter: Char,
    val knownColumns: List<String>,
    val unknownColumns: List<String>,
    val rows: List<ParsedSeedCodeRow>,
    val fileError: CsvFileError? = null,
)

/** @throws contexpo.croppedia.app.core.csv.CsvFormatException if a quoted field is never closed. */
fun parseSeedCodeCsv(text: String): ParsedSeedCodeCsv {
    val delimiter = Csv.detectDelimiter(text)
    val records = Csv.parse(text, delimiter)
    if (records.isEmpty()) {
        return ParsedSeedCodeCsv(delimiter, emptyList(), emptyList(), emptyList(), CsvFileError.EMPTY)
    }

    val header = records.first().fields
    val canonicalByLowercase = SeedCodeCsvColumns.ALL.associateBy { it.lowercase() }
    val columnAt: List<String?> = header.map { canonicalByLowercase[it.trim().lowercase()] }
    val unknown = header.filterIndexed { index, cell -> columnAt[index] == null && cell.isNotBlank() }.map { it.trim() }
    val known = columnAt.filterNotNull().distinct()

    if (SeedCodeCsvColumns.CODE !in known) {
        return ParsedSeedCodeCsv(delimiter, known, unknown, emptyList(), CsvFileError.MISSING_CODE_COLUMN)
    }

    val indexOfColumn = known.associateWith { column -> columnAt.indexOf(column) }
    val seenCodes = mutableSetOf<String>()
    val rows = mutableListOf<ParsedSeedCodeRow>()

    for (record in records.drop(1)) {
        if (record.fields.all { it.isBlank() }) continue

        val values = indexOfColumn.mapValues { (_, index) -> record.fields.getOrNull(index).orEmpty().trim() }
        fun text(column: String): String? = values[column]?.takeIf { it.isNotEmpty() }

        val issues = mutableListOf<CsvIssue>()
        if (record.fields.drop(header.size).any { it.isNotBlank() }) {
            issues += CsvIssue(record.line, CsvIssueKind.TOO_MANY_COLUMNS)
        }

        val code = text(SeedCodeCsvColumns.CODE)
        if (code == null) {
            issues += CsvIssue(record.line, CsvIssueKind.CODE_MISSING, SeedCodeCsvColumns.CODE)
        } else if (!seenCodes.add(seedCodeKey(code))) {
            issues += CsvIssue(record.line, CsvIssueKind.DUPLICATE_CODE_IN_FILE, SeedCodeCsvColumns.CODE, code)
        }

        val patch = code?.let {
            SeedCodePatch(
                code = it,
                label = text(SeedCodeCsvColumns.LABEL),
                varietyName = text(SeedCodeCsvColumns.VARIETY_NAME),
                notes = text(SeedCodeCsvColumns.NOTES),
            )
        }
        rows += ParsedSeedCodeRow(record.line, code.orEmpty(), if (issues.isEmpty()) patch else null, issues)
    }
    return ParsedSeedCodeCsv(delimiter, known, unknown, rows)
}

// --- Import plan -------------------------------------------------------------------------

data class PlannedSeedCode(
    val line: Int,
    val code: String,
    val action: ImportAction,
    /** Why the row is skipped, or the warning for an unknown variety on a row that is imported. */
    val issues: List<CsvIssue>,
    /** The row to write ([ImportAction.INSERT] / [ImportAction.UPDATE]); `null` when skipped. */
    val result: SeedCode?,
)

data class SeedCodeImportPlan(val rows: List<PlannedSeedCode>) {
    val insertCount: Int get() = rows.count { it.action == ImportAction.INSERT }
    val updateCount: Int get() = rows.count { it.action == ImportAction.UPDATE }
    val skipped: List<PlannedSeedCode> get() = rows.filter { it.action == ImportAction.SKIP }
    val importableCount: Int get() = insertCount + updateCount
}

/**
 * Decides per row: a new code is inserted, an existing one (same code ignoring case) is updated
 * only in the fields the CSV fills in. A new code needs a label: it falls back to the name of
 * the matched variety, then to the `varietyName` text; with none of them the row is skipped.
 */
fun buildSeedCodeImportPlan(
    parsed: ParsedSeedCodeCsv,
    existing: List<SeedCode>,
    varieties: List<Variety>,
): SeedCodeImportPlan {
    val byKey = existing.associateBy { seedCodeKey(it.code) }
    val varietyByName = varieties.associateBy { it.name.normalizeForSearch() }

    val rows = parsed.rows.map { row ->
        val patch = row.patch ?: return@map PlannedSeedCode(row.line, row.code, ImportAction.SKIP, row.issues, null)

        val issues = row.issues.toMutableList()
        val variety = patch.varietyName?.let { varietyByName[it.normalizeForSearch()] }
        if (patch.varietyName != null && variety == null) {
            issues += CsvIssue(row.line, CsvIssueKind.UNKNOWN_VARIETY, SeedCodeCsvColumns.VARIETY_NAME, patch.varietyName)
        }

        val match = byKey[seedCodeKey(patch.code)]
        if (match != null) {
            val updated = match.copy(
                label = patch.label ?: match.label,
                varietyId = variety?.id ?: match.varietyId,
                notes = patch.notes ?: match.notes,
            )
            PlannedSeedCode(row.line, match.code, ImportAction.UPDATE, issues, updated)
        } else {
            val label = patch.label ?: variety?.name ?: patch.varietyName
            if (label == null) {
                issues += CsvIssue(row.line, CsvIssueKind.LABEL_MISSING, SeedCodeCsvColumns.LABEL)
                PlannedSeedCode(row.line, patch.code, ImportAction.SKIP, issues, null)
            } else {
                val created = SeedCode(code = patch.code, varietyId = variety?.id, label = label, notes = patch.notes)
                PlannedSeedCode(row.line, patch.code, ImportAction.INSERT, issues, created)
            }
        }
    }
    return SeedCodeImportPlan(rows)
}

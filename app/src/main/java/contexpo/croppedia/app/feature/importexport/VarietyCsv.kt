package contexpo.croppedia.app.feature.importexport

import contexpo.croppedia.app.core.csv.Csv
import contexpo.croppedia.app.core.text.formatDecimal
import contexpo.croppedia.app.core.text.joinMultiValue
import contexpo.croppedia.app.core.text.normalizeForSearch
import contexpo.croppedia.app.core.text.parseMultiValue
import contexpo.croppedia.app.data.model.Variety

/**
 * `varieties.csv` format: column names, parsing with validation, and export.
 * Natural key: `name` (compared normalized: trim, lowercase, no accents).
 */

private fun column(name: String, read: (Variety) -> String): Pair<String, (Variety) -> String> = name to read

/** Column of the export in file order, with the way to read it from a [Variety]. */
private val EXPORT_COLUMNS: List<Pair<String, (Variety) -> String>> = listOf(
    column("name") { it.name },
    column("species") { it.species.orEmpty() },
    column("family") { it.family.orEmpty() },
    column("category") { it.category.orEmpty() },
    column("description") { it.description.orEmpty() },
    column("cultivationNotes") { it.cultivationNotes.orEmpty() },
    column("sowingMonths") { it.sowingMonths.sorted().joinToString("|") },
    column("transplantMonths") { it.transplantMonths.sorted().joinToString("|") },
    column("harvestMonths") { it.harvestMonths.sorted().joinToString("|") },
    column("sowingDepthCm") { it.sowingDepthCm?.let(::formatDecimal).orEmpty() },
    column("spacingPlantCm") { it.spacingPlantCm?.toString().orEmpty() },
    column("spacingRowCm") { it.spacingRowCm?.toString().orEmpty() },
    column("sunExposure") { it.sunExposure.orEmpty() },
    column("waterNeeds") { it.waterNeeds.orEmpty() },
    column("soilNotes") { it.soilNotes.orEmpty() },
    column("germinationDaysMin") { it.germinationDaysMin?.toString().orEmpty() },
    column("germinationDaysMax") { it.germinationDaysMax?.toString().orEmpty() },
    column("harvestDaysMin") { it.harvestDaysMin?.toString().orEmpty() },
    column("harvestDaysMax") { it.harvestDaysMax?.toString().orEmpty() },
    column("companions") { it.companions.orEmpty() },
    column("antagonists") { it.antagonists.orEmpty() },
    column("pestsDiseases") { it.pestsDiseases.orEmpty() },
    column("seedSource") { it.seedSource.orEmpty() },
    column("tags") { it.tags.orEmpty() },
    column("notes") { it.notes.orEmpty() },
)

object VarietyCsvColumns {
    const val NAME = "name"
    val ALL: List<String> = EXPORT_COLUMNS.map { it.first }
}

// --- Export ---------------------------------------------------------------------------

/** Same format the importer reads, so an export can be re-imported (backup / round trip). */
fun varietiesToCsv(varieties: List<Variety>): String =
    Csv.write(
        header = VarietyCsvColumns.ALL,
        rows = varieties.map { variety -> EXPORT_COLUMNS.map { (_, read) -> read(variety) } },
    )

private val TEMPLATE_EXAMPLE = Variety(
    name = "Pomodoro Cuore di Bue",
    species = "Solanum lycopersicum",
    family = "Solanaceae",
    category = "ortaggio",
    description = "Varietà a frutto grosso, polposo e poco acido.",
    cultivationNotes = "Semina in semenzaio a caldo, trapianto dopo le ultime gelate.",
    sowingMonths = setOf(2, 3),
    transplantMonths = setOf(5),
    harvestMonths = setOf(7, 8, 9),
    sowingDepthCm = 0.5f,
    spacingPlantCm = 50,
    spacingRowCm = 100,
    sunExposure = "pieno sole",
    waterNeeds = "alto",
    soilNotes = "terreno ricco e drenato",
    germinationDaysMin = 6,
    germinationDaysMax = 10,
    harvestDaysMin = 90,
    harvestDaysMax = 120,
    companions = "basilico|carota",
    antagonists = "patata|finocchio",
    pestsDiseases = "peronospora|dorifora",
    seedSource = "Fornitore X",
    tags = "tradizionale|grosso",
)

/** Header plus one example row, for people to start from. */
fun varietyCsvTemplate(): String = varietiesToCsv(listOf(TEMPLATE_EXAMPLE))

// --- Parsing ---------------------------------------------------------------------------

enum class CsvIssueKind {
    // varieties.csv
    NAME_MISSING,
    DUPLICATE_IN_FILE,
    INVALID_NUMBER,
    INVALID_MONTH,
    RANGE,
    TOO_MANY_COLUMNS,

    // seedcodes.csv
    CODE_MISSING,
    DUPLICATE_CODE_IN_FILE,
    LABEL_MISSING,

    /** Not an error: the row is imported, but without a linked variety. */
    UNKNOWN_VARIETY,
}

/** Problem found in a data row. [column] and [value] say where, when it applies. */
data class CsvIssue(
    val line: Int,
    val kind: CsvIssueKind,
    val column: String? = null,
    val value: String? = null,
)

/** The whole file cannot be imported. */
enum class CsvFileError { EMPTY, MISSING_NAME_COLUMN, MISSING_CODE_COLUMN }

/**
 * Values of one CSV row. `null` means "column absent or cell empty": on update such a field is
 * left untouched, so an import never erases data.
 */
data class VarietyPatch(
    val name: String,
    val species: String? = null,
    val family: String? = null,
    val category: String? = null,
    val description: String? = null,
    val cultivationNotes: String? = null,
    val sowingMonths: Set<Int>? = null,
    val transplantMonths: Set<Int>? = null,
    val harvestMonths: Set<Int>? = null,
    val sowingDepthCm: Float? = null,
    val spacingPlantCm: Int? = null,
    val spacingRowCm: Int? = null,
    val sunExposure: String? = null,
    val waterNeeds: String? = null,
    val soilNotes: String? = null,
    val germinationDaysMin: Int? = null,
    val germinationDaysMax: Int? = null,
    val harvestDaysMin: Int? = null,
    val harvestDaysMax: Int? = null,
    val companions: String? = null,
    val antagonists: String? = null,
    val pestsDiseases: String? = null,
    val seedSource: String? = null,
    val tags: String? = null,
    val notes: String? = null,
)

/** A data row: [patch] is `null` when it has [issues] and will be skipped. */
data class ParsedRow(
    val line: Int,
    val name: String,
    val patch: VarietyPatch?,
    val issues: List<CsvIssue>,
)

data class ParsedVarietyCsv(
    val delimiter: Char,
    /** Recognized columns present in the file. */
    val knownColumns: List<String>,
    /** Header names that are not part of the format (ignored). */
    val unknownColumns: List<String>,
    val rows: List<ParsedRow>,
    val fileError: CsvFileError? = null,
)

/**
 * Parses and validates the text of a varieties CSV: delimiter auto-detected (`;` default),
 * column order free, missing columns allowed, unknown columns reported and ignored.
 *
 * @throws contexpo.croppedia.app.core.csv.CsvFormatException if a quoted field is never closed.
 */
fun parseVarietyCsv(text: String): ParsedVarietyCsv {
    val delimiter = Csv.detectDelimiter(text)
    val records = Csv.parse(text, delimiter)
    if (records.isEmpty()) {
        return ParsedVarietyCsv(delimiter, emptyList(), emptyList(), emptyList(), CsvFileError.EMPTY)
    }

    val header = records.first().fields
    val canonicalByLowercase = VarietyCsvColumns.ALL.associateBy { it.lowercase() }
    val columnAt: List<String?> = header.map { canonicalByLowercase[it.trim().lowercase()] }
    val unknown = header.filterIndexed { index, cell -> columnAt[index] == null && cell.isNotBlank() }.map { it.trim() }
    val known = columnAt.filterNotNull().distinct()

    if (VarietyCsvColumns.NAME !in known) {
        return ParsedVarietyCsv(delimiter, known, unknown, emptyList(), CsvFileError.MISSING_NAME_COLUMN)
    }

    // If a column is repeated, the first one wins.
    val indexOfColumn = known.associateWith { column -> columnAt.indexOf(column) }
    val seenNames = mutableSetOf<String>()
    val rows = mutableListOf<ParsedRow>()

    for (record in records.drop(1)) {
        if (record.fields.all { it.isBlank() }) continue

        val values = indexOfColumn.mapValues { (_, index) -> record.fields.getOrNull(index).orEmpty() }
        val issues = mutableListOf<CsvIssue>()
        if (record.fields.drop(header.size).any { it.isNotBlank() }) {
            issues += CsvIssue(record.line, CsvIssueKind.TOO_MANY_COLUMNS)
        }

        val patch = buildPatch(record.line, values, issues)
        val name = values[VarietyCsvColumns.NAME].orEmpty().trim()
        if (patch != null && !seenNames.add(name.normalizeForSearch())) {
            issues += CsvIssue(record.line, CsvIssueKind.DUPLICATE_IN_FILE, VarietyCsvColumns.NAME, name)
        }
        rows += ParsedRow(record.line, name, if (issues.isEmpty()) patch else null, issues)
    }
    return ParsedVarietyCsv(delimiter, known, unknown, rows)
}

/** Builds the patch for a row, adding any problem to [issues]. Returns `null` if the name is missing. */
private fun buildPatch(line: Int, values: Map<String, String>, issues: MutableList<CsvIssue>): VarietyPatch? {
    fun text(column: String): String? = values[column]?.trim()?.takeIf { it.isNotEmpty() }

    fun multi(column: String): String? = joinMultiValue(parseMultiValue(values[column]))

    fun months(column: String): Set<Int>? {
        val raw = text(column) ?: return null
        return when (val result = parseMonthList(raw)) {
            is MonthListResult.Months -> result.months.takeIf { it.isNotEmpty() }
            is MonthListResult.Invalid -> {
                issues += CsvIssue(line, CsvIssueKind.INVALID_MONTH, column, result.token)
                null
            }
        }
    }

    fun whole(column: String): Int? {
        val raw = text(column) ?: return null
        val number = raw.toIntOrNull()?.takeIf { it >= 0 }
        if (number == null) issues += CsvIssue(line, CsvIssueKind.INVALID_NUMBER, column, raw)
        return number
    }

    fun decimal(column: String): Float? {
        val raw = text(column) ?: return null
        val number = raw.replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() && it >= 0f }
        if (number == null) issues += CsvIssue(line, CsvIssueKind.INVALID_NUMBER, column, raw)
        return number
    }

    fun checkRange(minColumn: String, maxColumn: String, min: Int?, max: Int?) {
        if (min != null && max != null && min > max) {
            issues += CsvIssue(line, CsvIssueKind.RANGE, maxColumn, minColumn)
        }
    }

    val name = text(VarietyCsvColumns.NAME)
    if (name == null) {
        issues += CsvIssue(line, CsvIssueKind.NAME_MISSING, VarietyCsvColumns.NAME)
        return null
    }

    val germinationMin = whole("germinationDaysMin")
    val germinationMax = whole("germinationDaysMax")
    val harvestMin = whole("harvestDaysMin")
    val harvestMax = whole("harvestDaysMax")
    checkRange("germinationDaysMin", "germinationDaysMax", germinationMin, germinationMax)
    checkRange("harvestDaysMin", "harvestDaysMax", harvestMin, harvestMax)

    return VarietyPatch(
        name = name,
        species = text("species"),
        family = text("family"),
        category = text("category"),
        description = text("description"),
        cultivationNotes = text("cultivationNotes"),
        sowingMonths = months("sowingMonths"),
        transplantMonths = months("transplantMonths"),
        harvestMonths = months("harvestMonths"),
        sowingDepthCm = decimal("sowingDepthCm"),
        spacingPlantCm = whole("spacingPlantCm"),
        spacingRowCm = whole("spacingRowCm"),
        sunExposure = text("sunExposure"),
        waterNeeds = text("waterNeeds"),
        soilNotes = text("soilNotes"),
        germinationDaysMin = germinationMin,
        germinationDaysMax = germinationMax,
        harvestDaysMin = harvestMin,
        harvestDaysMax = harvestMax,
        companions = multi("companions"),
        antagonists = multi("antagonists"),
        pestsDiseases = text("pestsDiseases"),
        seedSource = text("seedSource"),
        tags = multi("tags"),
        notes = text("notes"),
    )
}

// --- Months ------------------------------------------------------------------------------

sealed interface MonthListResult {
    data class Months(val months: Set<Int>) : MonthListResult

    /** [token] is the first item that is neither a number 1-12 nor an Italian month name. */
    data class Invalid(val token: String) : MonthListResult
}

private val ITALIAN_MONTHS = listOf(
    "gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno",
    "luglio", "agosto", "settembre", "ottobre", "novembre", "dicembre",
)

/** Accepts full names and three-letter abbreviations ("mar", "apr"), plus "sett". */
private val MONTH_LOOKUP: Map<String, Int> = buildMap {
    ITALIAN_MONTHS.forEachIndexed { index, name ->
        put(name, index + 1)
        put(name.take(3), index + 1)
    }
    put("sett", 9)
}

/** Parses `3|4|5` or `mar|apr|mag` (also `,` as separator, case and accents ignored). */
fun parseMonthList(raw: String): MonthListResult {
    val months = sortedSetOf<Int>()
    for (token in raw.split('|', ',').map { it.trim() }.filter { it.isNotEmpty() }) {
        val month = token.toIntOrNull()?.takeIf { it in 1..12 } ?: MONTH_LOOKUP[token.normalizeForSearch()]
        if (month == null) return MonthListResult.Invalid(token)
        months += month
    }
    return MonthListResult.Months(months)
}

// --- Import plan -------------------------------------------------------------------------

enum class ImportAction { INSERT, UPDATE, SKIP }

data class PlannedRow(
    val line: Int,
    val name: String,
    val action: ImportAction,
    val issues: List<CsvIssue>,
    val patch: VarietyPatch?,
    /** The variety that will be updated, for [ImportAction.UPDATE]. */
    val existing: Variety?,
)

/** What an import would do, computed without touching the database. */
data class VarietyImportPlan(val rows: List<PlannedRow>) {
    val insertCount: Int get() = rows.count { it.action == ImportAction.INSERT }
    val updateCount: Int get() = rows.count { it.action == ImportAction.UPDATE }
    val skipped: List<PlannedRow> get() = rows.filter { it.action == ImportAction.SKIP }
    val importableCount: Int get() = insertCount + updateCount
}

/** Decides for each valid row whether it creates a variety or updates the one with the same name. */
fun buildImportPlan(parsed: ParsedVarietyCsv, existing: List<Variety>): VarietyImportPlan {
    val byKey = existing.associateBy { it.name.normalizeForSearch() }
    val rows = parsed.rows.map { row ->
        val patch = row.patch
        if (patch == null) {
            PlannedRow(row.line, row.name, ImportAction.SKIP, row.issues, null, null)
        } else {
            val match = byKey[patch.name.normalizeForSearch()]
            val action = if (match == null) ImportAction.INSERT else ImportAction.UPDATE
            PlannedRow(row.line, patch.name, action, row.issues, patch, match)
        }
    }
    return VarietyImportPlan(rows)
}

fun VarietyPatch.toNewVariety(now: Long): Variety = Variety(
    name = name,
    species = species,
    family = family,
    category = category,
    description = description,
    cultivationNotes = cultivationNotes,
    sowingMonths = sowingMonths.orEmpty(),
    transplantMonths = transplantMonths.orEmpty(),
    harvestMonths = harvestMonths.orEmpty(),
    sowingDepthCm = sowingDepthCm,
    spacingPlantCm = spacingPlantCm,
    spacingRowCm = spacingRowCm,
    sunExposure = sunExposure,
    waterNeeds = waterNeeds,
    soilNotes = soilNotes,
    germinationDaysMin = germinationDaysMin,
    germinationDaysMax = germinationDaysMax,
    harvestDaysMin = harvestDaysMin,
    harvestDaysMax = harvestDaysMax,
    companions = companions,
    antagonists = antagonists,
    pestsDiseases = pestsDiseases,
    seedSource = seedSource,
    tags = tags,
    notes = notes,
    createdAt = now,
    updatedAt = now,
)

/**
 * Update: only the fields present and non-empty in the CSV overwrite the stored ones;
 * everything else, including the stored name spelling, stays as it is.
 */
fun VarietyPatch.applyTo(existing: Variety, now: Long): Variety = existing.copy(
    species = species ?: existing.species,
    family = family ?: existing.family,
    category = category ?: existing.category,
    description = description ?: existing.description,
    cultivationNotes = cultivationNotes ?: existing.cultivationNotes,
    sowingMonths = sowingMonths ?: existing.sowingMonths,
    transplantMonths = transplantMonths ?: existing.transplantMonths,
    harvestMonths = harvestMonths ?: existing.harvestMonths,
    sowingDepthCm = sowingDepthCm ?: existing.sowingDepthCm,
    spacingPlantCm = spacingPlantCm ?: existing.spacingPlantCm,
    spacingRowCm = spacingRowCm ?: existing.spacingRowCm,
    sunExposure = sunExposure ?: existing.sunExposure,
    waterNeeds = waterNeeds ?: existing.waterNeeds,
    soilNotes = soilNotes ?: existing.soilNotes,
    germinationDaysMin = germinationDaysMin ?: existing.germinationDaysMin,
    germinationDaysMax = germinationDaysMax ?: existing.germinationDaysMax,
    harvestDaysMin = harvestDaysMin ?: existing.harvestDaysMin,
    harvestDaysMax = harvestDaysMax ?: existing.harvestDaysMax,
    companions = companions ?: existing.companions,
    antagonists = antagonists ?: existing.antagonists,
    pestsDiseases = pestsDiseases ?: existing.pestsDiseases,
    seedSource = seedSource ?: existing.seedSource,
    tags = tags ?: existing.tags,
    notes = notes ?: existing.notes,
    updatedAt = now,
)

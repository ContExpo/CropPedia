package contexpo.croppedia.app.feature.importexport

import contexpo.croppedia.app.data.model.Variety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VarietyCsvTest {

    private fun months(raw: String) = (parseMonthList(raw) as MonthListResult.Months).months

    // --- months ---

    @Test
    fun months_acceptsNumbers() {
        assertEquals(setOf(3, 4, 5), months("3|4|5"))
        assertEquals(setOf(3), months("03"))
    }

    @Test
    fun months_acceptsItalianAbbreviationsAndFullNamesIgnoringCase() {
        assertEquals(setOf(3, 4, 5), months("mar|apr|mag"))
        assertEquals(setOf(1, 2, 12), months("Gennaio|FEB|dic"))
        assertEquals(setOf(9), months("sett"))
    }

    @Test
    fun months_mixedNumbersAndNamesAndSpaces() {
        assertEquals(setOf(2, 3, 4), months(" 2 | mar |apr "))
    }

    @Test
    fun months_reportsTheFirstInvalidToken() {
        assertEquals(MonthListResult.Invalid("13"), parseMonthList("3|13|4"))
        assertEquals(MonthListResult.Invalid("foo"), parseMonthList("mar|foo"))
        assertEquals(MonthListResult.Invalid("0"), parseMonthList("0"))
    }

    // --- header handling ---

    @Test
    fun parse_columnsInAnyOrderAndMissingColumnsAreFine() {
        val parsed = parseVarietyCsv("species;name\nSolanum lycopersicum;Pomodoro\n")
        assertNull(parsed.fileError)
        val patch = parsed.rows.single().patch!!
        assertEquals("Pomodoro", patch.name)
        assertEquals("Solanum lycopersicum", patch.species)
        assertNull(patch.family)
    }

    @Test
    fun parse_unknownColumnsAreReportedAndIgnored() {
        val parsed = parseVarietyCsv("name;colore;foo\nPomodoro;rosso;x\n")
        assertEquals(listOf("colore", "foo"), parsed.unknownColumns)
        assertEquals(listOf("name"), parsed.knownColumns)
        assertEquals(1, parsed.rows.size)
        assertTrue(parsed.rows.single().issues.isEmpty())
    }

    @Test
    fun parse_headerNamesAreCaseInsensitive() {
        val parsed = parseVarietyCsv("Name;CultivationNotes\nPomodoro;Tutorare\n")
        assertEquals("Tutorare", parsed.rows.single().patch!!.cultivationNotes)
    }

    @Test
    fun parse_missingNameColumnIsAFileError() {
        assertEquals(CsvFileError.MISSING_NAME_COLUMN, parseVarietyCsv("species;family\nx;y\n").fileError)
    }

    @Test
    fun parse_emptyFileIsAFileError() {
        assertEquals(CsvFileError.EMPTY, parseVarietyCsv("").fileError)
        assertEquals(CsvFileError.EMPTY, parseVarietyCsv("\n\n").fileError)
    }

    @Test
    fun parse_headerOnlyHasNoRows() {
        val parsed = parseVarietyCsv("name;species\n")
        assertNull(parsed.fileError)
        assertTrue(parsed.rows.isEmpty())
    }

    @Test
    fun parse_commaSeparatedFileIsDetected() {
        val parsed = parseVarietyCsv("name,species\nPomodoro,Solanum\n")
        assertEquals(',', parsed.delimiter)
        assertEquals("Solanum", parsed.rows.single().patch!!.species)
    }

    // --- row validation ---

    @Test
    fun parse_rowWithoutNameIsSkippedWithItsLineNumber() {
        val parsed = parseVarietyCsv("name;species\nPomodoro;a\n;b\n")
        val row = parsed.rows[1]
        assertNull(row.patch)
        assertEquals(listOf(CsvIssue(3, CsvIssueKind.NAME_MISSING, "name")), row.issues)
    }

    @Test
    fun parse_invalidNumbersAndMonthsAreReportedPerColumn() {
        val parsed = parseVarietyCsv("name;sowingMonths;sowingDepthCm;spacingPlantCm\nPomodoro;marzo|xx;abc;-5\n")
        val row = parsed.rows.single()
        assertNull(row.patch)
        assertEquals(
            setOf(
                CsvIssue(2, CsvIssueKind.INVALID_MONTH, "sowingMonths", "xx"),
                CsvIssue(2, CsvIssueKind.INVALID_NUMBER, "sowingDepthCm", "abc"),
                CsvIssue(2, CsvIssueKind.INVALID_NUMBER, "spacingPlantCm", "-5"),
            ),
            row.issues.toSet(),
        )
    }

    @Test
    fun parse_decimalCommaIsAccepted() {
        val parsed = parseVarietyCsv("name;sowingDepthCm\nPomodoro;\"0,5\"\n")
        assertEquals(0.5f, parsed.rows.single().patch!!.sowingDepthCm)
    }

    @Test
    fun parse_rangeWithMinAboveMaxIsAnIssue() {
        val parsed = parseVarietyCsv("name;harvestDaysMin;harvestDaysMax\nPomodoro;120;90\n")
        assertEquals(CsvIssueKind.RANGE, parsed.rows.single().issues.single().kind)
    }

    @Test
    fun parse_repeatedNameInTheFileSkipsTheLaterRow() {
        val parsed = parseVarietyCsv("name\nBasilico\nbasílico \nCarota\n")
        assertNotNull(parsed.rows[0].patch)
        assertNull(parsed.rows[1].patch)
        assertEquals(CsvIssueKind.DUPLICATE_IN_FILE, parsed.rows[1].issues.single().kind)
        assertNotNull(parsed.rows[2].patch)
    }

    @Test
    fun parse_extraNonEmptyCellsBeyondTheHeaderAreAnIssue() {
        val parsed = parseVarietyCsv("name;species\nPomodoro;a;surplus\n")
        assertEquals(CsvIssueKind.TOO_MANY_COLUMNS, parsed.rows.single().issues.single().kind)
    }

    @Test
    fun parse_shortRowsAndBlankRowsAreTolerated() {
        val parsed = parseVarietyCsv("name;species;family\nPomodoro\n;;\nCarota;Daucus\n")
        assertEquals(2, parsed.rows.size)
        assertTrue(parsed.rows.all { it.issues.isEmpty() })
    }

    @Test
    fun parse_multiValueFieldsAreStoredWithPipe() {
        val parsed = parseVarietyCsv("name;companions;tags\nPomodoro;\"basilico, carota\";grosso|tradizionale\n")
        val patch = parsed.rows.single().patch!!
        assertEquals("basilico|carota", patch.companions)
        assertEquals("grosso|tradizionale", patch.tags)
    }

    // --- import plan ---

    @Test
    fun plan_newNamesAreInsertedExistingOnesUpdatedBrokenOnesSkipped() {
        val existing = listOf(Variety(id = 1, name = "Pomodoro Cuore di Bue"))
        val parsed = parseVarietyCsv("name;species\npomodoro cuore di bué;x\nBasilico;y\n;z\n")
        val plan = buildImportPlan(parsed, existing)

        assertEquals(listOf(ImportAction.UPDATE, ImportAction.INSERT, ImportAction.SKIP), plan.rows.map { it.action })
        assertEquals(1, plan.insertCount)
        assertEquals(1, plan.updateCount)
        assertEquals(1, plan.skipped.size)
        assertEquals(2, plan.importableCount)
    }

    @Test
    fun update_changesOnlyNonEmptyCsvFieldsAndKeepsTheRest() {
        val existing = Variety(
            id = 7,
            name = "Pomodoro Cuore di Bue",
            species = "Solanum lycopersicum",
            family = "Solanaceae",
            sowingMonths = setOf(2, 3),
            harvestMonths = setOf(7, 8),
            sowingDepthCm = 0.5f,
            notes = "mie note",
            createdAt = 100L,
            updatedAt = 100L,
        )
        // Empty family and notes cells, and no harvestMonths column: all must stay as they are.
        val parsed = parseVarietyCsv("name;species;family;sowingMonths;notes\nPOMODORO CUORE DI BUE;S. lycopersicum;;mar|apr;\n")
        val row = buildImportPlan(parsed, listOf(existing)).rows.single()

        val updated = row.patch!!.applyTo(row.existing!!, now = 500L)

        assertEquals(7L, updated.id)
        assertEquals("Pomodoro Cuore di Bue", updated.name)
        assertEquals("S. lycopersicum", updated.species)
        assertEquals("Solanaceae", updated.family)
        assertEquals(setOf(3, 4), updated.sowingMonths)
        assertEquals(setOf(7, 8), updated.harvestMonths)
        assertEquals(0.5f, updated.sowingDepthCm)
        assertEquals("mie note", updated.notes)
        assertEquals(100L, updated.createdAt)
        assertEquals(500L, updated.updatedAt)
    }

    @Test
    fun insert_buildsANewVarietyWithEmptyDefaults() {
        val parsed = parseVarietyCsv("name;sowingMonths\nBasilico;mar|apr\n")
        val variety = parsed.rows.single().patch!!.toNewVariety(now = 42L)

        assertEquals("Basilico", variety.name)
        assertEquals("basilico", variety.nameNormalized)
        assertEquals(setOf(3, 4), variety.sowingMonths)
        assertEquals(emptySet<Int>(), variety.harvestMonths)
        assertEquals(42L, variety.createdAt)
    }

    // --- export / template ---

    @Test
    fun export_thenParse_roundTripsEveryField() {
        val original = Variety(
            name = "Pomodoro; \"Cuore\" di Bue",
            species = "Solanum lycopersicum",
            family = "Solanaceae",
            category = "ortaggio",
            description = "Su due\nrighe, con virgola",
            cultivationNotes = "Tutorare",
            sowingMonths = setOf(2, 3),
            transplantMonths = setOf(5),
            harvestMonths = setOf(7, 8, 9),
            sowingDepthCm = 0.5f,
            spacingPlantCm = 50,
            spacingRowCm = 100,
            sunExposure = "pieno sole",
            waterNeeds = "alto",
            soilNotes = "drenato",
            germinationDaysMin = 6,
            germinationDaysMax = 10,
            harvestDaysMin = 90,
            harvestDaysMax = 120,
            companions = "basilico|carota",
            antagonists = "patata|finocchio",
            pestsDiseases = "peronospora",
            seedSource = "Fornitore X",
            tags = "grosso|tradizionale",
            notes = "Ottimo",
        )
        val minimal = Variety(name = "Basilico")

        val parsed = parseVarietyCsv(varietiesToCsv(listOf(original, minimal)))

        assertNull(parsed.fileError)
        assertTrue(parsed.unknownColumns.isEmpty())
        val rebuilt = parsed.rows.map { it.patch!!.toNewVariety(now = 0L) }
        assertEquals(original.copy(createdAt = 0L, updatedAt = 0L), rebuilt[0])
        assertEquals(minimal.copy(createdAt = 0L, updatedAt = 0L), rebuilt[1])
    }

    @Test
    fun export_headerHasAllColumnsInTheDocumentedOrder() {
        val header = varietiesToCsv(emptyList()).removePrefix("﻿").trimEnd()
        assertEquals(
            "name;species;family;category;description;cultivationNotes;sowingMonths;transplantMonths;harvestMonths;" +
                "sowingDepthCm;spacingPlantCm;spacingRowCm;sunExposure;waterNeeds;soilNotes;germinationDaysMin;" +
                "germinationDaysMax;harvestDaysMin;harvestDaysMax;companions;antagonists;pestsDiseases;seedSource;tags;notes",
            header,
        )
    }

    @Test
    fun template_isValidAndImportsOneVariety() {
        val parsed = parseVarietyCsv(varietyCsvTemplate())
        assertNull(parsed.fileError)
        assertTrue(parsed.unknownColumns.isEmpty())
        val plan = buildImportPlan(parsed, emptyList())
        assertEquals(1, plan.insertCount)
        assertEquals(0, plan.skipped.size)
    }
}

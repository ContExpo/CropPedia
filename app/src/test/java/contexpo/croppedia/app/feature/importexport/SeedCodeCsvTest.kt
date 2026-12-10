package contexpo.croppedia.app.feature.importexport

import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.Variety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedCodeCsvTest {

    private val tomato = Variety(id = 1, name = "Pomodoro Cuore di Bue")
    private val basil = Variety(id = 2, name = "Basilico genovese")
    private val varieties = listOf(tomato, basil)

    private fun plan(csv: String, existing: List<SeedCode> = emptyList()) =
        buildSeedCodeImportPlan(parseSeedCodeCsv(csv), existing, varieties)

    // --- parsing ---

    @Test
    fun parse_columnsInAnyOrderAndMissingColumnsAreFine() {
        val parsed = parseSeedCodeCsv("label;code\nPomodoro S. Marzano;P3\n")
        assertNull(parsed.fileError)
        assertEquals(SeedCodePatch(code = "P3", label = "Pomodoro S. Marzano"), parsed.rows.single().patch)
    }

    @Test
    fun parse_missingCodeColumnIsAFileError() {
        assertEquals(CsvFileError.MISSING_CODE_COLUMN, parseSeedCodeCsv("label;notes\nx;y\n").fileError)
    }

    @Test
    fun parse_emptyFileIsAFileError() {
        assertEquals(CsvFileError.EMPTY, parseSeedCodeCsv("").fileError)
    }

    @Test
    fun parse_unknownColumnsAreReportedAndIgnored() {
        val parsed = parseSeedCodeCsv("code;colore\nP3;rosso\n")
        assertEquals(listOf("colore"), parsed.unknownColumns)
        assertTrue(parsed.rows.single().issues.isEmpty())
    }

    @Test
    fun parse_rowWithoutCodeIsSkippedWithItsLine() {
        val parsed = parseSeedCodeCsv("code;label\nP3;a\n;b\n")
        assertNull(parsed.rows[1].patch)
        assertEquals(listOf(CsvIssue(3, CsvIssueKind.CODE_MISSING, "code")), parsed.rows[1].issues)
    }

    @Test
    fun parse_repeatedCodeIgnoringCaseSkipsTheLaterRow() {
        val parsed = parseSeedCodeCsv("code\nP3\np3\nB1\n")
        assertEquals(CsvIssueKind.DUPLICATE_CODE_IN_FILE, parsed.rows[1].issues.single().kind)
        assertNull(parsed.rows[1].patch)
        assertTrue(parsed.rows[2].patch != null)
    }

    @Test
    fun parse_blankRowsAreIgnoredAndCommaFilesAreDetected() {
        val parsed = parseSeedCodeCsv("code,label\n\nP3,Pomodoro\n,,\n")
        assertEquals(',', parsed.delimiter)
        assertEquals(1, parsed.rows.size)
    }

    // --- plan ---

    @Test
    fun plan_newCodeLinksTheVarietyFoundByNormalizedName() {
        val row = plan("code;label;varietyName\nP3;Pomodoro S. Marzano;pomodoro cuore di bué\n").rows.single()
        assertEquals(ImportAction.INSERT, row.action)
        assertEquals(SeedCode("P3", 1, "Pomodoro S. Marzano", null), row.result)
        assertTrue(row.issues.isEmpty())
    }

    @Test
    fun plan_labelFallsBackToTheVarietyName() {
        val row = plan("code;varietyName\nB1;Basilico genovese\n").rows.single()
        assertEquals(SeedCode("B1", 2, "Basilico genovese", null), row.result)
    }

    @Test
    fun plan_unknownVarietyIsImportedWithoutLinkAndReported() {
        val row = plan("code;label;varietyName\nX1;;Cavolo nero\n").rows.single()
        assertEquals(ImportAction.INSERT, row.action)
        assertEquals(SeedCode("X1", null, "Cavolo nero", null), row.result)
        assertEquals(listOf(CsvIssue(2, CsvIssueKind.UNKNOWN_VARIETY, "varietyName", "Cavolo nero")), row.issues)
    }

    @Test
    fun plan_newCodeWithNothingToUseAsLabelIsSkipped() {
        val row = plan("code;notes\nX1;solo note\n").rows.single()
        assertEquals(ImportAction.SKIP, row.action)
        assertNull(row.result)
        assertEquals(CsvIssueKind.LABEL_MISSING, row.issues.single().kind)
    }

    @Test
    fun plan_existingCodeIsUpdatedOnlyWhereTheCsvHasValues_ignoringCase() {
        val existing = listOf(SeedCode("P3", 1, "Pomodoro", "mie note"))
        val row = plan("code;label;varietyName;notes\np3;;;\n", existing).rows.single()
        assertEquals(ImportAction.UPDATE, row.action)
        assertEquals(existing.single(), row.result)

        val changed = plan("code;label;notes\nP3;Pomodoro rosso;\n", existing).rows.single()
        assertEquals(SeedCode("P3", 1, "Pomodoro rosso", "mie note"), changed.result)
    }

    @Test
    fun plan_updateWithUnknownVarietyKeepsTheCurrentLink() {
        val existing = listOf(SeedCode("P3", 1, "Pomodoro"))
        val row = plan("code;varietyName\nP3;Non esiste\n", existing).rows.single()
        assertEquals(1L, row.result?.varietyId)
        assertEquals(CsvIssueKind.UNKNOWN_VARIETY, row.issues.single().kind)
    }

    @Test
    fun plan_counts() {
        val existing = listOf(SeedCode("P3", null, "Pomodoro"))
        val plan = plan("code;label\nP3;Pomodoro\nB1;Basilico\n;senza sigla\n", existing)
        assertEquals(1, plan.insertCount)
        assertEquals(1, plan.updateCount)
        assertEquals(1, plan.skipped.size)
        assertEquals(2, plan.importableCount)
    }

    // --- export / template ---

    @Test
    fun export_thenImport_roundTripsEveryCode() {
        val codes = listOf(
            SeedCode("P3", 1, "Pomodoro S. Marzano", "semi 2025; ottimi"),
            SeedCode("B1", null, "Basilico", null),
            SeedCode("C9", 2, "Basilico \"grande\"", "riga\ndue"),
        )
        val rebuilt = plan(seedCodesToCsv(codes, varieties)).rows.map { it.result }
        assertEquals(codes, rebuilt)
    }

    @Test
    fun export_header() {
        assertEquals("code;label;varietyName;notes", seedCodesToCsv(emptyList(), varieties).removePrefix("﻿").trim())
    }

    @Test
    fun template_isValidAndImportsOneCode() {
        val plan = plan(seedCodeCsvTemplate())
        assertEquals(1, plan.insertCount)
        assertEquals(1L, plan.rows.single().result?.varietyId)
        assertTrue(plan.skipped.isEmpty())
    }
}

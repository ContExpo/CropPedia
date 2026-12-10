package contexpo.croppedia.app.core.csv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvTest {

    private fun fields(text: String, delimiter: Char = Csv.detectDelimiter(text)) =
        Csv.parse(text, delimiter).map { it.fields }

    // --- parse ---

    @Test
    fun parse_splitsRowsAndFields() {
        assertEquals(listOf(listOf("a", "b"), listOf("1", "2")), fields("a;b\n1;2\n"))
    }

    @Test
    fun parse_handlesCrLfAndMissingFinalNewline() {
        assertEquals(listOf(listOf("a", "b"), listOf("1", "2")), fields("a;b\r\n1;2"))
    }

    @Test
    fun parse_ignoresLeadingBom() {
        assertEquals(listOf(listOf("name", "species")), fields("﻿name;species\n"))
    }

    @Test
    fun parse_quotedFieldKeepsDelimiterQuotesAndLineBreaks() {
        val text = "name;notes\n\"Pomodoro; grosso\";\"dice \"\"ok\"\"\nsu due righe\"\n"
        assertEquals(
            listOf(listOf("name", "notes"), listOf("Pomodoro; grosso", "dice \"ok\"\nsu due righe")),
            fields(text),
        )
    }

    @Test
    fun parse_keepsEmptyFieldsIncludingTrailingOnes() {
        assertEquals(listOf(listOf("a", "", "c", "")), fields("a;;c;"))
    }

    @Test
    fun parse_skipsBlankLinesButKeepsLineNumbers() {
        val records = Csv.parse("a;b\n\n1;2\n\n\n3;4\n", ';')
        assertEquals(listOf(1, 3, 6), records.map { it.line })
    }

    @Test
    fun parse_lineNumberCountsLinesInsideQuotes() {
        val records = Csv.parse("a\n\"x\ny\"\nb\n", ';')
        assertEquals(listOf(1, 2, 4), records.map { it.line })
    }

    @Test
    fun parse_unterminatedQuoteReportsWhereItStarted() {
        val error = assertThrows(CsvFormatException::class.java) { Csv.parse("a;b\n1;\"oops\n2;3\n", ';') }
        assertEquals(2, error.line)
    }

    @Test
    fun parse_emptyTextHasNoRecords() {
        assertTrue(Csv.parse("", ';').isEmpty())
    }

    // --- delimiter ---

    @Test
    fun detectDelimiter_defaultsToSemicolon() {
        assertEquals(';', Csv.detectDelimiter("name;species\n1,5;x"))
        assertEquals(';', Csv.detectDelimiter(""))
    }

    @Test
    fun detectDelimiter_picksCommaWhenHeaderUsesIt() {
        assertEquals(',', Csv.detectDelimiter("name,species,family\nPomodoro;x,y"))
    }

    @Test
    fun detectDelimiter_ignoresDelimitersInsideQuotes() {
        assertEquals(';', Csv.detectDelimiter("\"a,b,c\";d\n1;2"))
    }

    // --- write ---

    @Test
    fun write_quotesOnlyWhenNeededAndEndsLinesWithCrLf() {
        val text = Csv.write(listOf("a", "b"), listOf(listOf("x;y", "plain"), listOf("say \"hi\"", "line1\nline2")), withBom = false)
        assertEquals("a;b\r\n\"x;y\";plain\r\n\"say \"\"hi\"\"\";\"line1\nline2\"\r\n", text)
    }

    @Test
    fun write_startsWithBomByDefault() {
        assertTrue(Csv.write(listOf("a"), emptyList()).startsWith("﻿"))
    }

    @Test
    fun write_thenParse_roundTrips() {
        val rows = listOf(
            listOf("Pomodoro; \"Cuore\"", "multi\nline", ""),
            listOf("", "x", "é à ù"),
        )
        val parsed = Csv.parse(Csv.write(listOf("a", "b", "c"), rows))
        assertEquals(listOf(listOf("a", "b", "c")) + rows, parsed.map { it.fields })
    }
}

package contexpo.croppedia.app.core.csv

/** One CSV record with the physical line (1-based) where it starts, for error reports. */
data class CsvRecord(val line: Int, val fields: List<String>)

/** A quoted field is never closed. [line] is where the quote was opened. */
class CsvFormatException(val line: Int) : Exception("Unterminated quoted field starting at line $line")

/**
 * Minimal RFC 4180 reader/writer: quoted fields, escaped quotes (`""`), delimiters and
 * line breaks inside quotes, LF / CRLF / CR line ends and a leading UTF-8 BOM.
 *
 * Hand-written (instead of a library) to get exact line numbers for the import report and
 * the `;` / `,` auto-detection, with no extra dependency.
 */
object Csv {
    /** Excel in Italian locales uses `;`. */
    const val DEFAULT_DELIMITER = ';'

    private const val BOM = '﻿'
    private const val QUOTE = '"'

    /** `,` if the header line has more commas than semicolons (outside quotes), otherwise `;`. */
    fun detectDelimiter(text: String): Char {
        var semicolons = 0
        var commas = 0
        var inQuotes = false
        for (c in text.removePrefix(BOM.toString())) {
            if (c == QUOTE) inQuotes = !inQuotes
            if (inQuotes) continue
            when (c) {
                ';' -> semicolons++
                ',' -> commas++
                '\n', '\r' -> return if (commas > semicolons) ',' else DEFAULT_DELIMITER
            }
        }
        return if (commas > semicolons) ',' else DEFAULT_DELIMITER
    }

    /**
     * Splits [raw] into records. Completely empty lines are skipped; records made only of
     * empty fields (";;;;" lines left by spreadsheets) are kept, callers decide what to do.
     *
     * @throws CsvFormatException if a quoted field is not closed before the end of the text.
     */
    fun parse(raw: String, delimiter: Char = detectDelimiter(raw)): List<CsvRecord> {
        val text = raw.removePrefix(BOM.toString())
        val records = mutableListOf<CsvRecord>()
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var quoteOpenedAt = 1
        var fieldQuoted = false
        var recordHasQuotedField = false
        var line = 1
        var recordLine = 1

        fun endField() {
            fields += field.toString()
            field.clear()
            fieldQuoted = false
        }

        fun endRecord() {
            endField()
            val isBlankLine = fields.size == 1 && fields[0].isEmpty() && !recordHasQuotedField
            if (!isBlankLine) records += CsvRecord(recordLine, fields.toList())
            fields.clear()
            recordHasQuotedField = false
        }

        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                when {
                    c == QUOTE && i + 1 < text.length && text[i + 1] == QUOTE -> {
                        field.append(QUOTE)
                        i++
                    }
                    c == QUOTE -> inQuotes = false
                    else -> {
                        if (c == '\n') line++
                        field.append(c)
                    }
                }
            } else {
                when {
                    c == QUOTE && field.isEmpty() && !fieldQuoted -> {
                        inQuotes = true
                        fieldQuoted = true
                        recordHasQuotedField = true
                        quoteOpenedAt = line
                    }
                    c == delimiter -> endField()
                    c == '\r' || c == '\n' -> {
                        if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                        endRecord()
                        line++
                        recordLine = line
                    }
                    else -> field.append(c)
                }
            }
            i++
        }

        if (inQuotes) throw CsvFormatException(quoteOpenedAt)
        // Last record without a trailing line break.
        if (field.isNotEmpty() || fields.isNotEmpty() || recordHasQuotedField) endRecord()
        return records
    }

    /**
     * Writes a CSV document with CRLF line ends. The BOM makes Excel read the file as UTF-8
     * (accented letters); [parse] ignores it, so exports can be imported back.
     */
    fun write(
        header: List<String>,
        rows: List<List<String>>,
        delimiter: Char = DEFAULT_DELIMITER,
        withBom: Boolean = true,
    ): String = buildString {
        if (withBom) append(BOM)
        for (record in listOf(header) + rows) {
            append(record.joinToString(delimiter.toString()) { escape(it, delimiter) })
            append("\r\n")
        }
    }

    private fun escape(value: String, delimiter: Char): String {
        val needsQuotes = value.any { it == delimiter || it == QUOTE || it == '\n' || it == '\r' }
        return if (needsQuotes) QUOTE + value.replace("\"", "\"\"") + QUOTE else value
    }
}

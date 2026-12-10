package contexpo.croppedia.app.data.local

import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * Room type converters.
 *
 * Enums ([contexpo.croppedia.app.data.model.BatchStatus], [contexpo.croppedia.app.data.model.JournalType])
 * need no converter: Room stores them by name natively.
 */
class Converters {

    // --- Months: Set<Int> <-> "3,4,5" -------------------------------------------------

    @TypeConverter
    fun monthsToString(months: Set<Int>): String =
        months.filter { it in VALID_MONTHS }.distinct().sorted().joinToString(MONTH_SEPARATOR)

    /** Invalid or out-of-range tokens are ignored; an empty string gives an empty set. */
    @TypeConverter
    fun stringToMonths(value: String): Set<Int> =
        value.split(MONTH_SEPARATOR)
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in VALID_MONTHS }
            .toSortedSet()

    // --- Photo URIs: List<String> <-> newline separated -------------------------------
    // URIs are percent-encoded and never contain raw newlines, unlike commas or pipes.

    @TypeConverter
    fun stringListToString(values: List<String>): String =
        values.filter { it.isNotBlank() }.joinToString(LIST_SEPARATOR)

    @TypeConverter
    fun stringToStringList(value: String): List<String> =
        value.split(LIST_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }

    // --- Dates: LocalDate <-> epoch day -------------------------------------------------

    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    private companion object {
        val VALID_MONTHS = 1..12
        const val MONTH_SEPARATOR = ","
        const val LIST_SEPARATOR = "\n"
    }
}

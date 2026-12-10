package contexpo.croppedia.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ConvertersTest {

    private val converters = Converters()

    // --- months ---

    @Test
    fun monthsToString_isSortedAndCommaSeparated() {
        assertEquals("3,4,5", converters.monthsToString(setOf(5, 3, 4)))
    }

    @Test
    fun monthsToString_emptySetGivesEmptyString() {
        assertEquals("", converters.monthsToString(emptySet()))
    }

    @Test
    fun monthsToString_dropsOutOfRangeValues() {
        assertEquals("1,12", converters.monthsToString(setOf(0, 1, 12, 13, -2)))
    }

    @Test
    fun stringToMonths_parsesList() {
        assertEquals(setOf(3, 4, 5), converters.stringToMonths("3,4,5"))
    }

    @Test
    fun stringToMonths_emptyStringGivesEmptySet() {
        assertEquals(emptySet<Int>(), converters.stringToMonths(""))
    }

    @Test
    fun stringToMonths_ignoresInvalidAndOutOfRangeTokens() {
        assertEquals(setOf(2, 7), converters.stringToMonths("2, abc,0,13,,7, -1"))
    }

    @Test
    fun stringToMonths_removesDuplicates() {
        assertEquals(setOf(6), converters.stringToMonths("6,6,6"))
    }

    @Test
    fun months_roundTrip() {
        val months = setOf(1, 2, 11, 12)
        assertEquals(months, converters.stringToMonths(converters.monthsToString(months)))
    }

    // --- string list ---

    @Test
    fun stringList_roundTripKeepsOrderAndCommas() {
        val uris = listOf("content://media/a,b.jpg", "content://media/c.jpg")
        assertEquals(uris, converters.stringToStringList(converters.stringListToString(uris)))
    }

    @Test
    fun stringList_emptyListGivesEmptyString() {
        assertEquals("", converters.stringListToString(emptyList()))
        assertEquals(emptyList<String>(), converters.stringToStringList(""))
    }

    // --- dates ---

    @Test
    fun localDate_roundTrip() {
        val date = LocalDate.of(2026, 3, 21)
        assertEquals(date, converters.epochDayToLocalDate(converters.localDateToEpochDay(date)))
    }

    @Test
    fun localDate_nullStaysNull() {
        assertNull(converters.localDateToEpochDay(null))
        assertNull(converters.epochDayToLocalDate(null))
    }
}

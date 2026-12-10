package contexpo.croppedia.app.core.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextUtilsTest {

    // --- normalizeForSearch ---

    @Test
    fun normalize_trimsAndLowercases() {
        assertEquals("pomodoro cuore di bue", "  Pomodoro Cuore di BUE ".normalizeForSearch())
    }

    @Test
    fun normalize_removesAccents() {
        assertEquals("cipolla di tropea rossa", "Cipolla di Trópea Rossà".normalizeForSearch())
        assertEquals("mezz'ombra", "Mezz'òmbra".normalizeForSearch())
    }

    @Test
    fun normalize_sameForAccentedAndPlainVersions() {
        assertEquals("Città".normalizeForSearch(), "CITTA".normalizeForSearch())
    }

    @Test
    fun normalize_blankStaysEmpty() {
        assertEquals("", "   ".normalizeForSearch())
    }

    // --- parseMultiValue / joinMultiValue ---

    @Test
    fun parseMultiValue_acceptsPipeCommaAndNewline() {
        assertEquals(listOf("basilico", "carota", "sedano"), parseMultiValue("basilico|carota, sedano"))
        assertEquals(listOf("a", "b"), parseMultiValue("a\nb"))
    }

    @Test
    fun parseMultiValue_dropsBlanksAndDuplicates() {
        assertEquals(listOf("Basilico", "carota"), parseMultiValue("Basilico, ,basilico,carota|"))
    }

    @Test
    fun parseMultiValue_nullGivesEmptyList() {
        assertEquals(emptyList<String>(), parseMultiValue(null))
    }

    @Test
    fun joinMultiValue_usesPipeOrNullWhenEmpty() {
        assertEquals("a|b", joinMultiValue(listOf("a", "b")))
        assertNull(joinMultiValue(emptyList()))
    }

    // --- formatDecimal ---

    @Test
    fun formatDecimal_dropsTrailingZero() {
        assertEquals("5", formatDecimal(5.0f))
        assertEquals("0.5", formatDecimal(0.5f))
    }
}

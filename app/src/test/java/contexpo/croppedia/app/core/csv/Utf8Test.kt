package contexpo.croppedia.app.core.csv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Utf8Test {

    @Test
    fun decode_validUtf8WithAccents() {
        assertEquals("Varietà è così", decodeUtf8Strict("Varietà è così".toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun decode_windows1252BytesAreRejectedInsteadOfGarbled() {
        // "è" as a single 0xE8 byte, as an Excel "CSV (separato da punti e virgola)" file stores it.
        val bytes = "Varietà è".toByteArray(charset("windows-1252"))
        assertThrows(NotUtf8Exception::class.java) { decodeUtf8Strict(bytes) }
    }
}

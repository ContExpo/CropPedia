package contexpo.croppedia.app.feature.seedcodes

import contexpo.croppedia.app.data.model.SeedCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedCodeFormTest {

    private val empty = SeedCodeEditor(original = null)

    @Test
    fun validate_codeIsRequired() {
        val errors = empty.copy(label = "Pomodoro").validate(codeTaken = false, varietyName = null)
        assertEquals(mapOf(SeedCodeField.CODE to SeedCodeError.REQUIRED), errors)
    }

    @Test
    fun validate_duplicateCode() {
        val errors = empty.copy(code = "P3", label = "Pomodoro").validate(codeTaken = true, varietyName = null)
        assertEquals(mapOf(SeedCodeField.CODE to SeedCodeError.DUPLICATE), errors)
    }

    @Test
    fun validate_labelRequiredOnlyWithoutVariety() {
        val editor = empty.copy(code = "P3")
        assertEquals(
            mapOf(SeedCodeField.LABEL to SeedCodeError.REQUIRED),
            editor.validate(codeTaken = false, varietyName = null),
        )
        assertTrue(editor.validate(codeTaken = false, varietyName = "Pomodoro Cuore di Bue").isEmpty())
    }

    @Test
    fun toSeedCode_trimsAndFillsTheLabelFromTheVariety() {
        val seedCode = empty.copy(code = " P3 ", label = " ", varietyId = 7, notes = "  ")
            .toSeedCode(varietyName = "Pomodoro Cuore di Bue")
        assertEquals(SeedCode("P3", 7, "Pomodoro Cuore di Bue", null), seedCode)
    }

    @Test
    fun toSeedCode_keepsAnExplicitLabelAndNotes() {
        val seedCode = empty.copy(code = "B1", label = "Basilico", notes = "semi 2025").toSeedCode(null)
        assertEquals(SeedCode("B1", null, "Basilico", "semi 2025"), seedCode)
    }

    @Test
    fun isDirty_newEditorIsCleanUntilSomethingIsTyped() {
        assertFalse(empty.isDirty)
        assertTrue(empty.copy(code = "P").isDirty)
    }

    @Test
    fun isDirty_editingComparesWithTheOriginal() {
        val original = SeedCode("P3", 1, "Pomodoro", "note")
        val editor = original.toEditor()
        assertFalse(editor.isDirty)
        assertTrue(editor.copy(label = "Pomodoro rosso").isDirty)
        assertTrue(editor.copy(varietyId = null).isDirty)
        assertNull(editor.errors.values.firstOrNull())
    }
}

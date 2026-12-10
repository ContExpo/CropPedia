package contexpo.croppedia.app.feature.seedcodes

import contexpo.croppedia.app.data.model.SeedCode

enum class SeedCodeField { CODE, LABEL }

enum class SeedCodeError { REQUIRED, DUPLICATE }

/** What the user is typing in the create/edit dialog. [original] is `null` for a new code. */
data class SeedCodeEditor(
    val original: SeedCode?,
    val code: String = "",
    val label: String = "",
    val varietyId: Long? = null,
    val notes: String = "",
    val errors: Map<SeedCodeField, SeedCodeError> = emptyMap(),
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
) {
    val isNew: Boolean get() = original == null

    val isDirty: Boolean
        get() = if (original == null) {
            code.isNotBlank() || label.isNotBlank() || varietyId != null || notes.isNotBlank()
        } else {
            code != original.code || label != original.label ||
                varietyId != original.varietyId || notes != original.notes.orEmpty()
        }
}

fun SeedCode.toEditor() = SeedCodeEditor(
    original = this,
    code = code,
    label = label,
    varietyId = varietyId,
    notes = notes.orEmpty(),
)

/**
 * The code is required and unique; the label is required unless a variety is linked, in which case
 * it defaults to the variety's name (see [SeedCodeEditor.toSeedCode]).
 */
fun SeedCodeEditor.validate(codeTaken: Boolean, varietyName: String?): Map<SeedCodeField, SeedCodeError> =
    buildMap {
        if (code.isBlank()) {
            put(SeedCodeField.CODE, SeedCodeError.REQUIRED)
        } else if (codeTaken) {
            put(SeedCodeField.CODE, SeedCodeError.DUPLICATE)
        }
        if (label.isBlank() && varietyName.isNullOrBlank()) put(SeedCodeField.LABEL, SeedCodeError.REQUIRED)
    }

/** Builds the value to store; assumes [validate] found no errors. */
fun SeedCodeEditor.toSeedCode(varietyName: String?): SeedCode = SeedCode(
    code = code.trim(),
    varietyId = varietyId,
    label = label.trim().ifEmpty { varietyName.orEmpty().trim() },
    notes = notes.trim().ifEmpty { null },
)

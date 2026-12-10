package contexpo.croppedia.app.feature.varieties

import contexpo.croppedia.app.core.text.formatDecimal
import contexpo.croppedia.app.core.text.joinMultiValue
import contexpo.croppedia.app.core.text.parseMultiValue
import contexpo.croppedia.app.data.model.Variety

/** Fields that can carry a validation error. */
enum class FormField {
    NAME,
    SOWING_DEPTH,
    SPACING_PLANT,
    SPACING_ROW,
    GERMINATION_MIN,
    GERMINATION_MAX,
    HARVEST_MIN,
    HARVEST_MAX,
}

enum class FormError { REQUIRED, DUPLICATE, INVALID_NUMBER, RANGE }

/**
 * What the form holds while it is being edited: every value is text (numbers are parsed and
 * validated on save) and multi-value fields are comma separated, as a person would type them.
 */
data class VarietyFormState(
    val name: String = "",
    val species: String = "",
    val family: String = "",
    val category: String = "",
    val description: String = "",
    val cultivationNotes: String = "",
    val sowingMonths: Set<Int> = emptySet(),
    val transplantMonths: Set<Int> = emptySet(),
    val harvestMonths: Set<Int> = emptySet(),
    val sowingDepthCm: String = "",
    val spacingPlantCm: String = "",
    val spacingRowCm: String = "",
    val sunExposure: String = "",
    val waterNeeds: String = "",
    val soilNotes: String = "",
    val germinationDaysMin: String = "",
    val germinationDaysMax: String = "",
    val harvestDaysMin: String = "",
    val harvestDaysMax: String = "",
    val companions: String = "",
    val antagonists: String = "",
    val pestsDiseases: String = "",
    val seedSource: String = "",
    val tags: String = "",
    val notes: String = "",
)

fun Variety.toFormState(): VarietyFormState = VarietyFormState(
    name = name,
    species = species.orEmpty(),
    family = family.orEmpty(),
    category = category.orEmpty(),
    description = description.orEmpty(),
    cultivationNotes = cultivationNotes.orEmpty(),
    sowingMonths = sowingMonths,
    transplantMonths = transplantMonths,
    harvestMonths = harvestMonths,
    sowingDepthCm = sowingDepthCm?.let(::formatDecimal).orEmpty(),
    spacingPlantCm = spacingPlantCm?.toString().orEmpty(),
    spacingRowCm = spacingRowCm?.toString().orEmpty(),
    sunExposure = sunExposure.orEmpty(),
    waterNeeds = waterNeeds.orEmpty(),
    soilNotes = soilNotes.orEmpty(),
    germinationDaysMin = germinationDaysMin?.toString().orEmpty(),
    germinationDaysMax = germinationDaysMax?.toString().orEmpty(),
    harvestDaysMin = harvestDaysMin?.toString().orEmpty(),
    harvestDaysMax = harvestDaysMax?.toString().orEmpty(),
    companions = parseMultiValue(companions).joinToString(", "),
    antagonists = parseMultiValue(antagonists).joinToString(", "),
    pestsDiseases = pestsDiseases.orEmpty(),
    seedSource = seedSource.orEmpty(),
    tags = parseMultiValue(tags).joinToString(", "),
    notes = notes.orEmpty(),
)

/** Parses a non-negative whole number; `null` if [text] is not one. */
private fun parseDays(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it >= 0 }

/** Parses a non-negative decimal, accepting a comma as decimal separator ("0,5"). */
private fun parseDecimal(text: String): Float? =
    text.trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() && it >= 0f }

/**
 * Checks the form. [nameTaken] says whether another variety already uses the name
 * (the repository decides, comparing normalized names). Empty result = valid.
 */
fun VarietyFormState.validate(nameTaken: Boolean): Map<FormField, FormError> {
    val errors = mutableMapOf<FormField, FormError>()

    if (name.isBlank()) {
        errors[FormField.NAME] = FormError.REQUIRED
    } else if (nameTaken) {
        errors[FormField.NAME] = FormError.DUPLICATE
    }

    fun checkNumber(field: FormField, text: String, parse: (String) -> Number?) {
        if (text.isNotBlank() && parse(text) == null) errors[field] = FormError.INVALID_NUMBER
    }

    // Reported on the max field, and only when both values are individually valid.
    fun checkRange(maxField: FormField, minText: String, maxText: String) {
        val min = parseDays(minText)
        val max = parseDays(maxText)
        if (min != null && max != null && min > max) errors[maxField] = FormError.RANGE
    }

    checkNumber(FormField.SOWING_DEPTH, sowingDepthCm, ::parseDecimal)
    checkNumber(FormField.SPACING_PLANT, spacingPlantCm, ::parseDays)
    checkNumber(FormField.SPACING_ROW, spacingRowCm, ::parseDays)
    checkNumber(FormField.GERMINATION_MIN, germinationDaysMin, ::parseDays)
    checkNumber(FormField.GERMINATION_MAX, germinationDaysMax, ::parseDays)
    checkNumber(FormField.HARVEST_MIN, harvestDaysMin, ::parseDays)
    checkNumber(FormField.HARVEST_MAX, harvestDaysMax, ::parseDays)
    checkRange(FormField.GERMINATION_MAX, germinationDaysMin, germinationDaysMax)
    checkRange(FormField.HARVEST_MAX, harvestDaysMin, harvestDaysMax)

    return errors
}

private fun String.orNull(): String? = trim().takeIf { it.isNotEmpty() }

/**
 * Builds the entity to save. The form must be valid ([validate] returned no errors).
 * With [base] (editing) the id and creation time are kept.
 */
fun VarietyFormState.toVariety(base: Variety?, now: Long = System.currentTimeMillis()): Variety = Variety(
    id = base?.id ?: 0,
    name = name.trim(),
    species = species.orNull(),
    family = family.orNull(),
    category = category.orNull(),
    description = description.orNull(),
    cultivationNotes = cultivationNotes.orNull(),
    sowingMonths = sowingMonths,
    transplantMonths = transplantMonths,
    harvestMonths = harvestMonths,
    sowingDepthCm = parseDecimal(sowingDepthCm),
    spacingPlantCm = parseDays(spacingPlantCm),
    spacingRowCm = parseDays(spacingRowCm),
    sunExposure = sunExposure.orNull(),
    waterNeeds = waterNeeds.orNull(),
    soilNotes = soilNotes.orNull(),
    germinationDaysMin = parseDays(germinationDaysMin),
    germinationDaysMax = parseDays(germinationDaysMax),
    harvestDaysMin = parseDays(harvestDaysMin),
    harvestDaysMax = parseDays(harvestDaysMax),
    companions = joinMultiValue(parseMultiValue(companions)),
    antagonists = joinMultiValue(parseMultiValue(antagonists)),
    pestsDiseases = pestsDiseases.orNull(),
    seedSource = seedSource.orNull(),
    tags = joinMultiValue(parseMultiValue(tags)),
    notes = notes.orNull(),
    createdAt = base?.createdAt ?: now,
    updatedAt = now,
)

package contexpo.croppedia.app.core.text

import java.text.Normalizer
import java.util.Locale

private val DIACRITICS = Regex("\\p{Mn}+")

/** Separator used in the database (and in CSV files) for multi-value text fields. */
const val MULTI_VALUE_SEPARATOR = "|"

/** Normalized form used for comparisons and search: trimmed, lowercase, without accents. */
fun String.normalizeForSearch(): String =
    Normalizer.normalize(trim(), Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .lowercase(Locale.ROOT)

/**
 * Splits a multi-value field. Accepts `|` (storage format) as well as commas and
 * new lines (what a person types in a form). Blank and duplicate items are dropped.
 */
fun parseMultiValue(raw: String?): List<String> =
    raw.orEmpty()
        .split('|', ',', '\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.normalizeForSearch() }

/** Joins items with `|` for storage; `null` when there is nothing to store. */
fun joinMultiValue(values: List<String>): String? =
    values.takeIf { it.isNotEmpty() }?.joinToString(MULTI_VALUE_SEPARATOR)

/** Prints 5.0 as "5" and 0.5 as "0.5". */
fun formatDecimal(value: Float): String =
    if (value % 1f == 0f) value.toLong().toString() else value.toString()

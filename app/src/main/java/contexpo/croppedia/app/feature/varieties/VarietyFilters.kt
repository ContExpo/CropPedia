package contexpo.croppedia.app.feature.varieties

import contexpo.croppedia.app.core.text.normalizeForSearch
import contexpo.croppedia.app.core.text.parseMultiValue
import contexpo.croppedia.app.data.model.Variety

/** Search text plus the three filters of the variety list. All comparisons ignore case and accents. */
data class VarietyFilters(
    val query: String = "",
    val category: String? = null,
    val sowingMonth: Int? = null,
    val tag: String? = null,
) {
    val isActive: Boolean
        get() = query.isNotBlank() || category != null || sowingMonth != null || tag != null
}

fun List<Variety>.applyFilters(filters: VarietyFilters): List<Variety> {
    val query = filters.query.normalizeForSearch()
    val category = filters.category?.normalizeForSearch()
    val tag = filters.tag?.normalizeForSearch()
    val month = filters.sowingMonth
    return filter { variety ->
        (query.isEmpty() || variety.matchesQuery(query)) &&
            (category == null || variety.category?.normalizeForSearch() == category) &&
            (month == null || month in variety.sowingMonths) &&
            (tag == null || parseMultiValue(variety.tags).any { it.normalizeForSearch() == tag })
    }
}

/** The search box looks at name, species, family and tags. */
private fun Variety.matchesQuery(normalizedQuery: String): Boolean =
    listOfNotNull(name, species, family, tags).any { it.normalizeForSearch().contains(normalizedQuery) }

/** Distinct categories in use (case/accent-insensitive), alphabetically sorted. */
fun List<Variety>.availableCategories(): List<String> =
    mapNotNull { it.category?.trim()?.takeIf(String::isNotEmpty) }
        .distinctBy { it.normalizeForSearch() }
        .sortedBy { it.normalizeForSearch() }

/** Distinct tags in use, alphabetically sorted. */
fun List<Variety>.availableTags(): List<String> =
    flatMap { parseMultiValue(it.tags) }
        .distinctBy { it.normalizeForSearch() }
        .sortedBy { it.normalizeForSearch() }

package contexpo.croppedia.app.feature.seedcodes

import contexpo.croppedia.app.core.text.normalizeForSearch
import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.Variety

/** A seed code together with the name of the variety it points to (if any). */
data class SeedCodeItem(val seedCode: SeedCode, val varietyName: String?)

fun buildSeedCodeItems(codes: List<SeedCode>, varieties: List<Variety>): List<SeedCodeItem> {
    val nameById = varieties.associate { it.id to it.name }
    return codes.map { SeedCodeItem(it, it.varietyId?.let(nameById::get)) }
}

/**
 * Quick search by code: exact match first, then codes starting with the query, then matches in the
 * label, the variety name or the notes. Case and accents are ignored. A blank query returns everything.
 */
fun filterSeedCodes(items: List<SeedCodeItem>, query: String): List<SeedCodeItem> {
    val key = query.normalizeForSearch()
    if (key.isEmpty()) return items

    fun rank(item: SeedCodeItem): Int? {
        val code = item.seedCode.code.normalizeForSearch()
        return when {
            code == key -> 0
            code.startsWith(key) -> 1
            key in item.seedCode.label.normalizeForSearch() ||
                key in item.varietyName.orEmpty().normalizeForSearch() ||
                key in item.seedCode.notes.orEmpty().normalizeForSearch() -> 2
            else -> null
        }
    }

    return items
        .mapNotNull { item -> rank(item)?.let { it to item } }
        .sortedWith(compareBy({ it.first }, { it.second.seedCode.code.lowercase() }))
        .map { it.second }
}

package contexpo.croppedia.app.data.repository

import contexpo.croppedia.app.core.text.normalizeForSearch
import contexpo.croppedia.app.data.local.dao.VarietyDao
import contexpo.croppedia.app.data.model.Variety
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VarietyRepository @Inject constructor(
    private val dao: VarietyDao,
) {
    fun observeAll(): Flow<List<Variety>> = dao.observeAll()

    fun searchByName(query: String): Flow<List<Variety>> = dao.searchByName(query.trim())

    fun observeById(id: Long): Flow<Variety?> = dao.observeById(id)

    suspend fun getById(id: Long): Variety? = dao.getById(id)

    suspend fun getAll(): List<Variety> = dao.getAll()

    /**
     * True if another variety already uses [name], comparing the normalized form
     * (trim, lowercase, no accents). [excludeId] skips the variety being edited.
     */
    suspend fun isNameTaken(name: String, excludeId: Long = 0): Boolean {
        val key = name.normalizeForSearch()
        return dao.getAll().any { it.id != excludeId && it.name.normalizeForSearch() == key }
    }

    /** Inserts a new variety and returns its id. */
    suspend fun add(variety: Variety): Long = dao.insert(variety)

    /** Updates an existing variety, refreshing [Variety.updatedAt]. */
    suspend fun update(variety: Variety) {
        dao.update(variety.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun delete(variety: Variety) = dao.delete(variety)
}

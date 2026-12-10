package contexpo.croppedia.app.data.repository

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

    /** Inserts a new variety and returns its id. */
    suspend fun add(variety: Variety): Long = dao.insert(variety)

    /** Updates an existing variety, refreshing [Variety.updatedAt]. */
    suspend fun update(variety: Variety) {
        dao.update(variety.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun delete(variety: Variety) = dao.delete(variety)
}

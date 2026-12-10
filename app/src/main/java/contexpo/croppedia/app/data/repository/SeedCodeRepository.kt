package contexpo.croppedia.app.data.repository

import contexpo.croppedia.app.data.local.dao.SeedCodeDao
import contexpo.croppedia.app.data.model.SeedCode
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SeedCodeRepository @Inject constructor(
    private val dao: SeedCodeDao,
) {
    fun observeAll(): Flow<List<SeedCode>> = dao.observeAll()

    fun search(query: String): Flow<List<SeedCode>> = dao.search(query.trim())

    /** Case-insensitive exact lookup. */
    suspend fun findByCode(code: String): SeedCode? = dao.getByCode(code.trim())

    fun observeByVariety(varietyId: Long): Flow<List<SeedCode>> = dao.observeByVariety(varietyId)

    suspend fun getAll(): List<SeedCode> = dao.getAll()

    /** Fails if the code already exists (case-insensitive). */
    suspend fun add(seedCode: SeedCode) = dao.insert(seedCode)

    suspend fun update(seedCode: SeedCode) = dao.update(seedCode)

    suspend fun delete(seedCode: SeedCode) = dao.delete(seedCode)
}

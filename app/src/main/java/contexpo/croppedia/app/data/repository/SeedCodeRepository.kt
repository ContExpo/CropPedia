package contexpo.croppedia.app.data.repository

import androidx.room.withTransaction
import contexpo.croppedia.app.data.local.CropPediaDatabase
import contexpo.croppedia.app.data.local.dao.SeedCodeDao
import contexpo.croppedia.app.data.model.SeedCode
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SeedCodeRepository @Inject constructor(
    private val database: CropPediaDatabase,
    private val dao: SeedCodeDao,
) {
    fun observeAll(): Flow<List<SeedCode>> = dao.observeAll()

    fun search(query: String): Flow<List<SeedCode>> = dao.search(query.trim())

    /** Case-insensitive exact lookup. */
    suspend fun findByCode(code: String): SeedCode? = dao.getByCode(code.trim())

    fun observeByVariety(varietyId: Long): Flow<List<SeedCode>> = dao.observeByVariety(varietyId)

    suspend fun getAll(): List<SeedCode> = dao.getAll()

    /**
     * True if [code] belongs to a code other than [original] (the one being edited, if any).
     * Case-insensitive: "p3" is taken when "P3" exists.
     */
    suspend fun isCodeTaken(code: String, original: SeedCode?): Boolean {
        val found = dao.getByCode(code.trim()) ?: return false
        return original == null || !found.code.equals(original.code, ignoreCase = true)
    }

    /**
     * Creates the code ([original] is `null`) or updates it. Renaming a code changes its primary
     * key, so it is done as delete + insert inside one transaction: nothing is lost on failure.
     */
    suspend fun save(original: SeedCode?, edited: SeedCode) {
        database.withTransaction {
            when {
                original == null -> dao.insert(edited)
                original.code.equals(edited.code, ignoreCase = true) -> dao.update(edited)
                else -> {
                    dao.delete(original)
                    dao.insert(edited)
                }
            }
        }
    }

    suspend fun delete(seedCode: SeedCode) = dao.delete(seedCode)
}

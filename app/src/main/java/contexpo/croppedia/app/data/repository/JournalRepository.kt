package contexpo.croppedia.app.data.repository

import contexpo.croppedia.app.data.local.dao.JournalDao
import contexpo.croppedia.app.data.model.JournalEntry
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JournalRepository @Inject constructor(
    private val dao: JournalDao,
) {
    fun observeAll(): Flow<List<JournalEntry>> = dao.observeAll()

    fun observeRecent(limit: Int): Flow<List<JournalEntry>> = dao.observeRecent(limit)

    fun observeByVariety(varietyId: Long): Flow<List<JournalEntry>> = dao.observeByVariety(varietyId)

    fun observeByBatch(batchId: Long): Flow<List<JournalEntry>> = dao.observeByBatch(batchId)

    suspend fun getById(id: Long): JournalEntry? = dao.getById(id)

    suspend fun add(entry: JournalEntry): Long = dao.insert(entry)

    suspend fun update(entry: JournalEntry) = dao.update(entry)

    suspend fun delete(entry: JournalEntry) = dao.delete(entry)
}

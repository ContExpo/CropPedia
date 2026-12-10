package contexpo.croppedia.app.data.repository

import contexpo.croppedia.app.data.local.dao.SowingBatchDao
import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SowingBatch
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SowingBatchRepository @Inject constructor(
    private val dao: SowingBatchDao,
) {
    fun observeAll(): Flow<List<SowingBatch>> = dao.observeAll()

    fun observeByStatus(status: BatchStatus): Flow<List<SowingBatch>> = dao.observeByStatus(status)

    fun observeByVariety(varietyId: Long): Flow<List<SowingBatch>> = dao.observeByVariety(varietyId)

    fun observeById(id: Long): Flow<SowingBatch?> = dao.observeById(id)

    suspend fun getById(id: Long): SowingBatch? = dao.getById(id)

    suspend fun add(batch: SowingBatch): Long = dao.insert(batch)

    suspend fun update(batch: SowingBatch) = dao.update(batch)

    suspend fun delete(batch: SowingBatch) = dao.delete(batch)
}

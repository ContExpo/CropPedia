package contexpo.croppedia.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SowingBatch
import kotlinx.coroutines.flow.Flow

@Dao
interface SowingBatchDao {

    @Query("SELECT * FROM sowing_batches ORDER BY sowingDate DESC, id DESC")
    fun observeAll(): Flow<List<SowingBatch>>

    @Query("SELECT * FROM sowing_batches WHERE status = :status ORDER BY sowingDate DESC, id DESC")
    fun observeByStatus(status: BatchStatus): Flow<List<SowingBatch>>

    @Query("SELECT * FROM sowing_batches WHERE varietyId = :varietyId ORDER BY sowingDate DESC, id DESC")
    fun observeByVariety(varietyId: Long): Flow<List<SowingBatch>>

    @Query("SELECT * FROM sowing_batches WHERE id = :id")
    fun observeById(id: Long): Flow<SowingBatch?>

    @Query("SELECT * FROM sowing_batches WHERE id = :id")
    suspend fun getById(id: Long): SowingBatch?

    @Insert
    suspend fun insert(batch: SowingBatch): Long

    @Update
    suspend fun update(batch: SowingBatch)

    @Delete
    suspend fun delete(batch: SowingBatch)
}

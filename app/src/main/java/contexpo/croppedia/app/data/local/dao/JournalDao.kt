package contexpo.croppedia.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import contexpo.croppedia.app.data.model.JournalEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalDao {

    @Query("SELECT * FROM journal_entries ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries ORDER BY date DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries WHERE varietyId = :varietyId ORDER BY date DESC, id DESC")
    fun observeByVariety(varietyId: Long): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries WHERE batchId = :batchId ORDER BY date DESC, id DESC")
    fun observeByBatch(batchId: Long): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries WHERE id = :id")
    suspend fun getById(id: Long): JournalEntry?

    @Insert
    suspend fun insert(entry: JournalEntry): Long

    @Update
    suspend fun update(entry: JournalEntry)

    @Delete
    suspend fun delete(entry: JournalEntry)
}

package contexpo.croppedia.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import contexpo.croppedia.app.data.model.Variety
import kotlinx.coroutines.flow.Flow

@Dao
interface VarietyDao {

    @Query("SELECT * FROM varieties ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<Variety>>

    /** Case-insensitive (ASCII) substring match on the name. */
    @Query("SELECT * FROM varieties WHERE name LIKE '%' || :query || '%' ORDER BY name COLLATE NOCASE ASC")
    fun searchByName(query: String): Flow<List<Variety>>

    @Query("SELECT * FROM varieties WHERE id = :id")
    fun observeById(id: Long): Flow<Variety?>

    @Query("SELECT * FROM varieties WHERE id = :id")
    suspend fun getById(id: Long): Variety?

    /** One-shot snapshot, e.g. for CSV import (name normalization happens in code) and export. */
    @Query("SELECT * FROM varieties ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<Variety>

    @Query("SELECT COUNT(*) FROM varieties")
    suspend fun count(): Int

    /** Varieties with this natural key, ignoring [excludeId] (the one being edited). */
    @Query("SELECT COUNT(*) FROM varieties WHERE nameNormalized = :key AND id != :excludeId")
    suspend fun countByNormalizedName(key: String, excludeId: Long): Int

    @Insert
    suspend fun insert(variety: Variety): Long

    @Insert
    suspend fun insertAll(varieties: List<Variety>): List<Long>

    @Update
    suspend fun update(variety: Variety)

    @Delete
    suspend fun delete(variety: Variety)
}

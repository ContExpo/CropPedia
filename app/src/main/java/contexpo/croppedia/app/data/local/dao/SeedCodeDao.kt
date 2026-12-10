package contexpo.croppedia.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import contexpo.croppedia.app.data.model.SeedCode
import kotlinx.coroutines.flow.Flow

@Dao
interface SeedCodeDao {

    @Query("SELECT * FROM seed_codes ORDER BY code COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<SeedCode>>

    /** Quick search: code prefix or label substring, case-insensitive (ASCII). */
    @Query(
        "SELECT * FROM seed_codes " +
            "WHERE code LIKE :query || '%' OR label LIKE '%' || :query || '%' " +
            "ORDER BY code COLLATE NOCASE ASC",
    )
    fun search(query: String): Flow<List<SeedCode>>

    /** Exact lookup, case-insensitive ("p3" finds "P3"). */
    @Query("SELECT * FROM seed_codes WHERE code = :code COLLATE NOCASE")
    suspend fun getByCode(code: String): SeedCode?

    @Query("SELECT * FROM seed_codes WHERE code = :code COLLATE NOCASE")
    fun observeByCode(code: String): Flow<SeedCode?>

    @Query("SELECT * FROM seed_codes WHERE varietyId = :varietyId ORDER BY code COLLATE NOCASE ASC")
    fun observeByVariety(varietyId: Long): Flow<List<SeedCode>>

    @Query("SELECT * FROM seed_codes ORDER BY code COLLATE NOCASE ASC")
    suspend fun getAll(): List<SeedCode>

    /** Fails with a constraint exception if the code already exists (in any letter case). */
    @Insert
    suspend fun insert(seedCode: SeedCode)

    @Insert
    suspend fun insertAll(seedCodes: List<SeedCode>)

    @Update
    suspend fun update(seedCode: SeedCode)

    @Delete
    suspend fun delete(seedCode: SeedCode)
}

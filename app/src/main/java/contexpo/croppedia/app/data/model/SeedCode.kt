package contexpo.croppedia.app.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Nursery code -> readable label (and optionally a [Variety] card).
 *
 * The primary key is case-insensitive (COLLATE NOCASE): "P3" and "p3" are the same code,
 * and lookups with `=` ignore case as well. Deleting the linked variety keeps the code
 * and only clears [varietyId].
 */
@Entity(
    tableName = "seed_codes",
    foreignKeys = [
        ForeignKey(
            entity = Variety::class,
            parentColumns = ["id"],
            childColumns = ["varietyId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("varietyId")],
)
data class SeedCode(
    @PrimaryKey
    @ColumnInfo(collate = ColumnInfo.NOCASE)
    val code: String,
    val varietyId: Long? = null,
    val label: String,
    val notes: String? = null,
)

package contexpo.croppedia.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Sowing batch tracked in the nursery.
 *
 * Dates are calendar days ([LocalDate]), stored as epoch days.
 * A variety that still has batches cannot be deleted (RESTRICT), so user data is
 * never lost silently.
 */
@Entity(
    tableName = "sowing_batches",
    foreignKeys = [
        ForeignKey(
            entity = Variety::class,
            parentColumns = ["id"],
            childColumns = ["varietyId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("varietyId"), Index("status")],
)
data class SowingBatch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val varietyId: Long,
    /** Nursery code as typed at sowing time (plain text, not a foreign key). */
    val seedCode: String? = null,
    val sowingDate: LocalDate,
    val quantity: Int? = null,
    /** Tray / cell. */
    val location: String? = null,
    val status: BatchStatus = BatchStatus.SOWN,
    val germinationDate: LocalDate? = null,
    val germinatedCount: Int? = null,
    val transplantDate: LocalDate? = null,
    val notes: String? = null,
)

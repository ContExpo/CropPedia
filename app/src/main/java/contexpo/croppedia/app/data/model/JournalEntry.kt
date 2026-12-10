package contexpo.croppedia.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Diary entry, optionally tied to a variety and/or a sowing batch.
 * If the variety or batch is deleted the entry is kept and the link is cleared.
 */
@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = Variety::class,
            parentColumns = ["id"],
            childColumns = ["varietyId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = SowingBatch::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("varietyId"), Index("batchId"), Index("date")],
)
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val text: String,
    val varietyId: Long? = null,
    val batchId: Long? = null,
    val photoUris: List<String> = emptyList(),
    val type: JournalType = JournalType.NOTE,
)

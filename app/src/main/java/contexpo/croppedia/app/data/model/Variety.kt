package contexpo.croppedia.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Variety card: the core of the knowledge base.
 *
 * [name] is the natural key used for CSV upserts. The normalized comparison
 * (trim, lowercase, no accents) is done in code, not in the database.
 * The month sets hold values 1..12 and are stored as "3,4,5" by [contexpo.croppedia.app.data.local.Converters].
 * Multi-value text fields ([companions], [antagonists], [tags]) are separated by `|`.
 */
@Entity(tableName = "varieties")
data class Variety(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val species: String? = null,
    val family: String? = null,
    val category: String? = null,
    val description: String? = null,
    val cultivationNotes: String? = null,
    val sowingMonths: Set<Int> = emptySet(),
    val transplantMonths: Set<Int> = emptySet(),
    val harvestMonths: Set<Int> = emptySet(),
    val sowingDepthCm: Float? = null,
    val spacingPlantCm: Int? = null,
    val spacingRowCm: Int? = null,
    val sunExposure: String? = null,
    val waterNeeds: String? = null,
    val soilNotes: String? = null,
    val germinationDaysMin: Int? = null,
    val germinationDaysMax: Int? = null,
    val harvestDaysMin: Int? = null,
    val harvestDaysMax: Int? = null,
    val companions: String? = null,
    val antagonists: String? = null,
    val pestsDiseases: String? = null,
    val seedSource: String? = null,
    val tags: String? = null,
    val notes: String? = null,
    /** Epoch millis. */
    val createdAt: Long = System.currentTimeMillis(),
    /** Epoch millis. */
    val updatedAt: Long = createdAt,
)

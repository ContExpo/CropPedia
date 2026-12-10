package contexpo.croppedia.app.feature.importexport

import androidx.room.withTransaction
import contexpo.croppedia.app.data.local.CropPediaDatabase
import contexpo.croppedia.app.data.local.dao.VarietyDao
import contexpo.croppedia.app.data.model.Variety
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of an executed import. */
data class ImportReport(
    val inserted: Int,
    val updated: Int,
    val skipped: List<PlannedRow>,
)

@Singleton
class VarietyImportRepository @Inject constructor(
    private val database: CropPediaDatabase,
    private val dao: VarietyDao,
) {
    /** Dry run for the preview: reads the database but writes nothing. */
    suspend fun plan(parsed: ParsedVarietyCsv): VarietyImportPlan = buildImportPlan(parsed, dao.getAll())

    /**
     * Applies the import in a single transaction: either every valid row is written or,
     * on any database error, nothing is. The plan is recomputed inside the transaction so it
     * reflects the data at the moment of writing.
     */
    suspend fun execute(parsed: ParsedVarietyCsv): ImportReport = database.withTransaction {
        val plan = buildImportPlan(parsed, dao.getAll())
        val now = System.currentTimeMillis()
        for (row in plan.rows) {
            val patch = row.patch ?: continue
            when (row.action) {
                ImportAction.INSERT -> dao.insert(patch.toNewVariety(now))
                ImportAction.UPDATE -> dao.update(patch.applyTo(checkNotNull(row.existing), now))
                ImportAction.SKIP -> Unit
            }
        }
        ImportReport(plan.insertCount, plan.updateCount, plan.skipped)
    }

    suspend fun allVarieties(): List<Variety> = dao.getAll()
}

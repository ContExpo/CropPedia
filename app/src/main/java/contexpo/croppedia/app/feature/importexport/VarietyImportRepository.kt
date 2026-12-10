package contexpo.croppedia.app.feature.importexport

import androidx.room.withTransaction
import contexpo.croppedia.app.data.local.CropPediaDatabase
import contexpo.croppedia.app.data.local.dao.VarietyDao
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VarietyImportRepository @Inject constructor(
    private val database: CropPediaDatabase,
    private val dao: VarietyDao,
) : CsvImporter {

    override suspend fun prepare(text: String, fileName: String?): PrepareResult {
        val parsed = parseVarietyCsv(text)
        parsed.fileError?.let { return PrepareResult.Rejected(it) }

        val plan = buildImportPlan(parsed, dao.getAll())
        val preview = ImportPreview(
            kind = ImportKind.VARIETIES,
            fileName = fileName,
            delimiter = parsed.delimiter,
            dataRowCount = plan.rows.size,
            unknownColumns = parsed.unknownColumns,
            insertCount = plan.insertCount,
            updateCount = plan.updateCount,
            skippedCount = plan.skipped.size,
            sampleRows = plan.rows.take(PREVIEW_ROWS).map { PreviewRow(it.line, it.name, it.action) },
            issues = plan.rows.flatMap { it.issues },
        )
        return PrepareResult.Ready(
            preview,
            object : PendingImport {
                override suspend fun execute(): ImportReport = applyImport(parsed)
            },
        )
    }

    /**
     * Applies the import in a single transaction: either every valid row is written or, on any
     * database error, nothing is. The plan is recomputed inside the transaction so it reflects the
     * data at the moment of writing.
     */
    private suspend fun applyImport(parsed: ParsedVarietyCsv): ImportReport = database.withTransaction {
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
        ImportReport(
            kind = ImportKind.VARIETIES,
            inserted = plan.insertCount,
            updated = plan.updateCount,
            skipped = plan.skipped.size,
            issues = plan.rows.flatMap { it.issues },
        )
    }

    override suspend fun export(): CsvExport {
        val varieties = dao.getAll()
        return CsvExport(varietiesToCsv(varieties), varieties.size)
    }

    override fun template(): String = varietyCsvTemplate()
}

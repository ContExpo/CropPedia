package contexpo.croppedia.app.feature.importexport

import androidx.room.withTransaction
import contexpo.croppedia.app.data.local.CropPediaDatabase
import contexpo.croppedia.app.data.local.dao.SeedCodeDao
import contexpo.croppedia.app.data.local.dao.VarietyDao
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SeedCodeImportRepository @Inject constructor(
    private val database: CropPediaDatabase,
    private val seedCodeDao: SeedCodeDao,
    private val varietyDao: VarietyDao,
) : CsvImporter {

    override suspend fun prepare(text: String, fileName: String?): PrepareResult {
        val parsed = parseSeedCodeCsv(text)
        parsed.fileError?.let { return PrepareResult.Rejected(it) }

        val plan = buildSeedCodeImportPlan(parsed, seedCodeDao.getAll(), varietyDao.getAll())
        val preview = ImportPreview(
            kind = ImportKind.SEED_CODES,
            fileName = fileName,
            delimiter = parsed.delimiter,
            dataRowCount = plan.rows.size,
            unknownColumns = parsed.unknownColumns,
            insertCount = plan.insertCount,
            updateCount = plan.updateCount,
            skippedCount = plan.skipped.size,
            sampleRows = plan.rows.take(PREVIEW_ROWS).map { PreviewRow(it.line, it.code, it.action) },
            issues = plan.rows.flatMap { it.issues },
        )
        return PrepareResult.Ready(
            preview,
            object : PendingImport {
                override suspend fun execute(): ImportReport = applyImport(parsed)
            },
        )
    }

    /** Single transaction, plan recomputed inside it (see [VarietyImportRepository]). */
    private suspend fun applyImport(parsed: ParsedSeedCodeCsv): ImportReport = database.withTransaction {
        val plan = buildSeedCodeImportPlan(parsed, seedCodeDao.getAll(), varietyDao.getAll())
        for (row in plan.rows) {
            val result = row.result ?: continue
            when (row.action) {
                ImportAction.INSERT -> seedCodeDao.insert(result)
                ImportAction.UPDATE -> seedCodeDao.update(result)
                ImportAction.SKIP -> Unit
            }
        }
        ImportReport(
            kind = ImportKind.SEED_CODES,
            inserted = plan.insertCount,
            updated = plan.updateCount,
            skipped = plan.skipped.size,
            issues = plan.rows.flatMap { it.issues },
        )
    }

    override suspend fun export(): CsvExport {
        val codes = seedCodeDao.getAll()
        return CsvExport(seedCodesToCsv(codes, varietyDao.getAll()), codes.size)
    }

    override fun template(): String = seedCodeCsvTemplate()
}

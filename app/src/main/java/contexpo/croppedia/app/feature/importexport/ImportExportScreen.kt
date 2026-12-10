package contexpo.croppedia.app.feature.importexport

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import java.time.LocalDate

@Composable
fun ImportExportScreen(
    modifier: Modifier = Modifier,
    viewModel: ImportExportViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Storage Access Framework: the system file picker, no storage permission required.
    val openVarieties = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onFileChosen(ImportKind.VARIETIES, uri)
    }
    val openSeedCodes = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onFileChosen(ImportKind.SEED_CODES, uri)
    }
    val exportVarieties = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.onExportTo(ImportKind.VARIETIES, uri)
    }
    val exportSeedCodes = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.onExportTo(ImportKind.SEED_CODES, uri)
    }
    val templateVarieties = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.onTemplateTo(ImportKind.VARIETIES, uri)
    }
    val templateSeedCodes = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.onTemplateTo(ImportKind.SEED_CODES, uri)
    }

    val messageText = state.message?.let { fileMessageText(it) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.onMessageShown()
        }
    }

    Box(modifier.fillMaxSize()) {
        ImportExportContent(
            importState = state.importState,
            onPickFile = { kind ->
                when (kind) {
                    ImportKind.VARIETIES -> openVarieties.launch(arrayOf("*/*"))
                    ImportKind.SEED_CODES -> openSeedCodes.launch(arrayOf("*/*"))
                }
            },
            onExport = { kind ->
                val today = LocalDate.now()
                when (kind) {
                    ImportKind.VARIETIES -> exportVarieties.launch("croppedia-varieties-$today.csv")
                    ImportKind.SEED_CODES -> exportSeedCodes.launch("croppedia-seedcodes-$today.csv")
                }
            },
            onTemplate = { kind ->
                when (kind) {
                    ImportKind.VARIETIES -> templateVarieties.launch("varieties-template.csv")
                    ImportKind.SEED_CODES -> templateSeedCodes.launch("seedcodes-template.csv")
                }
            },
            onConfirmImport = viewModel::onConfirmImport,
            onDismissImport = viewModel::onDismissImport,
        )
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun ImportExportContent(
    importState: ImportUiState,
    onPickFile: (ImportKind) -> Unit,
    onExport: (ImportKind) -> Unit,
    onTemplate: (ImportKind) -> Unit,
    onConfirmImport: () -> Unit,
    onDismissImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val busy = importState is ImportUiState.Working
        ImportKind.entries.forEach { kind ->
            FormatCard(
                kind = kind,
                busy = busy,
                onPickFile = { onPickFile(kind) },
                onExport = { onExport(kind) },
                onTemplate = { onTemplate(kind) },
            )
        }

        when (importState) {
            ImportUiState.Idle -> Unit
            ImportUiState.Working -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is ImportUiState.Preview -> PreviewCard(importState.preview, onConfirmImport, onDismissImport)
            is ImportUiState.Done -> ReportCard(importState.report, onDismissImport)
            is ImportUiState.Failed -> FailureCard(importState.failure, onDismissImport)
        }
    }
}

@Composable
private fun FormatCard(
    kind: ImportKind,
    busy: Boolean,
    onPickFile: () -> Unit,
    onExport: () -> Unit,
    onTemplate: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(
                    when (kind) {
                        ImportKind.VARIETIES -> R.string.import_export_section_varieties
                        ImportKind.SEED_CODES -> R.string.import_export_section_seed_codes
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(
                    when (kind) {
                        ImportKind.VARIETIES -> R.string.import_export_varieties_hint
                        ImportKind.SEED_CODES -> R.string.import_export_seed_codes_hint
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onPickFile, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_import_csv))
            }
            OutlinedButton(onClick = onExport, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_export_csv))
            }
            OutlinedButton(onClick = onTemplate, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_download_template))
            }
        }
    }
}

@Composable
private fun PreviewCard(
    preview: ImportPreview,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    ResultCard(titleRes = R.string.import_preview_title) {
        preview.fileName?.let {
            Text(stringResource(R.string.import_preview_file, it), style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = stringResource(R.string.import_preview_summary, preview.delimiter.toString(), preview.dataRowCount),
            style = MaterialTheme.typography.bodyMedium,
        )
        Counts(inserted = preview.insertCount, updated = preview.updateCount, skipped = preview.skippedCount)

        if (preview.unknownColumns.isNotEmpty()) {
            Text(
                text = stringResource(R.string.import_unknown_columns, preview.unknownColumns.joinToString(", ")),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        if (preview.sampleRows.isNotEmpty()) {
            Text(stringResource(R.string.import_preview_rows_title), style = MaterialTheme.typography.titleSmall)
            preview.sampleRows.forEach { row ->
                val action = stringResource(
                    when (row.action) {
                        ImportAction.INSERT -> R.string.import_row_new
                        ImportAction.UPDATE -> R.string.import_row_update
                        ImportAction.SKIP -> R.string.import_row_skip
                    },
                )
                val label = row.label.ifEmpty { stringResource(R.string.import_unnamed) }
                Text(
                    text = stringResource(R.string.import_row_format, row.line, label, action),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Problems(preview.issues)

        if (preview.importableCount == 0) {
            Text(
                text = stringResource(R.string.import_nothing_to_import),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
            Button(onClick = onConfirm, enabled = preview.importableCount > 0) {
                Text(
                    stringResource(
                        when (preview.kind) {
                            ImportKind.VARIETIES -> R.string.import_confirm
                            ImportKind.SEED_CODES -> R.string.import_confirm_seed_codes
                        },
                        preview.importableCount,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ReportCard(report: ImportReport, onClose: () -> Unit) {
    ResultCard(titleRes = R.string.import_done_title) {
        Counts(inserted = report.inserted, updated = report.updated, skipped = report.skipped)
        Problems(report.issues)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = onClose) { Text(stringResource(R.string.action_close)) }
        }
    }
}

@Composable
private fun FailureCard(failure: ImportFailure, onClose: () -> Unit) {
    ResultCard(titleRes = R.string.import_failed_title) {
        Text(
            text = failureText(failure),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = onClose) { Text(stringResource(R.string.action_close)) }
        }
    }
}

@Composable
private fun ResultCard(@StringRes titleRes: Int, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun Counts(inserted: Int, updated: Int, skipped: Int) {
    Text(
        text = stringResource(R.string.import_counts, inserted, updated, skipped),
        style = MaterialTheme.typography.titleSmall,
    )
}

/** Row-level problems (line number + what is wrong), capped so the card stays readable. */
@Composable
private fun Problems(issues: List<CsvIssue>) {
    if (issues.isEmpty()) return
    Text(
        text = stringResource(R.string.import_problems_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.error,
    )
    issues.take(MAX_PROBLEMS).forEach { issue ->
        Text(
            text = stringResource(R.string.issue_format, issue.line, issueText(issue)),
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (issues.size > MAX_PROBLEMS) {
        Text(
            text = stringResource(R.string.import_problems_more, issues.size - MAX_PROBLEMS),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun issueText(issue: CsvIssue): String {
    val column = issue.column.orEmpty()
    val value = issue.value.orEmpty()
    return when (issue.kind) {
        CsvIssueKind.NAME_MISSING -> stringResource(R.string.issue_name_missing)
        CsvIssueKind.DUPLICATE_IN_FILE -> stringResource(R.string.issue_duplicate)
        CsvIssueKind.INVALID_NUMBER -> stringResource(R.string.issue_invalid_number, column, value)
        CsvIssueKind.INVALID_MONTH -> stringResource(R.string.issue_invalid_month, column, value)
        CsvIssueKind.RANGE -> stringResource(R.string.issue_range, column)
        CsvIssueKind.TOO_MANY_COLUMNS -> stringResource(R.string.issue_too_many_columns)
        CsvIssueKind.CODE_MISSING -> stringResource(R.string.issue_code_missing)
        CsvIssueKind.DUPLICATE_CODE_IN_FILE -> stringResource(R.string.issue_duplicate_code, value)
        CsvIssueKind.LABEL_MISSING -> stringResource(R.string.issue_label_missing)
        CsvIssueKind.UNKNOWN_VARIETY -> stringResource(R.string.issue_unknown_variety, value)
    }
}

@Composable
private fun failureText(failure: ImportFailure): String = when (failure.kind) {
    ImportFailureKind.CANNOT_READ -> stringResource(R.string.failure_cannot_read)
    ImportFailureKind.NOT_UTF8 -> stringResource(R.string.failure_not_utf8)
    ImportFailureKind.TOO_LARGE -> stringResource(R.string.failure_too_large)
    ImportFailureKind.EMPTY -> stringResource(R.string.failure_empty)
    ImportFailureKind.MISSING_NAME_COLUMN -> stringResource(R.string.failure_missing_name)
    ImportFailureKind.MISSING_CODE_COLUMN -> stringResource(R.string.failure_missing_code)
    ImportFailureKind.UNTERMINATED_QUOTE -> stringResource(R.string.failure_unterminated_quote, failure.line ?: 0)
    ImportFailureKind.IMPORT_FAILED -> stringResource(R.string.failure_import)
}

@Composable
private fun fileMessageText(message: FileMessage): String = when (message.kind) {
    FileMessageKind.EXPORTED -> stringResource(
        when (message.importKind) {
            ImportKind.VARIETIES -> R.string.message_exported
            ImportKind.SEED_CODES -> R.string.message_exported_seed_codes
        },
        message.count,
    )
    FileMessageKind.TEMPLATE_SAVED -> stringResource(R.string.message_template_saved)
    FileMessageKind.FILE_WRITE_FAILED -> stringResource(R.string.message_file_write_failed)
}

private const val MAX_PROBLEMS = 10

@PreviewLightDark
@Composable
private fun ImportExportPreview() {
    val preview = ImportPreview(
        kind = ImportKind.SEED_CODES,
        fileName = "seedcodes.csv",
        delimiter = ';',
        dataRowCount = 3,
        unknownColumns = listOf("colore"),
        insertCount = 1,
        updateCount = 1,
        skippedCount = 1,
        sampleRows = listOf(
            PreviewRow(2, "P3", ImportAction.INSERT),
            PreviewRow(3, "B1", ImportAction.UPDATE),
            PreviewRow(4, "", ImportAction.SKIP),
        ),
        issues = listOf(
            CsvIssue(2, CsvIssueKind.UNKNOWN_VARIETY, "varietyName", "Pomodoro rosso"),
            CsvIssue(4, CsvIssueKind.CODE_MISSING, "code"),
        ),
    )
    CropPediaTheme {
        Surface {
            ImportExportContent(
                importState = ImportUiState.Preview(preview),
                onPickFile = {},
                onExport = {},
                onTemplate = {},
                onConfirmImport = {},
                onDismissImport = {},
            )
        }
    }
}

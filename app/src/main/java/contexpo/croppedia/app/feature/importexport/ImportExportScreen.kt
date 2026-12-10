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
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onFileChosen(uri)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.onExportTo(uri)
    }
    val templateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.onTemplateTo(uri)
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
            onPickFile = { openLauncher.launch(arrayOf("*/*")) },
            onExport = { exportLauncher.launch("croppedia-varieties-${LocalDate.now()}.csv") },
            onTemplate = { templateLauncher.launch("varieties-template.csv") },
            onConfirmImport = viewModel::onConfirmImport,
            onDismissImport = viewModel::onDismissImport,
        )
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun ImportExportContent(
    importState: ImportUiState,
    onPickFile: () -> Unit,
    onExport: () -> Unit,
    onTemplate: () -> Unit,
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
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.import_export_section_varieties),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.import_export_varieties_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val busy = importState is ImportUiState.Working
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

        when (importState) {
            ImportUiState.Idle -> Unit
            ImportUiState.Working -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is ImportUiState.Preview -> PreviewCard(importState, onConfirmImport, onDismissImport)
            is ImportUiState.Done -> ReportCard(importState.report, onDismissImport)
            is ImportUiState.Failed -> FailureCard(importState.failure, onDismissImport)
        }
    }
}

@Composable
private fun PreviewCard(
    preview: ImportUiState.Preview,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val plan = preview.plan
    ResultCard(titleRes = R.string.import_preview_title) {
        preview.fileName?.let { Text(stringResource(R.string.import_preview_file, it), style = MaterialTheme.typography.bodyMedium) }
        Text(
            text = stringResource(R.string.import_preview_summary, preview.parsed.delimiter.toString(), plan.rows.size),
            style = MaterialTheme.typography.bodyMedium,
        )
        Counts(inserted = plan.insertCount, updated = plan.updateCount, skipped = plan.skipped.size)

        if (preview.parsed.unknownColumns.isNotEmpty()) {
            Text(
                text = stringResource(R.string.import_unknown_columns, preview.parsed.unknownColumns.joinToString(", ")),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        if (plan.rows.isNotEmpty()) {
            Text(stringResource(R.string.import_preview_rows_title), style = MaterialTheme.typography.titleSmall)
            plan.rows.take(PREVIEW_ROWS).forEach { row ->
                val action = stringResource(
                    when (row.action) {
                        ImportAction.INSERT -> R.string.import_row_new
                        ImportAction.UPDATE -> R.string.import_row_update
                        ImportAction.SKIP -> R.string.import_row_skip
                    },
                )
                val name = row.name.ifEmpty { stringResource(R.string.import_unnamed) }
                Text(
                    text = stringResource(R.string.import_row_format, row.line, name, action),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Problems(plan.skipped)

        if (plan.importableCount == 0) {
            Text(
                text = stringResource(R.string.import_nothing_to_import),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
            Button(onClick = onConfirm, enabled = plan.importableCount > 0) {
                Text(stringResource(R.string.import_confirm, plan.importableCount))
            }
        }
    }
}

@Composable
private fun ReportCard(report: ImportReport, onClose: () -> Unit) {
    ResultCard(titleRes = R.string.import_done_title) {
        Counts(inserted = report.inserted, updated = report.updated, skipped = report.skipped.size)
        Problems(report.skipped)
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
private fun Problems(skipped: List<PlannedRow>) {
    val issues = skipped.flatMap { it.issues }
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
    }
}

@Composable
private fun failureText(failure: ImportFailure): String = when (failure.kind) {
    ImportFailureKind.CANNOT_READ -> stringResource(R.string.failure_cannot_read)
    ImportFailureKind.NOT_UTF8 -> stringResource(R.string.failure_not_utf8)
    ImportFailureKind.TOO_LARGE -> stringResource(R.string.failure_too_large)
    ImportFailureKind.EMPTY -> stringResource(R.string.failure_empty)
    ImportFailureKind.MISSING_NAME_COLUMN -> stringResource(R.string.failure_missing_name)
    ImportFailureKind.UNTERMINATED_QUOTE -> stringResource(R.string.failure_unterminated_quote, failure.line ?: 0)
    ImportFailureKind.IMPORT_FAILED -> stringResource(R.string.failure_import)
}

@Composable
private fun fileMessageText(message: FileMessage): String = when (message.kind) {
    FileMessageKind.EXPORTED -> stringResource(R.string.message_exported, message.count)
    FileMessageKind.TEMPLATE_SAVED -> stringResource(R.string.message_template_saved)
    FileMessageKind.FILE_WRITE_FAILED -> stringResource(R.string.message_file_write_failed)
}

private const val PREVIEW_ROWS = 5
private const val MAX_PROBLEMS = 10

@PreviewLightDark
@Composable
private fun ImportExportPreview() {
    val parsed = parseVarietyCsv(varietyCsvTemplate() + "Basilico;;;;;;mar|apr;;;abc\r\n;Orfana\r\n")
    val plan = buildImportPlan(parsed, emptyList())
    CropPediaTheme {
        Surface {
            ImportExportContent(
                importState = ImportUiState.Preview("varieties.csv", parsed, plan),
                onPickFile = {},
                onExport = {},
                onTemplate = {},
                onConfirmImport = {},
                onDismissImport = {},
            )
        }
    }
}

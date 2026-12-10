package contexpo.croppedia.app.feature.sowing

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.text.formatDate
import contexpo.croppedia.app.core.ui.MessageBlock
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SowingBatch
import java.time.LocalDate

/** The nursery tracker: one card per sowing batch with its age and a one-tap status change. */
@Composable
fun SowingScreen(
    onOpenBatch: (Long) -> Unit,
    onAddBatch: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SowingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val failedMessage = stringResource(R.string.error_save_failed)
    LaunchedEffect(state.updateFailed) {
        if (state.updateFailed) {
            snackbarHostState.showSnackbar(failedMessage)
            viewModel.onUpdateFailedShown()
        }
    }

    Box(modifier.fillMaxSize()) {
        SowingContent(
            state = state,
            onFilterChange = viewModel::onFilterChange,
            onOpenBatch = onOpenBatch,
            onAddBatch = onAddBatch,
            onAdvance = viewModel::onAdvance,
        )
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
internal fun SowingContent(
    state: SowingUiState,
    onFilterChange: (BatchFilter) -> Unit,
    onOpenBatch: (Long) -> Unit,
    onAddBatch: () -> Unit,
    onAdvance: (SowingBatch) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BatchFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = filter == state.filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(stringResource(filter.labelRes())) },
                    )
                }
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.totalCount == 0 -> MessageBlock(
                    title = stringResource(R.string.sowing_empty_title),
                    body = stringResource(R.string.sowing_empty_body),
                )
                state.items.isEmpty() -> MessageBlock(
                    title = stringResource(R.string.sowing_filter_empty_title),
                    body = stringResource(R.string.sowing_filter_empty_body),
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.items, key = { it.batch.id }) { item ->
                        BatchCard(
                            item = item,
                            today = state.today,
                            onClick = { onOpenBatch(item.batch.id) },
                            onAdvance = { onAdvance(item.batch) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddBatch,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add_batch))
        }
    }
}

@Composable
private fun BatchCard(
    item: BatchItem,
    today: LocalDate,
    onClick: () -> Unit,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val batch = item.batch
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.varietyName.ifEmpty { stringResource(R.string.batch_variety_unknown) },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(batch.status)
            }

            val details = listOfNotNull(
                batch.seedCode?.let { stringResource(R.string.batch_code_format, it) },
                batch.location,
                batch.quantity?.let { stringResource(R.string.batch_quantity_format, it) },
            )
            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(
                    R.string.batch_age_format,
                    formatDate(batch.sowingDate),
                    batch.ageDays(today),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            if (batch.status == BatchStatus.GERMINATED || batch.status == BatchStatus.TRANSPLANTED) {
                val germinated = batch.germinatedCount
                val stage = stringResource(
                    if (batch.status == BatchStatus.GERMINATED) R.string.batch_stage_germinated else R.string.batch_stage_transplanted,
                    batch.daysInStage(today),
                )
                Text(
                    text = listOfNotNull(
                        stage,
                        germinated?.let {
                            val quantity = batch.quantity
                            if (quantity != null) {
                                stringResource(R.string.batch_germinated_of, it, quantity)
                            } else {
                                stringResource(R.string.batch_germinated_only, it)
                            }
                        },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            val next = batch.status.next()
            if (next != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onAdvance) { Text(stringResource(next.advanceLabelRes())) }
                }
            }
        }
    }
}

@Composable
internal fun StatusPill(status: BatchStatus, modifier: Modifier = Modifier) {
    val (container, content) = when (status) {
        BatchStatus.SOWN -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        BatchStatus.GERMINATED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        BatchStatus.TRANSPLANTED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        BatchStatus.HARVESTED -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
        BatchStatus.FAILED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(shape = RoundedCornerShape(8.dp), color = container, modifier = modifier) {
        Text(
            text = stringResource(status.labelRes()),
            style = MaterialTheme.typography.labelMedium,
            color = content,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@StringRes
internal fun BatchStatus.labelRes(): Int = when (this) {
    BatchStatus.SOWN -> R.string.status_sown
    BatchStatus.GERMINATED -> R.string.status_germinated
    BatchStatus.TRANSPLANTED -> R.string.status_transplanted
    BatchStatus.HARVESTED -> R.string.status_harvested
    BatchStatus.FAILED -> R.string.status_failed
}

@StringRes
private fun BatchStatus.advanceLabelRes(): Int = when (this) {
    BatchStatus.GERMINATED -> R.string.action_mark_germinated
    BatchStatus.TRANSPLANTED -> R.string.action_mark_transplanted
    BatchStatus.HARVESTED -> R.string.action_mark_harvested
    else -> R.string.action_mark_germinated
}

@StringRes
private fun BatchFilter.labelRes(): Int = when (this) {
    BatchFilter.ACTIVE -> R.string.filter_batches_active
    BatchFilter.TRANSPLANTED -> R.string.status_transplanted
    BatchFilter.HARVESTED -> R.string.status_harvested
    BatchFilter.FAILED -> R.string.status_failed
    BatchFilter.ALL -> R.string.filter_batches_all
}

@PreviewLightDark
@Composable
private fun SowingPreview() {
    val today = LocalDate.of(2026, 4, 10)
    CropPediaTheme {
        Surface {
            SowingContent(
                state = SowingUiState(
                    isLoading = false,
                    totalCount = 2,
                    today = today,
                    items = listOf(
                        BatchItem(
                            SowingBatch(
                                id = 1, varietyId = 1, seedCode = "P3", sowingDate = today.minusDays(12),
                                quantity = 50, location = "Vassoio A2",
                            ),
                            "Pomodoro Cuore di Bue",
                        ),
                        BatchItem(
                            SowingBatch(
                                id = 2, varietyId = 2, sowingDate = today.minusDays(30), quantity = 24,
                                status = BatchStatus.GERMINATED, germinationDate = today.minusDays(20),
                                germinatedCount = 20,
                            ),
                            "Basilico genovese",
                        ),
                    ),
                ),
                onFilterChange = {},
                onOpenBatch = {},
                onAddBatch = {},
                onAdvance = {},
            )
        }
    }
}

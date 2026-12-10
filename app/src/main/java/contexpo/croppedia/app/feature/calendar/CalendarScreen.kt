package contexpo.croppedia.app.feature.calendar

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.text.formatDateTime
import contexpo.croppedia.app.core.text.formatLongDay
import contexpo.croppedia.app.core.text.monthLabel
import contexpo.croppedia.app.core.ui.MessageBlock
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SowingBatch
import contexpo.croppedia.app.data.model.Variety
import contexpo.croppedia.app.feature.weather.AlertType
import contexpo.croppedia.app.feature.weather.WeatherAlert
import contexpo.croppedia.app.feature.weather.WeatherSnapshot
import contexpo.croppedia.app.feature.weather.alertDescription
import java.time.LocalDate

/** "What to do now": windows open this month, batches needing attention, and the weather alerts. */
@Composable
fun CalendarScreen(
    onOpenVariety: (Long) -> Unit,
    onOpenBatch: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarContent(state, onOpenVariety, onOpenBatch, onOpenSettings, modifier)
}

@Composable
internal fun CalendarContent(
    state: CalendarUiState,
    onOpenVariety: (Long) -> Unit,
    onOpenBatch: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val report = state.report
    if (state.isLoading || report == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.calendar_today, formatLongDay(report.today)),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        item { WeatherCard(state, onOpenSettings) }

        if (report.isEmpty) {
            item {
                MessageBlock(
                    title = stringResource(R.string.calendar_empty_title),
                    body = stringResource(R.string.calendar_empty_body),
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        }

        if (report.batchAlerts.isNotEmpty()) {
            item { SectionTitle(R.string.calendar_section_batches) }
            items(report.batchAlerts, key = { "batch-${it.batch.id}" }) { alert ->
                EntryCard(
                    title = alert.variety?.name ?: stringResource(R.string.batch_variety_unknown),
                    subtitle = batchAlertText(alert),
                    onClick = { onOpenBatch(alert.batch.id) },
                    highlight = alert.kind == BatchAlertKind.WAITING_TOO_LONG ||
                        alert.kind == BatchAlertKind.GERMINATION_OVERDUE,
                )
            }
        }

        windowSection(R.string.calendar_section_sow, report.sow, onOpenVariety)
        windowSection(R.string.calendar_section_transplant, report.transplant, onOpenVariety)
        windowSection(R.string.calendar_section_harvest, report.harvest, onOpenVariety)

        if (report.upcoming.isNotEmpty()) {
            item {
                SectionTitle(
                    R.string.calendar_section_upcoming,
                    monthLabel(report.today.monthValue % 12 + 1),
                )
            }
            items(report.upcoming, key = { "up-${it.phase}-${it.variety.id}" }) { entry ->
                EntryCard(
                    title = entry.variety.name,
                    subtitle = stringResource(entry.phase.labelRes()),
                    onClick = { onOpenVariety(entry.variety.id) },
                )
            }
        }

        if (report.varietiesWithoutMonths > 0) {
            item {
                Text(
                    text = stringResource(R.string.calendar_without_months, report.varietiesWithoutMonths),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.windowSection(
    titleRes: Int,
    entries: List<WindowEntry>,
    onOpenVariety: (Long) -> Unit,
) {
    if (entries.isEmpty()) return
    item { SectionTitle(titleRes) }
    items(entries, key = { "${it.phase}-${it.variety.id}" }) { entry ->
        EntryCard(
            title = entry.variety.name,
            subtitle = if (entry.lastMonth) stringResource(R.string.calendar_last_month) else null,
            onClick = { onOpenVariety(entry.variety.id) },
            highlight = entry.lastMonth,
        )
    }
}

@Composable
private fun SectionTitle(titleRes: Int, vararg args: Any) {
    Text(
        text = stringResource(titleRes, *args),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun EntryCard(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    highlight: Boolean = false,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WeatherCard(state: CalendarUiState, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val snapshot = state.weather
    val hasAlerts = snapshot != null && snapshot.alerts.isNotEmpty()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (hasAlerts) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = if (hasAlerts) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                !state.hasLocation -> {
                    Text(stringResource(R.string.calendar_weather_no_location), style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.action_open_settings)) }
                    }
                }
                snapshot == null -> Text(
                    text = stringResource(R.string.calendar_weather_not_checked),
                    style = MaterialTheme.typography.bodyMedium,
                )
                else -> {
                    Text(
                        text = stringResource(R.string.calendar_weather_title, snapshot.placeName),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (snapshot.alerts.isEmpty()) {
                        Text(stringResource(R.string.calendar_weather_none), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        snapshot.alerts.forEach { alert ->
                            Text(alertDescription(context, alert), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Text(
                        text = stringResource(R.string.calendar_weather_checked, formatDateTime(snapshot.checkedAtMillis)),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun batchAlertText(alert: BatchAlert): String = stringResource(
    when (alert.kind) {
        BatchAlertKind.WAITING_TOO_LONG -> R.string.calendar_batch_waiting
        BatchAlertKind.GERMINATION_OVERDUE -> R.string.calendar_batch_germination_overdue
        BatchAlertKind.HARVEST_DUE -> R.string.calendar_batch_harvest_due
        BatchAlertKind.READY_TO_TRANSPLANT -> R.string.calendar_batch_ready
    },
    alert.days,
)

private fun Phase.labelRes(): Int = when (this) {
    Phase.SOW -> R.string.label_sowing
    Phase.TRANSPLANT -> R.string.label_transplant
    Phase.HARVEST -> R.string.label_harvest
}

@PreviewLightDark
@Composable
private fun CalendarPreview() {
    val today = LocalDate.of(2026, 4, 10)
    val tomato = Variety(id = 1, name = "Pomodoro Cuore di Bue", sowingMonths = setOf(2, 3, 4), transplantMonths = setOf(5))
    val basil = Variety(id = 2, name = "Basilico genovese", sowingMonths = setOf(4, 5), harvestMonths = setOf(7))
    val batch = SowingBatch(
        id = 1, varietyId = 1, sowingDate = today.minusDays(40), status = BatchStatus.GERMINATED,
        germinationDate = today.minusDays(35),
    )
    val report = buildCalendarReport(today, listOf(tomato, basil), listOf(batch))
    CropPediaTheme {
        Surface {
            CalendarContent(
                state = CalendarUiState(
                    isLoading = false,
                    report = report,
                    hasLocation = true,
                    weather = WeatherSnapshot(
                        checkedAtMillis = 0L,
                        placeName = "Verona",
                        alerts = listOf(WeatherAlert(AlertType.FROST, today.plusDays(2), -2.0)),
                    ),
                ),
                onOpenVariety = {},
                onOpenBatch = {},
                onOpenSettings = {},
            )
        }
    }
}

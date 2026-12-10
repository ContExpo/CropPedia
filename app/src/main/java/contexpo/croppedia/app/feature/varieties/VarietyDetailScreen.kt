package contexpo.croppedia.app.feature.varieties

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.text.formatDecimal
import contexpo.croppedia.app.core.text.monthLabel
import contexpo.croppedia.app.core.text.parseMultiValue
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import contexpo.croppedia.app.data.model.Variety

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VarietyDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: VarietyDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }
    val blockedMessage = stringResource(R.string.error_delete_blocked)
    LaunchedEffect(state.deleteBlocked) {
        if (state.deleteBlocked) {
            snackbarHostState.showSnackbar(blockedMessage)
            viewModel.onDeleteBlockedShown()
        }
    }

    val variety = state.variety
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(variety?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (variety != null) {
                        IconButton(onClick = { onEdit(variety.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit))
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            when {
                state.isLoading || state.deleted -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                variety == null -> Text(
                    text = stringResource(R.string.detail_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center),
                )
                else -> VarietyDetailBody(variety, seedCodes = state.seedCodes.map { it.code })
            }
        }
    }

    if (confirmDelete && variety != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = { Text(stringResource(R.string.dialog_delete_body, variety.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete()
                    },
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VarietyDetailBody(
    variety: Variety,
    modifier: Modifier = Modifier,
    seedCodes: List<String> = emptyList(),
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Header(variety)

        val tags = parseMultiValue(variety.tags)
        if (tags.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { TagPill(it) }
            }
        }

        if (variety.sowingMonths.isNotEmpty() || variety.transplantMonths.isNotEmpty() || variety.harvestMonths.isNotEmpty()) {
            DetailSection(R.string.detail_section_calendar) {
                MonthStrip(
                    label = stringResource(R.string.label_sowing),
                    months = variety.sowingMonths,
                    activeColor = MaterialTheme.colorScheme.primary,
                    onActiveColor = MaterialTheme.colorScheme.onPrimary,
                )
                MonthStrip(
                    label = stringResource(R.string.label_transplant),
                    months = variety.transplantMonths,
                    activeColor = MaterialTheme.colorScheme.tertiary,
                    onActiveColor = MaterialTheme.colorScheme.onTertiary,
                )
                MonthStrip(
                    label = stringResource(R.string.label_harvest),
                    months = variety.harvestMonths,
                    activeColor = MaterialTheme.colorScheme.secondary,
                    onActiveColor = MaterialTheme.colorScheme.onSecondary,
                )
            }
        }

        if (seedCodes.isNotEmpty()) {
            DetailSection(R.string.detail_section_seed_codes) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    seedCodes.forEach { TagPill(it) }
                }
            }
        }

        val cultivationRows = listOfNotNull(
            variety.sowingDepthCm?.let { R.string.label_sowing_depth to stringResource(R.string.format_cm, formatDecimal(it)) },
            variety.spacingPlantCm?.let { R.string.label_spacing_plant to stringResource(R.string.format_cm, it.toString()) },
            variety.spacingRowCm?.let { R.string.label_spacing_row to stringResource(R.string.format_cm, it.toString()) },
            variety.sunExposure.rowOrNull(R.string.label_sun),
            variety.waterNeeds.rowOrNull(R.string.label_water),
            variety.soilNotes.rowOrNull(R.string.label_soil),
            daysText(variety.germinationDaysMin, variety.germinationDaysMax)?.let { R.string.label_germination to it },
            daysText(variety.harvestDaysMin, variety.harvestDaysMax)?.let { R.string.label_harvest_time to it },
            variety.cultivationNotes.rowOrNull(R.string.label_cultivation_notes),
        )
        DetailSection(R.string.detail_section_cultivation, rows = cultivationRows)

        val companionRows = listOfNotNull(
            parseMultiValue(variety.companions).takeIf { it.isNotEmpty() }
                ?.let { R.string.label_companions to it.joinToString(", ") },
            parseMultiValue(variety.antagonists).takeIf { it.isNotEmpty() }
                ?.let { R.string.label_antagonists to it.joinToString(", ") },
            variety.pestsDiseases.rowOrNull(R.string.label_pests),
        )
        DetailSection(R.string.detail_section_companions, rows = companionRows)

        val otherRows = listOfNotNull(
            variety.description.rowOrNull(R.string.label_description),
            variety.seedSource.rowOrNull(R.string.label_seed_source),
            variety.notes.rowOrNull(R.string.label_notes),
        )
        DetailSection(R.string.detail_section_other, rows = otherRows)
    }
}

@Composable
private fun Header(variety: Variety) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = variety.name, style = MaterialTheme.typography.headlineSmall)
        variety.species?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val info = listOfNotNull(variety.category, variety.family)
        if (info.isNotEmpty()) {
            Text(
                text = info.joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun String?.rowOrNull(labelRes: Int): Pair<Int, String>? =
    this?.takeIf { it.isNotBlank() }?.let { labelRes to it }

/** "6–10 gg", "90 gg" or `null` when neither value is set. */
@Composable
private fun daysText(min: Int?, max: Int?): String? = when {
    min != null && max != null && min != max -> stringResource(R.string.format_days_range, min, max)
    min != null -> stringResource(R.string.format_days, min)
    max != null -> stringResource(R.string.format_days, max)
    else -> null
}

/** A card with a title and label/value rows; nothing is drawn when there are no rows. */
@Composable
private fun DetailSection(titleRes: Int, rows: List<Pair<Int, String>>) {
    if (rows.isEmpty()) return
    DetailSection(titleRes) {
        rows.forEach { (labelRes, value) -> DetailRow(stringResource(labelRes), value) }
    }
}

@Composable
private fun DetailSection(titleRes: Int, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun TagPill(text: String) {
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Twelve month cells (J F M ...), the ones in [months] highlighted. */
@Composable
private fun MonthStrip(
    label: String,
    months: Set<Int>,
    activeColor: Color,
    onActiveColor: Color,
    modifier: Modifier = Modifier,
) {
    val none = stringResource(R.string.months_none)
    val description = months.sorted().joinToString(", ") { monthLabel(it) }.ifEmpty { none }
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = "$label: $description" },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (month in 1..12) {
                val active = month in months
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) activeColor else MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = monthLabel(month, narrow = true),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) onActiveColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun VarietyDetailPreview() {
    CropPediaTheme {
        Surface {
            VarietyDetailBody(VarietyPreviewData.tomato)
        }
    }
}

package contexpo.croppedia.app.feature.varieties

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.text.monthLabel
import contexpo.croppedia.app.core.text.normalizeForSearch
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme

/**
 * Create / edit form for a variety.
 * [onSaved] receives the saved id and whether the variety was newly created.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VarietyEditScreen(
    onBack: () -> Unit,
    onSaved: (id: Long, wasNew: Boolean) -> Unit,
    viewModel: VarietyEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmDiscard by remember { mutableStateOf(false) }

    // Leaving with unsaved edits asks first: nothing the user typed is thrown away silently.
    BackHandler(enabled = state.isDirty) { confirmDiscard = true }

    LaunchedEffect(state.savedId) {
        state.savedId?.let { onSaved(it, state.isNew) }
    }
    val saveFailedMessage = stringResource(R.string.error_save_failed)
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) {
            snackbarHostState.showSnackbar(saveFailedMessage)
            viewModel.onSaveFailedShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (state.isNew) R.string.form_title_new else R.string.form_title_edit))
                },
                navigationIcon = {
                    IconButton(onClick = { if (state.isDirty) confirmDiscard = true else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = viewModel::save,
                        enabled = !state.isLoading && !state.notFound && !state.isSaving,
                    ) { Text(stringResource(R.string.action_save)) }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.notFound -> Text(
                    text = stringResource(R.string.detail_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center),
                )
                else -> VarietyFormContent(
                    form = state.form,
                    errors = state.errors,
                    categorySuggestions = state.categorySuggestions,
                    onChange = viewModel::onFormChange,
                )
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.dialog_discard_title)) },
            text = { Text(stringResource(R.string.dialog_discard_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDiscard = false
                        onBack()
                    },
                ) { Text(stringResource(R.string.action_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VarietyFormContent(
    form: VarietyFormState,
    errors: Map<FormField, FormError>,
    categorySuggestions: List<String>,
    onChange: (VarietyFormState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionTitle(R.string.form_section_main)
        TextInput(R.string.form_name, form.name, { onChange(form.copy(name = it)) }, error = errors[FormField.NAME])
        TextInput(R.string.label_species, form.species, { onChange(form.copy(species = it)) })
        TextInput(R.string.label_family, form.family, { onChange(form.copy(family = it)) })
        TextInput(R.string.label_category, form.category, { onChange(form.copy(category = it)) })
        ChoiceChips(
            options = categorySuggestions.map { it to it },
            selected = form.category,
            onSelect = { onChange(form.copy(category = it)) },
        )
        TextInput(R.string.label_description, form.description, { onChange(form.copy(description = it)) }, minLines = 3)

        SectionTitle(R.string.form_section_calendar)
        MonthPicker(R.string.label_sowing, form.sowingMonths) { onChange(form.copy(sowingMonths = it)) }
        MonthPicker(R.string.label_transplant, form.transplantMonths) { onChange(form.copy(transplantMonths = it)) }
        MonthPicker(R.string.label_harvest, form.harvestMonths) { onChange(form.copy(harvestMonths = it)) }

        SectionTitle(R.string.form_section_cultivation)
        TextInput(
            R.string.form_sowing_depth, form.sowingDepthCm, { onChange(form.copy(sowingDepthCm = it)) },
            error = errors[FormField.SOWING_DEPTH], keyboardType = KeyboardType.Decimal,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextInput(
                R.string.form_spacing_plant, form.spacingPlantCm, { onChange(form.copy(spacingPlantCm = it)) },
                modifier = Modifier.weight(1f), error = errors[FormField.SPACING_PLANT], keyboardType = KeyboardType.Number,
            )
            TextInput(
                R.string.form_spacing_row, form.spacingRowCm, { onChange(form.copy(spacingRowCm = it)) },
                modifier = Modifier.weight(1f), error = errors[FormField.SPACING_ROW], keyboardType = KeyboardType.Number,
            )
        }
        Text(stringResource(R.string.label_sun), style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = VarietyOptions.sunExposure.map { it.value to stringResource(it.labelRes) },
            selected = form.sunExposure,
            onSelect = { onChange(form.copy(sunExposure = it)) },
        )
        Text(stringResource(R.string.label_water), style = MaterialTheme.typography.labelLarge)
        ChoiceChips(
            options = VarietyOptions.waterNeeds.map { it.value to stringResource(it.labelRes) },
            selected = form.waterNeeds,
            onSelect = { onChange(form.copy(waterNeeds = it)) },
        )
        TextInput(R.string.label_soil, form.soilNotes, { onChange(form.copy(soilNotes = it)) })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextInput(
                R.string.form_germination_min, form.germinationDaysMin, { onChange(form.copy(germinationDaysMin = it)) },
                modifier = Modifier.weight(1f), error = errors[FormField.GERMINATION_MIN], keyboardType = KeyboardType.Number,
            )
            TextInput(
                R.string.form_germination_max, form.germinationDaysMax, { onChange(form.copy(germinationDaysMax = it)) },
                modifier = Modifier.weight(1f), error = errors[FormField.GERMINATION_MAX], keyboardType = KeyboardType.Number,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextInput(
                R.string.form_harvest_min, form.harvestDaysMin, { onChange(form.copy(harvestDaysMin = it)) },
                modifier = Modifier.weight(1f), error = errors[FormField.HARVEST_MIN], keyboardType = KeyboardType.Number,
            )
            TextInput(
                R.string.form_harvest_max, form.harvestDaysMax, { onChange(form.copy(harvestDaysMax = it)) },
                modifier = Modifier.weight(1f), error = errors[FormField.HARVEST_MAX], keyboardType = KeyboardType.Number,
            )
        }
        TextInput(R.string.label_cultivation_notes, form.cultivationNotes, { onChange(form.copy(cultivationNotes = it)) }, minLines = 3)

        SectionTitle(R.string.form_section_companions)
        TextInput(
            R.string.label_companions, form.companions, { onChange(form.copy(companions = it)) },
            hintRes = R.string.form_hint_multi,
        )
        TextInput(
            R.string.label_antagonists, form.antagonists, { onChange(form.copy(antagonists = it)) },
            hintRes = R.string.form_hint_multi,
        )
        TextInput(R.string.label_pests, form.pestsDiseases, { onChange(form.copy(pestsDiseases = it)) }, minLines = 2)

        SectionTitle(R.string.form_section_other)
        TextInput(R.string.label_seed_source, form.seedSource, { onChange(form.copy(seedSource = it)) })
        TextInput(
            R.string.label_tags, form.tags, { onChange(form.copy(tags = it)) },
            hintRes = R.string.form_hint_multi,
        )
        TextInput(R.string.label_notes, form.notes, { onChange(form.copy(notes = it)) }, minLines = 3)
    }
}

@Composable
private fun SectionTitle(@StringRes titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun TextInput(
    @StringRes labelRes: Int,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    error: FormError? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    @StringRes hintRes: Int? = null,
) {
    val isText = keyboardType == KeyboardType.Text
    val supporting = error?.let { it.message() } ?: hintRes?.let { stringResource(it) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(stringResource(labelRes)) },
        isError = error != null,
        supportingText = supporting?.let { message -> { Text(message) } },
        keyboardOptions = KeyboardOptions(
            capitalization = if (isText) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            keyboardType = keyboardType,
        ),
        singleLine = minLines == 1,
        minLines = minLines,
    )
}

@Composable
private fun FormError.message(): String = stringResource(
    when (this) {
        FormError.REQUIRED -> R.string.error_required
        FormError.DUPLICATE -> R.string.error_duplicate
        FormError.INVALID_NUMBER -> R.string.error_invalid_number
        FormError.RANGE -> R.string.error_range
    },
)

/** Single choice from [options] (value to label); tapping the selected chip clears it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceChips(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val selectedKey = selected.normalizeForSearch()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val isSelected = value.normalizeForSearch() == selectedKey
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(if (isSelected) "" else value) },
                label = { Text(label) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthPicker(
    @StringRes titleRes: Int,
    selected: Set<Int>,
    onChange: (Set<Int>) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(titleRes), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (month in 1..12) {
                FilterChip(
                    selected = month in selected,
                    onClick = { onChange(if (month in selected) selected - month else selected + month) },
                    label = { Text(monthLabel(month, short = true)) },
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun VarietyFormPreview() {
    CropPediaTheme {
        Surface {
            VarietyFormContent(
                form = VarietyPreviewData.tomato.toFormState(),
                errors = mapOf(FormField.SPACING_ROW to FormError.INVALID_NUMBER),
                categorySuggestions = listOf("ortaggio", "aromatica", "fiore"),
                onChange = {},
            )
        }
    }
}

package contexpo.croppedia.app.feature.sowing

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.ui.DateField
import contexpo.croppedia.app.core.ui.VarietyPickerDialog
import contexpo.croppedia.app.data.model.BatchStatus

/** Create / edit form for a sowing batch. Typing a nursery code selects its variety. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchEditScreen(
    onBack: () -> Unit,
    viewModel: BatchEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmDiscard by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    BackHandler(enabled = state.isDirty) { confirmDiscard = true }

    LaunchedEffect(state.finished) {
        if (state.finished) onBack()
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
                title = { Text(stringResource(if (state.isNew) R.string.batch_title_new else R.string.batch_title_edit)) },
                navigationIcon = {
                    IconButton(onClick = { if (state.isDirty) confirmDiscard = true else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (!state.isNew && !state.isLoading && !state.notFound) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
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
                    text = stringResource(R.string.batch_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center),
                )
                else -> BatchForm(state, viewModel)
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.batch_delete_title)) },
            text = { Text(stringResource(R.string.batch_delete_body)) },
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
private fun BatchForm(state: BatchEditUiState, viewModel: BatchEditViewModel) {
    val form = state.form
    val errors = state.errors
    var pickerOpen by remember { mutableStateOf(false) }
    val varietyName = state.varieties.firstOrNull { it.id == form.varietyId }?.name

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = form.seedCode,
            onValueChange = viewModel::onSeedCodeChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.batch_field_code)) },
            singleLine = true,
            supportingText = {
                val match = state.matchedCode
                Text(
                    when {
                        match != null -> stringResource(R.string.batch_code_found, match.label)
                        form.seedCode.isNotBlank() -> stringResource(R.string.batch_code_not_found)
                        else -> stringResource(R.string.batch_code_hint)
                    },
                )
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.batch_field_variety), style = MaterialTheme.typography.labelLarge)
            OutlinedButton(onClick = { pickerOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = varietyName ?: stringResource(R.string.batch_variety_choose),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            errors[BatchField.VARIETY]?.let {
                Text(stringResource(it.messageRes()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        DateField(
            label = stringResource(R.string.batch_field_sowing_date),
            date = form.sowingDate,
            onDateChange = { date -> if (date != null) viewModel.onFormChange(form.copy(sowingDate = date)) },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(
                label = stringResource(R.string.batch_field_quantity),
                value = form.quantity,
                error = errors[BatchField.QUANTITY],
                onChange = { viewModel.onFormChange(form.copy(quantity = it)) },
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = form.location,
                onValueChange = { viewModel.onFormChange(form.copy(location = it)) },
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.batch_field_location)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }

        Text(stringResource(R.string.batch_field_status), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BatchStatus.entries.forEach { status ->
                FilterChip(
                    selected = status == form.status,
                    onClick = { viewModel.onStatusChange(status) },
                    label = { Text(stringResource(status.labelRes())) },
                )
            }
        }

        if (form.showGermination) {
            DateField(
                label = stringResource(R.string.batch_field_germination_date),
                date = form.germinationDate,
                onDateChange = { viewModel.onFormChange(form.copy(germinationDate = it)) },
                modifier = Modifier.fillMaxWidth(),
                clearable = true,
                errorText = errors[BatchField.GERMINATION_DATE]?.let { stringResource(it.messageRes()) },
            )
            NumberField(
                label = stringResource(R.string.batch_field_germinated_count),
                value = form.germinatedCount,
                error = errors[BatchField.GERMINATED_COUNT],
                onChange = { viewModel.onFormChange(form.copy(germinatedCount = it)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (form.showTransplant) {
            DateField(
                label = stringResource(R.string.batch_field_transplant_date),
                date = form.transplantDate,
                onDateChange = { viewModel.onFormChange(form.copy(transplantDate = it)) },
                modifier = Modifier.fillMaxWidth(),
                clearable = true,
                errorText = errors[BatchField.TRANSPLANT_DATE]?.let { stringResource(it.messageRes()) },
            )
        }

        OutlinedTextField(
            value = form.notes,
            onValueChange = { viewModel.onFormChange(form.copy(notes = it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.label_notes)) },
            minLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }

    if (pickerOpen) {
        VarietyPickerDialog(
            varieties = state.varieties,
            selectedId = form.varietyId,
            onPick = { variety ->
                if (variety != null) viewModel.onFormChange(form.copy(varietyId = variety.id))
                pickerOpen = false
            },
            onDismiss = { pickerOpen = false },
        )
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    error: BatchError?,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it.messageRes())) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

private fun BatchError.messageRes(): Int = when (this) {
    BatchError.REQUIRED -> R.string.error_required
    BatchError.INVALID_NUMBER -> R.string.error_invalid_number
    BatchError.BEFORE_SOWING -> R.string.batch_error_before_sowing
    BatchError.BEFORE_GERMINATION -> R.string.batch_error_before_germination
    BatchError.ABOVE_QUANTITY -> R.string.batch_error_above_quantity
}

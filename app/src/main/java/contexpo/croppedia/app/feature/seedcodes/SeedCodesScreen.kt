package contexpo.croppedia.app.feature.seedcodes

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.ui.MessageBlock
import contexpo.croppedia.app.core.ui.SearchField
import contexpo.croppedia.app.core.ui.VarietyPickerDialog
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.Variety

/** The nursery code list: quick search, tap a code to open its variety card, pencil to edit. */
@Composable
fun SeedCodesScreen(
    onOpenVariety: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SeedCodesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SeedCodesContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onAdd = viewModel::onAdd,
        onEdit = viewModel::onEdit,
        onOpenVariety = onOpenVariety,
        onCodeChange = viewModel::onCodeChange,
        onLabelChange = viewModel::onLabelChange,
        onNotesChange = viewModel::onNotesChange,
        onPickVariety = viewModel::onPickVariety,
        onSave = viewModel::onSave,
        onDelete = viewModel::onDelete,
        onDismissEditor = viewModel::onDismissEditor,
        modifier = modifier,
    )
}

@Composable
internal fun SeedCodesContent(
    state: SeedCodesUiState,
    onQueryChange: (String) -> Unit,
    onAdd: () -> Unit,
    onEdit: (SeedCode) -> Unit,
    onOpenVariety: (Long) -> Unit,
    onCodeChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onPickVariety: (Variety?) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismissEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SearchField(
                query = state.query,
                onQueryChange = onQueryChange,
                hint = stringResource(R.string.seed_codes_search_hint),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.totalCount == 0 -> MessageBlock(
                    title = stringResource(R.string.seed_codes_empty_title),
                    body = stringResource(R.string.seed_codes_empty_body),
                )
                state.items.isEmpty() -> MessageBlock(
                    title = stringResource(R.string.varieties_no_results_title),
                    body = stringResource(R.string.seed_codes_no_results_body),
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.items, key = { it.seedCode.code }) { item ->
                        SeedCodeCard(
                            item = item,
                            onClick = {
                                val varietyId = item.seedCode.varietyId
                                if (varietyId != null) onOpenVariety(varietyId) else onEdit(item.seedCode)
                            },
                            onEdit = { onEdit(item.seedCode) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add_seed_code))
        }
    }

    state.editor?.let { editor ->
        SeedCodeEditorDialog(
            editor = editor,
            varieties = state.varieties,
            onCodeChange = onCodeChange,
            onLabelChange = onLabelChange,
            onNotesChange = onNotesChange,
            onPickVariety = onPickVariety,
            onSave = onSave,
            onDelete = onDelete,
            onDismiss = onDismissEditor,
        )
    }
}

@Composable
private fun SeedCodeCard(
    item: SeedCodeItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = item.seedCode.code, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = item.seedCode.label,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.varietyName != null) {
                    Text(
                        text = stringResource(R.string.seed_code_opens_variety, item.varietyName),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.seed_code_no_variety),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                item.seedCode.notes?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.action_edit))
            }
        }
    }
}

@Composable
private fun SeedCodeEditorDialog(
    editor: SeedCodeEditor,
    varieties: List<Variety>,
    onCodeChange: (String) -> Unit,
    onLabelChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onPickVariety: (Variety?) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pickerOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val linkedName = varieties.firstOrNull { it.id == editor.varietyId }?.name

    AlertDialog(
        onDismissRequest = { if (editor.isDirty) confirmDiscard = true else onDismiss() },
        title = {
            Text(stringResource(if (editor.isNew) R.string.seed_code_new_title else R.string.seed_code_edit_title))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = editor.code,
                    onValueChange = onCodeChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.seed_code_field_code)) },
                    singleLine = true,
                    isError = editor.errors.containsKey(SeedCodeField.CODE),
                    supportingText = editor.errors[SeedCodeField.CODE]?.let { error ->
                        { Text(stringResource(error.messageRes())) }
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                )
                OutlinedTextField(
                    value = editor.label,
                    onValueChange = onLabelChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.seed_code_field_label)) },
                    singleLine = true,
                    isError = editor.errors.containsKey(SeedCodeField.LABEL),
                    supportingText = editor.errors[SeedCodeField.LABEL]?.let { error ->
                        { Text(stringResource(error.messageRes())) }
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                Text(
                    text = stringResource(R.string.seed_code_variety_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                OutlinedButton(onClick = { pickerOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(linkedName ?: stringResource(R.string.seed_code_variety_none), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedTextField(
                    value = editor.notes,
                    onValueChange = onNotesChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.seed_code_field_notes)) },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                if (editor.saveFailed) {
                    Text(
                        text = stringResource(R.string.error_save_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (!editor.isNew) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !editor.isSaving) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = { if (editor.isDirty) confirmDiscard = true else onDismiss() }) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

    if (pickerOpen) {
        VarietyPickerDialog(
            varieties = varieties,
            selectedId = editor.varietyId,
            allowNone = true,
            onPick = {
                onPickVariety(it)
                pickerOpen = false
            },
            onDismiss = { pickerOpen = false },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.seed_code_delete_title)) },
            text = { Text(stringResource(R.string.seed_code_delete_body, editor.original?.code.orEmpty())) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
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
                        onDismiss()
                    },
                ) { Text(stringResource(R.string.action_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

private fun SeedCodeError.messageRes(): Int = when (this) {
    SeedCodeError.REQUIRED -> R.string.error_required
    SeedCodeError.DUPLICATE -> R.string.seed_code_error_duplicate
}

@PreviewLightDark
@Composable
private fun SeedCodesPreview() {
    val tomato = Variety(id = 1, name = "Pomodoro Cuore di Bue")
    CropPediaTheme {
        Surface {
            SeedCodesContent(
                state = SeedCodesUiState(
                    isLoading = false,
                    totalCount = 2,
                    items = listOf(
                        SeedCodeItem(SeedCode("P3", 1, "Pomodoro S. Marzano", "semi 2025"), tomato.name),
                        SeedCodeItem(SeedCode("B1", null, "Basilico genovese"), null),
                    ),
                    varieties = listOf(tomato),
                ),
                onQueryChange = {},
                onAdd = {},
                onEdit = {},
                onOpenVariety = {},
                onCodeChange = {},
                onLabelChange = {},
                onNotesChange = {},
                onPickVariety = {},
                onSave = {},
                onDelete = {},
                onDismissEditor = {},
            )
        }
    }
}

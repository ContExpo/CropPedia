package contexpo.croppedia.app.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.text.normalizeForSearch
import contexpo.croppedia.app.data.model.Variety

/** Pick one variety from a searchable list; [allowNone] adds an entry that clears the choice. */
@Composable
fun VarietyPickerDialog(
    varieties: List<Variety>,
    selectedId: Long?,
    onPick: (Variety?) -> Unit,
    onDismiss: () -> Unit,
    allowNone: Boolean = false,
) {
    var query by remember { mutableStateOf("") }
    val key = query.normalizeForSearch()
    val shown = remember(varieties, key) {
        if (key.isEmpty()) varieties else varieties.filter { it.name.normalizeForSearch().contains(key) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.picker_variety_title)) },
        text = {
            Column {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    hint = stringResource(R.string.picker_variety_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 320.dp).padding(top = 8.dp)) {
                    if (allowNone) {
                        item {
                            Text(
                                text = stringResource(R.string.picker_variety_none),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPick(null) }
                                    .padding(vertical = 12.dp),
                            )
                        }
                    }
                    items(shown, key = { it.id }) { variety ->
                        Text(
                            text = variety.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (variety.id == selectedId) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(variety) }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

package contexpo.croppedia.app.feature.seedcodes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.ui.SearchField
import contexpo.croppedia.app.data.repository.SeedCodeRepository
import contexpo.croppedia.app.data.repository.VarietyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class QuickSearchUiState(
    val query: String = "",
    val results: List<SeedCodeItem> = emptyList(),
)

/** Backs the quick search that can be opened from any screen. */
@HiltViewModel
class QuickSearchViewModel @Inject constructor(
    seedCodes: SeedCodeRepository,
    varieties: VarietyRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<QuickSearchUiState> =
        combine(seedCodes.observeAll(), varieties.observeAll(), query) { codes, allVarieties, currentQuery ->
            QuickSearchUiState(
                query = currentQuery,
                results = filterSeedCodes(buildSeedCodeItems(codes, allVarieties), currentQuery).take(MAX_RESULTS),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), QuickSearchUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    private companion object {
        const val MAX_RESULTS = 20
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

/**
 * Type a code, tap the result: the variety's card opens. A code without a card opens the
 * Sigle list instead, where it can be linked.
 */
@Composable
fun QuickSearchDialog(
    onDismiss: () -> Unit,
    onOpenVariety: (Long) -> Unit,
    onOpenSeedCodes: () -> Unit,
    viewModel: QuickSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    fun close() {
        viewModel.onQueryChange("")
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::close,
        title = { Text(stringResource(R.string.quick_search_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchField(
                    query = state.query,
                    onQueryChange = viewModel::onQueryChange,
                    hint = stringResource(R.string.quick_search_hint),
                    modifier = Modifier.fillMaxWidth(),
                    autoFocus = true,
                )
                when {
                    state.query.isBlank() -> Unit
                    state.results.isEmpty() -> Text(
                        text = stringResource(R.string.quick_search_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(state.results, key = { it.seedCode.code }) { item ->
                            SeedCodeResultRow(
                                item = item,
                                onClick = {
                                    val varietyId = item.seedCode.varietyId
                                    close()
                                    if (varietyId != null) onOpenVariety(varietyId) else onOpenSeedCodes()
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = ::close) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
private fun SeedCodeResultRow(item: SeedCodeItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(text = item.seedCode.code, style = MaterialTheme.typography.titleMedium)
        Text(text = item.seedCode.label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = item.varietyName?.let { stringResource(R.string.seed_code_opens_variety, it) }
                ?: stringResource(R.string.seed_code_no_variety),
            style = MaterialTheme.typography.labelMedium,
            color = if (item.varietyName != null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.tertiary
            },
        )
    }
}

package contexpo.croppedia.app.feature.varieties

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.text.monthLabel
import contexpo.croppedia.app.core.text.parseMultiValue
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import contexpo.croppedia.app.data.model.Variety

@Composable
fun VarietiesScreen(
    onOpenVariety: (Long) -> Unit,
    onAddVariety: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VarietyListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    VarietiesContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onCategoryChange = viewModel::onCategoryChange,
        onSowingMonthChange = viewModel::onSowingMonthChange,
        onTagChange = viewModel::onTagChange,
        onResetFilters = viewModel::onResetFilters,
        onOpenVariety = onOpenVariety,
        onAddVariety = onAddVariety,
        modifier = modifier,
    )
}

@Composable
internal fun VarietiesContent(
    state: VarietyListUiState,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (String?) -> Unit,
    onSowingMonthChange: (Int?) -> Unit,
    onTagChange: (String?) -> Unit,
    onResetFilters: () -> Unit,
    onOpenVariety: (Long) -> Unit,
    onAddVariety: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SearchField(
                query = state.filters.query,
                onQueryChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
            FilterRow(
                state = state,
                onCategoryChange = onCategoryChange,
                onSowingMonthChange = onSowingMonthChange,
                onTagChange = onTagChange,
            )

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.totalCount == 0 -> MessageBlock(
                    title = stringResource(R.string.varieties_empty_title),
                    body = stringResource(R.string.varieties_empty_body),
                )

                state.varieties.isEmpty() -> MessageBlock(
                    title = stringResource(R.string.varieties_no_results_title),
                    body = stringResource(R.string.varieties_no_results_body),
                    actionLabel = stringResource(R.string.action_reset_filters),
                    onAction = onResetFilters,
                )

                else -> {
                    if (state.filters.isActive) {
                        Text(
                            text = stringResource(R.string.varieties_count, state.varieties.size, state.totalCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.varieties, key = { it.id }) { variety ->
                            VarietyCard(variety = variety, onClick = { onOpenVariety(variety.id) })
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddVariety,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add_variety))
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.varieties_search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.action_clear))
                }
            }
        },
    )
}

@Composable
private fun FilterRow(
    state: VarietyListUiState,
    onCategoryChange: (String?) -> Unit,
    onSowingMonthChange: (Int?) -> Unit,
    onTagChange: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DropdownFilterChip(
            label = state.filters.category ?: stringResource(R.string.filter_category),
            selected = state.filters.category != null,
            options = state.categories.map { it to it },
            onSelect = onCategoryChange,
        )
        DropdownFilterChip(
            label = state.filters.sowingMonth?.let { monthLabel(it) }
                ?: stringResource(R.string.filter_sowing_month),
            selected = state.filters.sowingMonth != null,
            options = (1..12).map { it to monthLabel(it) },
            onSelect = onSowingMonthChange,
        )
        DropdownFilterChip(
            label = state.filters.tag ?: stringResource(R.string.filter_tag),
            selected = state.filters.tag != null,
            options = state.tags.map { it to it },
            onSelect = onTagChange,
        )
    }
}

/** A filter chip that opens a menu with a "any" entry plus the given [options] (value to label). */
@Composable
private fun <T> DropdownFilterChip(
    label: String,
    selected: Boolean,
    options: List<Pair<T, String>>,
    onSelect: (T?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected,
            onClick = { expanded = true },
            enabled = options.isNotEmpty() || selected,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.filter_any)) },
                onClick = {
                    onSelect(null)
                    expanded = false
                },
            )
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun VarietyCard(
    variety: Variety,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = variety.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            variety.species?.let { species ->
                Text(
                    text = species,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val info = listOfNotNull(variety.category) + parseMultiValue(variety.tags)
            if (info.isNotEmpty()) {
                Text(
                    text = info.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (variety.sowingMonths.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.variety_card_sowing,
                        variety.sowingMonths.sorted().joinToString(", ") { monthLabel(it, short = true) },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MessageBlock(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction, modifier = Modifier.padding(top = 8.dp)) { Text(actionLabel) }
        }
    }
}

@PreviewLightDark
@Composable
private fun VarietiesContentPreview() {
    CropPediaTheme {
        Surface {
            VarietiesContent(
                state = VarietyListUiState(
                    isLoading = false,
                    varieties = VarietyPreviewData.all,
                    totalCount = 2,
                    categories = listOf("aromatica", "ortaggio"),
                    tags = listOf("estate", "grosso"),
                ),
                onQueryChange = {},
                onCategoryChange = {},
                onSowingMonthChange = {},
                onTagChange = {},
                onResetFilters = {},
                onOpenVariety = {},
                onAddVariety = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun VarietiesEmptyPreview() {
    CropPediaTheme {
        Surface {
            VarietiesContent(
                state = VarietyListUiState(isLoading = false),
                onQueryChange = {},
                onCategoryChange = {},
                onSowingMonthChange = {},
                onTagChange = {},
                onResetFilters = {},
                onOpenVariety = {},
                onAddVariety = {},
            )
        }
    }
}

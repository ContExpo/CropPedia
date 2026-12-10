package contexpo.croppedia.app.feature.varieties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.data.model.Variety
import contexpo.croppedia.app.data.repository.VarietyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class VarietyListUiState(
    val isLoading: Boolean = true,
    /** Varieties that pass the current filters. */
    val varieties: List<Variety> = emptyList(),
    /** Number of varieties in the database, ignoring filters. */
    val totalCount: Int = 0,
    val filters: VarietyFilters = VarietyFilters(),
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
)

@HiltViewModel
class VarietyListViewModel @Inject constructor(
    repository: VarietyRepository,
) : ViewModel() {

    private val filters = MutableStateFlow(VarietyFilters())

    val uiState: StateFlow<VarietyListUiState> =
        combine(repository.observeAll(), filters) { all, currentFilters ->
            VarietyListUiState(
                isLoading = false,
                varieties = all.applyFilters(currentFilters),
                totalCount = all.size,
                filters = currentFilters,
                categories = all.availableCategories(),
                tags = all.availableTags(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VarietyListUiState())

    fun onQueryChange(query: String) = filters.update { it.copy(query = query) }

    fun onCategoryChange(category: String?) = filters.update { it.copy(category = category) }

    fun onSowingMonthChange(month: Int?) = filters.update { it.copy(sowingMonth = month) }

    fun onTagChange(tag: String?) = filters.update { it.copy(tag = tag) }

    fun onResetFilters() = filters.update { VarietyFilters() }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

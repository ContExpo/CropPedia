package contexpo.croppedia.app.feature.sowing

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.data.model.SowingBatch
import contexpo.croppedia.app.data.repository.SowingBatchRepository
import contexpo.croppedia.app.data.repository.VarietyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class BatchItem(val batch: SowingBatch, val varietyName: String)

data class SowingUiState(
    val isLoading: Boolean = true,
    val filter: BatchFilter = BatchFilter.ACTIVE,
    /** Batches that pass the filter, newest first. */
    val items: List<BatchItem> = emptyList(),
    /** Batches in the database, whatever the filter. */
    val totalCount: Int = 0,
    val today: LocalDate = LocalDate.now(),
    val updateFailed: Boolean = false,
)

@HiltViewModel
class SowingViewModel @Inject constructor(
    private val batches: SowingBatchRepository,
    varieties: VarietyRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(BatchFilter.ACTIVE)
    private val updateFailed = MutableStateFlow(false)

    val uiState: StateFlow<SowingUiState> =
        combine(batches.observeAll(), varieties.observeAll(), filter, updateFailed) { all, allVarieties, currentFilter, failed ->
            val nameById = allVarieties.associate { it.id to it.name }
            SowingUiState(
                isLoading = false,
                filter = currentFilter,
                items = all
                    .filter { it.status in currentFilter.statuses }
                    .map { BatchItem(it, nameById[it.varietyId].orEmpty()) },
                totalCount = all.size,
                today = LocalDate.now(),
                updateFailed = failed,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SowingUiState())

    fun onFilterChange(value: BatchFilter) {
        filter.value = value
    }

    /** Quick action on a card: moves the batch to its next status, dated today. */
    fun onAdvance(batch: SowingBatch) {
        viewModelScope.launch {
            try {
                batches.update(batch.advance(LocalDate.now()))
            } catch (error: SQLiteException) {
                Log.e(TAG, "Cannot update batch ${batch.id}", error)
                updateFailed.update { true }
            }
        }
    }

    fun onUpdateFailedShown() {
        updateFailed.value = false
    }

    private companion object {
        const val TAG = "SowingViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

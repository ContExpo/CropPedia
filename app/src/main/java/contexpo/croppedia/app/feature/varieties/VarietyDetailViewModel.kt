package contexpo.croppedia.app.feature.varieties

import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.core.navigation.Routes
import contexpo.croppedia.app.data.model.Variety
import contexpo.croppedia.app.data.repository.VarietyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VarietyDetailUiState(
    val isLoading: Boolean = true,
    /** `null` once loaded means the variety does not exist (any more). */
    val variety: Variety? = null,
    /** Set after a successful delete; the screen then navigates back. */
    val deleted: Boolean = false,
    /** Delete refused because sowing batches still reference the variety. */
    val deleteBlocked: Boolean = false,
)

@HiltViewModel
class VarietyDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VarietyRepository,
) : ViewModel() {

    private val varietyId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_VARIETY_ID)) {
        "Missing ${Routes.ARG_VARIETY_ID} navigation argument"
    }

    private val _uiState = MutableStateFlow(VarietyDetailUiState())
    val uiState: StateFlow<VarietyDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeById(varietyId).collect { variety ->
                _uiState.update { it.copy(isLoading = false, variety = variety) }
            }
        }
    }

    fun delete() {
        val variety = _uiState.value.variety ?: return
        viewModelScope.launch {
            try {
                repository.delete(variety)
                _uiState.update { it.copy(deleted = true) }
            } catch (error: SQLiteConstraintException) {
                // SowingBatch uses ON DELETE RESTRICT: tell the user instead of losing data.
                Log.w(TAG, "Delete blocked by linked sowing batches", error)
                _uiState.update { it.copy(deleteBlocked = true) }
            }
        }
    }

    fun onDeleteBlockedShown() {
        _uiState.update { it.copy(deleteBlocked = false) }
    }

    private companion object {
        const val TAG = "VarietyDetailViewModel"
    }
}

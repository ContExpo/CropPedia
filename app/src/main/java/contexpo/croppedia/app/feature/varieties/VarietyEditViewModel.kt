package contexpo.croppedia.app.feature.varieties

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.core.navigation.Routes
import contexpo.croppedia.app.core.text.normalizeForSearch
import contexpo.croppedia.app.data.model.Variety
import contexpo.croppedia.app.data.repository.VarietyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VarietyEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    /** Editing a variety that no longer exists. */
    val notFound: Boolean = false,
    val form: VarietyFormState = VarietyFormState(),
    val errors: Map<FormField, FormError> = emptyMap(),
    /** True when the form differs from what was loaded (guards against losing edits). */
    val isDirty: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    /** Set once the variety has been written; the screen then navigates away. */
    val savedId: Long? = null,
    /** Categories offered as quick choices: the defaults plus the ones already in use. */
    val categorySuggestions: List<String> = emptyList(),
)

@HiltViewModel
class VarietyEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VarietyRepository,
) : ViewModel() {

    private val varietyId: Long = savedStateHandle.get<Long>(Routes.ARG_VARIETY_ID) ?: Routes.NEW_VARIETY_ID

    private var original: Variety? = null
    private var initialForm = VarietyFormState()

    private val _uiState = MutableStateFlow(VarietyEditUiState(isNew = varietyId == Routes.NEW_VARIETY_ID))
    val uiState: StateFlow<VarietyEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val existing = repository.getAll()
        val used = existing.availableCategories()
        val defaults = VarietyOptions.categories.map { it.value }
        val suggestions = (defaults + used).distinctBy { it.normalizeForSearch() }

        if (varietyId == Routes.NEW_VARIETY_ID) {
            _uiState.update { it.copy(isLoading = false, categorySuggestions = suggestions) }
            return
        }

        val variety = existing.firstOrNull { it.id == varietyId }
        if (variety == null) {
            _uiState.update { it.copy(isLoading = false, notFound = true) }
            return
        }
        original = variety
        initialForm = variety.toFormState()
        _uiState.update {
            it.copy(isLoading = false, isNew = false, form = initialForm, categorySuggestions = suggestions)
        }
    }

    fun onFormChange(form: VarietyFormState) {
        _uiState.update {
            it.copy(form = form, isDirty = form != initialForm, errors = emptyMap(), saveFailed = false)
        }
    }

    fun onSaveFailedShown() {
        _uiState.update { it.copy(saveFailed = false) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading || state.notFound) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveFailed = false) }

            val nameTaken = repository.isNameTaken(state.form.name, excludeId = original?.id ?: 0)
            val errors = state.form.validate(nameTaken)
            if (errors.isNotEmpty()) {
                _uiState.update { it.copy(isSaving = false, errors = errors) }
                return@launch
            }

            try {
                val variety = state.form.toVariety(original)
                val id = if (original == null) {
                    repository.add(variety)
                } else {
                    repository.update(variety)
                    variety.id
                }
                _uiState.update { it.copy(isSaving = false, savedId = id) }
            } catch (error: SQLiteException) {
                Log.e(TAG, "Cannot save variety", error)
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    private companion object {
        const val TAG = "VarietyEditViewModel"
    }
}

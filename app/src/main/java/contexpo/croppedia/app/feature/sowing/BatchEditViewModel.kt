package contexpo.croppedia.app.feature.sowing

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.core.navigation.Routes
import contexpo.croppedia.app.data.model.BatchStatus
import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.SowingBatch
import contexpo.croppedia.app.data.model.Variety
import contexpo.croppedia.app.data.repository.SeedCodeRepository
import contexpo.croppedia.app.data.repository.SowingBatchRepository
import contexpo.croppedia.app.data.repository.VarietyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class BatchEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val notFound: Boolean = false,
    val form: BatchFormState = BatchFormState(),
    val errors: Map<BatchField, BatchError> = emptyMap(),
    val isDirty: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    /** Set once written (or deleted); the screen then navigates back. */
    val finished: Boolean = false,
    val varieties: List<Variety> = emptyList(),
    /** The nursery code that matches what is typed in the "Sigla" field, if any. */
    val matchedCode: SeedCode? = null,
)

@HiltViewModel
class BatchEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val batches: SowingBatchRepository,
    private val varieties: VarietyRepository,
    private val seedCodes: SeedCodeRepository,
) : ViewModel() {

    private val batchId: Long = savedStateHandle.get<Long>(Routes.ARG_BATCH_ID) ?: Routes.NEW_BATCH_ID

    private var original: SowingBatch? = null
    private var initialForm = BatchFormState()
    private var codeLookup: Job? = null

    private val _uiState = MutableStateFlow(BatchEditUiState(isNew = batchId == Routes.NEW_BATCH_ID))
    val uiState: StateFlow<BatchEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val allVarieties = varieties.getAll()
        if (batchId == Routes.NEW_BATCH_ID) {
            initialForm = BatchFormState()
            _uiState.update { it.copy(isLoading = false, varieties = allVarieties, form = initialForm) }
            return
        }
        val batch = batches.getById(batchId)
        if (batch == null) {
            _uiState.update { it.copy(isLoading = false, notFound = true) }
            return
        }
        original = batch
        initialForm = batch.toFormState()
        val matched = batch.seedCode?.let { seedCodes.findByCode(it) }
        _uiState.update {
            it.copy(isLoading = false, isNew = false, varieties = allVarieties, form = initialForm, matchedCode = matched)
        }
    }

    fun onFormChange(form: BatchFormState) {
        _uiState.update {
            it.copy(form = form, isDirty = form != initialForm, errors = emptyMap(), saveFailed = false)
        }
    }

    /** Typing a nursery code looks it up and, if it points to a variety, selects that variety. */
    fun onSeedCodeChange(text: String) {
        onFormChange(_uiState.value.form.copy(seedCode = text))
        codeLookup?.cancel()
        codeLookup = viewModelScope.launch {
            val match = text.takeIf { it.isNotBlank() }?.let { seedCodes.findByCode(it) }
            _uiState.update { state ->
                val linkedVariety = match?.varietyId
                val form = if (linkedVariety != null) state.form.copy(varietyId = linkedVariety) else state.form
                state.copy(matchedCode = match, form = form, isDirty = form != initialForm)
            }
        }
    }

    fun onStatusChange(status: BatchStatus) {
        onFormChange(_uiState.value.form.withStatus(status, LocalDate.now()))
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading || state.notFound) return

        val errors = state.form.validate()
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, saveFailed = false) }
            try {
                val batch = state.form.toBatch(original)
                if (original == null) batches.add(batch) else batches.update(batch)
                _uiState.update { it.copy(isSaving = false, finished = true) }
            } catch (error: SQLiteException) {
                Log.e(TAG, "Cannot save batch", error)
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    /** Deletes the batch being edited (the screen asks for confirmation first). */
    fun delete() {
        val batch = original ?: return
        viewModelScope.launch {
            try {
                batches.delete(batch)
                _uiState.update { it.copy(finished = true) }
            } catch (error: SQLiteException) {
                Log.e(TAG, "Cannot delete batch", error)
                _uiState.update { it.copy(saveFailed = true) }
            }
        }
    }

    fun onSaveFailedShown() {
        _uiState.update { it.copy(saveFailed = false) }
    }

    private companion object {
        const val TAG = "BatchEditViewModel"
    }
}

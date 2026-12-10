package contexpo.croppedia.app.feature.seedcodes

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.Variety
import contexpo.croppedia.app.data.repository.SeedCodeRepository
import contexpo.croppedia.app.data.repository.VarietyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SeedCodesUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    /** Codes that match the search. */
    val items: List<SeedCodeItem> = emptyList(),
    /** Codes in the database, ignoring the search. */
    val totalCount: Int = 0,
    /** All varieties, for the picker in the editor. */
    val varieties: List<Variety> = emptyList(),
    /** The create/edit dialog; `null` when closed. */
    val editor: SeedCodeEditor? = null,
)

@HiltViewModel
class SeedCodesViewModel @Inject constructor(
    private val seedCodes: SeedCodeRepository,
    private val varieties: VarietyRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val editor = MutableStateFlow<SeedCodeEditor?>(null)

    val uiState: StateFlow<SeedCodesUiState> =
        combine(seedCodes.observeAll(), varieties.observeAll(), query, editor) { codes, allVarieties, currentQuery, currentEditor ->
            val items = buildSeedCodeItems(codes, allVarieties)
            SeedCodesUiState(
                isLoading = false,
                query = currentQuery,
                items = filterSeedCodes(items, currentQuery),
                totalCount = items.size,
                varieties = allVarieties,
                editor = currentEditor,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SeedCodesUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onAdd() {
        editor.value = SeedCodeEditor(original = null)
    }

    fun onEdit(seedCode: SeedCode) {
        editor.value = seedCode.toEditor()
    }

    fun onDismissEditor() {
        editor.value = null
    }

    fun onCodeChange(value: String) = changeEditor { it.copy(code = value) }

    fun onLabelChange(value: String) = changeEditor { it.copy(label = value) }

    fun onNotesChange(value: String) = changeEditor { it.copy(notes = value) }

    /** Links a variety (or none); an empty label is filled in with the variety's name. */
    fun onPickVariety(variety: Variety?) = changeEditor {
        it.copy(
            varietyId = variety?.id,
            label = if (it.label.isBlank() && variety != null) variety.name else it.label,
        )
    }

    private fun changeEditor(transform: (SeedCodeEditor) -> SeedCodeEditor) {
        editor.update { current ->
            current?.let { transform(it).copy(errors = emptyMap(), saveFailed = false) }
        }
    }

    fun onSave() {
        val current = editor.value ?: return
        if (current.isSaving) return

        viewModelScope.launch {
            editor.update { it?.copy(isSaving = true, saveFailed = false) }
            val varietyName = current.varietyId?.let { varieties.getById(it)?.name }
            val errors = current.validate(
                codeTaken = seedCodes.isCodeTaken(current.code, current.original),
                varietyName = varietyName,
            )
            if (errors.isNotEmpty()) {
                editor.update { it?.copy(isSaving = false, errors = errors) }
                return@launch
            }
            try {
                seedCodes.save(current.original, current.toSeedCode(varietyName))
                editor.value = null
            } catch (error: SQLiteException) {
                Log.e(TAG, "Cannot save seed code", error)
                editor.update { it?.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    /** Deletes the code being edited (the screen asks for confirmation first). */
    fun onDelete() {
        val original = editor.value?.original ?: return
        viewModelScope.launch {
            try {
                seedCodes.delete(original)
                editor.value = null
            } catch (error: SQLiteException) {
                Log.e(TAG, "Cannot delete seed code", error)
                editor.update { it?.copy(saveFailed = true) }
            }
        }
    }

    private companion object {
        const val TAG = "SeedCodesViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

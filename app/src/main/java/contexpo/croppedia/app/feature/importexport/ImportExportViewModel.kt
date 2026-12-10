package contexpo.croppedia.app.feature.importexport

import android.database.sqlite.SQLiteException
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.core.csv.CsvFormatException
import contexpo.croppedia.app.core.csv.FileTooLargeException
import contexpo.croppedia.app.core.csv.NotUtf8Exception
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

enum class ImportFailureKind {
    CANNOT_READ,
    NOT_UTF8,
    TOO_LARGE,
    EMPTY,
    MISSING_NAME_COLUMN,
    MISSING_CODE_COLUMN,
    UNTERMINATED_QUOTE,

    /** A database error: the transaction was rolled back, nothing was written. */
    IMPORT_FAILED,
}

/** [line] is set for [ImportFailureKind.UNTERMINATED_QUOTE]. */
data class ImportFailure(val kind: ImportFailureKind, val line: Int? = null)

/** The import flow: pick file -> preview/validation -> confirm -> report. */
sealed interface ImportUiState {
    data object Idle : ImportUiState

    /** Reading the file or writing the import. */
    data object Working : ImportUiState

    data class Preview(val preview: ImportPreview) : ImportUiState

    data class Done(val report: ImportReport) : ImportUiState

    data class Failed(val failure: ImportFailure) : ImportUiState
}

enum class FileMessageKind { EXPORTED, TEMPLATE_SAVED, FILE_WRITE_FAILED }

/** One-shot feedback for export / template saving (shown as a snackbar). */
data class FileMessage(val kind: FileMessageKind, val importKind: ImportKind, val count: Int = 0)

data class ImportExportUiState(
    val importState: ImportUiState = ImportUiState.Idle,
    val message: FileMessage? = null,
)

@HiltViewModel
class ImportExportViewModel @Inject constructor(
    varietyImporter: VarietyImportRepository,
    seedCodeImporter: SeedCodeImportRepository,
    private val files: CsvFileAccess,
) : ViewModel() {

    private val importers: Map<ImportKind, CsvImporter> = mapOf(
        ImportKind.VARIETIES to varietyImporter,
        ImportKind.SEED_CODES to seedCodeImporter,
    )

    /** The validated import behind the preview currently on screen. */
    private var pending: PendingImport? = null

    private val _uiState = MutableStateFlow(ImportExportUiState())
    val uiState: StateFlow<ImportExportUiState> = _uiState.asStateFlow()

    /** A file was picked: read, parse, validate and show the preview. Nothing is written yet. */
    fun onFileChosen(kind: ImportKind, uri: Uri) {
        viewModelScope.launch {
            pending = null
            setImportState(ImportUiState.Working)
            setImportState(loadPreview(kind, uri))
        }
    }

    private suspend fun loadPreview(kind: ImportKind, uri: Uri): ImportUiState =
        try {
            when (val result = importers.getValue(kind).prepare(files.readText(uri), files.displayName(uri))) {
                is PrepareResult.Ready -> {
                    pending = result.pending
                    ImportUiState.Preview(result.preview)
                }
                is PrepareResult.Rejected -> failed(
                    when (result.error) {
                        CsvFileError.EMPTY -> ImportFailureKind.EMPTY
                        CsvFileError.MISSING_NAME_COLUMN -> ImportFailureKind.MISSING_NAME_COLUMN
                        CsvFileError.MISSING_CODE_COLUMN -> ImportFailureKind.MISSING_CODE_COLUMN
                    },
                )
            }
        } catch (error: FileTooLargeException) {
            failed(ImportFailureKind.TOO_LARGE)
        } catch (error: NotUtf8Exception) {
            failed(ImportFailureKind.NOT_UTF8)
        } catch (error: CsvFormatException) {
            failed(ImportFailureKind.UNTERMINATED_QUOTE, error.line)
        } catch (error: IOException) {
            Log.w(TAG, "Cannot read CSV file", error)
            failed(ImportFailureKind.CANNOT_READ)
        } catch (error: SecurityException) {
            Log.w(TAG, "No access to the chosen CSV file", error)
            failed(ImportFailureKind.CANNOT_READ)
        }

    /** The user confirmed the preview: write everything in one transaction. */
    fun onConfirmImport() {
        val toApply = pending ?: return
        if (_uiState.value.importState !is ImportUiState.Preview) return
        viewModelScope.launch {
            setImportState(ImportUiState.Working)
            val result = try {
                ImportUiState.Done(toApply.execute())
            } catch (error: SQLiteException) {
                Log.e(TAG, "Import failed, transaction rolled back", error)
                failed(ImportFailureKind.IMPORT_FAILED)
            }
            pending = null
            setImportState(result)
        }
    }

    fun onDismissImport() {
        pending = null
        setImportState(ImportUiState.Idle)
    }

    fun onExportTo(kind: ImportKind, uri: Uri) {
        viewModelScope.launch {
            val message = try {
                val export = importers.getValue(kind).export()
                files.writeText(uri, export.text)
                FileMessage(FileMessageKind.EXPORTED, kind, export.count)
            } catch (error: IOException) {
                Log.w(TAG, "Cannot write export", error)
                FileMessage(FileMessageKind.FILE_WRITE_FAILED, kind)
            } catch (error: SecurityException) {
                Log.w(TAG, "No access to the export file", error)
                FileMessage(FileMessageKind.FILE_WRITE_FAILED, kind)
            }
            _uiState.update { it.copy(message = message) }
        }
    }

    fun onTemplateTo(kind: ImportKind, uri: Uri) {
        viewModelScope.launch {
            val message = try {
                files.writeText(uri, importers.getValue(kind).template())
                FileMessage(FileMessageKind.TEMPLATE_SAVED, kind)
            } catch (error: IOException) {
                Log.w(TAG, "Cannot write template", error)
                FileMessage(FileMessageKind.FILE_WRITE_FAILED, kind)
            } catch (error: SecurityException) {
                Log.w(TAG, "No access to the template file", error)
                FileMessage(FileMessageKind.FILE_WRITE_FAILED, kind)
            }
            _uiState.update { it.copy(message = message) }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private fun setImportState(state: ImportUiState) = _uiState.update { it.copy(importState = state) }

    private fun failed(kind: ImportFailureKind, line: Int? = null) =
        ImportUiState.Failed(ImportFailure(kind, line))

    private companion object {
        const val TAG = "ImportExportViewModel"
    }
}

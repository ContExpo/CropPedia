package contexpo.croppedia.app.feature.importexport

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import contexpo.croppedia.app.core.csv.FileTooLargeException
import contexpo.croppedia.app.core.csv.decodeUtf8Strict
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

/**
 * Reads and writes the files picked with the Storage Access Framework (no storage permissions
 * needed: the system grants access to the chosen document only).
 */
class CsvFileAccess @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** @throws IOException, [FileTooLargeException], [contexpo.croppedia.app.core.csv.NotUtf8Exception] */
    suspend fun readText(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open $uri")
        decodeUtf8Strict(input.use(::readLimited))
    }

    suspend fun writeText(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        // "wt" truncates: a shorter export must not leave the tail of an older file behind.
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot open $uri")
        output.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    /** File name shown by the provider, if it has one. */
    suspend fun displayName(uri: Uri): String? = withContext(Dispatchers.IO) {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun readLimited(input: InputStream): ByteArray {
        val buffer = ByteArray(BUFFER_BYTES)
        val output = ByteArrayOutputStream()
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            if (output.size() > MAX_FILE_BYTES) throw FileTooLargeException(MAX_FILE_BYTES)
        }
        return output.toByteArray()
    }

    companion object {
        const val MAX_FILE_BYTES = 5 * 1024 * 1024
        private const val BUFFER_BYTES = 16 * 1024
    }
}

package contexpo.croppedia.app.core.csv

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/** The file is bigger than the import limit. */
class FileTooLargeException(val maxBytes: Int) : IOException("File larger than $maxBytes bytes")

/** The bytes are not valid UTF-8 (typically a Windows-1252 CSV saved by Excel). */
class NotUtf8Exception(cause: Throwable) : IOException("File is not valid UTF-8", cause)

/** Decodes [bytes] as UTF-8, failing on invalid sequences instead of silently inserting "?" characters. */
fun decodeUtf8Strict(bytes: ByteArray): String =
    try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (error: CharacterCodingException) {
        throw NotUtf8Exception(error)
    }

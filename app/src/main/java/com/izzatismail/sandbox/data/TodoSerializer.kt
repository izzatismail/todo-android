package com.izzatismail.sandbox.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

/**
 * JSON reading and writing. An error while reading bytes is thrown to the caller (the data may be
 * fine); content that was read but cannot be understood is reported as corrupted.
 */
object TodoSerializer : Serializer<TodoDocument> {
    override val defaultValue: TodoDocument = TodoDocument.EMPTY

    override suspend fun readFrom(input: InputStream): TodoDocument {
        val bytes = input.readBytes()
        return decode(bytes) ?: TodoDocument.EMPTY.copy(corrupted = true)
    }

    override suspend fun writeTo(t: TodoDocument, output: OutputStream) {
        output.write(Json.encodeToString(TodoDocument.serializer(), t).encodeToByteArray())
        output.flush()
    }

    private fun decode(bytes: ByteArray): TodoDocument? {
        val document = try {
            val content = bytes.decodeToString(throwOnInvalidSequence = true)
            Json.decodeFromString(TodoDocument.serializer(), content)
        } catch (_: CharacterCodingException) {
            return null
        } catch (_: IllegalArgumentException) {
            // SerializationException is a subclass.
            return null
        }
        val uniqueIds = document.items.distinctBy { it.id }.size == document.items.size
        return document.takeIf { it.version == TodoDocument.CURRENT_VERSION && uniqueIds }
    }
}

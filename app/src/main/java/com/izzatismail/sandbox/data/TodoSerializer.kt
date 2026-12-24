package com.izzatismail.sandbox.data

import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * JSON reading and writing. An error while reading bytes is thrown to the caller (the data may be
 * fine); content that was read but cannot be understood is reported as corrupted, and content from a
 * newer format version as unsupported.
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
            val element = Json.parseToJsonElement(content)
            // Checked first: a newer format need not have the shape of this one.
            if (isNewerFormat(element)) return TodoDocument.EMPTY.copy(unsupported = true)
            Json.decodeFromJsonElement(TodoDocument.serializer(), element)
        } catch (_: CharacterCodingException) {
            return null
        } catch (_: IllegalArgumentException) {
            // SerializationException is a subclass.
            return null
        }
        val uniqueIds = document.items.distinctBy { it.id }.size == document.items.size
        return document.takeIf { it.version == TodoDocument.CURRENT_VERSION && uniqueIds }
    }

    private fun isNewerFormat(element: JsonElement): Boolean {
        val version = (element as? JsonObject)?.get("version") as? JsonPrimitive ?: return false
        val number = version.takeUnless { it.isString }?.longOrNull ?: return false
        return number > TodoDocument.CURRENT_VERSION
    }
}

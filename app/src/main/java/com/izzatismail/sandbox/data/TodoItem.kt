package com.izzatismail.sandbox.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class TodoItem(val id: Long, val text: String, val done: Boolean)

/**
 * The stored file. [corrupted] exists only in memory: it marks a file whose content could not be
 * understood, and makes the next write differ from the cached value so that it is not skipped.
 */
@Serializable
data class TodoDocument(
    val version: Int,
    val items: List<TodoItem>,
    @Transient val corrupted: Boolean = false
) {
    companion object {
        const val CURRENT_VERSION = 1
        val EMPTY = TodoDocument(CURRENT_VERSION, emptyList())
    }
}

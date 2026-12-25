package com.izzatismail.sandbox.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class TodoItem(val id: Long, val text: String, val done: Boolean)

/**
 * The stored file. The two flags exist only in memory. [corrupted] marks a file whose content could
 * not be understood, and makes the next write differ from the cached value so that it is not skipped.
 * [unsupported] marks a file in a newer format, which must never be written over.
 */
@Serializable
data class TodoDocument(
    val version: Int,
    val items: List<TodoItem>,
    @Transient val corrupted: Boolean = false,
    @Transient val unsupported: Boolean = false
) {
    companion object {
        const val CURRENT_VERSION = 1
        val EMPTY = TodoDocument(CURRENT_VERSION, emptyList())
    }
}

/** An id that none of [items] uses. */
internal fun freeId(items: List<TodoItem>): Long {
    val highest = items.maxOfOrNull { it.id } ?: 0
    if (highest < Long.MAX_VALUE) return highest + 1
    // Only reachable with a hand-edited file: fall back to the lowest unused id.
    val used = items.mapTo(HashSet()) { it.id }
    var id = 1L
    while (id in used) id++
    return id
}

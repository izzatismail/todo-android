package com.izzatismail.sandbox.data

import androidx.datastore.core.DataStore
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface LoadResult {
    data class Loaded(val items: List<TodoItem>) : LoadResult
    data object Corrupted : LoadResult
    data object Unavailable : LoadResult

    /** Written by a newer version of the app. It is never written over. */
    data object Unsupported : LoadResult
}

sealed interface SaveResult {
    /**
     * [recovered] is not empty only when items that could not be read at load time were found
     * again. They were written first, followed by the saved items as [append] numbers them.
     */
    data class Saved(val recovered: List<TodoItem> = emptyList()) : SaveResult

    data object Failed : SaveResult
}

/** [first] unchanged, followed by [added] under ids that are not yet taken. */
internal fun append(first: List<TodoItem>, added: List<TodoItem>): List<TodoItem> {
    if (first.isEmpty()) return added
    return added.fold(first) { all, item -> all + item.copy(id = freeId(all)) }
}

interface TodoRepository {
    suspend fun load(): LoadResult

    suspend fun save(items: List<TodoItem>): SaveResult
}

class DataStoreTodoRepository(private val dataStore: DataStore<TodoDocument>) : TodoRepository {
    private val mutex = Mutex()

    // True after a failed load: the file may hold items that must not be overwritten.
    private var mergeOnSave = false

    override suspend fun load(): LoadResult = mutex.withLock {
        try {
            val document = dataStore.data.first()
            mergeOnSave = false
            when {
                document.unsupported -> LoadResult.Unsupported
                document.corrupted -> LoadResult.Corrupted
                else -> LoadResult.Loaded(document.items)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Item text is never logged, so the error is not passed on.
            mergeOnSave = true
            LoadResult.Unavailable
        }
    }

    override suspend fun save(items: List<TodoItem>): SaveResult = mutex.withLock {
        var saved = SaveResult.Saved()
        try {
            // updateData reads again if the earlier read failed, and writes nothing if it
            // still fails.
            dataStore.updateData { current ->
                // Throwing leaves the file as it is.
                check(!current.unsupported) { "newer format" }
                val recovered = if (mergeOnSave) current.items else emptyList()
                saved = SaveResult.Saved(recovered)
                TodoDocument(TodoDocument.CURRENT_VERSION, append(recovered, items))
            }
            mergeOnSave = false
            saved
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            SaveResult.Failed
        }
    }
}

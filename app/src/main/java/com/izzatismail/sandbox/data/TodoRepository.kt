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
}

sealed interface SaveResult {
    /**
     * [recovered] is not empty only when items that could not be read at load time were found
     * again. They were written first, and [idOffset] was added to the id of every saved item.
     */
    data class Saved(val recovered: List<TodoItem> = emptyList(), val idOffset: Long = 0) :
        SaveResult

    data object Failed : SaveResult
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
            if (document.corrupted) LoadResult.Corrupted else LoadResult.Loaded(document.items)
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
                val recovered = if (mergeOnSave) current.items else emptyList()
                val offset = recovered.maxOfOrNull { it.id } ?: 0
                saved = SaveResult.Saved(recovered, offset)
                TodoDocument(
                    TodoDocument.CURRENT_VERSION,
                    recovered + items.map { it.copy(id = it.id + offset) }
                )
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

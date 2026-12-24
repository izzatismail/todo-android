package com.izzatismail.sandbox.ui

import androidx.lifecycle.ViewModel
import com.izzatismail.sandbox.data.LoadResult
import com.izzatismail.sandbox.data.SaveResult
import com.izzatismail.sandbox.data.TodoItem
import com.izzatismail.sandbox.data.TodoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TodoUiState(
    val items: List<TodoItem> = emptyList(),
    val isLoaded: Boolean = false,
    val loadFailed: Boolean = false,
    val saveFailed: Boolean = false
) {
    val remaining: Int get() = items.count { !it.done }
}

/**
 * Owns the list once it is loaded. Every change updates memory first, then the whole list is saved.
 *
 * All functions must be called on the thread that [scope] dispatches to (the main thread in the
 * app). [scope] must outlive the screen, so that a save is not cancelled when the screen closes.
 */
class TodoViewModel(private val repository: TodoRepository, private val scope: CoroutineScope) :
    ViewModel() {
    private val mutableState = MutableStateFlow(TodoUiState())
    val state: StateFlow<TodoUiState> = mutableState.asStateFlow()

    private var nextId = 1L
    private val changesBeforeLoad = mutableListOf<() -> Unit>()
    private var unsaved = false
    private var saveJob: Job? = null

    init {
        scope.launch { load() }
    }

    /** Returns false, and changes nothing, if the text is blank or too long. */
    fun add(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_TEXT_LENGTH) return false
        change { items -> items + TodoItem(nextId++, trimmed, done = false) }
        return true
    }

    fun toggle(id: Long) = change { items ->
        items.map { if (it.id == id) it.copy(done = !it.done) else it }
    }

    fun delete(id: Long) = change { items -> items.filterNot { it.id == id } }

    private suspend fun load() {
        val result = repository.load()
        val items = (result as? LoadResult.Loaded)?.items.orEmpty()
        nextId = (items.maxOfOrNull { it.id } ?: 0) + 1
        mutableState.value = TodoUiState(
            items = items,
            isLoaded = true,
            loadFailed = result !is LoadResult.Loaded
        )
        changesBeforeLoad.forEach { it() }
        changesBeforeLoad.clear()
    }

    private fun change(transform: (List<TodoItem>) -> List<TodoItem>) {
        if (!state.value.isLoaded) {
            changesBeforeLoad += { change(transform) }
            return
        }
        // Not inside update {}: transform may hand out an id, so it must run exactly once.
        val items = transform(state.value.items)
        mutableState.update { it.copy(items = items) }
        requestSave()
    }

    /** One save at a time, always of the latest list. */
    private fun requestSave() {
        unsaved = true
        if (saveJob?.isActive == true) return
        saveJob = scope.launch {
            while (unsaved) {
                unsaved = false
                apply(repository.save(state.value.items))
            }
        }
    }

    private fun apply(result: SaveResult) {
        when (result) {
            SaveResult.Failed -> mutableState.update { it.copy(saveFailed = true) }

            is SaveResult.Saved -> {
                // Items found again go first, and ids in memory move with the stored ones.
                // This must happen before the next save reads the list.
                nextId += result.idOffset
                mutableState.update { current ->
                    current.copy(
                        items = result.recovered +
                            current.items.map { it.copy(id = it.id + result.idOffset) },
                        loadFailed = false,
                        saveFailed = false
                    )
                }
            }
        }
    }

    companion object {
        const val MAX_TEXT_LENGTH = 200
    }
}

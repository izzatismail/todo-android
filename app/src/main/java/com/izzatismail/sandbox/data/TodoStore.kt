package com.izzatismail.sandbox.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * An item on screen. [key] identifies it for as long as the process lives and is never stored;
 * the item's id may change when items that could not be read are found again.
 */
data class TodoEntry(val key: Long, val item: TodoItem)

data class TodoState(
    val entries: List<TodoEntry> = emptyList(),
    val isLoaded: Boolean = false,
    val loadFailed: Boolean = false,
    val saveFailed: Boolean = false
) {
    val items: List<TodoItem> get() = entries.map { it.item }
    val remaining: Int get() = entries.count { !it.item.done }
}

/**
 * The one list and save queue of the process, shared by every screen. It owns the list once it is
 * loaded: every change updates memory first, then the whole list is saved.
 *
 * All functions must be called on the thread that [scope] dispatches to (the main thread in the
 * app). [scope] must live as long as the process, so that a save is not cancelled with a screen.
 */
class TodoStore(private val repository: TodoRepository, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow(TodoState())
    val state: StateFlow<TodoState> = mutableState.asStateFlow()

    private var lastKey = 0L
    private val changesBeforeLoad = mutableListOf<() -> Unit>()
    private var unsaved = false
    private var saveJob: Job? = null

    init {
        scope.launch { load() }
    }

    fun add(text: String) = change { entries ->
        val id = freeId(entries.map { it.item })
        entries + entry(TodoItem(id, text, done = false))
    }

    fun toggle(key: Long) = change { entries ->
        entries.map {
            if (it.key == key) it.copy(item = it.item.copy(done = !it.item.done)) else it
        }
    }

    fun delete(key: Long) = change { entries -> entries.filterNot { it.key == key } }

    private fun entry(item: TodoItem) = TodoEntry(++lastKey, item)

    private suspend fun load() {
        val result = repository.load()
        val items = (result as? LoadResult.Loaded)?.items.orEmpty()
        mutableState.value = TodoState(
            entries = items.map(::entry),
            isLoaded = true,
            loadFailed = result !is LoadResult.Loaded
        )
        changesBeforeLoad.forEach { it() }
        changesBeforeLoad.clear()
    }

    private fun change(transform: (List<TodoEntry>) -> List<TodoEntry>) {
        if (!state.value.isLoaded) {
            changesBeforeLoad += { change(transform) }
            return
        }
        // Not inside update {}: transform may hand out a key, so it must run exactly once.
        val entries = transform(state.value.entries)
        mutableState.update { it.copy(entries = entries) }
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
                // Items found again go first. Entries already shown keep their keys and take the
                // same new ids as in the file. This must happen before the next save.
                val current = state.value.entries
                val numbered = append(result.recovered, current.map { it.item })
                val entries = result.recovered.map(::entry) +
                    current.zip(numbered.drop(result.recovered.size)) { shown, item ->
                        shown.copy(item = item)
                    }
                mutableState.update {
                    it.copy(entries = entries, loadFailed = false, saveFailed = false)
                }
            }
        }
    }
}

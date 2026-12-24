package com.izzatismail.sandbox.ui

import androidx.lifecycle.ViewModel
import com.izzatismail.sandbox.data.TodoState
import com.izzatismail.sandbox.data.TodoStore
import kotlinx.coroutines.flow.StateFlow

/** A screen's view of the shared [TodoStore]. It holds no list of its own. */
class TodoViewModel(private val store: TodoStore) : ViewModel() {
    val state: StateFlow<TodoState> = store.state

    /** Returns false, and changes nothing, if the text is blank or too long. */
    fun add(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_TEXT_LENGTH) return false
        store.add(trimmed)
        return true
    }

    fun toggle(key: Long) = store.toggle(key)

    fun delete(key: Long) = store.delete(key)

    companion object {
        const val MAX_TEXT_LENGTH = 200
    }
}

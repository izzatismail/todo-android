package com.izzatismail.sandbox.ui

import androidx.datastore.core.DataStoreFactory
import com.izzatismail.sandbox.data.DataStoreTodoRepository
import com.izzatismail.sandbox.data.TodoSerializer
import com.izzatismail.sandbox.data.TodoStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** ViewModels, shared store and real repository together, on a temporary file. */
class SharedListTest {
    @get:Rule
    val folder = TemporaryFolder()

    private class Process(file: File, parent: CoroutineScope) {
        private val dataStoreJob = Job()
        private val storeJob = Job()
        val store = TodoStore(
            DataStoreTodoRepository(
                DataStoreFactory.create(
                    serializer = TodoSerializer,
                    scope = CoroutineScope(Dispatchers.IO + dataStoreJob)
                ) { file }
            ),
            // One thread, like the main thread in the app.
            CoroutineScope(parent.coroutineContext + storeJob)
        )

        suspend fun settle() = storeJob.children.toList().joinAll()

        suspend fun end() {
            settle()
            storeJob.cancelAndJoin()
            dataStoreJob.cancelAndJoin()
        }
    }

    @Test
    fun itemsAddedOnTwoScreensAreAllStored() = runBlocking {
        val file = File(folder.root, "todos.json")
        val process = Process(file, this)
        val first = TodoViewModel(process.store)
        val second = TodoViewModel(process.store)
        process.settle()

        first.add("from first")
        process.settle()
        second.add("from second")
        process.settle()
        first.toggle(first.state.value.entries.first().key)
        process.end()

        val reopened = Process(file, this)
        reopened.settle()
        assertEquals(
            listOf("from first" to true, "from second" to false),
            reopened.store.state.value.items.map { it.text to it.done }
        )
        reopened.end()
    }
}

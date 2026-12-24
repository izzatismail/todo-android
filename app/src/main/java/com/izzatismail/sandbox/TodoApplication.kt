package com.izzatismail.sandbox

import android.app.Application
import androidx.datastore.core.DataStoreFactory
import com.izzatismail.sandbox.data.DataStoreTodoRepository
import com.izzatismail.sandbox.data.TodoSerializer
import com.izzatismail.sandbox.data.TodoStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TodoApplication : Application() {
    /** The one list of the process. Every screen shares it, so saves cannot overwrite each other. */
    val store: TodoStore by lazy {
        val dataStore = DataStoreFactory.create(serializer = TodoSerializer) {
            // Android excludes this directory from backup and device transfer.
            File(noBackupFilesDir, "todos.json")
        }
        TodoStore(
            DataStoreTodoRepository(dataStore),
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        )
    }
}

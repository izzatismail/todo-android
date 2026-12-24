package com.izzatismail.sandbox

import android.app.Application
import androidx.datastore.core.DataStoreFactory
import com.izzatismail.sandbox.data.DataStoreTodoRepository
import com.izzatismail.sandbox.data.TodoRepository
import com.izzatismail.sandbox.data.TodoSerializer
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TodoApplication : Application() {
    /** Lives as long as the process, so that saves finish after the screen closes. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The only repository: DataStore allows one instance per file. */
    val repository: TodoRepository by lazy {
        DataStoreTodoRepository(
            DataStoreFactory.create(serializer = TodoSerializer) {
                // Android excludes this directory from backup and device transfer.
                File(noBackupFilesDir, "todos.json")
            }
        )
    }
}

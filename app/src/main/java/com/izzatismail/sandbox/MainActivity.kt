package com.izzatismail.sandbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.izzatismail.sandbox.ui.TodoScreen
import com.izzatismail.sandbox.ui.TodoViewModel
import com.izzatismail.sandbox.ui.theme.SandboxTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TodoViewModel by viewModels {
        viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as TodoApplication
                TodoViewModel(application.repository, application.applicationScope)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SandboxTheme {
                TodoScreen(viewModel)
            }
        }
    }
}

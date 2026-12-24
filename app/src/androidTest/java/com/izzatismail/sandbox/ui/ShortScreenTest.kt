package com.izzatismail.sandbox.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.izzatismail.sandbox.data.LoadResult
import com.izzatismail.sandbox.data.SaveResult
import com.izzatismail.sandbox.data.TodoItem
import com.izzatismail.sandbox.data.TodoRepository
import com.izzatismail.sandbox.data.TodoStore
import com.izzatismail.sandbox.ui.theme.SandboxTheme
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * APR-017. The screen size, keyboard inset and keyboard controller are stand-ins: hiding the
 * keyboard removes the inset and gives the height back, as on a landscape phone.
 */
class ShortScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val scope = MainScope()
    private var keyboardOpen by mutableStateOf(true)
    private var hides = 0

    private val keyboard = object : SoftwareKeyboardController {
        override fun show() {
            keyboardOpen = true
        }

        override fun hide() {
            hides++
            keyboardOpen = false
        }
    }

    private class FakeRepository : TodoRepository {
        override suspend fun load() =
            LoadResult.Loaded(List(30) { TodoItem(it + 1L, "Item ${it + 1}", false) })

        override suspend fun save(items: List<TodoItem>) = SaveResult.Saved()
    }

    @After
    fun tearDown() = scope.cancel()

    private fun show() {
        val viewModel = TodoViewModel(TodoStore(FakeRepository(), scope))
        rule.setContent {
            val height = if (keyboardOpen) 150.dp else 400.dp
            val insets = WindowInsetsCompat.Builder()
                .setInsets(
                    WindowInsetsCompat.Type.ime(),
                    Insets.of(0, 0, 0, if (keyboardOpen) 1 else 0)
                )
                .build()
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, height)) then
                    DeviceConfigurationOverride.WindowInsets(insets)
            ) {
                CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                    SandboxTheme { TodoScreen(viewModel) }
                }
            }
        }
    }

    @Test
    fun successfulAddClosesTheKeyboardAndShowsTheNewItem() {
        show()
        rule.onNodeWithText("Item 1").assertDoesNotExist()

        rule.onNodeWithTag(INPUT_TAG).performTextInput("Newest")
        rule.onNodeWithText("Add").performClick()

        rule.onNodeWithText("Newest").assertIsDisplayed()
        assertEquals(1, hides)
    }

    @Test
    fun rejectedAddKeepsFocusAndKeyboard() {
        show()

        rule.onNodeWithTag(INPUT_TAG).performTextInput("   ")
        rule.onNodeWithText("Add").performClick()

        rule.onNodeWithTag(INPUT_TAG).assertIsFocused()
        assertEquals(0, hides)
    }
}

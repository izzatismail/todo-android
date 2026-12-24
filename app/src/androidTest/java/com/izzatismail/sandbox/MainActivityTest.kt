package com.izzatismail.sandbox

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.izzatismail.sandbox.ui.INPUT_TAG
import java.io.File
import java.util.UUID
import org.junit.After
import org.junit.Rule
import org.junit.Test

/** Uses the real app storage, so it removes the one item it adds, even when it fails. */
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val application =
        InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
            as TodoApplication

    // Unique for each run, so that the clean-up cannot match anyone's real item.
    private val added = "Recreation ${UUID.randomUUID()}"

    private fun stored(): String {
        val file = File(application.noBackupFilesDir, "todos.json")
        return if (file.exists()) file.readText() else ""
    }

    @After
    fun removeAddedItem() {
        rule.runOnUiThread {
            val store = application.store
            store.state.value.entries
                .filter { it.item.text == added }
                .forEach { store.delete(it.key) }
        }
        rule.waitUntil(5_000) { added !in stored() }
    }

    @Test
    fun listAndTypedTextSurviveRecreation() {
        val input = rule.onNodeWithTag(INPUT_TAG)
        input.performTextInput(added)
        input.performImeAction()
        input.performTextInput("half typed")
        rule.waitUntil(5_000) { added in stored() }

        rule.activityRule.scenario.recreate()

        rule.onNodeWithText(added).assertIsDisplayed()
        rule.onNodeWithTag(INPUT_TAG).assertTextEquals("half typed", includeEditableText = true)
    }
}

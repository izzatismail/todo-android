package com.izzatismail.sandbox.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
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

private const val EMPTY = "Nothing to do. Add your first item above."
private const val LOAD_NOTICE = "Saved items could not be loaded."
private const val SAVE_NOTICE = "Changes could not be saved."

class TodoScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val scope = MainScope()

    private class FakeRepository(
        private val loadResult: LoadResult,
        private val saveResult: SaveResult
    ) : TodoRepository {
        override suspend fun load() = loadResult

        override suspend fun save(items: List<TodoItem>) = saveResult
    }

    @After
    fun tearDown() = scope.cancel()

    private fun show(
        loadResult: LoadResult = LoadResult.Loaded(emptyList()),
        saveResult: SaveResult = SaveResult.Saved()
    ) {
        val viewModel =
            TodoViewModel(TodoStore(FakeRepository(loadResult, saveResult), scope))
        rule.setContent { SandboxTheme { TodoScreen(viewModel) } }
    }

    private fun input() = rule.onNodeWithTag(INPUT_TAG)

    private fun inputText() = input().fetchSemanticsNode()
        .config[SemanticsProperties.EditableText].text

    private fun add(text: String) {
        input().performTextInput(text)
        rule.onNodeWithText("Add").performClick()
    }

    private val isPolite =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun showLongList() = show(
        loadResult = LoadResult.Loaded(List(50) { TodoItem(it + 1L, "Item ${it + 1}", false) })
    )

    @Test
    fun addScrollsALongListToTheNewItem() {
        showLongList()
        // Loading does not scroll.
        rule.onNodeWithText("Item 1").assertIsDisplayed()

        add("Newest")

        rule.onNodeWithText("Newest").assertIsDisplayed()
        rule.onNodeWithText("Item 1").assertDoesNotExist()
    }

    @Test
    fun rejectedAddToggleAndDeleteDoNotScroll() {
        showLongList()

        add("   ")
        rule.onNodeWithText("Item 1").assertIsDisplayed().performClick()
        rule.onNodeWithContentDescription("Delete Item 2").performClick()

        rule.onNodeWithText("Item 1").assertIsDisplayed()
        rule.onNodeWithText("Item 50").assertDoesNotExist()
    }

    @Test
    fun emptyListShowsHintAndNoCounter() {
        show()

        rule.onNodeWithText(EMPTY).assertIsDisplayed()
        rule.onNodeWithText("left", substring = true).assertDoesNotExist()
    }

    @Test
    fun addWithButtonClearsAndKeepsFocus() {
        show()

        add("Buy milk")

        rule.onNodeWithText("Buy milk").assertIsDisplayed()
        rule.onNodeWithText("1 of 1 left").assert(isPolite)
        rule.onNodeWithText(EMPTY).assertDoesNotExist()
        assertEquals("", inputText())
        input().assertIsFocused()
    }

    @Test
    fun addWithKeyboardAction() {
        show()

        input().performTextInput("Pay bill")
        input().performImeAction()

        rule.onNodeWithText("Pay bill").assertIsDisplayed()
        assertEquals("", inputText())
        input().assertIsFocused()
    }

    @Test
    fun blankInputAddsNothingAndKeepsFocus() {
        show()

        add("   ")

        rule.onNodeWithText(EMPTY).assertIsDisplayed()
        input().assertIsFocused()
    }

    @Test
    fun markupIsShownLiterally() {
        show()

        add("<b>x</b>")

        rule.onNodeWithText("<b>x</b>").assertIsDisplayed()
    }

    @Test
    fun overLimitTextIsRefusedNotCut() {
        show()

        input().performTextInput("a".repeat(201))
        assertEquals("", inputText())

        input().performTextInput("a".repeat(200))
        input().performTextInput("b")
        assertEquals("a".repeat(200), inputText())
        input().performTextClearance()
    }

    @Test
    fun rowTogglesAndUpdatesTheCounter() {
        show()
        add("Buy milk")
        val row = rule.onNodeWithText("Buy milk")

        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        row.assertIsOff().performClick().assertIsOn()
        rule.onNodeWithText("0 of 1 left").assertIsDisplayed()
        row.performClick().assertIsOff()
        rule.onNodeWithText("1 of 1 left").assertIsDisplayed()
    }

    @Test
    fun deleteRemovesTheItemAndReturnsFocus() {
        show()
        add("Buy milk")
        add("Pay bill")

        rule.onNodeWithContentDescription("Delete Buy milk").performClick()

        rule.onNodeWithText("Buy milk").assertDoesNotExist()
        rule.onNodeWithText("1 of 1 left").assertIsDisplayed()
        input().assertIsFocused()
    }

    @Test
    fun rowOffersADeleteActionNamingTheItem() {
        show()
        add("Buy milk")

        val action = rule.onNodeWithText("Buy milk").fetchSemanticsNode()
            .config[SemanticsActions.CustomActions].single()
        assertEquals("Delete Buy milk", action.label)
        rule.runOnUiThread { action.action() }

        rule.onNodeWithText(EMPTY).assertIsDisplayed()
    }

    @Test
    fun touchTargetsAreAtLeast48dp() {
        show()
        add("x")

        rule.onNodeWithText("x").assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText("Add").assertHeightIsAtLeast(48.dp)
        rule.onNodeWithContentDescription("Delete x")
            .assertHeightIsAtLeast(48.dp)
            .assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun loadNoticeIsShownAndAnnouncedPolitely() {
        show(loadResult = LoadResult.Corrupted)

        rule.onNodeWithText(LOAD_NOTICE).assertIsDisplayed().assert(isPolite)
    }

    @Test
    fun saveNoticeIsShownAndTheListStillWorks() {
        show(saveResult = SaveResult.Failed)

        add("Buy milk")

        rule.onNodeWithText(SAVE_NOTICE).assertIsDisplayed().assert(isPolite)
        rule.onNodeWithText("Buy milk").assertIsDisplayed()
    }
}

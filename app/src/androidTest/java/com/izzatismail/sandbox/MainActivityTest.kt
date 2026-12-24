package com.izzatismail.sandbox

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.izzatismail.sandbox.ui.INPUT_TAG
import org.junit.Rule
import org.junit.Test

/** Uses the real app storage, so it removes the item it adds. */
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun listAndTypedTextSurviveRecreation() {
        val input = rule.onNodeWithTag(INPUT_TAG)
        input.performTextInput("Recreation item")
        input.performImeAction()
        input.performTextInput("half typed")

        rule.activityRule.scenario.recreate()

        rule.onNodeWithText("Recreation item").assertIsDisplayed()
        rule.onNodeWithTag(INPUT_TAG).assertTextEquals("half typed", includeEditableText = true)
        rule.onNodeWithContentDescription("Delete Recreation item").performClick()
    }
}

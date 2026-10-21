package com.signswipe.korea

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appColdStartDisplaysRootContent() {
        composeRule.onNodeWithTag("app_root").assertIsDisplayed()
    }

    @Test
    fun homeToUnknownAnswerAndUndoFlowWorks() {
        composeRule.onNodeWithTag("onboarding_begin").performClick()
        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithTag("deck_food").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag("deck_food").performClick()
        composeRule.waitUntil(5_000) { composeRule.onAllNodesWithTag("learn_screen").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag("show_answer").performClick()
        composeRule.onNodeWithTag("save_review_continue").performClick()
        composeRule.onNodeWithTag("undo").performClick()
        composeRule.onNodeWithTag("learn_screen").assertIsDisplayed()
    }
}

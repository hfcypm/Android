package com.example.androidmodernlab.case13

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class Case13ComposeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<Case13Activity>()

    @Test
    fun saveableStateAndNavigationWorkTogether() {
        composeRule.onNodeWithText("Increment saveable state").performClick()
        composeRule.onNodeWithText("Local counter: 1").assertIsDisplayed()
        composeRule.onNodeWithText("Open product p-200").performClick()
        composeRule.onNodeWithText("Detail route: p-200").assertIsDisplayed()
        composeRule.onNodeWithText("Back").performClick()
        composeRule.onNodeWithText("Local counter: 1").assertIsDisplayed()
    }
}

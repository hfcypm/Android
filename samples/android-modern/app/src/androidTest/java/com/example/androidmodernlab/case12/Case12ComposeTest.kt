package com.example.androidmodernlab.case12

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class Case12ComposeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<Case12Activity>()

    @Test
    fun lazyListRendersProductRows() {
        composeRule.onNodeWithText("Compose product 1").assertExists()
        composeRule.onNodeWithText("Compose product 30").assertExists()
    }
}

package com.example.androidmodernlab.case12

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test

class Case12ComposeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<Case12Activity>()

    @Test
    fun lazyListRendersAndScrollsToLastProduct() {
        composeRule.onNodeWithTag("case12-product-list")
            .performScrollToNode(hasText("Compose product 30"))
        composeRule.onNodeWithText("Compose product 30").assertIsDisplayed()
    }
}

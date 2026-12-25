package com.example.microware.community

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class SaveButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun savingAgainWaitsForTheLastSaveToFinish() {
        var saves = 0
        val finished = CompletableDeferred<Unit>()
        composeRule.setContent {
            CompositionLocalProvider(LocalInsets provides Insets.new()) {
                SaveButton {
                    saves++
                    finished.await()
                }
            }
        }
        val button = composeRule.onNodeWithContentDescription("Save")

        repeat(2) { button.performClick() }
        composeRule.waitForIdle()
        assertEquals(1, saves)

        finished.complete(Unit)
        composeRule.waitForIdle()
        button.performClick()
        composeRule.waitForIdle()
        assertEquals(2, saves)
    }
}

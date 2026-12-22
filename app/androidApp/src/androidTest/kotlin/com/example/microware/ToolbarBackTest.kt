package com.example.microware

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.espresso.Espresso
import com.example.microware.game.model.Obj
import com.example.microware.platform.SystemBackHandler
import com.example.microware.ui.components.Handle
import com.example.microware.ui.components.HandleSlot
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.ToolbarState
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ToolbarBackTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun backClosesAnOpenDrawerBeforeLeavingThePage() {
        val toolbar = ToolbarState(DragController<Obj>())
        var timesLeft = 0
        composeRule.setContent {
            CompositionLocalProvider(LocalInsets provides Insets.new()) {
                SystemBackHandler { timesLeft++ }
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    Toolbar(
                        state = toolbar,
                        editor = remember { Handle { Box(Modifier.fillMaxSize().testTag("drawer")) } },
                    )
                }
            }
        }
        composeRule.runOnIdle { toolbar.open(HandleSlot.Middle) }
        composeRule.onNodeWithTag("drawer").assertIsDisplayed()

        Espresso.pressBack()
        composeRule.onNodeWithTag("drawer").assertDoesNotExist()
        assertEquals(0, timesLeft)

        Espresso.pressBack()
        composeRule.waitForIdle()
        assertEquals(1, timesLeft)
    }
}

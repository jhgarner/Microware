package com.example.microware.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A handle keeps its place on screen when a toolbar in a box beneath a header hands it to one filling the screen. */
class HandleHandoffTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun handleStaysPutWhenHandedToToolbarInAnotherBox() {
        var nested by mutableStateOf(true)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInsets provides Insets(WindowInsets(0.dp), LocalDensity.current),
                LocalDrawerLayer provides DrawerLayer(),
            ) {
                BoxWithConstraints(Modifier.size(360.dp, 640.dp)) {
                    if (nested) {
                        Column(Modifier.fillMaxSize()) {
                            Spacer(Modifier.height(100.dp))
                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                ButtonHandle(HandleType.Create, HandleState.Resting {}, modifier = Modifier.testTag("create"))
                            }
                        }
                    } else {
                        ButtonHandle(HandleType.Create, modifier = Modifier.testTag("create"))
                    }
                }
            }
        }
        val handle = composeRule.onNodeWithTag("create")
        val resting = handle.getUnclippedBoundsInRoot()

        composeRule.mainClock.autoAdvance = false
        nested = false
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(resting, handle.getUnclippedBoundsInRoot())

        composeRule.mainClock.advanceTimeBy(1000)
        assertTrue(handle.getUnclippedBoundsInRoot().top > 640.dp)
    }
}

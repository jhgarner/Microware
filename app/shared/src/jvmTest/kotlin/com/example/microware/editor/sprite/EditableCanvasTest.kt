package com.example.microware.editor.sprite

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.game.sprite.Sprite
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class EditableCanvasTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sprite = mutableStateOf(Sprite.solid(20, 20, Palette.Yellow))
    private val offset = mutableStateOf(Offset.Zero)

    private fun openTool(tool: String) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInsets provides Insets.new()) {
                Box(Modifier.size(360.dp, 640.dp)) {
                    EditableCanvas(
                        sprite = sprite.value,
                        commit = { sprite.value = it },
                        resize = { resized, newOffset ->
                            sprite.value = resized
                            offset.value = newOffset.copy(x = newOffset.x.coerceAtLeast(0f))
                            offset.value
                        },
                        spriteOffset = offset.value,
                        positionEditor = {},
                    )
                }
            }
        }
        composeRule.onNodeWithContentDescription(tool).performClick()
        composeRule.waitForIdle()
    }

    /** Every touch on a device gets a new pointer, so each gesture here names its own [finger]. */
    private fun tap(finger: Int) {
        composeRule.onRoot().performTouchInput {
            down(finger, Offset(180f, 200f))
            up(finger)
        }
        composeRule.waitForIdle()
    }

    private fun drag(finger: Int) {
        val start = Offset(120f, 150f)
        val end = Offset(220f, 250f)
        composeRule.onRoot().performTouchInput {
            down(finger, start)
            for (step in 1..10) moveTo(finger, lerp(start, end, step / 10f))
            up(finger)
        }
        composeRule.waitForIdle()
    }

    /** The sprite starts out filling the canvas from side to side, with a handle on its left edge. */
    private fun moveLeftEdge(columns: Int) {
        val canvasHeight = composeRule.onNodeWithContentDescription("Reset size").fetchSemanticsNode().boundsInRoot.top
        val leftHandle = Offset(1f, canvasHeight / 2f)
        val columnWidth = 360f / sprite.value.width
        composeRule.onRoot().performTouchInput {
            swipe(leftHandle, leftHandle + Offset(columns * columnWidth, 0f), durationMillis = 200)
        }
        composeRule.onNodeWithContentDescription("Confirm size").performClick()
        composeRule.waitForIdle()
    }

    private fun press(button: String) {
        composeRule.onNodeWithContentDescription(button).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun undoingAResizeKeepsLaterMoves() {
        offset.value = Offset(10f, 0f)
        openTool("Resize tool")
        moveLeftEdge(columns = 5)
        assertEquals(15 to Offset(15f, 0f), sprite.value.width to offset.value)

        offset.value = Offset(40f, 7f)
        composeRule.waitForIdle()
        press("Undo")
        assertEquals(20 to Offset(35f, 7f), sprite.value.width to offset.value)

        press("Redo")
        assertEquals(15 to Offset(40f, 7f), sprite.value.width to offset.value)
    }

    @Test
    fun undoingAResizeAtTheEdgeOfTheWorldPutsTheSpriteBack() {
        openTool("Resize tool")
        moveLeftEdge(columns = -3)
        assertEquals(23 to Offset.Zero, sprite.value.width to offset.value)

        press("Undo")
        assertEquals(20 to Offset.Zero, sprite.value.width to offset.value)
    }

    @Test
    fun bucketFillsAfterAStrayDrag() {
        openTool("Paint bucket tool")

        drag(finger = 1)
        tap(finger = 2)

        assertEquals(Sprite.solid(20, 20, Palette.Navy), sprite.value)
    }

    @Test
    fun draggingSelectsAfterAStrayTap() {
        openTool("Select tool")

        tap(finger = 1)
        drag(finger = 2)

        composeRule.onNodeWithContentDescription("Deselect").assertIsEnabled()
    }

    /** Drags one finger until another touches the canvas, then lifts both. */
    private fun interruptedDrag() {
        composeRule.onRoot().performTouchInput {
            down(1, Offset(120f, 150f))
            for (step in 1..10) moveTo(1, Offset(120f + step * 6f, 150f))
            down(2, Offset(250f, 300f))
            up(2)
            up(1)
        }
        composeRule.waitForIdle()
    }

    @Test
    fun aStrokeIsSavedWhenAnotherFingerInterruptsIt() {
        openTool("Pen tool")
        val blank = sprite.value

        interruptedDrag()

        assertNotEquals(blank, sprite.value)
    }

    @Test
    fun aSelectionIsMadeWhenAnotherFingerInterruptsIt() {
        openTool("Select tool")

        interruptedDrag()

        composeRule.onNodeWithContentDescription("Deselect").assertIsEnabled()
    }
}

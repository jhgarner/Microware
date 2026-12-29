package com.example.microware.mission

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.GameEditorPage
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.game.model.Obj
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.Test

/** Strays from the path in every way that the sun mission leaves open. */
class SunMissionTest : GuidedMissionTest(
    Case("sun", DpSize(360.dp, 760.dp), WindowInsets(0.dp, 24.dp, 0.dp, 48.dp)),
) {
    private val example = case.mission.example.world.objects.last()
    private val sun: Obj get() = build.game.world.objects.last()

    private fun followUntil(reached: () -> Boolean) {
        repeat(150) {
            if (reached()) return
            followCue()
        }
        error("Still at ${build.guide.cue}")
    }

    private fun startTracing() {
        showEditor()
        composeRule.waitForIdle()
        followUntil { build.guide.cue is Cue.Trace }
    }

    private fun finishTracing() {
        startTracing()
        followUntil { isPlaced(Landmark.DrawingTool(SpriteEditorTool.Select)) && isNextTool(SpriteEditorTool.Select) }
    }

    private fun isPlaced(landmark: Landmark) = build.guide.placeOf(landmark) != null

    private fun isNextTool(tool: SpriteEditorTool) = isPlaced(Landmark.DrawingMove) &&
        boundsOf(Landmark.DrawingTool(tool)) == boundsOf(Landmark.DrawingMove)

    private fun assertFinishes() {
        followUntil { build.guide.cue == Cue.Tap(Landmark.EditorTab(GameEditorPage.Play)) }
        assertEquals(example.sprite, sun.sprite)
        assertEquals(example.tags, sun.tags)
    }

    private fun tapButton(description: String) {
        composeRule.onNodeWithContentDescription(description).performTouchInput { click() }
        composeRule.waitForIdle()
    }

    private fun redPixels(): Int {
        val pixels = composeRule.onAllNodes(isRoot()).onLast().captureToImage().toPixelMap()
        val canvas = boundsOf(Landmark.DrawingCanvas(isBlank = false))
        return (canvas.top.toInt()..<canvas.bottom.toInt()).sumOf { y ->
            (canvas.left.toInt()..<canvas.right.toInt()).count { x -> pixels[x, y] == Palette.Red.color }
        }
    }

    @Test
    fun wrongPixelsAreOutlinedUntilTheyAreFixed() {
        startTracing()
        followCue()
        assertEquals(0, redPixels(), "nothing is wrong yet")

        val canvas = boundsOf(Landmark.DrawingCanvas(isBlank = false))
        touch { swipe(canvas.center - Offset(60f, 60f), canvas.center + Offset(60f, 20f)) }
        composeRule.waitForIdle()
        shoot("mistake")
        assertNotEquals(0, redPixels())
        assertFinishes()
    }

    @Test
    fun undoingEverythingStartsOver() {
        startTracing()
        repeat(3) { followCue() }
        repeat(4) { tapButton("Undo") }
        assertEquals(20, sun.sprite.width)
        assertFinishes()
    }

    @Test
    fun drawingOverAFinishedQuarterIsUndone() {
        finishTracing()
        val quarter = sun.sprite
        val canvas = boundsOf(Landmark.DrawingCanvas(isBlank = false))
        repeat(3) { touch { swipe(canvas.centerLeft + Offset(30f, it * 40f), canvas.centerRight - Offset(30f, 0f)) } }
        composeRule.waitForIdle()
        assertNotEquals(quarter, sun.sprite)
        followUntil { sun.sprite == quarter }
        assertFinishes()
    }

    @Test
    fun everySelectionMistakeLeadsBack() {
        finishTracing()
        followUntil { build.guide.cue is Cue.Drag }
        val canvas = boundsOf(Landmark.SelectionCanvas(isBlank = false))
        val quarter = sun.sprite

        // Selects only a part of the quarter, and copies that.
        touch { swipe(canvas.center - Offset(60f, 60f), canvas.center) }
        composeRule.waitForIdle()
        tapButton("Copy selection")
        followUntil { build.guide.cue is Cue.Drag }
        followCue()

        // Moves it all without having copied it.
        touch { swipe(canvas.center, canvas.center + Offset(50f, 80f)) }
        composeRule.waitForIdle()
        tapButton("Rotate selection right")
        shoot("moved")
        assertNotEquals(quarter, sun.sprite)
        followUntil { sun.sprite == quarter }
        followUntil { build.guide.cue is Cue.Drag }
        followCue()

        // Turns the copy the wrong way.
        tapButton("Copy selection")
        tapButton("Rotate selection right")
        tapButton("Flip selection vertically")
        assertFinishes()
    }

    @Test
    fun flippingBeforeMovingWorksToo() {
        finishTracing()
        followUntil { build.guide.cue is Cue.Drag }
        followCue()
        tapButton("Copy selection")
        tapButton("Flip selection horizontally")
        shoot("flipped first")
        followUntil { build.guide.cue is Cue.Drag }
        followCue()
        val sprite = sun.sprite
        assertTrue((0..<48).all { row -> (0..<48).all { col -> sprite[row, col] == sprite[row, 47 - col] } })
        assertFinishes()
    }

    @Test
    fun pouringInTheWrongPlaceIsUndone() {
        finishTracing()
        followUntil { isNextTool(SpriteEditorTool.Bucket) }
        val outline = sun.sprite
        followCue()
        val spot = boundsOf(Landmark.DrawingCanvas(isBlank = false)).topLeft + Offset(4f, 4f)
        followUntil { build.guide.cue == Cue.Tap(Landmark.DrawingMove) && !isNextTool(SpriteEditorTool.Bucket) }
        tapButton("Paint bucket tool")
        followCue()
        val center = boundsOf(Landmark.DrawingMove).center
        for (place in listOf(spot, center + Offset(100f, 100f))) touch { click(place) }
        composeRule.waitForIdle()
        shoot("poured")
        assertFalse(sun.sprite == example.sprite)
        println("poured outside: ${sun.sprite != outline}")
        assertFinishes()
    }
}

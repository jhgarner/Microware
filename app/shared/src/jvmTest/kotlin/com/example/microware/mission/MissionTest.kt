package com.example.microware.mission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.game.model.Game
import com.example.microware.ui.components.DrawerLayer
import com.example.microware.ui.components.LocalDrawerLayer
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Plays the move-to mission with real touches, straying from the path along the way. */
@RunWith(Parameterized::class)
class MissionTest(private val screen: Screen) {
    @get:Rule
    val composeRule = createComposeRule()

    enum class Screen(
        val size: DpSize,
        val insets: WindowInsets,
        val playedBall: Offset,
        val editor: Offset,
        val openEditor: Offset,
        val canvas: Offset,
        val world: WorldFrame,
    ) {
        Portrait(
            size = DpSize(360.dp, 800.dp),
            insets = WindowInsets(0.dp, 24.dp, 0.dp, 48.dp),
            playedBall = Offset(180f, 584f),
            editor = Offset(180f, 730f),
            openEditor = Offset(180f, 50f),
            canvas = Offset(180f, 300f),
            world = WorldFrame(Offset(52f, 116f), scale = 2f),
        ),
        Landscape(
            size = DpSize(800.dp, 360.dp),
            insets = WindowInsets(48.dp, 24.dp, 48.dp, 0.dp),
            playedBall = Offset(426f, 288f),
            editor = Offset(730f, 180f),
            openEditor = Offset(75f, 180f),
            canvas = Offset(300f, 190f),
            world = WorldFrame(Offset(330f, 64f), scale = 1f),
        ),
    }

    class WorldFrame(private val origin: Offset, private val scale: Float) {
        fun at(x: Float, y: Float) = origin + Offset(x, y) * scale
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun screens() = Screen.entries
    }

    private var completions = 0
    private val saved = mutableListOf<Game>()
    private var shots = 0

    private fun shot(name: String) {
        composeRule.waitForIdle()
        capture(name)
    }

    private fun capture(name: String) {
        val number = (shots++).toString().padStart(2, '0')
        val file = "build/outputs/roborazzi/mission/${screen.name.lowercase()}_${number}_$name.png"
        composeRule.onAllNodes(isRoot()).onLast().captureRoboImage(file)
    }

    private fun tap(position: Offset) {
        composeRule.onRoot().performTouchInput { click(position) }
        composeRule.waitForIdle()
    }

    private fun tap(description: String) {
        composeRule.onNodeWithContentDescription(description).performClick()
        composeRule.waitForIdle()
    }

    private fun drag(from: Offset, to: Offset) {
        composeRule.onRoot().performTouchInput { swipe(from, to) }
        composeRule.waitForIdle()
    }

    private fun chooseTag(tag: Int, picker: Int = 0) {
        composeRule.onAllNodesWithContentDescription("Choose logic tag")[picker].performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithContentDescription("Logic tag")[tag].performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithContentDescription("Logic tag").assertCountEquals(0)
    }

    private fun startBuilding() {
        // An example nobody plays is lost and started over forever, so it never settles.
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInsets provides Insets(screen.insets, LocalDensity.current),
                LocalDrawerLayer provides DrawerLayer(),
                LocalToolbarSide provides ToolbarSide.of(screen.size.width, screen.size.height),
            ) {
                BoxWithConstraints(Modifier.size(screen.size).background(Palette.OffWhite.color)) {
                    MissionScreen(MoveToMission, onComplete = { completions++ }, onSaveGame = { saved += it }, onExit = {})
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(1_200)
        capture("example")
        composeRule.onRoot().performTouchInput { click(screen.playedBall) }
        composeRule.mainClock.advanceTimeBy(3_200)
        capture("example_result")
        composeRule.mainClock.advanceTimeBy(1_800)
        composeRule.onNodeWithContentDescription("Build this game").assertExists()
        composeRule.mainClock.autoAdvance = true
        shot("example_won")
        tap("Build this game")
    }

    @Test
    fun buildAndWin() {
        startBuilding()
        shot("open_editor")
        tap("Edit logic")
        tap("Play game")
        shot("refused_tabs")

        tap(screen.editor)
        shot("draw_ball")
        composeRule.onAllNodesWithContentDescription("Choose logic tag")[0].performClick()
        composeRule.onAllNodesWithContentDescription("Logic tag").assertCountEquals(0)
        drag(screen.canvas, screen.canvas + Offset(40f, 20f))
        shot("tag_ball")
        composeRule.onNodeWithContentDescription("Choose logic tag").performClick()
        shot("tag_ball_open")
        composeRule.onAllNodesWithContentDescription("Logic tag")[3].performClick()
        composeRule.onAllNodesWithContentDescription("Logic tag")[8].performClick()
        shot("close_editor")
        tap(screen.openEditor)
        shot("place_ball")
        drag(screen.world.at(10f, 10f), screen.world.at(64f, 240f))
        shot("place_ball_again")
        drag(screen.world.at(64f, 240f), screen.world.at(64f, 204f))
        shot("ball_placed")

        tap(screen.editor)
        shot("draw_goal")
        tap("Resize tool")
        tap("Paint bucket tool")
        tap(screen.canvas)
        shot("filled_goal")
        chooseTag(23)
        tap(screen.openEditor)
        drag(screen.world.at(10f, 10f), screen.world.at(64f, 52f))
        shot("open_logic")

        tap("Edit logic")
        shot("new_logic")
        tap(screen.editor)
        shot("choose_trigger")
        tap("Press trigger")
        tap("Release trigger")
        shot("tag_trigger")
        chooseTag(8)
        shot("add_action")
        tap("Add Move action")
        tap("Add MoveTo action")
        shot("tag_mover")
        chooseTag(8, picker = 1)
        shot("tag_destination")
        chooseTag(23, picker = 2)
        shot("speed_up")
        tap("Zoom in")
        shot("zoomed_in")
        composeRule.onNodeWithContentDescription("Increase speed").performTouchInput {
            swipe(Offset(-60f, centerY), Offset(-10f, centerY))
        }
        shot("close_logic")
        tap(screen.openEditor)
        shot("play")

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Play game").performClick()
        composeRule.mainClock.advanceTimeBy(400)
        shot("intro")
        composeRule.mainClock.advanceTimeBy(800)
        shot("playing")
        composeRule.mainClock.advanceTimeBy(2_700)
        shot("lost")
        assertEquals(0, completions)

        // The game starts over by itself.
        composeRule.mainClock.advanceTimeBy(1_500)
        composeRule.onRoot().performTouchInput { click(screen.playedBall) }
        composeRule.mainClock.advanceTimeBy(1_500)
        shot("sliding")
        composeRule.mainClock.advanceTimeBy(3_000)
        composeRule.mainClock.autoAdvance = true
        shot("complete")
        assertEquals(1, completions)
        tap("Save game")
        assertEquals(3, saved.single().world.objects.size)
        composeRule.onNodeWithContentDescription("Finish mission").assertExists()
    }

    @Test
    fun drawingLeavesTheHandAlone() {
        startBuilding()
        tap(screen.editor)
        // Endless animations only run while the clock is advanced by hand.
        composeRule.mainClock.autoAdvance = false
        composeRule.onRoot().performTouchInput { swipe(screen.canvas, screen.canvas + Offset(40f, 20f)) }
        composeRule.mainClock.advanceTimeBy(1_000)
        val tagButton = composeRule.onNodeWithContentDescription("Choose logic tag").fetchSemanticsNode().boundsInRoot
        fun handPixels(): List<Color> {
            // Only the hand reaches past the button, whose own tags never stop scrolling.
            val top = (if (screen == Screen.Portrait) tagButton.bottom + 8 else tagButton.top - 48).toInt()
            val pixels = composeRule.onRoot().captureToImage().toPixelMap()
            return (top..<top + 40).flatMap { y ->
                (tagButton.left.toInt()..tagButton.right.toInt()).map { x -> pixels[x, y] }
            }
        }

        val start = composeRule.mainClock.currentTime
        val before = handPixels()
        composeRule.mainClock.advanceTimeBy(400)
        assertTrue(before != handPixels(), "the hand moves")
        composeRule.onRoot().performTouchInput { swipe(screen.canvas, screen.canvas + Offset(20f, 60f)) }
        val twoLoops = 3_600
        composeRule.mainClock.advanceTimeBy(start + twoLoops - composeRule.mainClock.currentTime)
        assertTrue(before == handPixels(), "the hand keeps its rhythm")
    }
}

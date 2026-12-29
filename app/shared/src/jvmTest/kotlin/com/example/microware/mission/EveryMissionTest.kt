package com.example.microware.mission

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.editor.GameEditorPage
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.game.model.Game
import com.example.microware.game.model.GameResult
import com.example.microware.game.runtime.Player
import com.example.microware.game.sprite.Sprite
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.slideStart
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.test.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

class EveryMissionPortraitTest(missionId: String) : EveryMissionTest(
    Case(missionId, DpSize(360.dp, 760.dp), WindowInsets(0.dp, 24.dp, 0.dp, 48.dp)),
)

class EveryMissionLandscapeTest(missionId: String) : EveryMissionTest(
    Case(missionId, DpSize(800.dp, 360.dp), WindowInsets(48.dp, 24.dp, 48.dp, 0.dp)),
)

/**
 * Checks that doing nothing but what the guide says finishes each mission with a game that can be won.
 * Each screen shape has a class of its own because Gradle only runs separate classes in parallel.
 */
@RunWith(Parameterized::class)
abstract class EveryMissionTest(case: Case) : GuidedMissionTest(case) {
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun missionIds() = Missions.map { it.id }
    }

    @Test
    fun followingTheGuideFinishesTheGame() {
        showEditor()

        val done = Cue.Tap(Landmark.EditorTab(GameEditorPage.Play))
        repeat(150) { count ->
            composeRule.waitForIdle()
            val number = count.toString().padStart(3, '0')
            shoot(number)
            val cue = build.guide.cue ?: fail("Nothing on screen leads on to ${build.guide.step.route}")
            if (cue == done) {
                assertWinnable(build.game)
                return
            }
            follow(cue)
            composeRule.waitForIdle()
        }
        fail("Still going, at ${build.guide.cue}")
    }

    /** Selecting helps with drawing, but the first pixels have to come from the brush. */
    @Test
    fun selectingLeadsBackToTheBrushWhileTheCanvasIsBlank() {
        val select = Landmark.DrawingTool(SpriteEditorTool.Select)
        val brush = Cue.Tap(
            Landmark.DrawingTool(SpriteEditorTool.Pen),
            given = Landmark.SelectionCanvas(isBlank = true),
        )
        assumeTrue("everything is drawn exactly", case.mission !== SunMission)
        showEditor()
        composeRule.waitForIdle()
        while (build.guide.cue !is Cue.Scribble) followCue()
        tap(select)
        shoot("blank")
        assertEquals(brush, build.guide.cue)

        followCue()
        followCue()
        val drawing = drawings().single()
        tap(select)
        val canvas = boundsOf(Landmark.SelectionCanvas(isBlank = false))
        val reach = Offset(1f, 1f) * (canvas.minDimension * .4f)
        touch { swipe(canvas.center - reach, canvas.center + reach) }
        composeRule.waitForIdle()
        shoot("selected")
        composeRule.onNodeWithContentDescription("Flip selection horizontally").performTouchInput { click() }
        composeRule.waitForIdle()
        assertNotEquals(drawing, drawings().single())

        touch { swipe(canvas.center, canvas.center + Offset(canvas.width * 2, 0f)) }
        composeRule.waitForIdle()
        assertEquals(brush, build.guide.cue)
    }

    /** Zooming and sliding can go wrong in every way, but never for good. */
    @Test
    fun unreasonableSpeedsLeadBackToReasonableOnes() {
        assumeTrue("nothing has a speed", case.mission !== SunMission)
        showEditor()
        composeRule.waitForIdle()
        while (build.guide.cue !is Cue.Slide) followCue()
        followCue()
        val settled = build.guide.cue
        assertTrue(settled !is Cue.Slide, "the speed is fine now")

        fun leadsBack(mistake: String) {
            val route = generateSequence {
                build.guide.cue.takeIf { it != settled }?.also {
                    shoot("${mistake}_$it".filter { char -> char.isLetterOrDigit() || char == '_' })
                    followCue()
                }
            }.take(10).toList()
            println("$case after $mistake: ${route.map { it.start }}")
            assertEquals(settled, build.guide.cue, "stuck after $mistake")
        }

        val end = boundsOf(Landmark.SpeedSlider).let { Offset(it.right - 45f, it.slideStart.y) }
        val start = boundsOf(Landmark.SpeedSlider).slideStart - Offset(20f, 0f)
        slideTo(end)
        leadsBack("too fast")
        slideTo(start)
        leadsBack("too slow")
        repeat(4) { zoom("Zoom out") }
        slideTo(end)
        leadsBack("too fast zoomed out")
        repeat(4) { zoom("Zoom out") }
        slideTo(start)
        repeat(2) { zoom("Zoom in") }
        leadsBack("too slow zoomed in")
    }

    private fun zoom(description: String) {
        composeRule.onNodeWithContentDescription(description).performTouchInput { click() }
        composeRule.waitForIdle()
    }

    @Test
    fun exampleCanBeWon() = assertWinnable(case.mission.example)

    /** What the player has drawn, apart from what the mission began with. */
    private fun drawings(): List<Sprite> =
        build.game.world.objects.map { it.sprite }.filterNot { it.isFullyTransparent() } -
            case.mission.start.world.objects.map { it.sprite }.toSet()

    /** Tries one touch on one object at a time, and asks for half a second in which the right one wins. */
    private fun assertWinnable(game: Game) {
        val chances = game.world.objects.indices.maxOf { index ->
            (0L..2_900L step 100L).count { time ->
                game.isWonBy { step(time); tap(objects[index].rect().center) } ||
                    HoldingSpots.any { spot -> game.isWonBy { step(time); press(objects[index].rect().at(spot)) } }
            }
        }
        println("$case can be won for ${chances * 100} ms")
        assertTrue(chances >= 5, "There are only $chances moments to touch")
    }

    /** Anything random turns out the same way each time, so that only the touch makes a difference. */
    private fun Game.isWonBy(touch: Player.() -> Unit): Boolean =
        Player(this, Random(0)).run {
            touch()
            step(3_000L)
            result == GameResult.Won
        }

    private fun Player.tap(location: Offset) {
        press(location)
        release()
    }

    private fun Rect.at(fraction: Float) = Offset(left + width * fraction, center.y)
}

/** How far across an object to try holding a finger, as only some places may be safe. */
private val HoldingSpots = listOf(.1f, .3f, .5f, .7f, .9f)

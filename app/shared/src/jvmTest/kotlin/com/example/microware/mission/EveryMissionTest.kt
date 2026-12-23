package com.example.microware.mission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.GameEditorPage
import com.example.microware.game.model.Game
import com.example.microware.game.runtime.GameResult
import com.example.microware.game.runtime.Player
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.slideEnd
import com.example.microware.guide.slideStart
import com.example.microware.ui.components.DrawerLayer
import com.example.microware.ui.components.LocalDrawerLayer
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.assertTrue
import kotlin.test.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Checks that doing nothing but what the guide says finishes each mission with a game that can be won. */
@RunWith(Parameterized::class)
class EveryMissionTest(private val case: Case) {
    @get:Rule
    val composeRule = createComposeRule()

    class Case(val mission: Mission, val size: DpSize, val insets: WindowInsets) {
        val side = ToolbarSide.of(size.width, size.height)
        override fun toString() = "${mission.id} $side"
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cases() = Missions.flatMap { mission ->
            listOf(
                Case(mission, DpSize(360.dp, 760.dp), WindowInsets(0.dp, 24.dp, 0.dp, 48.dp)),
                Case(mission, DpSize(800.dp, 360.dp), WindowInsets(48.dp, 24.dp, 48.dp, 0.dp)),
            )
        }
    }

    private val build = MissionBuild(case.mission)

    @Test
    fun followingTheGuideFinishesTheGame() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInsets provides Insets(case.insets, LocalDensity.current),
                LocalDrawerLayer provides DrawerLayer(),
                LocalToolbarSide provides case.side,
            ) {
                BoxWithConstraints(Modifier.size(case.size).background(Palette.OffWhite.color)) {
                    GuidedEditor(build, onWin = {}, onExit = {})
                }
            }
        }

        val done = Cue.Tap(Landmark.EditorTab(GameEditorPage.Play))
        repeat(60) { count ->
            composeRule.waitForIdle()
            val number = count.toString().padStart(2, '0')
            composeRule.onAllNodes(isRoot()).onLast()
                .captureRoboImage("build/outputs/roborazzi/missions/${case}_$number.png")
            val cue = build.guide.cue ?: fail("Nothing on screen leads on to ${build.guide.step.route}")
            if (cue == done) {
                assertWinnable(build.game)
                return
            }
            follow(cue)
            composeRule.waitForIdle()
            speedUpIfAllowed()
        }
        fail("Still going, at ${build.guide.cue}")
    }

    @Test
    fun exampleCanBeWon() = assertWinnable(case.mission.example)

    private fun follow(cue: Cue) {
        val start = boundsOf(cue.start)
        touch {
            when (cue) {
                is Cue.Tap -> click(start.center)
                is Cue.Scribble -> swipe(start.center, start.center + Offset(40f, 20f))
                is Cue.Slide -> swipe(start.slideStart, start.slideEnd)
                is Cue.Drag -> swipe(start.center, boundsOf(cue.end).center)
                is Cue.Play -> fail("Nothing asked to play yet")
            }
        }
    }

    /** Players can overdo it, which must not leave them with a game that cannot be won. */
    private fun speedUpIfAllowed() {
        val isAllowed = Landmark.SpeedSlider in build.guide.step.free
        if (isAllowed && build.guide.placeOf(Landmark.SpeedSlider) != null) {
            val slider = boundsOf(Landmark.SpeedSlider)
            touch { swipe(slider.slideEnd, slider.centerRight) }
        }
    }

    private fun boundsOf(landmark: Landmark): Rect {
        val place = checkNotNull(build.guide.placeOf(landmark))
        return place.bounds.translate(place.surface.coordinates.localToRoot(Offset.Zero))
    }

    private fun touch(gesture: TouchInjectionScope.() -> Unit) {
        composeRule.onAllNodes(isRoot()).onLast().performTouchInput(gesture)
    }

    /** Tries one tap on one object at a time, and asks for half a second in which the right one wins. */
    private fun assertWinnable(game: Game) {
        val chances = game.world.objects.maxOf { obj ->
            val middle = obj.offset + Offset(obj.sprite.width / 2f, obj.sprite.height / 2f)
            (0L..2_900L step 100L).count { time ->
                Player(game).run {
                    step(time)
                    press(middle)
                    release()
                    step(3_000L)
                    result == GameResult.Won
                }
            }
        }
        println("$case can be won for ${chances * 100} ms")
        assertTrue(chances >= 5, "There are only $chances moments to tap")
    }
}

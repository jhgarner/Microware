package com.example.microware.mission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpSize
import com.example.microware.Palette
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.slideStart
import com.example.microware.ui.components.DrawerLayer
import com.example.microware.ui.components.LocalDrawerLayer
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import io.github.takahirom.roborazzi.captureRoboImage
import kotlin.test.assertEquals
import kotlin.test.fail
import org.junit.Rule

/** Follows a mission's guide with real touches. */
abstract class GuidedMissionTest(protected val case: Case) {
    @get:Rule
    val composeRule = createComposeRule()

    internal val build = MissionBuild(case.mission)

    protected fun showEditor() {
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
    }

    protected fun shoot(name: String) {
        composeRule.onAllNodes(isRoot()).onLast()
            .captureRoboImage("build/outputs/roborazzi/missions/${case}_$name.png")
    }

    protected fun tap(landmark: Landmark) {
        val target = boundsOf(landmark).center
        touch { click(target) }
        composeRule.waitForIdle()
    }

    protected fun followCue() {
        follow(checkNotNull(build.guide.cue))
        composeRule.waitForIdle()
    }

    protected fun follow(cue: Cue) {
        val start = boundsOf(cue.start)
        when (cue) {
            is Cue.Tap -> touch { click(start.center) }
            is Cue.Scribble -> touch { swipe(start.center, start.center + Offset(40f, 20f)) }
            is Cue.Trace -> touch { swipe(boundsOf(cue.from).center, boundsOf(cue.to).center) }
            is Cue.Pinch -> pinch(start.center, out = cue.out)
            is Cue.Slide -> slideTo(boundsOf(cue.end).centerRight - Offset(1f, 0f))
            is Cue.Drag -> drag(cue)
            is Cue.Play -> fail("Nothing asked to play yet")
        }
    }

    /** Drags to where the guide leads, which it has to stick to along the way. */
    protected fun drag(cue: Cue.Drag) {
        val start = boundsOf(cue.start).center
        val end = boundsOf(cue.end).center
        touch {
            down(start)
            moveTo(lerp(start, end, .25f))
        }
        composeRule.waitForIdle()
        assertEquals(cue, build.guide.cue, "the guide changed its mind")
        touch {
            moveTo(lerp(start, end, .5f))
            moveTo(end)
        }
        composeRule.waitForIdle()
        if (cue.holds) dropWhereHoldingLed()
        touch { up() }
    }

    protected fun dropWhereHoldingLed() {
        shoot("held")
        val next = build.guide.cue as? Cue.Drag ?: fail("Holding led to ${build.guide.cue}")
        val destination = boundsOf(next.end).center
        touch { moveTo(destination) }
        composeRule.waitForIdle()
    }

    protected fun pinch(center: Offset, out: Boolean) {
        val near = Offset(0f, 40f)
        val far = near * 1.4f
        val (start, end) = if (out) far to near else near to far
        touch { pinch(center - start, center - end, center + start, center + end) }
        composeRule.waitForIdle()
    }

    protected fun slideTo(end: Offset) {
        val slider = boundsOf(Landmark.SpeedSlider)
        touch { swipe(slider.slideStart, end) }
        composeRule.waitForIdle()
    }

    protected fun boundsOf(landmark: Landmark): Rect {
        val place = checkNotNull(build.guide.placeOf(landmark))
        return place.bounds.translate(place.surface.coordinates.localToRoot(Offset.Zero))
    }

    protected fun touch(gesture: TouchInjectionScope.() -> Unit) {
        composeRule.onAllNodes(isRoot()).onLast().performTouchInput(gesture)
    }

    class Case(missionId: String, val size: DpSize, val insets: WindowInsets) {
        val mission = Missions.single { it.id == missionId }
        val side = ToolbarSide.of(size.width, size.height)
        override fun toString() = "${mission.id} $side"
    }
}

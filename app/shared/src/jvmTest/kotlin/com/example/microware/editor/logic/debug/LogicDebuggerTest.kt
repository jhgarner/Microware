package com.example.microware.editor.logic.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.GameEditor
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.Game
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.World
import com.example.microware.game.sprite.Sprite
import com.example.microware.ui.components.DrawerLayer
import com.example.microware.ui.components.LocalDrawerLayer
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import io.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val Chip = "Drag debug chip"

@RunWith(Parameterized::class)
class LogicDebuggerTest(private val side: ToolbarSide) {
    @get:Rule
    val composeRule = createComposeRule()

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun sides() = ToolbarSide.entries
    }

    private val screen = when (side) {
        ToolbarSide.Bottom -> DpSize(360.dp, 720.dp)
        ToolbarSide.Right -> DpSize(800.dp, 360.dp)
    }

    private val button = LogicTag(2)
    private val ball = LogicTag(9)
    private val goal = LogicTag(20)

    private fun obj(width: Int, height: Int, color: Palette, x: Float, y: Float, tag: LogicTag) =
        Obj(Offset(x, y), Sprite.solid(width, height, color), setOf(tag))

    private var game by mutableStateOf(
        Game(
            world = World(
                persistentListOf(
                    obj(36, 36, Palette.Cyan, x = 46f, y = 110f, button),
                    obj(16, 16, Palette.Orange, x = 20f, y = 40f, ball),
                    obj(16, 16, Palette.Pink, x = 90f, y = 50f, ball),
                    obj(40, 24, Palette.Green, x = 44f, y = 220f, goal),
                ),
            ),
            logics = persistentListOf(
                Logic(
                    Trigger.Press(TagFilter(button)),
                    listOf(
                        Action.MoveTo(TagFilter(ball), TagFilter(goal), speed = 60),
                        Action.Move(Parameter.Tapped, Direction.N, speed = 5),
                    ),
                ),
            ),
        ),
    )

    private fun openEditor() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInsets provides Insets(WindowInsets(8.dp, 24.dp, 8.dp, 24.dp), LocalDensity.current),
                LocalDrawerLayer provides DrawerLayer(),
                LocalToolbarSide provides side,
            ) {
                BoxWithConstraints(Modifier.size(screen).background(Palette.OffWhite.color)) {
                    GameEditor(game, handler = { game = it.modifyGame(game) }, publish = null)
                }
            }
        }
        pass(100)
    }

    private fun pass(millis: Long) = composeRule.mainClock.advanceTimeBy(millis)

    private fun open(description: String, settle: Long = 500) {
        composeRule.onNodeWithContentDescription(description).performClick()
        pass(settle)
    }

    private fun shot(name: String) {
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/debugger/${name}_${side.name.lowercase()}.png")
    }

    /** The middle of the edit handle on each screen, onto which dropping a logic opens it. */
    private val editHandle = when (side) {
        ToolbarSide.Bottom -> Offset(180f, 670f)
        ToolbarSide.Right -> Offset(760f, 180f)
    }

    /** On top of the object that the debugged logic wants pressed. */
    private val objectInGame = when (side) {
        ToolbarSide.Bottom -> Offset(180f, 390f)
        ToolbarSide.Right -> Offset(430f, 180f)
    }

    private val trash = when (side) {
        ToolbarSide.Bottom -> Offset(30f, 670f)
        ToolbarSide.Right -> Offset(760f, 45f)
    }

    private fun drag(description: String, to: Offset, duringDrag: () -> Unit = {}) {
        val bounds = composeRule.onNodeWithContentDescription(description).getBoundsInRoot()
        val from = Offset((bounds.left.value + bounds.right.value) / 2, (bounds.top.value + bounds.bottom.value) / 2)
        composeRule.onRoot().performTouchInput {
            down(from)
            moveTo(from + (to - from) / 2f)
            moveTo(to)
        }
        pass(300)
        duringDrag()
        composeRule.onRoot().performTouchInput { up() }
        pass(300)
    }

    private fun debugLogic() {
        open("Edit logic")
        drag("Drag logic item", to = editHandle)
        shot("0_drawer")
        open("Debug logic", settle = 120)
        shot("1_takeoff")
        pass(200)
        shot("2_flight")
        pass(1100)
    }

    private fun chips() = composeRule.onAllNodesWithContentDescription(Chip)
    private fun chipBounds() = composeRule.onNodeWithContentDescription(Chip).getBoundsInRoot()

    @Test
    fun debuggingALogicShowsItsWiresInThePlayer() {
        openEditor()
        debugLogic()
        chips().assertCountEquals(1)
        shot("3_idle")

        composeRule.onRoot().performTouchInput { down(objectInGame) }
        pass(60)
        shot("4_lit")
        pass(500)
        shot("5_fading")
        composeRule.onRoot().performTouchInput { up() }
        pass(1000)
        shot("6_faded")
    }

    @Test
    fun chipsStayWhereTheyArePutAcrossTabs() {
        openEditor()
        debugLogic()
        val start = chipBounds()
        drag(Chip, to = Offset(screen.width.value / 2, screen.height.value / 2)) { shot("7_held") }
        val moved = chipBounds()
        assertTrue(moved != start)

        open("Game settings")
        chips().assertCountEquals(0)
        open("Play game", settle = 800)
        assertEquals(moved, chipBounds())
    }

    @Test
    fun chipsAreRemovedByDroppingThemInTheTrash() {
        openEditor()
        debugLogic()
        drag(Chip, to = trash) { shot("8_trash") }
        chips().assertCountEquals(0)
        assertEquals(1, game.logics.size)
    }
}

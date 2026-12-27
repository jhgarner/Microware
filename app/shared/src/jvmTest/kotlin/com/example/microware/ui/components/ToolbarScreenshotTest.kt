package com.example.microware.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.GameEditor
import com.example.microware.editor.logic.LogicEditToolbar
import com.example.microware.editor.logic.LogicLook
import com.example.microware.editor.world.ObjectLook
import com.example.microware.editor.world.WorldEditToolbar
import com.example.microware.game.model.Game
import com.example.microware.game.model.Logic
import com.example.microware.game.model.Obj
import com.example.microware.game.model.World
import com.example.microware.game.sprite.Sprite
import com.example.microware.games.GamesPage
import com.example.microware.library.GlobalShelf
import com.example.microware.library.Library
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.Press
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.LocalToolbarSide
import com.example.microware.ui.layout.ToolbarSide
import io.github.takahirom.roborazzi.captureRoboImage
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test

/** Screenshots of every page's toolbar, idle, opened and mid-drag, in each screen shape. */
class ToolbarScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * A screen shape and its insets, with where to tap each handle at rest and the editor's handle
     * once open. Sideways, the system's back gestures and the camera cutout inset the sides.
     */
    enum class Screen(
        val size: DpSize,
        val insets: WindowInsets,
        val trash: Offset,
        val editor: Offset,
        val library: Offset,
        val openEditor: Offset,
        val onionSkin: Offset,
        val orderedObject: Offset,
        val placedObject: Offset,
    ) {
        Portrait(
            DpSize(360.dp, 640.dp),
            WindowInsets(0.dp, 24.dp, 0.dp, 16.dp),
            Offset(20f, 590f),
            Offset(180f, 600f),
            Offset(340f, 590f),
            Offset(180f, 52f),
            Offset(240f, 600f),
            Offset(180f, 130f),
            Offset(180f, 300f),
        ),
        Landscape(
            DpSize(640.dp, 360.dp),
            WindowInsets(32.dp, 24.dp, 24.dp, 16.dp),
            Offset(588f, 20f),
            Offset(588f, 180f),
            Offset(588f, 320f),
            Offset(60f, 180f),
            Offset(588f, 240f),
            Offset(300f, 80f),
            Offset(318f, 166f),
        ),
    }

    private var screen = Screen.Portrait

    private fun show(content: @Composable BoxWithConstraintsScope.() -> Unit) =
        composeRule.setContent {
            val insets = Insets(screen.insets, LocalDensity.current)
            CompositionLocalProvider(
                LocalInsets provides insets,
                LocalDrawerLayer provides DrawerLayer(),
                LocalToolbarSide provides ToolbarSide.of(screen.size.width, screen.size.height),
            ) {
                BoxWithConstraints(Modifier.size(screen.size), content = content)
            }
        }

    private fun shot(name: String) {
        composeRule.waitForIdle()
        val suffix = if (screen == Screen.Portrait) "" else "_landscape"
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/toolbar/$name$suffix.png")
    }

    private fun inLandscape(test: () -> Unit) {
        screen = Screen.Landscape
        test()
    }

    private fun tap(at: Offset) {
        composeRule.onRoot().performTouchInput { click(at) }
        composeRule.waitForIdle()
    }

    private fun <T> DragController<T>.hold(item: T, at: Offset) {
        composeRule.runOnIdle { dragTo(Press(PointerId(1), item, Unit, Offset.Zero), at) }
    }

    private fun <T> DragController<T>.drop(item: T, at: Offset) {
        val press = Press(PointerId(1), item, Unit, Offset.Zero)
        composeRule.runOnIdle { dragTo(press, at) }
        composeRule.runOnIdle {
            drop(press, at)
            endDrag()
        }
        composeRule.waitForIdle()
    }

    private val world = mutableStateOf(World(persistentListOf(Obj(20, 20))))
    private val objects = DragController<Obj>()

    private fun showWorldToolbar() = show {
        WorldEditToolbar(
            toolbar = rememberToolbarState(objects),
            dragSource = objects,
            world = world.value,
            library = Library(GlobalShelf({ listOf(Obj(8, 8)) }, {}), ObjectLook),
            handler = { world.value = it.modifyWorld(world.value) },
            willBeDeleted = mutableStateOf(false),
            onionSkin = mutableStateOf(null),
        )
    }

    @Test
    fun worldToolbarInLandscape() = inLandscape(::worldToolbar)

    @Test
    fun worldToolbarDrawersInLandscape() = inLandscape(::worldToolbarDrawers)

    @Test
    fun logicToolbarInLandscape() = inLandscape(::logicToolbar)

    @Test
    fun gamesPageInLandscape() = inLandscape(::gamesPage)

    @Test
    fun gameEditorInLandscape() = inLandscape(::gameEditor)

    @Test
    fun worldToolbar() {
        showWorldToolbar()
        shot("world_idle")
        objects.hold(Obj(20, 20), Offset(180f, 300f))
        shot("world_dragging")
    }

    @Test
    fun viewingToolbar() {
        show { Toolbar(rememberToolbarState(objects), editor = Handle(onTap = {}, onDrop = {}, views = true)) }
        shot("viewing_idle")
        objects.hold(Obj(20, 20), Offset(180f, 300f))
        shot("viewing_dragging")
        objects.hold(Obj(20, 20), Offset(180f, 600f))
        shot("viewing_hovering")
    }

    @Test
    fun worldToolbarDrawers() {
        showWorldToolbar()
        objects.drop(world.value.objects.first(), screen.trash)
        shot("world_trash_has_garbage")
        tap(screen.trash)
        shot("world_trash_open")
        tap(screen.library)
        tap(screen.editor)
        shot("world_editor_open")
        tap(screen.openEditor)
        tap(screen.library)
        shot("world_library_open")
        composeRule.onNodeWithContentDescription("Library lock").performClick()
        shot("world_library_unlocked")
    }

    @Test
    fun logicToolbar() {
        val logics = mutableStateOf(persistentListOf<Logic>())
        val controller = DragController<Logic>()
        show {
            LogicEditToolbar(
                dragController = controller,
                logics = logics.value,
                usedTags = emptySet(),
                library = Library(GlobalShelf({ listOf() }, {}), LogicLook),
                handler = { logics.value = it.modifyLogics(logics.value) },
                willBeDeleted = mutableStateOf(false),
            )
        }
        tap(screen.editor)
        shot("logic_editor_new")
        composeRule.onNodeWithContentDescription("Press trigger").performClick()
        shot("logic_editor_press")
    }

    @Test
    fun gamesPage() {
        val games = mutableStateOf(persistentListOf(Game(World(), persistentListOf())))
        show {
            GamesPage(
                games = games.value,
                selectGame = {},
                handler = { games.value = it.modifyGames(games.value) },
                onBack = {},
            )
        }
        shot("games_idle")
        composeRule.onRoot().performTouchInput {
            down(Offset(70f, 160f))
            moveTo(Offset(150f, 300f))
            moveTo(Offset(180f, 320f))
        }
        shot("games_dragging")
        composeRule.onRoot().performTouchInput { up() }
        composeRule.waitForIdle()
        tap(screen.library)
        shot("games_library_open")
    }

    @Test
    fun gameEditor() {
        val game = mutableStateOf(Game(World(persistentListOf(Obj(20, 20))), persistentListOf()))
        show {
            GameEditor(
                game = game.value,
                handler = { game.value = it.modifyGame(game.value) },
                publish = null,
            )
        }
        shot("editor_world")
        composeRule.onNodeWithContentDescription("Order objects").performClick()
        shot("editor_objects")
        composeRule.onNodeWithContentDescription("Edit logic").performClick()
        shot("editor_logic")
        composeRule.onNodeWithContentDescription("Game settings").performClick()
        shot("editor_settings")
        composeRule.onNodeWithContentDescription("Result when time runs out").performClick()
        shot("editor_settings_win")
        // The game plays over and over, so it never settles.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Play game").performClick()
        composeRule.mainClock.advanceTimeBy(1_500)
        shot("editor_play")
    }

    @Test
    fun onionSkin() {
        val face = Sprite.pattern(20, 20) { index ->
            val (row, col) = index / 20 to index % 20
            when {
                row in 6..8 && (col in 5..6 || col in 13..14) -> Palette.Navy
                row in 2..17 && col in 2..17 -> Palette.Orange
                else -> Palette.Clear
            }
        }
        val game = mutableStateOf(
            Game(World(persistentListOf(Obj(Offset(54f, 100f), face))), persistentListOf()),
        )
        show {
            GameEditor(
                game = game.value,
                handler = { game.value = it.modifyGame(game.value) },
                publish = null,
            )
        }
        val removeOnionSkin = composeRule.onNodeWithContentDescription("Remove onion skin")
        composeRule.onNodeWithContentDescription("Order objects").performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput {
            down(screen.orderedObject)
            moveTo(center)
        }
        shot("onion_dragging")
        composeRule.onRoot().performTouchInput { moveTo(screen.onionSkin) }
        shot("onion_hovering")
        composeRule.onRoot().performTouchInput { up() }
        shot("onion_held")
        removeOnionSkin.assertExists()

        tap(screen.editor)
        shot("onion_editing")
        tap(screen.openEditor)
        composeRule.onNodeWithContentDescription("Edit logic").performClick()
        shot("onion_logic")
        composeRule.onNodeWithContentDescription("Edit world").performClick()
        shot("onion_world")

        tap(screen.onionSkin)
        removeOnionSkin.assertDoesNotExist()
        shot("onion_removed")

        composeRule.onRoot().performTouchInput {
            down(screen.placedObject)
            moveTo(center)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput {
            moveTo(screen.onionSkin)
            up()
        }
        composeRule.waitForIdle()
        removeOnionSkin.assertExists()

        tap(screen.editor)
        removeOnionSkin.performClick()
        shot("onion_cleared_while_editing")
        removeOnionSkin.assertDoesNotExist()
    }

    @Test
    fun onionSkinInLandscape() = inLandscape(::onionSkin)
}

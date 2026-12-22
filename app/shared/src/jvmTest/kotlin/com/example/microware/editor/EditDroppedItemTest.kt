package com.example.microware.editor

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.microware.editor.logic.LogicEditToolbar
import com.example.microware.editor.logic.LogicLook
import com.example.microware.editor.world.ObjectLook
import com.example.microware.editor.world.WorldEditToolbar
import com.example.microware.game.model.Logic
import com.example.microware.game.model.Obj
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.World
import com.example.microware.library.GlobalShelf
import com.example.microware.library.Library
import com.example.microware.ui.components.DrawerLayer
import com.example.microware.ui.components.LocalDrawerLayer
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.Press
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class EditDroppedItemTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val editHandle = Offset(180f, 620f)
    private val willBeDeleted = mutableStateOf(false)

    private fun setEditorContent(content: @Composable BoxWithConstraintsScope.() -> Unit) =
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInsets provides Insets.new(),
                LocalDrawerLayer provides DrawerLayer(),
            ) {
                BoxWithConstraints(Modifier.size(360.dp, 640.dp), content = content)
            }
        }

    private fun <T> DragController<T>.dropOnEditHandle(item: T) {
        val press = Press(PointerId(1), item, Unit, Offset.Zero)
        composeRule.runOnIdle { dragTo(press, editHandle) }
        composeRule.runOnIdle {
            drop(press, editHandle)
            endDrag()
        }
        composeRule.waitForIdle()
    }

    private val world = mutableStateOf(World())
    private val objects = DragController<Obj>()

    private fun openWorldEditor() = setEditorContent {
        WorldEditToolbar(
            toolbar = rememberToolbarState(objects),
            dragSource = objects,
            world = world.value,
            library = Library(GlobalShelf({ listOf() }, {}), ObjectLook),
            handler = { world.value = it.modifyWorld(world.value) },
            willBeDeleted = willBeDeleted,
            onionSkin = mutableStateOf(null),
        )
    }

    private fun editByPainting(obj: Obj) {
        objects.dropOnEditHandle(obj)
        composeRule.onRoot().performTouchInput { click(Offset(180f, 250f)) }
        composeRule.waitForIdle()
    }

    @Test
    fun editingALibraryObjectTwiceMakesTwoObjects() {
        openWorldEditor()
        val libraryObject = Obj(20, 20)

        repeat(2) { editByPainting(libraryObject) }

        assertEquals(2, world.value.objects.size)
    }

    @Test
    fun editingAnObjectFromTheWorldChangesItInPlace() {
        val obj = Obj(20, 20)
        world.value = World(persistentListOf(obj))
        openWorldEditor()

        editByPainting(obj)

        assertEquals(listOf(obj.id), world.value.objects.map { it.id })
    }

    private val logics = mutableStateOf(persistentListOf<Logic>())
    private val logicController = DragController<Logic>()

    private fun openLogicEditor() = setEditorContent {
        LogicEditToolbar(
            dragController = logicController,
            logics = logics.value,
            usedTags = emptySet(),
            library = Library(GlobalShelf({ listOf() }, {}), LogicLook),
            handler = { logics.value = it.modifyLogics(logics.value) },
            willBeDeleted = willBeDeleted,
        )
    }

    private fun chooseTrigger(trigger: String) {
        composeRule.onNodeWithContentDescription(trigger).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun editingALibraryLogicAddsItAndKeepsLaterEdits() {
        openLogicEditor()

        logicController.dropOnEditHandle(Logic(Trigger.Start))
        chooseTrigger("Press trigger")
        chooseTrigger("Release trigger")

        assertEquals(listOf<Trigger>(Trigger.Release(TagFilter.Empty)), logics.value.map { it.trigger })
    }

    @Test
    fun editingALogicFromTheGameChangesItInPlace() {
        val logic = Logic(Trigger.Start)
        logics.value = persistentListOf(logic)
        openLogicEditor()

        logicController.dropOnEditHandle(logic)
        chooseTrigger("Press trigger")

        assertEquals(listOf(logic.id), logics.value.map { it.id })
    }
}

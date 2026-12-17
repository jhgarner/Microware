package com.example.microware.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.ItemLook
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class LibraryDrawerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val local = mutableStateOf(persistentListOf(obj(1), obj(2)))
    private val global = GlobalShelf({ listOf(obj(3)) }, {})
    private val look = ItemLook<Obj>(size = { DpSize(64.dp, 64.dp) }) {
        Box(Modifier.fillMaxSize().testTag("obj${it.tags.single().tag}"))
    }

    private fun obj(tag: Int) = Obj(1, 1).toggleTag(LogicTag(tag))

    private fun PersistentList<Obj>.tags() = map { it.tags.single().tag }

    private fun openLibrary() {
        composeRule.setContent {
            CompositionLocalProvider(LocalInsets provides Insets.new()) {
                BoxWithConstraints(Modifier.size(360.dp, 640.dp)) {
                    val game = remember { DragController<Obj>() }
                    val toolbar = rememberToolbarState(game)
                    Toolbar(
                        state = toolbar,
                        library = libraryHandle(
                            toolbar = toolbar,
                            library = Library(global, look, LocalShelf(local.value) { local.value = it }),
                            source = game,
                        ),
                    )
                }
            }
        }
        composeRule.onRoot().performTouchInput { click(Offset(340f, 612f)) }
        composeRule.waitForIdle()
    }

    private fun toggleLock() {
        composeRule.onNodeWithContentDescription("Library lock").performClick()
        composeRule.waitForIdle()
    }

    private fun centerOf(tag: String): Offset =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center

    private fun drag(from: Offset, to: Offset) {
        composeRule.onRoot().performTouchInput { swipe(from, to, durationMillis = 600) }
        composeRule.waitForIdle()
    }

    @Test
    fun unlockedItemsMoveBetweenShelves() {
        openLibrary()
        toggleLock()

        drag(centerOf("obj1"), centerOf("obj3"))

        assertEquals(listOf(2), local.value.tags())
        assertEquals(setOf(1, 3), global.items.tags().toSet())
    }

    @Test
    fun unlockedItemsReorderWithinAShelf() {
        openLibrary()
        toggleLock()

        drag(centerOf("obj1"), centerOf("obj2"))

        assertEquals(listOf(2, 1), local.value.tags())
    }

    @Test
    fun unlockedItemsCanBeThrownAway() {
        openLibrary()
        toggleLock()

        val trash = with(composeRule.density) {
            val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
            Offset(HandleSize.toPx() / 2, root.bottom - HandleSize.toPx() / 2)
        }
        drag(centerOf("obj3"), trash)

        assertEquals(emptyList(), global.items.tags())
        assertEquals(listOf(1, 2), local.value.tags())
    }

    @Test
    fun lockingReturnsTheLibraryToItsDrawer() {
        openLibrary()
        toggleLock()
        composeRule.onNodeWithContentDescription("Library lock")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Unlocked"))

        toggleLock()

        composeRule.onNodeWithContentDescription("Library lock")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Locked"))
    }
}

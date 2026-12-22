package com.example.microware.community

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.example.microware.core.Model
import com.example.microware.ui.components.DrawerLayer
import com.example.microware.ui.components.LocalDrawerLayer
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import io.ktor.http.HttpStatusCode
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test

class PublishedGamesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsWhenGamesCouldNotBeLoaded() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInsets provides Insets.new(),
                LocalDrawerLayer provides DrawerLayer(),
            ) {
                PublishedGames(key = Unit, load = { error("offline") }, remove = null, onBack = {}, header = {})
            }
        }
        composeRule.mainClock.advanceTimeBy(2000)

        composeRule.onNodeWithContentDescription("Could not load").assertIsDisplayed()
    }

    private val removed = mutableListOf<Long>()

    private fun dragGameToTrash(serverAnswer: HttpStatusCode) {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalInsets provides Insets.new(),
                LocalDrawerLayer provides DrawerLayer(),
            ) {
                Box(Modifier.size(360.dp, 640.dp)) {
                    PublishedGames(
                        key = Unit,
                        load = { listOf(Model.Game(5, Model.World(emptyList()), emptyList())) },
                        remove = {
                            removed += it
                            serverAnswer
                        },
                        onBack = {},
                        header = {},
                    )
                }
            }
        }
        composeRule.onRoot().performTouchInput {
            swipe(game, Offset(20f, 620f), durationMillis = 600)
        }
        composeRule.waitForIdle()
    }

    private val game = Offset(96f, 160f)

    @Test
    fun trashingAGameRemovesItFromTheServer() {
        dragGameToTrash(HttpStatusCode.OK)

        assertEquals(listOf(5L), removed)
    }

    @Test
    fun gameComesBackWhenTheServerRefusesToRemoveIt() {
        dragGameToTrash(HttpStatusCode.InternalServerError)
        composeRule.onRoot().performTouchInput {
            swipe(game, Offset(20f, 620f), durationMillis = 600)
        }
        composeRule.waitForIdle()

        assertEquals(listOf(5L, 5L), removed)
    }
}

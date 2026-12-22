package com.example.microware.play

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.microware.community.defaultBanner
import com.example.microware.game.model.Game
import com.example.microware.game.model.World
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.util.Loadable
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.Test

class PlayPageReplayTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val games = listOf(Game(World(), persistentListOf()))
    private val replayGames = CompletableDeferred<List<Game>>()
    private val loads = ArrayDeque(listOf(CompletableDeferred(games), replayGames))

    private fun click(description: String) {
        composeRule.onNodeWithContentDescription(description).performClick()
        composeRule.mainClock.advanceTimeBy(100)
    }

    private fun loseEveryLife() = repeat(PlaySession.StartingLives) {
        composeRule.mainClock.advanceTimeBy(800)
        composeRule.mainClock.advanceTimeBy(3_200)
        composeRule.mainClock.advanceTimeBy(800)
    }

    @Test
    fun leavingWhileAReplayLoadsStaysOnTheExperiencePicker() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalInsets provides Insets.new()) {
                PlayPage(
                    experiences = Loadable.Loaded(listOf(PlayExperienceMetadata(id = 1, banner = defaultBanner()))),
                    onBack = {},
                    onSaveGame = {},
                    loadGames = { loads.removeFirst().await() },
                )
            }
        }
        click("Play experience")
        loseEveryLife()
        click("Replay run")
        click("Back to experiences")

        replayGames.complete(games)
        composeRule.mainClock.advanceTimeBy(500)

        composeRule.onNodeWithContentDescription("Play experience").assertIsDisplayed()
    }
}

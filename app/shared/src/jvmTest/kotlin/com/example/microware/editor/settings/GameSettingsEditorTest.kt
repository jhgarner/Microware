package com.example.microware.editor.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import com.example.microware.game.model.Game
import com.example.microware.game.model.GameResult
import com.example.microware.game.model.GameSettings
import com.example.microware.game.model.World
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameSettingsEditorTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var game by mutableStateOf(Game(World(), persistentListOf()))

    private fun showEditor() = composeRule.setContent {
        CompositionLocalProvider(LocalInsets provides Insets(WindowInsets(0.dp), LocalDensity.current)) {
            Box(Modifier.size(360.dp, 560.dp)) {
                GameSettingsEditor(game) { game = it.modifyGame(game) }
            }
        }
    }

    @Test
    fun drawingChangesTheBannerUntilItIsUndone() {
        showEditor()

        composeRule.onRoot().performTouchInput { swipe(center - Offset(80f, 40f), center + Offset(80f, -20f)) }
        composeRule.waitForIdle()
        assertFalse(game.banner.isBlank)

        composeRule.onNodeWithContentDescription("Undo").performClick()
        composeRule.waitForIdle()
        assertTrue(game.banner.isBlank)
    }

    @Test
    fun controlsChangeTheSettings() {
        showEditor()

        composeRule.onNodeWithContentDescription("Increase game time").performClick()
        composeRule.onNodeWithContentDescription("Result when time runs out").performClick()
        composeRule.waitForIdle()

        assertEquals(GameSettings(deciseconds = 31, timeoutResult = GameResult.Won), game.settings)
    }
}

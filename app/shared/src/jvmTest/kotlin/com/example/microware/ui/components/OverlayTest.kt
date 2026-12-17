package com.example.microware.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class OverlayTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var progress = 0f

    private fun play() {
        composeRule.runOnUiThread { setOverlayAnimation(2.seconds) { progress = it } }
        progress = 0f
        composeRule.mainClock.advanceTimeBy(1000)
    }

    @Test
    fun aNewAnimationReplacesTheOneThatIsPlaying() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { Overlay() }

        play()
        play()
        assertEquals(.5f, progress, .05f)

        composeRule.mainClock.advanceTimeBy(1500)
        assertTrue(progress > .95f)
    }
}

package com.example.microware.community

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class JoinCommunityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val code = DurableId(123456789L)
    private val attempts = mutableListOf<DurableId>()

    private fun openJoinPage(onCreate: (() -> Unit)? = null, onJoin: () -> Boolean) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInsets provides Insets.new()) {
                JoinCommunity(
                    onJoin = {
                        attempts += it
                        onJoin()
                    },
                    onCreate = onCreate,
                )
            }
        }
        composeRule.mainClock.autoAdvance = false
    }

    private fun submit(text: String) {
        composeRule.onNode(hasSetTextAction())
            .performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString(text)) }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithContentDescription("Join community").performClick()
        composeRule.mainClock.advanceTimeBy(1000)
    }

    @Test
    fun offersToCreateACommunityWhenAllowed() {
        openJoinPage(onCreate = {}) { true }

        composeRule.onNodeWithContentDescription("Create a community").assertExists()
    }

    @Test
    fun hidesTheCreateButtonWhenNotAllowed() {
        openJoinPage(onCreate = null) { true }

        composeRule.onNodeWithContentDescription("Create a community").assertDoesNotExist()
    }

    @Test
    fun canJoinAfterATypo() {
        openJoinPage { true }

        submit("oops")
        submit(durableIdToEmojis(code))

        assertEquals(listOf(code), attempts)
    }

    @Test
    fun canRetryAfterTheServerCouldNotBeReached() {
        openJoinPage { error("offline") }

        repeat(2) { submit(durableIdToEmojis(code)) }

        assertEquals(listOf(code, code), attempts)
    }
}

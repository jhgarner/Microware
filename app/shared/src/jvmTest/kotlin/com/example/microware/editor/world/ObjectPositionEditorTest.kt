package com.example.microware.editor.world

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.example.microware.game.model.Obj
import com.example.microware.game.model.World
import com.example.microware.game.model.WorldHeight
import com.example.microware.game.model.WorldWidth
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets
import org.junit.Rule
import org.junit.Test

class ObjectPositionEditorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun objectsFillingTheWorldHaveNowhereToGo() {
        composeRule.setContent {
            CompositionLocalProvider(LocalInsets provides Insets.new()) {
                ObjectPositionEditor(World(), Obj(WorldWidth, WorldHeight)) {}
            }
        }

        composeRule.onNodeWithContentDescription("Increase x").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Increase y").assertIsNotEnabled()
    }
}

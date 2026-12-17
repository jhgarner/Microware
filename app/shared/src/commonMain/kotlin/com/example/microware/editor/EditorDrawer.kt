package com.example.microware.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.example.microware.ui.layout.LocalInsets
import com.example.microware.ui.layout.insets

/** The contents of the editor handle's drawer, kept clear of the screen's insets on every side. */
@Composable
internal fun EditorDrawer(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(insets.asPadding()).fillMaxSize()) {
        CompositionLocalProvider(
            LocalInsets provides insets.except(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical),
        ) { content() }
    }
}

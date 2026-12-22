package com.example.microware.community

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.ui.components.BackButton
import com.example.microware.ui.layout.StackScope
import com.example.microware.ui.layout.WithHeader

/** A community page with a back button and its tabs or details in a [header] across from the toolbar. */
@Composable
internal fun WithCommunityHeader(
    onBack: () -> Unit,
    header: @Composable StackScope.() -> Unit = {},
    body: @Composable BoxScope.() -> Unit,
) = WithHeader(
    modifier = Modifier.fillMaxSize(),
    headerModifier = Modifier.padding(16.dp),
    header = {
        BackButton("Back", onBack)
        header()
    },
    body = body,
)

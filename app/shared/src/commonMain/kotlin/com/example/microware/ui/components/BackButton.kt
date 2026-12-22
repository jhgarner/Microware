package com.example.microware.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.microware.ui.icons.drawBackIcon

/** Leaves the page, just like the system's back gesture. */
@Composable
internal fun BackButton(description: String, onClick: () -> Unit) = IconButton(
    description = description,
    modifier = Modifier.size(52.dp),
    onClick = onClick,
) { drawBackIcon() }

package com.example.microware.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawCheckmarkIcon
import com.example.microware.ui.icons.drawSaveIcon

/** Keeps a copy of a game in the player's own games, answering every tap with a checkmark. */
@Composable
internal fun SaveGameButton(onSave: () -> Unit, modifier: Modifier = Modifier) {
    val saveAnimation = remember { Animatable(0f) }
    var saved by remember { mutableStateOf(0) }
    LaunchedEffect(saved) {
        if (saved == 0) return@LaunchedEffect
        saveAnimation.snapTo(0f)
        saveAnimation.animateTo(1f, tween(durationMillis = 1000))
    }
    IconButton(
        description = "Save game",
        modifier = modifier,
        onClick = { saved++; onSave() },
    ) {
        if (saveAnimation.value == 0f || saveAnimation.value == 1f) {
            drawSaveIcon(it)
        } else {
            drawCheckmarkIcon(saveAnimation.value)
        }
    }
}

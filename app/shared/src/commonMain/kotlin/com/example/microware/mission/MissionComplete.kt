package com.example.microware.mission

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.platform.SystemBackHandler
import com.example.microware.play.SaveGameButton
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawCheckIcon
import com.example.microware.ui.icons.drawWinIcon

/** Celebrates, and offers to keep the game that was just built. */
@Composable
internal fun MissionComplete(onSaveGame: () -> Unit, onContinue: () -> Unit) {
    SystemBackHandler(onBack = onContinue)
    val time by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1600, easing = LinearEasing)),
    )
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
    ) {
        Canvas(Modifier.size(180.dp)) { drawBigWin(time) }
        val buttons = remember { MutableTransitionState(false) }.apply { targetState = true }
        AnimatedVisibility(buttons, enter = scaleIn(tween(durationMillis = 200, delayMillis = 800))) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SaveGameButton(onSaveGame, Modifier.size(80.dp))
                IconButton(
                    description = "Finish mission",
                    modifier = Modifier.size(80.dp),
                    onClick = onContinue,
                ) { drawCheckIcon() }
            }
        }
    }
}

internal fun DrawScope.drawBigWin(t: Float) {
    drawCircle(Palette.Green.color, size.minDimension * .48f)
    drawWinIcon(t)
}

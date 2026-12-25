package com.example.microware.game.runtime

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import com.example.microware.Palette
import com.example.microware.ui.layout.insets

/** Shows a game being played, and lets the player touch it while it is [active]. */
@Composable
fun Player.PlayGame(
    active: Boolean = true,
    speed: Float = 1f,
    modifier: Modifier = Modifier,
    applyInsets: Boolean = true,
    onFinished: (GameResult) -> Unit = {},
) {
    var canvasSize by remember(this) { mutableStateOf(IntSize.Zero) }
    val sprites = remember(this) { ScaledSprites(objects) }
    val elapsedMs = runningTime(active, speed, onFinished)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(if (applyInsets) Modifier.padding(insets.asPadding()) else Modifier)
            .clipToBounds()
            .onSizeChanged { canvasSize = it }
            .pointerInput(this, canvasSize, active) {
                if (active) followTouches(this@PlayGame, gameFrame(canvasSize.toSize()))
            },
    ) {
        val frame = gameFrame(size)
        if (frame.scale <= 0f) return@Canvas

        drawObjects(objects, sprites, frame)
        drawTimerBorder(
            frame = frame,
            progress = elapsedMs().toFloat() / Player.GameDurationMillis,
            color = when (winState) {
                WinState.Playing -> if (result == null) Palette.Yellow.color else Palette.Red.color
                WinState.Won -> Palette.Green.color
                WinState.Lost -> Palette.Red.color
            },
        )
    }
}

/** Advances the game every frame while it is [active], and returns how far it has come. */
@Composable
private fun Player.runningTime(active: Boolean, speed: Float, onFinished: (GameResult) -> Unit): () -> Long {
    var elapsedMs by remember(this) { mutableStateOf(timeMs) }
    val latestOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(this, active, speed) {
        if (!active || result != null) return@LaunchedEffect

        var previousFrame = withFrameMillis { it }
        while (result == null) {
            val currentFrame = withFrameMillis { it }
            advance((currentFrame - previousFrame).coerceAtLeast(0L), speed)
            previousFrame = currentFrame
            elapsedMs = timeMs
        }
        result?.let { latestOnFinished(it) }
    }
    return { elapsedMs }
}

/** Follows one finger at a time, letting go when the game stops listening. */
private suspend fun PointerInputScope.followTouches(player: Player, frame: GameFrame) {
    try {
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            player.movePointer(frame.toGame(down.position))
            do {
                val pointer = awaitPointerEvent().changes.first { it.id == down.id }
                if (pointer.pressed) player.movePointer(frame.toGame(pointer.position)) else player.release()
                pointer.consume()
            } while (pointer.pressed)
        }
    } finally {
        player.release()
    }
}

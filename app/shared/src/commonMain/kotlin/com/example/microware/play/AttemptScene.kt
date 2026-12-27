package com.example.microware.play

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.microware.community.Banner
import com.example.microware.game.model.GameResult
import com.example.microware.game.runtime.PlayGame
import com.example.microware.game.runtime.drawResult
import com.example.microware.game.runtime.gameFrame

/** One attempt at a game: its [banner], the game itself and then the result on top of it. */
@Composable
internal fun AttemptScene(
    phase: PlayPhase.Attempt,
    banner: Banner,
    progress: () -> Float,
    active: Boolean,
    speed: Float = 1f,
    onFinished: (GameResult) -> Unit,
) {
    when (phase) {
        PlayPhase.Ready -> GameIntro(banner, progress)
        is PlayPhase.InGame -> {
            phase.player.PlayGame(
                active = active && phase is PlayPhase.Playing,
                speed = speed,
                modifier = Modifier.testTag("play-game"),
                onFinished = onFinished,
            )
            if (phase is PlayPhase.Feedback) {
                Canvas(Modifier.fillMaxSize()) { drawResult(phase.result, gameFrame(size), progress()) }
            }
        }
    }
}

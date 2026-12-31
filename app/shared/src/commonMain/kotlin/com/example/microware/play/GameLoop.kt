package com.example.microware.play

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.microware.game.model.Game
import com.example.microware.game.model.GameResult
import com.example.microware.game.runtime.Activation
import com.example.microware.game.runtime.Player

/**
 * Plays [game] over and over while it is [active], the way it goes by in between other games. The
 * [overlay] lies on top, and is given the attempt's player for as long as there is one.
 */
@Composable
internal fun GameLoop(
    game: Game,
    active: Boolean,
    modifier: Modifier = Modifier,
    onPlayed: (GameResult) -> Unit,
    onActivated: (Activation) -> Unit = {},
    overlay: @Composable (Player?) -> Unit = {},
) {
    var phase by remember { mutableStateOf<PlayPhase.Attempt>(PlayPhase.Ready) }
    val progress = remember(phase) { Animatable(0f) }

    LaunchedEffect(phase, active) {
        val duration = phase.durationMillis
        if (!active || duration == null) return@LaunchedEffect
        progress.animateTo(1f, tween(duration.toInt(), easing = LinearEasing))
        phase = if (phase == PlayPhase.Ready) PlayPhase.Playing(Player(game, onActivated = onActivated)) else PlayPhase.Ready
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AttemptScene(
            phase = phase,
            banner = game.banner,
            progress = progress::value,
            active = active,
            onFinished = { result ->
                (phase as? PlayPhase.Playing)?.let { phase = PlayPhase.Feedback(it.player, result) }
                onPlayed(result)
            },
        )
        overlay((phase as? PlayPhase.InGame)?.player)
    }
}

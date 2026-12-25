package com.example.microware.mission

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.microware.game.model.Game
import com.example.microware.game.runtime.GameResult
import com.example.microware.game.runtime.PlayGame
import com.example.microware.game.runtime.Player
import com.example.microware.platform.SystemBackHandler
import com.example.microware.play.drawReplayIcon
import com.example.microware.ui.components.BackButton
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawCreateIcon
import com.example.microware.ui.icons.drawLoseIcon
import com.example.microware.ui.icons.drawTapIcon
import com.example.microware.ui.layout.WithHeader
import com.example.microware.ui.layout.insets

private sealed interface ExamplePhase {
    data object Ready : ExamplePhase
    class Playing(val player: Player) : ExamplePhase
    class Finished(val result: GameResult) : ExamplePhase
    data object Won : ExamplePhase
}

/** Plays [game] until it is won, then offers to play it again or start building it. */
@Composable
internal fun MissionExample(game: Game, onBuild: () -> Unit, onExit: () -> Unit) {
    var phase by remember { mutableStateOf<ExamplePhase>(ExamplePhase.Ready) }
    SystemBackHandler(onBack = onExit)

    WithHeader(
        modifier = Modifier.fillMaxSize(),
        header = { BackButton("Back from mission", onExit) },
    ) {
        Box(Modifier.fillMaxSize().padding(insets.asPadding()).padding(12.dp), Alignment.Center) {
            when (val current = phase) {
                ExamplePhase.Ready -> Beat(
                    onFinished = { phase = ExamplePhase.Playing(Player(game)) },
                ) { drawTapIcon(it) }

                is ExamplePhase.Playing -> current.player.PlayGame(
                    applyInsets = false,
                    onFinished = { phase = ExamplePhase.Finished(it) },
                )

                is ExamplePhase.Finished -> when (current.result) {
                    GameResult.Won -> Beat(onFinished = { phase = ExamplePhase.Won }) { drawBigWin(it) }
                    GameResult.Lost -> Beat(onFinished = { phase = ExamplePhase.Ready }) { drawLoseIcon() }
                }

                ExamplePhase.Won -> AfterExample(onReplay = { phase = ExamplePhase.Ready }, onBuild = onBuild)
            }
        }
    }
}

/** Shows some artwork for a moment. Stray taps from the game before it land here harmlessly. */
@Composable
private fun Beat(onFinished: () -> Unit, draw: DrawScope.(Float) -> Unit) {
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        time.animateTo(1f, tween(durationMillis = 900, easing = LinearEasing))
        onFinished()
    }
    Canvas(Modifier.size(160.dp)) { draw(time.value) }
}

@Composable
private fun AfterExample(onReplay: () -> Unit, onBuild: () -> Unit) = Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(24.dp),
) {
    IconButton(
        description = "Build this game",
        modifier = Modifier.size(240.dp, 128.dp),
        aspectRatio = 2f,
        onClick = onBuild,
    ) { drawCreateIcon(it) }
    IconButton(
        description = "Play again",
        modifier = Modifier.size(72.dp),
        onClick = onReplay,
    ) { drawReplayIcon(it) }
}

package com.example.microware.mission

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.microware.editor.GameEditor
import com.example.microware.game.events.GameEvents
import com.example.microware.game.model.Game
import com.example.microware.game.runtime.GameResult
import com.example.microware.guide.Guide
import com.example.microware.guide.GuideSurface
import com.example.microware.guide.LocalGuide

private sealed interface MissionStage {
    data object Example : MissionStage
    data object Building : MissionStage
    class Complete(val built: Game) : MissionStage
}

/** Plays the mission's example, then guides the player through building it and winning their own. */
@Composable
internal fun MissionScreen(
    mission: Mission,
    onComplete: () -> Unit,
    onSaveGame: (Game) -> Unit,
    onExit: () -> Unit,
) {
    var stage by remember { mutableStateOf<MissionStage>(MissionStage.Example) }
    when (val current = stage) {
        MissionStage.Example -> MissionExample(
            game = mission.example,
            onBuild = { stage = MissionStage.Building },
            onExit = onExit,
        )

        MissionStage.Building -> GuidedEditor(
            build = remember { MissionBuild(mission) },
            onWin = { built ->
                onComplete()
                stage = MissionStage.Complete(built)
            },
            onExit = onExit,
        )

        is MissionStage.Complete -> MissionComplete(
            onSaveGame = { onSaveGame(current.built) },
            onContinue = onExit,
        )
    }
}

/** A mission's game as the player builds it, and the guide that follows along. */
@Stable
internal class MissionBuild(private val mission: Mission) {
    var game by mutableStateOf(mission.start)
        private set
    val guide = Guide { mission.nextStep(game) }

    fun change(event: GameEvents) {
        game = mission.settled(event.modifyGame(game))
    }
}

/** The ordinary game editor, with a guide leading through the mission. */
@Composable
internal fun GuidedEditor(build: MissionBuild, onWin: (Game) -> Unit, onExit: () -> Unit) {
    CompositionLocalProvider(LocalGuide provides build.guide) {
        GuideSurface {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                GameEditor(
                    game = build.game,
                    handler = build::change,
                    onBack = onExit,
                    publish = null,
                    onPlayed = { if (it == GameResult.Won) onWin(build.game) },
                )
            }
        }
    }
}

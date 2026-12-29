package com.example.microware.mission

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.game.model.Game
import com.example.microware.games.GamePreview
import com.example.microware.guide.TapHint
import com.example.microware.platform.SystemBackHandler
import com.example.microware.ui.components.BackButton
import com.example.microware.ui.components.GridCell
import com.example.microware.ui.icons.drawCheckIcon
import com.example.microware.ui.layout.WithHeader
import com.example.microware.ui.layout.insets

/** Every mission to choose from, and the chosen one while it is being played. */
@Composable
fun MissionsPage(suggestFirst: Boolean, onBack: () -> Unit, onSaveGame: (Game) -> Unit) {
    var chosen by remember { mutableStateOf<Mission?>(null) }
    when (val mission = chosen) {
        null -> MissionPicker(
            missions = Missions,
            suggested = Missions.first().takeIf { suggestFirst },
            isComplete = { it in CompletedMissions },
            onChoose = { chosen = it },
            onBack = onBack,
        )

        else -> MissionScreen(
            mission = mission,
            onComplete = { CompletedMissions.add(mission) },
            onSaveGame = onSaveGame,
            onExit = { chosen = null },
        )
    }
}

@Composable
internal fun MissionPicker(
    missions: List<Mission>,
    suggested: Mission?,
    isComplete: (Mission) -> Boolean,
    onChoose: (Mission) -> Unit,
    onBack: () -> Unit,
) {
    SystemBackHandler(onBack = onBack)
    WithHeader(
        modifier = Modifier.fillMaxSize(),
        header = { BackButton("Back from missions", onBack) },
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(insets.asPadding())
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            for (mission in missions) {
                MissionCard(
                    mission = mission,
                    complete = isComplete(mission),
                    suggested = mission == suggested,
                    onClick = { onChoose(mission) },
                )
            }
        }
    }
}

@Composable
private fun MissionCard(
    mission: Mission,
    complete: Boolean,
    suggested: Boolean,
    onClick: () -> Unit,
) = Box(
    Modifier
        .clickable(onClick = onClick)
        .semantics {
            contentDescription = "Mission"
            stateDescription = if (complete) "Complete" else "Not complete"
        },
) {
    GridCell(Modifier.size(128.dp, 256.dp)) { GamePreview(mission.example) }
    if (complete) {
        Canvas(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .size(40.dp)
                .background(Palette.OffWhite.color, CircleShape)
                .padding(8.dp),
        ) { drawCheckIcon() }
    }
    if (suggested) TapHint(Modifier.matchParentSize(), target = Size::topHalf)
}

/** Leaves room for a hand beneath it. */
private fun Size.topHalf() = Rect(Offset.Zero, copy(height = height / 2))

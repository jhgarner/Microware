package com.example.microware.community

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.game.model.Game
import com.example.microware.game.model.fromModel
import com.example.microware.games.GamePreview
import com.example.microware.games.GamesLibrary
import com.example.microware.games.keepingInGamesLibrary
import com.example.microware.library.LibraryDrawer
import com.example.microware.getExperienceGames
import com.example.microware.ui.components.ButtonHandle
import com.example.microware.ui.components.DrawerButtonState
import com.example.microware.ui.components.Grid
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.HandleType
import com.example.microware.ui.components.LoadingContent
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.dragObserver
import com.example.microware.ui.gestures.dropTarget
import com.example.microware.unpublishGame
import com.example.microware.util.Id
import com.example.microware.util.produceLoadable
import kotlinx.coroutines.launch

@Composable
internal fun ExperienceGames(experienceId: Long, owned: Boolean) {
    val scope = rememberCoroutineScope()
    val dragController = remember { DragController<Game>() }
    var removed by remember { mutableStateOf(setOf<Id>()) }
    var wouldRemove by remember { mutableStateOf(false) }
    val ghostAlpha by animateFloatAsState(
        if (wouldRemove) .5f else 1f,
        tween(durationMillis = 180),
    )
    val games = produceLoadable(experienceId) {
        runCatching { getExperienceGames(experienceId).map { it.fromModel() } }.getOrElse { listOf() }
    }

    BoxWithConstraints(Modifier.fillMaxSize().dragObserver(dragController)) {
        Column(Modifier.fillMaxSize()) {
            LoadingContent(games, Modifier.weight(1f)) { loaded ->
                Grid(
                    items = loaded.filterNot { it.id in removed },
                    itemSize = DpSize(128.dp, 256.dp),
                    dragSource = dragController,
                    dragTarget = dragController,
                    onMove = { _, _ -> },
                    showsGhost = true,
                    ghostAlpha = ghostAlpha,
                    preview = { GamePreview(it) },
                )
            }
            if (owned) Spacer(Modifier.height(HandleSize))
        }

        LibraryDrawer(
            state = keepingInGamesLibrary(dragController).takeIf { dragController.offer != null },
            gameDragTarget = dragController,
            setExpanded = {},
            library = GamesLibrary,
        )
        if (owned) {
            RemoveGameHandle(
                dragController = dragController,
                wouldRemove = { wouldRemove = it },
                onRemove = { game ->
                    removed += game.id
                    scope.launch { game.dbId?.let { unpublishGame(experienceId, it) } }
                },
            )
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.RemoveGameHandle(
    dragController: DragController<Game>,
    wouldRemove: (Boolean) -> Unit,
    onRemove: (Game) -> Unit,
) {
    var isHovered by remember { mutableStateOf(false) }
    fun hover(hovered: Boolean) {
        isHovered = hovered
        wouldRemove(hovered)
    }

    ButtonHandle(
        type = HandleType.Trash,
        highlight = isHovered,
        state = DrawerButtonState.Dragging.takeIf { dragController.offer != null },
        modifier = Modifier.dropTarget(
            dragController = dragController,
            onGiven = { onRemove(it.item) },
            onEnter = { hover(true) },
            onExit = { hover(false) },
            onEnd = { hover(false) },
        ),
    )
}

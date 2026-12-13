package com.example.microware.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.game.events.GamesEvent
import com.example.microware.game.model.Game
import com.example.microware.game.model.World
import com.example.microware.platform.SystemBackHandler
import com.example.microware.ui.components.ButtonHandle
import com.example.microware.ui.components.DrawerButtonState
import com.example.microware.ui.components.DrawerHandleState
import com.example.microware.ui.components.Grid
import com.example.microware.library.LibraryDrawer
import com.example.microware.ui.components.HandleEdge
import com.example.microware.ui.components.HandlePresentation
import com.example.microware.ui.components.HandleSize
import com.example.microware.ui.components.HandleType
import com.example.microware.ui.components.Scrim
import com.example.microware.ui.components.TrashGap
import com.example.microware.ui.components.TrashHandle
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.DragTarget
import com.example.microware.ui.gestures.Offer
import com.example.microware.ui.gestures.dragObserver
import com.example.microware.ui.gestures.dropTarget
import com.example.microware.ui.layout.insets
import com.example.microware.util.Id
import kotlinx.collections.immutable.persistentListOf

private object GamesTrashDragSource

@Composable
internal fun BoxWithConstraintsScope.GamesPage(
    games: List<Game>,
    selectGame: (Id) -> Unit,
    handler: (GamesEvent) -> Unit,
    onBack: () -> Unit,
) {
    SystemBackHandler(onBack = onBack)
    val dragController = remember { DragController<Game>() }
    val offered = dragController.offer
    var wouldDelete by remember { mutableStateOf(false) }
    val ghostAlpha by animateFloatAsState(
        if (wouldDelete) .5f else 1f,
        tween(durationMillis = 180),
    )
    val (expandedEdge, setExpandedEdge) = remember { mutableStateOf<HandleEdge?>(null) }.apply {
        if (offered != null) value = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .dragObserver(dragController),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = insets.leftDp(),
                    top = insets.topDp(),
                    end = insets.rightDp(),
                    bottom = insets.bottomDp(),
                ),
        ) {
            Box(Modifier.weight(1f)) {
                Grid(
                    items = games,
                    dragTarget = dragController,
                    dragSource = dragController,
                    onMove = { gameId, targetIndex ->
                        handler { games ->
                            val sourceIndex = games.indexOfFirst { it.id == gameId }
                            val game = games[sourceIndex]
                            games.removingAt(sourceIndex).addingAt(targetIndex, game)
                        }
                    },
                    onDrop = { offer, targetIndex ->
                        val restoredGame = offer.item.newId()
                        handler { it.addingAt(targetIndex, restoredGame) }
                    },
                    itemSize = DpSize(128.dp, 256.dp),
                    showsGhost = true,
                    ghostAlpha = ghostAlpha,
                    preview = { GamePreview(it) },
                )
            }
            Spacer(Modifier.height(HandleSize + TrashGap))
        }

        Scrim()

        this@GamesPage.TrashHandle(
            dragTarget = dragController,
            dragSource = dragController,
            trashSourceId = GamesTrashDragSource,
            activeEdge = expandedEdge,
            setExpanded = setExpandedEdge,
            willBeDeleted = { wouldDelete = it },
            onDelete = { game ->
                handler { games ->
                    val index = games.indexOfFirst { it.id == game.id }
                    if (index >= 0) games.removingAt(index) else games
                }
            },
            garbagePanel = { source, trash ->
                GamesTrashPanel(
                    games = trash,
                    dragSource = source,
                    dragTarget = dragController,
                )
            },
        )
        this@GamesPage.GameEditorHandle(
            dragController = dragController,
            onCreate = {
                val game = Game(World(), persistentListOf())
                handler { it.adding(game) }
                selectGame(game.id)
            },
            onDrop = { offer ->
                val game = games.firstOrNull { it.id == offer.item.id }
                    ?: offer.item.newId().also { restored -> handler { it.adding(restored) } }
                selectGame(game.id)
            },
        )

        this@GamesPage.LibraryDrawer(
            state = when {
                offered != null -> keepingInGamesLibrary(dragController)
                expandedEdge == HandleEdge.Right -> DrawerHandleState.Expanded(HandleEdge.Right, dragController)
                expandedEdge != null -> DrawerHandleState.Expanded(expandedEdge, null)
                else -> DrawerHandleState.Waiting()
            },
            gameDragTarget = dragController,
            setExpanded = setExpandedEdge,
            library = GamesLibrary,
        )
    }
}

@Composable
private fun BoxWithConstraintsScope.GameEditorHandle(
    dragController: DragController<Game>,
    onCreate: () -> Unit,
    onDrop: (Offer<Game>) -> Unit,
) {
    val isDragging = dragController.offer != null
    var isHovered by remember { mutableStateOf(false) }

    ButtonHandle(
        type = if (isDragging) HandleType.Edit else HandleType.Create,
        highlight = isHovered,
        state = if (isDragging) {
            DrawerButtonState.Dragging
        } else {
            DrawerButtonState.Waiting(onCreate)
        },
        modifier = Modifier.dropTarget(
            dragController = dragController,
            onGiven = onDrop,
            onEnter = { isHovered = true },
            onExit = { isHovered = false },
            onEnd = { isHovered = false },
        ),
        presentation = HandlePresentation.FloatingAction,
    )
}

@Composable
private fun GamesTrashPanel(
    games: List<Game>,
    dragSource: DragSource<Game>,
    dragTarget: DragTarget<Game>,
) {
    Grid(
        items = games,
        dragSource = dragSource,
        dragTarget = dragTarget,
        sourceId = GamesTrashDragSource,
        onMove = { _, _ -> },
        itemSize = DpSize(96.dp, 192.dp),
        preview = { GamePreview(it) },
    )
}

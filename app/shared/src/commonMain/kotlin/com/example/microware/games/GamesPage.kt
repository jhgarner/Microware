package com.example.microware.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import com.example.microware.library.libraryHandle
import com.example.microware.platform.SystemBackHandler
import com.example.microware.ui.components.BackButton
import com.example.microware.ui.components.Grid
import com.example.microware.ui.components.Handle
import com.example.microware.ui.components.Toolbar
import com.example.microware.ui.components.rememberToolbarState
import com.example.microware.ui.components.toolbarClearance
import com.example.microware.ui.components.trashHandle
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.DragTarget
import com.example.microware.ui.gestures.dragObserver
import com.example.microware.ui.layout.WithHeader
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
    val toolbar = rememberToolbarState(dragController)
    var wouldDelete by remember { mutableStateOf(false) }
    val ghostAlpha by animateFloatAsState(
        if (wouldDelete) .5f else 1f,
        tween(durationMillis = 180),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .dragObserver(dragController),
    ) {
        WithHeader(
            modifier = Modifier.fillMaxSize(),
            header = { BackButton("Back from games", onBack) },
        ) {
            Box(Modifier.padding(insets.asPadding()).padding(toolbarClearance())) {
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
        }

        this@GamesPage.Toolbar(
            state = toolbar,
            trash = trashHandle(
                source = dragController,
                sourceId = GamesTrashDragSource,
                onHover = { wouldDelete = it },
                onDelete = { game -> handler { games -> games.removeAll { it.id == game.id } } },
            ) { source, trash ->
                GamesTrashPanel(
                    games = trash,
                    dragSource = source,
                    dragTarget = dragController,
                )
            },
            editor = Handle(
                onTap = {
                    val game = Game(World(), persistentListOf())
                    handler { it.adding(game) }
                    selectGame(game.id)
                },
                onDrop = { offer ->
                    val game = games.firstOrNull { it.id == offer.item.id }
                        ?: offer.item.newId().also { restored -> handler { it.adding(restored) } }
                    selectGame(game.id)
                },
            ),
            library = libraryHandle(toolbar, GamesLibrary, dragController, keep = ::keepInGamesLibrary),
        )
    }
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

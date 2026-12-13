package com.example.microware.games

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.game.model.Game
import com.example.microware.library.GlobalGames
import com.example.microware.library.Library
import com.example.microware.library.Shelf
import com.example.microware.ui.components.DrawerHandleState
import com.example.microware.ui.components.ItemLook
import com.example.microware.ui.components.originatesFromGrid
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.DragTarget

private val GameLook = ItemLook<Game>(size = { DpSize(64.dp, 128.dp) }, preview = { GamePreview(it) })

/** Games kept for later, whether they were made here or found in a community. */
internal val GamesLibrary = Library(GlobalGames, GameLook)

/**
 * A library game is a copy, so it forgets where it was published. Publishing it later then never
 * replaces the game it was copied from.
 */
internal fun Library<Game>.saveCopy(game: Game) = save(game.copy(dbId = null))

/** Keeps a copy of every game dropped on the library, other than those already taken from it. */
internal fun keepingInGamesLibrary(dragTarget: DragTarget<Game>) =
    DrawerHandleState.Dragging<Game, DragSource<Game>>(
        dragTarget = dragTarget,
        onGiven = { offer ->
            if (!offer.originatesFromGrid(Shelf.Global)) GamesLibrary.saveCopy(offer.item)
        },
    )

package com.example.microware.games

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.game.model.Game
import com.example.microware.library.GlobalGames
import com.example.microware.library.Library
import com.example.microware.library.Shelf
import com.example.microware.ui.components.ItemLook
import com.example.microware.ui.components.originatesFromGrid
import com.example.microware.ui.gestures.Offer

private val GameLook = ItemLook<Game>(size = { DpSize(64.dp, 128.dp) }, preview = { GamePreview(it) })

/** Games kept for later, whether they were made here or found in a community. */
internal val GamesLibrary = Library(GlobalGames, GameLook)

/**
 * A library game is a copy, so it forgets where it was published. Publishing it later then never
 * replaces the game it was copied from.
 */
internal fun Library<Game>.saveCopy(game: Game) = save(game.copy(dbId = null))

/** Keeps a copy of a game dropped on the library, unless it was taken from the library already. */
internal fun keepInGamesLibrary(offer: Offer<Game>) {
    if (!offer.originatesFromGrid(Shelf.Global)) GamesLibrary.saveCopy(offer.item)
}

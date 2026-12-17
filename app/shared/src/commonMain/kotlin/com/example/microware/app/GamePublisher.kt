package com.example.microware.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.microware.game.model.Game
import com.example.microware.games.store.GameStore
import com.example.microware.publishGame
import com.example.microware.unpublishGame
import com.example.microware.util.Id
import com.example.microware.util.attempt
import com.example.microware.util.byId
import com.example.microware.util.upserting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Publishes games to experiences. The server creates a new game whenever it is sent one without a
 * server id, so each game waits for its last request, and [scope] should outlive the publish page
 * for the id in the answer to be remembered.
 */
internal class GamePublisher(
    private val gameStore: GameStore,
    private val scope: CoroutineScope,
    private val sendGame: suspend (experienceId: Long, game: Game) -> Long = ::publishGame,
) {
    private var busyGames by mutableStateOf(setOf<Id>())

    var finishedRequests by mutableStateOf(0)
        private set

    fun isBusy(game: Game) = game.id in busyGames

    fun publish(game: Game, experienceId: Long) = request(game) { latest ->
        val dbId = sendGame(experienceId, latest)
        gameStore.dispatch { games ->
            games.byId(game.id)?.let { games.upserting(it.copy(dbId = dbId)) } ?: games
        }
    }

    fun unpublish(game: Game, experienceId: Long) = request(game) { latest ->
        latest.dbId?.let { unpublishGame(experienceId, it) }
    }

    private fun request(game: Game, send: suspend (latest: Game) -> Unit) {
        if (isBusy(game)) return
        busyGames += game.id
        scope.launch {
            gameStore.state.value.games.byId(game.id)?.let { attempt { send(it) } }
            busyGames -= game.id
            finishedRequests++
        }
    }
}

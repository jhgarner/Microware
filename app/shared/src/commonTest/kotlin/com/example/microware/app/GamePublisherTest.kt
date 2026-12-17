package com.example.microware.app

import com.example.microware.game.model.Game
import com.example.microware.game.model.World
import com.example.microware.games.store.GameStore
import com.example.microware.games.store.StoredGame
import com.example.microware.games.store.toGame
import com.example.microware.games.store.toStoredGame
import com.example.microware.platform.StoredList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamePublisherTest {
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val store = GameStore(
        savedGames = StoredList(
            key = "games",
            field = "games",
            serializer = StoredGame.serializer(),
            toItem = StoredGame::toGame,
            toRecord = Game::toStoredGame,
            read = { null },
            write = { _, _ -> },
        ),
        scope = scope,
    )
    private val game = Game(World(), persistentListOf())
    private val sentIds = mutableListOf<Long?>()
    private var answer = CompletableDeferred<Long>()
    private val publisher = GamePublisher(store, scope) { _, sent ->
        sentIds += sent.dbId
        answer.await()
    }

    init {
        store.dispatch { it.adding(game) }
    }

    private fun savedIds() = store.state.value.games.map { it.dbId }

    @Test
    fun tappingTwiceSendsOneGame() {
        repeat(2) { publisher.publish(game, experienceId = it.toLong()) }
        assertTrue(publisher.isBusy(game))
        answer.complete(5)

        assertEquals(listOf<Long?>(null), sentIds)
        assertEquals(listOf<Long?>(5), savedIds())
        assertFalse(publisher.isBusy(game))
    }

    @Test
    fun publishingAgainUpdatesTheSameGame() {
        answer.complete(5)

        repeat(2) { publisher.publish(game, experienceId = 1) }

        assertEquals(listOf(null, 5L), sentIds)
    }

    @Test
    fun answersReachTheRightGameAfterTheListChanges() {
        val newer = Game(World(), persistentListOf())
        publisher.publish(game, experienceId = 1)
        store.dispatch { it.addingAt(0, newer) }
        answer.complete(5)

        assertEquals(listOf(null, 5L), savedIds())
    }

    @Test
    fun canPublishAgainAfterAFailure() {
        answer.completeExceptionally(IllegalStateException("offline"))
        publisher.publish(game, experienceId = 1)
        answer = CompletableDeferred(5)
        publisher.publish(game, experienceId = 1)

        assertEquals(listOf<Long?>(5), savedIds())
    }
}

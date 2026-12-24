package com.example.microware.mission

import androidx.compose.ui.geometry.Offset
import com.example.microware.game.model.WorldHeight
import com.example.microware.game.runtime.GameResult
import com.example.microware.game.runtime.ObjectState
import com.example.microware.game.runtime.Player
import com.example.microware.game.runtime.WinState
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.Test

class SpaceMissionTest {
    private fun player(seed: Int) = Player(SpaceMission.example, Random(seed))
    private val Player.ship get() = objects[2]
    private val Player.asteroids get() = objects.subList(3, 8)
    private val Player.astronaut get() = objects[8]

    private fun ObjectState.spots(): List<Offset> =
        listOf(4f, bitmap.height / 2f, bitmap.height - 4f).flatMap { y ->
            (2..<bitmap.width step 4).map { x -> offset + Offset(x.toFloat(), y) }
        }

    private fun holding(seed: Int, spot: Offset) = player(seed).apply {
        press(spot)
        step(3_000)
    }.result

    @Test
    fun everythingWaitsForTheShipToBeHeld() {
        val player = player(seed = 0)
        val drifting = player.asteroids + player.astronaut
        fun heights() = drifting.map { it.offset.y }

        val start = heights()
        player.step(200)
        assertEquals(start, heights())

        player.press(player.ship.rect().center)
        player.step(100)
        assertTrue(start.zip(heights()).all { (before, after) -> after > before })
    }

    @Test
    fun lettingGoOfTheShipLosesUnlessTheAstronautIsAboard() {
        val early = player(seed = 0)
        early.press(early.ship.rect().center)
        early.release()
        assertEquals(WinState.Lost, early.winState)

        val spot = early.ship.spots().first { holding(seed = 0, it) == GameResult.Won }
        val late = player(seed = 0)
        late.press(spot)
        while (!late.astronaut.rect().overlaps(late.ship.rect())) late.step(4)
        val ship = late.ship.offset
        late.release()
        late.step(200)
        assertEquals(WinState.Won, late.winState)
        assertEquals(ship, late.ship.offset, "the ship stays for the astronaut")
    }

    @Test
    fun losingMakesTheShipRunAway() {
        val letGo = player(seed = 0)
        letGo.press(letGo.ship.rect().center)
        letGo.release()

        val crashed = player(seed = 0)
        val dangerous = crashed.ship.spots().first { holding(seed = 0, it) == GameResult.Lost }
        crashed.press(dangerous)
        while (crashed.winState == WinState.Playing) crashed.step(4)

        for (player in listOf(letGo, crashed)) {
            assertEquals(WinState.Lost, player.winState)
            player.step(1_100)
            assertTrue(player.ship.offset.y >= WorldHeight, "the ship is gone")
        }
    }

    @Test
    fun dodgingLeavesRoomToStray() {
        val player = player(seed = 0)
        val ship = player.ship.rect()
        for (y in listOf(ship.top + 1, ship.bottom - 1)) {
            player.movePointer(Offset(ship.center.x, y))
            assertEquals(WinState.Playing, player.winState)
        }
    }

    @Test
    fun everyAsteroidIsDangerous() {
        for (index in 0..<5) {
            val player = player(seed = 0)
            player.press(player.asteroids[index].rect().center)
            assertEquals(WinState.Lost, player.winState)
        }
    }

    @Test
    fun theAstronautCannotBeTappedToWin() {
        val player = player(seed = 0)
        player.press(player.astronaut.rect().center)
        player.release()
        player.step(3_000)
        assertEquals(GameResult.Lost, player.result)
    }

    @Test
    fun theAstronautStopsAtTheShipWhileAsteroidsFlyOn() {
        val player = player(seed = 0)
        player.press(player.ship.rect().center)
        while (!player.astronaut.rect().overlaps(player.ship.rect())) player.step(4)
        val boarded = player.astronaut.offset
        val asteroid = player.asteroids.first().offset

        player.step(200)
        assertEquals(boarded, player.astronaut.offset)
        assertTrue(player.asteroids.first().offset.y > asteroid.y)
    }

    @Test
    fun asteroidsHaveToBeDodgedButCanBe() {
        val seeds = 0..<200
        val spots = player(seed = 0).ship.spots()
        val wins = seeds.map { seed -> spots.filter { holding(seed, it) == GameResult.Won } }

        assertEquals(emptyList(), seeds.filter { wins[it].isEmpty() }, "there is always a way through")
        for (spot in spots) {
            val chance = wins.count { spot in it } / seeds.count().toFloat()
            println("Holding still at $spot wins $chance of the time")
            assertTrue(chance < .75f, "holding still at $spot is too safe")
        }
        assertNotEquals(1, seeds.map { player(it).asteroids.first().offset }.distinct().size)
    }
}

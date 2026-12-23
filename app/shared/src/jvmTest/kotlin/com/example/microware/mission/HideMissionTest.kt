package com.example.microware.mission

import com.example.microware.game.runtime.GameResult
import com.example.microware.game.runtime.Player
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.Test

class HideMissionTest {
    @Test
    fun findingTheTigerBringsItOutInFront() {
        val places = (0..<200).map { seed ->
            val player = Player(HideMission.example, Random(seed))
            val (hidden, vines, front, ground) = player.objects
            val place = hidden.offset

            assertTrue(!hidden.rect().overlaps(ground.rect()), "the tiger can always be found")
            assertEquals(front.rect(), front.rect().intersect(ground.rect()), "the other tiger is covered")
            assertTrue(vines.rect().contains(hidden.rect().center))

            player.press(hidden.rect().center)
            player.release()
            assertEquals(place, front.offset, "seed $seed")
            player.step(3_000)
            assertEquals(GameResult.Won, player.result)
            place
        }
        assertNotEquals(1, places.distinct().size, "the tiger hides somewhere else each time")
    }
}

package com.example.microware.game.model

import com.example.microware.community.blankBanner
import com.example.microware.community.defaultBanner
import com.example.microware.core.Model
import kotlinx.collections.immutable.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameModelTest {
    @Test
    fun publishedGamesRememberTheirServerId() {
        val published = Model.Game(id = 5, world = Model.World(emptyList()), logics = emptyList())

        assertEquals(5, published.fromModel().dbId)
    }

    @Test
    fun publishedGamesKeepTheirSettings() {
        val settings = GameSettings(deciseconds = 45, timeoutResult = GameResult.Won)
        val game = Game(World(), persistentListOf(), settings = settings)

        assertEquals(settings, game.toModel().fromModel().settings)
    }

    @Test
    fun publishedGamesKeepTheirBanner() {
        val game = Game(World(), persistentListOf(), banner = defaultBanner())

        assertEquals(defaultBanner(), game.toModel().fromModel().banner)
    }

    @Test
    fun blankBannersAreLeftOutWhenPublishing() {
        val published = Game(World(), persistentListOf()).toModel()

        assertNull(published.banner)
        assertEquals(blankBanner(), published.fromModel().banner)
    }
}

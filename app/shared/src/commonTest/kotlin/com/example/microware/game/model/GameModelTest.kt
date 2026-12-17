package com.example.microware.game.model

import com.example.microware.core.Model
import kotlin.test.Test
import kotlin.test.assertEquals

class GameModelTest {
    @Test
    fun publishedGamesRememberTheirServerId() {
        val published = Model.Game(id = 5, world = Model.World(emptyList()), logics = emptyList())

        assertEquals(5, published.fromModel().dbId)
    }
}

package com.example.microware.game.model

import kotlinx.serialization.Serializable

/** How many [deciseconds] a game lasts, and how it ends when they run out before it is won or lost. */
@Serializable
data class GameSettings(
    val deciseconds: Int = 30,
    val timeoutResult: GameResult = GameResult.Lost,
) {
    init {
        require(deciseconds in MinDeciseconds..MaxDeciseconds)
    }

    companion object {
        const val MinDeciseconds = 10
        const val MaxDeciseconds = 50
    }
}

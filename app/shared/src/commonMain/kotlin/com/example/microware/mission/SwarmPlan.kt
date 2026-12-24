package com.example.microware.mission

import androidx.compose.ui.geometry.Rect
import com.example.microware.game.model.Game
import com.example.microware.guide.Step

/**
 * More of the [original] to make by way of the library, one for each of the [areas]. They keep its
 * tags, so every rule about the original is about all of them.
 */
internal class SwarmPlan(
    private val original: ObjectPlan,
    private val areas: List<Rect>,
) : MissionPart {
    override fun addTo(game: Game) = areas.fold(game) { grown, area ->
        grown.copy(world = grown.world.addObject(original.sketch.centeredIn(area, original.tags)))
    }

    override fun nextStep(made: Game, game: Game): Step? {
        val swarm = made.world.objects.filter { original.tag in it.tags }
        val copies = swarm.size - 1
        return areas.getOrNull(copies)?.let { area -> made.nextCopy(swarm.first(), area) }
    }
}

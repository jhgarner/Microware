package com.example.microware.mission

import com.example.microware.game.model.Game
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.guide.Step

/** Tagging an [obj] that the mission starts with, so that the player knows where its [tag] came from. */
internal class TagPlan(private val obj: Obj, val tag: LogicTag) : MissionPart {
    override fun addTo(game: Game) = game.copy(world = game.world.updateObject(obj.toggleTag(tag)))

    override fun nextStep(made: Game, game: Game): Step? {
        val isTagged = made.world.objects.any { it.id == obj.id && tag in it.tags }
        return if (isTagged) null else Step(obj.tagWith(tag))
    }
}

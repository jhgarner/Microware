package com.example.microware.mission

import com.example.microware.community.Banner
import com.example.microware.game.model.Game
import com.example.microware.game.model.World
import com.example.microware.guide.Landmark
import com.example.microware.guide.Step
import com.example.microware.util.byId
import kotlinx.collections.immutable.toPersistentList

/** Something the player adds to a mission's game, or changes in it. */
internal sealed interface MissionPart {
    /**
     * What is left to do for this part of the [game], in which the player has [made] or changed this
     * much, or null once it is finished.
     */
    fun nextStep(made: Game, game: Game): Step?

    /** What can still be adjusted once this part is finished, until moving on from it. */
    val adjustable: Set<Landmark> get() = emptySet()

    /** [game] with this part finished just as planned. */
    fun addTo(game: Game): Game
}

/**
 * A lesson in finishing a game by adding [parts] to its [start], in order. Each step is worked out
 * from how far the game has come, so undone work is simply asked for again. The [banner] introduces
 * the game. [id] is what completion is saved under.
 *
 * To make a new mission, describe its parts like the ones in [Missions] and add it there.
 */
class Mission internal constructor(
    val id: String,
    banner: Banner,
    start: Game,
    internal val parts: List<MissionPart>,
) {
    val start: Game = start.copy(banner = banner)
    val example: Game = parts.fold(this.start) { game, part -> part.addTo(game) }

    fun nextStep(game: Game): Step {
        val made = game.without(start)
        val finished = parts.takeWhile { it.nextStep(made, game) == null }
        val step = parts.getOrNull(finished.size)?.nextStep(made, game) ?: PlayStep
        return step.copy(free = step.free + finished.lastOrNull()?.adjustable.orEmpty())
    }

    /** [game] with everything it started with back in place, in case a drag ended up moving it. */
    fun settled(game: Game): Game = game.copy(
        world = World(
            game.world.objects
                .map { obj -> start.world.objects.byId(obj.id)?.let { obj.copy(offset = it.offset) } ?: obj }
                .toPersistentList(),
        ),
    )
}

/** What is new here or no longer the same as in [other]. */
private fun Game.without(other: Game) = copy(
    world = world.copy(objects = world.objects.removeAll { it in other.world.objects }),
    logics = logics.removeAll { it in other.logics },
)

val Missions = listOf(SunMission, MoveToMission, ArrowMission, HideMission, SpaceMission)

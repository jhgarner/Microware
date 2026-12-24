package com.example.microware.mission

import androidx.compose.ui.geometry.Rect
import com.example.microware.game.model.Game
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.Step

/**
 * A copy of the [original] to make by way of the library. It is centered in [area], and its own
 * [tag] takes the place of the one it was kept with.
 */
internal class CopyPlan(
    private val original: ObjectPlan,
    val tag: LogicTag,
    private val area: Rect,
) : MissionPart {
    override fun addTo(game: Game) =
        game.copy(world = game.world.addObject(original.sketch.centeredIn(area, setOf(tag))))

    override fun nextStep(made: Game, game: Game): Step? {
        val originals = made.world.objects.filter { original.tag in it.tags }
        val copy = made.world.objects.find { tag in it.tags } ?: originals.getOrNull(1)
        return when {
            copy == null -> made.nextCopy(originals.first(), area)
            copy.center !in area -> Step(copy.dragTo(Landmark.DropArea), dropArea = area)
            tag !in copy.tags -> Step(copy.tagWith(tag))
            original.tag in copy.tags -> Step(copy.tagWith(original.tag))
            else -> null
        }
    }
}

/** Keeps [original] in the library, or takes it back out into the [area] once it is there. */
internal fun Game.nextCopy(original: Obj, area: Rect): Step {
    val kept = library.objects.firstOrNull() ?: return Step(original.dragTo(Landmark.OpenLibrary))
    return Step(
        route = listOf(
            Cue.Drag(Landmark.Item(kept.id), Landmark.DropArea),
            Cue.Tap(Landmark.CloseEditor),
            GoToWorld,
            Cue.Tap(Landmark.OpenLibrary),
        ),
        dropArea = area,
    )
}

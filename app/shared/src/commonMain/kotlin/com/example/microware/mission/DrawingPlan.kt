package com.example.microware.mission

import androidx.compose.ui.geometry.Rect
import com.example.microware.editor.sprite.goal.DrawingGoal
import com.example.microware.game.model.Game
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.Step

/**
 * An object to draw exactly like the [goal] and then tag with [tag] and center in [area].
 * It has to be the only object made in its mission.
 */
internal class DrawingPlan(
    private val goal: DrawingGoal,
    val tag: LogicTag,
    private val area: Rect,
) : MissionPart {
    override fun addTo(game: Game) = game.copy(
        world = game.world.addObject(goal.picture.centeredIn(area, setOf(tag))),
    )

    override fun nextStep(made: Game, game: Game): Step? {
        val obj = made.world.objects.firstOrNull()
        return when {
            obj?.sprite != goal.picture -> draw(obj)
            tag !in obj.tags -> Step(obj.tagWith(tag))
            obj.center !in area -> Step(obj.dragTo(Landmark.DropArea), dropArea = area)
            else -> null
        }
    }

    /** Makes one move after another in the editor, once the [started] drawing or a new one is open. */
    private fun draw(started: Obj?) = Step(
        route = DrawingMoves + GoToWorld + when (started) {
            null -> Cue.Tap(Landmark.OpenEditor)
            else -> Cue.Drag(Landmark.Item(started.id), Landmark.OpenEditor)
        },
        free = Workspace,
        drawing = goal,
    )
}

private val DrawingMoves = listOf(
    Cue.Pinch(Landmark.PinchArea(out = true), out = true),
    Cue.Pinch(Landmark.PinchArea(out = false), out = false),
    Cue.Trace(Landmark.DrawingCanvas(isBlank = true), Landmark.DrawingMove, Landmark.StrokeEnd),
    Cue.Trace(Landmark.DrawingCanvas(isBlank = false), Landmark.DrawingMove, Landmark.StrokeEnd),
    Cue.Drag(Landmark.DrawingMove, Landmark.StrokeEnd),
    Cue.Tap(Landmark.DrawingMove),
)

/** Everything but the tools, as each move needs a certain one. */
private val Workspace = setOf(
    Landmark.DrawingCanvas(isBlank = true),
    Landmark.DrawingCanvas(isBlank = false),
    Landmark.SelectionCanvas(isBlank = false),
    Landmark.ResizeCanvas,
    Landmark.DrawingOptions,
    Landmark.DrawingHistory,
)

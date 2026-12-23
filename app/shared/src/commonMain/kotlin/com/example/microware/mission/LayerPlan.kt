package com.example.microware.mission

import com.example.microware.editor.GameEditorPage
import com.example.microware.game.model.Game
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.Step
import com.example.microware.ui.components.GridPageDirection
import kotlinx.collections.immutable.toPersistentList

/** Moving the object with this [tag] behind [front], but not behind [back] if there is one. */
internal class LayerPlan(
    private val tag: LogicTag,
    private val front: Obj,
    private val back: Obj? = null,
) : MissionPart {
    override fun addTo(game: Game): Game {
        val moved = game.world.objects.first { tag in it.tags }
        val layers = game.world.objects.flatMap { obj ->
            when (obj.id) {
                moved.id -> emptyList()
                front.id -> listOf(moved, obj)
                else -> listOf(obj)
            }
        }
        return game.copy(world = game.world.copy(objects = layers.toPersistentList()))
    }

    override fun nextStep(made: Game, game: Game): Step? {
        val layers = game.world.objects.map { it.id }
        val moved = game.world.objects.first { tag in it.tags }
        val layer = layers.indexOf(moved.id)
        val isBehindFront = layer < layers.indexOf(front.id)
        val isBeforeBack = back == null || layer > layers.indexOf(back.id)
        return if (isBehindFront && isBeforeBack) null else move(moved, down = !isBehindFront)
    }

    /** Drags [moved] onto [front], holding it over a page button if that is on another page. */
    private fun move(moved: Obj, down: Boolean): Step {
        val card = Landmark.Item(moved.id)
        val towardsFront = if (down) GridPageDirection.Next else GridPageDirection.Previous
        return Step(
            listOf(
                Cue.Tap(Landmark.CloseEditor),
                Cue.Tap(Landmark.EditorTab(GameEditorPage.Objects)),
                Cue.Drag(card, Landmark.Item(front.id)),
                Cue.Drag(card, Landmark.PageButton(towardsFront), holds = true),
                Cue.Tap(Landmark.PageButton(GridPageDirection.Previous)),
                Cue.Tap(Landmark.PageButton(GridPageDirection.Next)),
            ),
        )
    }
}

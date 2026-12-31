package com.example.microware.editor.logic.debug

import com.example.microware.game.model.Action
import com.example.microware.game.model.Logic
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.runtime.ObjectState

/** The objects that can trigger a logic, and the ones that it can move. */
internal class Wiring(val inputs: List<ObjectState>, val outputs: List<ObjectState>)

/** How this logic is wired up to [objects], which it isn't at all while it can't be played. */
internal fun Logic.wiredTo(objects: List<ObjectState>): Wiring {
    val logic = playable() ?: return Wiring(emptyList(), emptyList())
    fun matching(filters: List<TagFilter>) = objects.filter { obj -> filters.any(obj::matches) }

    return Wiring(
        inputs = matching(trigger.filters),
        outputs = matching(logic.actions.mapNotNull { it.mover }.flatMap(trigger::filtersFor)),
    )
}

private val Action.mover: Selector?
    get() = when (this) {
        is Action.Move -> mover
        is Action.MoveTo -> mover
        is Action.MoveWithin -> mover
        Action.Win, Action.Lose -> null
    }

private val Trigger.filters: List<TagFilter>
    get() = when (this) {
        Trigger.Start -> emptyList()
        is Trigger.Press -> listOf(target)
        is Trigger.Release -> listOf(target)
        is Trigger.Contact -> listOf(firstTarget, secondTarget)
    }

/** Filters for every object that [selector] could stand for when this trigger fires. */
private fun Trigger.filtersFor(selector: Selector): List<TagFilter> = when (selector) {
    is TagFilter -> listOf(selector)
    Parameter.FirstTargets, Parameter.RandomFirstTarget -> filters.take(1)
    Parameter.SecondTarget -> filters.takeLast(1)
    Parameter.Tapped, Parameter.AllTargets, Parameter.RandomTarget -> filters
}

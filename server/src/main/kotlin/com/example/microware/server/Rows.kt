package com.example.microware.server

import com.example.microware.core.Model.Sprite
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.GameSettings
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.Selector
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import org.jetbrains.exposed.v1.core.Alias
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ResultRow

internal fun ResultRow.toSprite(table: Alias<Tables.Sprite>) = Sprite(
    width = this[table[Tables.Sprite.width]],
    height = this[table[Tables.Sprite.height]],
    pixels = this[table[Tables.Sprite.pixels]],
)

internal fun ResultRow.toSprite() = Sprite(
    width = this[Tables.Sprite.width],
    height = this[Tables.Sprite.height],
    pixels = this[Tables.Sprite.pixels],
)

internal fun ResultRow.toSettings() = GameSettings(
    deciseconds = this[Tables.Game.deciseconds],
    timeoutResult = this[Tables.Game.timeoutResult],
)

internal fun TagFilter.toColumn(): List<Int> = tags.map(LogicTag::tag)

private fun List<Int>.toTagFilter() = TagFilter(map(::LogicTag).toSet())

internal fun Selector.toColumn(): List<Int> = (this as? TagFilter)?.toColumn().orEmpty()

private fun ResultRow.selector(parameter: Column<Parameter?>, tags: Column<List<Int>>): Selector =
    this[parameter] ?: this[tags].toTagFilter()

internal fun ResultRow.toTrigger(): Trigger = when (this[Tables.Trigger.variant]) {
    0 -> Trigger.Start
    1 -> Trigger.Release(this[Tables.Trigger.tapTargetTags].toTagFilter())
    2 -> Trigger.Collision(
        firstTarget = this[Tables.Trigger.collisionFirstTargetTags].toTagFilter(),
        secondTarget = this[Tables.Trigger.collisionSecondTargetTags].toTagFilter(),
        firstTargetCount = this[Tables.Trigger.collisionFirstTargetCount],
    )
    3 -> Trigger.Press(this[Tables.Trigger.tapTargetTags].toTagFilter())
    4 -> Trigger.Separation(
        firstTarget = this[Tables.Trigger.collisionFirstTargetTags].toTagFilter(),
        secondTarget = this[Tables.Trigger.collisionSecondTargetTags].toTagFilter(),
        firstTargetCount = this[Tables.Trigger.collisionFirstTargetCount],
    )

    else -> error("Unknown trigger variant")
}

internal fun ResultRow.toAction(): Action = when (this[Tables.Action.variant]) {
    0 -> Action.Win
    1 -> Action.Lose
    2 -> Action.Move(
        mover = selector(Tables.Action.moveMoverParameter, Tables.Action.moveMoverTags),
        target = Direction.entries[this[Tables.Action.moveTarget]!!],
        speed = this[Tables.Action.moveSpeed]!!,
    )

    3 -> Action.MoveTo(
        mover = selector(Tables.Action.moveToMoverParameter, Tables.Action.moveToMoverTags),
        target = selector(Tables.Action.moveToTargetParameter, Tables.Action.moveToTargetTags),
        speed = this[Tables.Action.moveToSpeed],
    )

    4 -> Action.MoveWithin(
        mover = selector(Tables.Action.moveWithinMoverParameter, Tables.Action.moveWithinMoverTags),
        target = selector(Tables.Action.moveWithinTargetParameter, Tables.Action.moveWithinTargetTags),
        speed = this[Tables.Action.moveWithinSpeed],
    )

    else -> error("Unknown action variant")
}

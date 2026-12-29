package com.example.microware.editor.sprite.goal

import com.example.microware.editor.sprite.Cell
import com.example.microware.game.sprite.SpriteBounds
import kotlin.math.abs

/** How many cells away something still snaps into place, as fingers aren't precise when zoomed out. */
private const val SnapDistance = 3

private fun Int.isNear(goal: Int) = abs(this - goal) <= SnapDistance

private fun Int.snappedTo(goal: Int) = if (isNear(goal)) goal else this

internal fun Cell.isNear(goal: Cell) = row.isNear(goal.row) && col.isNear(goal.col)

/** Moves each edge that is already near the one of the [goal] onto it. */
internal fun SpriteBounds.snappedTo(goal: SpriteBounds) = SpriteBounds(
    left = left.snappedTo(goal.left),
    top = top.snappedTo(goal.top),
    right = right.snappedTo(goal.right),
    bottom = bottom.snappedTo(goal.bottom),
)

package com.example.microware.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset

/**
 * [center] as near the middle as it can sit while leaving [lead] at least [leadRoom] on the side
 * across from the toolbar: above it on a tall screen, or to its left on a wide one. [lead] fills
 * all the room before [center].
 */
@Composable
fun CenterAfterLead(
    leadRoom: DpSize,
    modifier: Modifier = Modifier,
    lead: @Composable () -> Unit,
    center: @Composable () -> Unit,
) {
    val axis = Axis.of(LocalToolbarSide.current)
    Layout(contents = listOf(lead, center), modifier = modifier) { (leads, centers), constraints ->
        val length = axis.length(constraints.maxWidth, constraints.maxHeight)
        val breadth = axis.breadth(constraints.maxWidth, constraints.maxHeight)
        val room = axis.length(leadRoom.width.roundToPx(), leadRoom.height.roundToPx())

        val centerPlaceable = centers.single().measure(axis.constraints(maxLength = length - room, maxBreadth = breadth))
        val centerLength = axis.length(centerPlaceable.width, centerPlaceable.height)
        val centerBreadth = axis.breadth(centerPlaceable.width, centerPlaceable.height)
        val centerStart = maxOf((length - centerLength) / 2, room)

        val leadPlaceable = leads.single().measure(axis.exactly(length = centerStart, breadth = breadth))

        layout(constraints.maxWidth, constraints.maxHeight) {
            leadPlaceable.place(0, 0)
            centerPlaceable.place(axis.offset(along = centerStart, across = (breadth - centerBreadth) / 2))
        }
    }
}

private enum class Axis {
    Vertical, Horizontal;

    fun length(width: Int, height: Int) = if (this == Vertical) height else width
    fun breadth(width: Int, height: Int) = if (this == Vertical) width else height

    fun offset(along: Int, across: Int) =
        if (this == Vertical) IntOffset(across, along) else IntOffset(along, across)

    fun constraints(maxLength: Int, maxBreadth: Int) =
        if (this == Vertical) Constraints(maxWidth = maxBreadth, maxHeight = maxLength)
        else Constraints(maxWidth = maxLength, maxHeight = maxBreadth)

    fun exactly(length: Int, breadth: Int) =
        if (this == Vertical) Constraints.fixed(width = breadth, height = length)
        else Constraints.fixed(width = length, height = breadth)

    companion object {
        fun of(side: ToolbarSide) = when (side) {
            ToolbarSide.Bottom -> Vertical
            ToolbarSide.Right -> Horizontal
        }
    }
}

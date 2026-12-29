package com.example.microware.editor.sprite.goal

import androidx.compose.ui.geometry.Offset
import com.example.microware.Palette
import com.example.microware.editor.sprite.Cell
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.game.sprite.SpriteBounds

/** The next thing to do in the sprite editor to get closer to a [DrawingGoal]. */
internal sealed interface DrawingMove {
    data class UseTool(val tool: SpriteEditorTool) : DrawingMove
    data class PickColor(val color: Palette) : DrawingMove
    data object Undo : DrawingMove
    data object ConfirmSize : DrawingMove
    data object Deselect : DrawingMove
    data object Copy : DrawingMove
    data class Flip(val direction: DrawingStep.Mirror) : DrawingMove

    /** Pinches the canvas to see more of it. */
    data object ZoomOut : DrawingMove

    /** Spreads two fingers over an [area] that is too small to draw in. */
    data class ZoomIn(val area: SpriteBounds) : DrawingMove

    data class Pour(val cell: Cell) : DrawingMove

    /** Drags over the canvas between two places, which are measured in cells. */
    sealed interface Drag : DrawingMove {
        val from: Offset
        val to: Offset
    }

    data class Trace(val first: Cell, val last: Cell) : Drag {
        override val from = first.center
        override val to = last.center
    }

    /**
     * Selects everything in the [area] from slightly outside its corners, which are hard to hit. The
     * selection ends at the sprite's edges anyway, and it does no harm for it to include blank pixels.
     */
    data class Select(val area: SpriteBounds) : Drag {
        override val from = Offset(area.left - SelectionSlack, area.top - SelectionSlack)
        override val to = Offset(area.right + SelectionSlack, area.bottom + SelectionSlack)
    }

    /** Moves the [selected] pixels until their top left is at the [destination]. */
    data class Carry(val selected: SpriteBounds, val destination: Cell) : Drag {
        override val from = Offset((selected.left + selected.right) / 2f, (selected.top + selected.bottom) / 2f)
        override val to = from + Offset(
            x = (destination.col - selected.left).toFloat(),
            y = (destination.row - selected.top).toFloat(),
        )
    }

    /** Pulls a corner of the sprite's bounds towards the [goal]. */
    data class Stretch(
        override val from: Offset,
        override val to: Offset,
        val goal: SpriteBounds,
    ) : Drag
}

/** How many cells outside of an area to begin and end selecting it. */
private const val SelectionSlack = 2.5f

internal val Cell.center: Offset get() = Offset(col + .5f, row + .5f)

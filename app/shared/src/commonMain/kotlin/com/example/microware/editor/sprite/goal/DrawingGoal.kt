package com.example.microware.editor.sprite.goal

import com.example.microware.Palette
import com.example.microware.editor.sprite.Cell
import com.example.microware.editor.sprite.MutableSpriteDraft
import com.example.microware.editor.sprite.selection.FloatingSelection
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.SpriteBounds

/** A picture to draw exactly: first [traced] by hand, then completed by following the [steps]. */
class DrawingGoal(traced: Sprite, val steps: List<DrawingStep>) {
    /** What the picture looks like once it is traced, and then after each of the steps. */
    val stages: List<Sprite> = steps.runningFold(traced) { picture, step -> step.applyTo(picture) }

    val picture: Sprite get() = stages.last()
}

sealed interface DrawingStep {
    fun applyTo(picture: Sprite): Sprite

    /** Copies everything drawn so far, flipped over to the other side. */
    enum class Mirror : DrawingStep {
        Across {
            override fun flip(selection: FloatingSelection) = selection.flippedHorizontally()
        },
        Down {
            override fun flip(selection: FloatingSelection) = selection.flippedVertically()
        };

        internal abstract fun flip(selection: FloatingSelection): FloatingSelection

        override fun applyTo(picture: Sprite): Sprite {
            val everything = checkNotNull(FloatingSelection.lift(picture, SpriteBounds.original(picture)))
            return flip(everything.copied()).composite()
        }
    }

    /** Pours [color] into the area around [cell]. */
    data class Fill(val cell: Cell, val color: Palette) : DrawingStep {
        override fun applyTo(picture: Sprite): Sprite =
            MutableSpriteDraft(picture).apply { fill(cell.row, cell.col, color) }.toSprite()
    }
}

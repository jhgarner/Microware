package com.example.microware.editor.sprite.goal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.sprite.Cell
import com.example.microware.editor.sprite.MutableSpriteDraft
import com.example.microware.editor.sprite.SpriteGeometry
import com.example.microware.editor.sprite.spriteGeometry
import com.example.microware.game.sprite.Sprite

/** Outlines everything in the [draft] that doesn't belong in the [target], even while it is being drawn. */
@Composable
internal fun MistakesCanvas(draft: MutableSpriteDraft, target: Sprite, pan: Offset, zoom: Float) =
    Canvas(Modifier.fillMaxSize().clipToBounds()) {
        val frame = draft.frame
        if (frame.width != target.width || frame.height != target.height) return@Canvas

        val mistakes = target.cells().filterTo(mutableSetOf()) { (row, col) ->
            draft.get(row, col).let { it != Palette.Clear && it != target[row, col] }
        }
        drawOutline(mistakes, spriteGeometry(size, target, pan, zoom))
    }

/** A line around each group of [cells], with a lighter one behind it to stand out from any color. */
private fun DrawScope.drawOutline(cells: Set<Cell>, geometry: SpriteGeometry) {
    val outline = Path().apply {
        fun edge(from: Offset, to: Offset) {
            moveTo(from.x, from.y)
            lineTo(to.x, to.y)
        }
        for ((row, col) in cells) {
            val topLeft = geometry.position(col, row)
            val topRight = geometry.position(col + 1, row)
            val bottomLeft = geometry.position(col, row + 1)
            val bottomRight = geometry.position(col + 1, row + 1)
            if (Cell(row - 1, col) !in cells) edge(topLeft, topRight)
            if (Cell(row + 1, col) !in cells) edge(bottomLeft, bottomRight)
            if (Cell(row, col - 1) !in cells) edge(topLeft, bottomLeft)
            if (Cell(row, col + 1) !in cells) edge(topRight, bottomRight)
        }
    }
    drawPath(outline, Palette.OffWhite.color, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
    drawPath(outline, Palette.Red.color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
}

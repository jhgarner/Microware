package com.example.microware.editor.logic.circuit

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

internal val CircuitOutline = 2.dp

private val EtchingTile = 96.dp
private val EtchingColor = Palette.Black.color.copy(alpha = .14f)

/** Traces that repeat across the board, as corners in fractions of a tile. */
private val Etchings = listOf(
    listOf(Offset(.1f, .15f), Offset(.4f, .15f), Offset(.6f, .35f), Offset(.6f, .6f)),
    listOf(Offset(.1f, .35f), Offset(.3f, .35f), Offset(.4f, .45f), Offset(.4f, .85f)),
    listOf(Offset(.8f, .1f), Offset(.8f, .7f), Offset(.65f, .85f)),
)

/** A bare circuit board with faint traces etched into it. */
internal fun Modifier.circuitBoard(): Modifier = drawBehind {
    val tile = EtchingTile.toPx()

    drawRect(Palette.Forest.color)
    clipRect {
        for (column in 0..(size.width / tile).toInt()) {
            for (row in 0..(size.height / tile).toInt()) {
                translate(column * tile, row * tile) {
                    for (etching in Etchings) drawEtching(etching.map { it * tile })
                }
            }
        }
    }
}

private fun DrawScope.drawEtching(corners: List<Offset>) {
    val holeRadius = 3.dp.toPx()
    val trace = trace(corners)
    drawPath(trace, EtchingColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Butt, join = StrokeJoin.Round))
    for (end in listOf(corners.first(), corners.last())) drawCircle(EtchingColor, holeRadius, end)
}

internal fun trace(corners: List<Offset>): Path = Path().apply {
    moveTo(corners.first().x, corners.first().y)
    for (corner in corners.drop(1)) lineTo(corner.x, corner.y)
}

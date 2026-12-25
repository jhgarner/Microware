package com.example.microware.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.microware.util.toPx

internal fun DrawScope.drawDimensionIcon(dimension: IntegerSliderDimension, color: Color) = when (dimension) {
    IntegerSliderDimension.BrushSize -> drawCircle(color, radius = size.minDimension * .3f)
    IntegerSliderDimension.Width, IntegerSliderDimension.X ->
        drawDoubleArrow(color) { along, across -> Offset(along, across) }
    IntegerSliderDimension.Height, IntegerSliderDimension.Y ->
        drawDoubleArrow(color) { along, across -> Offset(across, along) }
    IntegerSliderDimension.Speed -> drawSpeedingArrow(color)
}

/** An arrow pointing both ways in the direction that [at] lays it out. */
private fun DrawScope.drawDoubleArrow(color: Color, at: (along: Float, across: Float) -> Offset) {
    val length = size.minDimension
    val center = length / 2f
    val start = length * .2f
    val end = length - start
    val head = length * .18f

    drawStroke(color, at(start, center), at(end, center))
    for (side in listOf(-head, head)) {
        drawStroke(color, at(start, center), at(start + head, center + side))
        drawStroke(color, at(end, center), at(end - head, center + side))
    }
}

private fun DrawScope.drawSpeedingArrow(color: Color) {
    fun at(x: Float, y: Float) = Offset(size.width * x, size.height * y)

    drawStroke(color, at(.15f, .3f), at(.38f, .3f))
    drawStroke(color, at(.15f, .7f), at(.28f, .7f))
    drawStroke(color, at(.3f, .5f), at(.85f, .5f))
    drawStroke(color, at(.67f, .32f), at(.85f, .5f))
    drawStroke(color, at(.67f, .68f), at(.85f, .5f))
}

private fun DrawScope.drawStroke(color: Color, start: Offset, end: Offset) =
    drawLine(color, start, end, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)

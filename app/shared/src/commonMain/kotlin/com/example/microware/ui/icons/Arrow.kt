package com.example.microware.ui.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.atan2

private const val HeadAngle = 45f
private const val HeadLength = .16f
private const val ArrowWidth = .075f

/** An arrow from [start] to [end], both given as fractions of the icon's size. */
internal fun DrawScope.drawArrow(start: Offset, end: Offset) {
    val tip = fromPercents(end)
    val tail = fromPercents(start)
    val direction = (tail - tip).let { atan2(it.y, it.x) } * 180f / PI.toFloat()

    fun drawShaft(length: Float, degrees: Float) = rotate(degrees, pivot = tip) {
        drawLine(
            color = Color.Black,
            start = tip,
            end = tip + Offset(length, 0f),
            strokeWidth = size.minDimension * ArrowWidth,
            cap = StrokeCap.Round,
        )
    }

    drawShaft((tail - tip).getDistance(), direction)
    drawShaft(size.minDimension * HeadLength, direction - HeadAngle)
    drawShaft(size.minDimension * HeadLength, direction + HeadAngle)
}

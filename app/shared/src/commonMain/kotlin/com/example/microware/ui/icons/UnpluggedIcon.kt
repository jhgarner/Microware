package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import kotlin.math.PI
import kotlin.math.sin

/** A plug and its socket that reach for each other but never connect. */
fun DrawScope.drawUnplugged(t: Float) {
    val unit = size.height
    val reach = sin(t * PI).toFloat() * .08f * unit
    val body = Size(.4f * unit, .5f * unit)
    val corner = CornerRadius(.1f * unit)

    val socketEdge = center.x - .3f * unit + reach
    drawLine(Palette.Navy.color, Offset(0f, center.y), Offset(socketEdge - body.width, center.y), .1f * unit)
    drawRoundRect(Palette.Navy.color, Offset(socketEdge - body.width, center.y - body.height / 2), body, corner)

    val plugEdge = center.x + .3f * unit - reach
    drawLine(Palette.Maroon.color, Offset(plugEdge + body.width, center.y), Offset(size.width, center.y), .1f * unit)
    drawRoundRect(Palette.Maroon.color, Offset(plugEdge, center.y - body.height / 2), body, corner)
    for (side in listOf(-1, 1)) {
        val prong = Offset(plugEdge, center.y + side * .12f * unit)
        drawLine(Palette.DarkGray.color, prong, prong - Offset(.2f * unit, 0f), .07f * unit, StrokeCap.Round)
    }
}

@Preview
@Composable
fun UnpluggedIconPreview() = Animated(size = DpSize(160.dp, 80.dp)) { drawUnplugged(0f) }

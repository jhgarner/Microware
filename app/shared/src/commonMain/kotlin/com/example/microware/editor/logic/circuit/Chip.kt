package com.example.microware.editor.logic.circuit

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

internal val TriggerCasing = Palette.Maroon
internal val ActionCasing = Palette.Navy

private val PinLength = 5.dp
private val PinWidth = 5.dp
private val PinSpacing = 12.dp
private val CasingRim = 6.dp
private val NotchRadius = 4.dp
private val CasingCorner = 4.dp

/** The way signals pass through a chip, whose pins are on the sides they enter and leave from. */
internal enum class Flow { Across, Down }

/** A microchip with its contents on the label. One of its pins is always centered, ready for a wire. */
internal fun Modifier.chip(casing: Palette, flow: Flow): Modifier =
    pins(flow)
        .padding(pinRoom(flow))
        .drawBehind {
            drawPlate(casing.color, size.toRect(), CasingCorner.toPx())
            drawNotch(flow)
            drawPlate(Palette.OffWhite.color, size.toRect().deflate(CasingRim.toPx()), CasingCorner.toPx() / 2)
        }
        .padding(CasingRim)

/** The markings on a board where a chip is yet to be soldered on. */
internal fun Modifier.chipFootprint(flow: Flow): Modifier =
    pins(flow, Palette.Orange)
        .padding(pinRoom(flow))
        .drawBehind { drawPlate(Palette.Forest.color, size.toRect(), CasingCorner.toPx(), Palette.OffWhite.color) }

/** Metal pins that run underneath whatever is drawn on top, sticking out on both sides of it. */
internal fun Modifier.pins(flow: Flow, metal: Palette = Palette.LightGray): Modifier = drawBehind {
    val side = if (flow == Flow.Down) size.width else size.height
    val pinWidth = PinWidth.toPx()
    val spacing = PinSpacing.toPx()
    val pinsBesideCenter = ((side / 2 - pinWidth) / spacing).toInt()

    for (index in -pinsBesideCenter..pinsBesideCenter) {
        val start = side / 2 + index * spacing - pinWidth / 2
        val pin = when (flow) {
            Flow.Down -> Rect(Offset(start, 0f), Size(pinWidth, size.height))
            Flow.Across -> Rect(Offset(0f, start), Size(size.width, pinWidth))
        }
        drawPlate(metal.color, pin)
    }
}

/** The dent in the casing that shows which way around a chip goes, on a side without pins. */
private fun DrawScope.drawNotch(flow: Flow) = clipRect {
    val middle = if (flow == Flow.Down) Offset(0f, center.y) else Offset(center.x, 0f)
    drawCircle(Palette.LightGray.color, NotchRadius.toPx(), middle)
    drawCircle(Palette.Black.color, NotchRadius.toPx(), middle, style = Stroke(CircuitOutline.toPx()))
}

private fun pinRoom(flow: Flow) = when (flow) {
    Flow.Across -> PaddingValues(horizontal = PinLength)
    Flow.Down -> PaddingValues(vertical = PinLength)
}

private fun DrawScope.drawPlate(
    color: Color,
    bounds: Rect,
    cornerRadius: Float = 0f,
    outline: Color = Palette.Black.color,
) {
    val corner = CornerRadius(cornerRadius)
    drawRoundRect(color, bounds.topLeft, bounds.size, corner)
    drawRoundRect(outline, bounds.topLeft, bounds.size, corner, style = Stroke(CircuitOutline.toPx()))
}

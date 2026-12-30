package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

private val PinCenters = listOf(.32f, .5f, .68f)
private const val PinReach = .42f
private const val PinHalfWidth = .045f

/** A microchip with pins on every side. */
internal fun DrawScope.drawLogicIcon() {
    for (pin in PinCenters) {
        drawPart(Palette.LightGray, Rect(pin - PinHalfWidth, .5f - PinReach, pin + PinHalfWidth, .5f + PinReach))
        drawPart(Palette.LightGray, Rect(.5f - PinReach, pin - PinHalfWidth, .5f + PinReach, pin + PinHalfWidth))
    }
    drawPart(Palette.Forest, Rect(center = Offset(.5f, .5f), radius = .29f), corner = .05f)
    drawPart(Palette.Yellow, Rect(center = Offset(.5f, .5f), radius = .12f))
}

/** An outlined part covering [bounds], which are fractions of the icon's size. */
private fun DrawScope.drawPart(color: Palette, bounds: Rect, corner: Float = 0f) {
    val part = fromPercents(bounds)
    val rounding = CornerRadius(corner * size.minDimension)
    drawRoundRect(color.color, part.topLeft, part.size, rounding)
    drawRoundRect(Palette.Black.color, part.topLeft, part.size, rounding, style = Stroke(2.dp.toPx()))
}

@Preview
@Composable
fun LogicIconPreview() = Icon { drawLogicIcon() }

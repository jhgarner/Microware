package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private const val TipY = .04f
private const val NeckY = .3f
private const val BaseY = .86f

/** How far each layer of the onion bulges from its middle, from the outside in. */
private val LayerBulges = listOf(.54f, .22f)

internal fun DrawScope.drawOnionIcon(color: Color) {
    val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    for (bulge in LayerBulges) {
        drawPath(onionLayer(bulge), color, style = stroke)
    }
    for (x in listOf(.42f, .58f)) {
        drawLine(
            color = color,
            start = fromPercents(Offset(x, BaseY)),
            end = fromPercents(Offset(x, .97f)),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

/** A bulb that narrows through its neck to a pointed tip. */
private fun DrawScope.onionLayer(bulge: Float) = Path().apply {
    val middle = size.width / 2
    val tip = size.height * TipY
    val neck = size.height * NeckY
    val base = size.height * BaseY
    fun side(direction: Int) {
        val belly = middle + direction * size.width * bulge
        moveTo(middle, tip)
        cubicTo(middle, neck, belly, neck, belly - direction * size.width * bulge * .2f, size.height * .6f)
        quadraticTo(belly - direction * size.width * bulge * .25f, base, middle, base)
    }
    side(-1)
    side(1)
}

@Preview
@Composable
fun OnionIconPreview() = Icon { drawOnionIcon(Color.Black) }

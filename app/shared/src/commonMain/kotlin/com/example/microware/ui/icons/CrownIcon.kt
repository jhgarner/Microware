package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import com.example.microware.Palette
import kotlin.math.PI
import kotlin.math.sin

private val crownOutline = listOf(
    Offset(.18f, .74f),
    Offset(.12f, .34f),
    Offset(.34f, .52f),
    Offset(.5f, .24f),
    Offset(.66f, .52f),
    Offset(.88f, .34f),
    Offset(.82f, .74f),
)

private val gems = listOf(
    Offset(.12f, .34f) to Palette.Red,
    Offset(.5f, .24f) to Palette.Cyan,
    Offset(.88f, .34f) to Palette.Green,
)

/** A crown whose gems twinkle one after another as [t] goes from 0 to 1. */
internal fun DrawScope.drawCrownIcon(t: Float = 0f) {
    val strokeWidth = size.minDimension * .05f
    val crown = Path().apply {
        val points = crownOutline.map { fromPercents(it) }
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(crown, Palette.Yellow.color)
    drawLine(
        Palette.Orange.color,
        fromPercents(Offset(.19f, .64f)),
        fromPercents(Offset(.81f, .64f)),
        strokeWidth = strokeWidth * 1.5f,
    )
    drawPath(crown, Palette.Navy.color, style = Stroke(strokeWidth, join = StrokeJoin.Round))
    gems.forEachIndexed { index, (center, color) ->
        val twinkle = sin((t - index / 3f) * 2f * PI.toFloat()).coerceAtLeast(0f)
        val radius = strokeWidth * (1.4f + twinkle * .6f)
        drawCircle(color.color, radius, fromPercents(center))
        drawCircle(Palette.Navy.color, radius, fromPercents(center), style = Stroke(strokeWidth * .6f))
    }
}

@Preview
@Composable
private fun CrownIconPreview() = Icon { drawCrownIcon() }

@Preview
@Composable
private fun CrownIconAnimationPreview() = Animated { drawCrownIcon(it) }

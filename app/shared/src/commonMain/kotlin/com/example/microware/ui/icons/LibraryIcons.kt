package com.example.microware.ui.icons

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

fun DrawScope.drawPadlock(open: Boolean) {
    val stroke = 2.dp.toPx()
    val lift = if (open) .16f else 0f
    val shackle = Path().apply {
        moveTo(fromPercents(Offset(.32f, .41f - lift)))
        lineTo(fromPercents(Offset(.32f, .3f - lift)))
        arcTo(
            rect = fromPercents(Rect(.32f, .12f - lift, .68f, .48f - lift)),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false,
        )
        lineTo(fromPercents(Offset(.68f, .48f)))
    }
    drawPath(shackle, Palette.DarkGray.color, style = Stroke(stroke * 1.5f, cap = StrokeCap.Round))

    val radius = CornerRadius(.08f * size.minDimension)
    val bodyTopLeft = fromPercents(Offset(.18f, .46f))
    val bodySize = fromPercents(Size(.64f, .46f))
    drawRoundRect(Palette.Yellow.color, bodyTopLeft, bodySize, radius)
    drawRoundRect(Palette.Black.color, bodyTopLeft, bodySize, radius, style = Stroke(stroke))
    drawCircle(Palette.Black.color, radius = .06f * size.minDimension, center = fromPercents(Offset(.5f, .64f)))
    drawLine(
        Palette.Black.color,
        start = fromPercents(Offset(.5f, .64f)),
        end = fromPercents(Offset(.5f, .78f)),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
}

/** Saved with this game. */
fun DrawScope.drawCartridge() {
    val stroke = 2.dp.toPx()
    val body = Path().apply {
        moveTo(fromPercents(Offset(.2f, .1f)))
        lineTo(fromPercents(Offset(.66f, .1f)))
        lineTo(fromPercents(Offset(.8f, .24f)))
        lineTo(fromPercents(Offset(.8f, .9f)))
        lineTo(fromPercents(Offset(.2f, .9f)))
        close()
    }
    drawPath(body, Palette.Red.color)
    drawPath(body, Palette.Black.color, style = Stroke(stroke))

    val labelTopLeft = fromPercents(Offset(.3f, .22f))
    val labelSize = fromPercents(Size(.4f, .34f))
    drawRect(Palette.OffWhite.color, labelTopLeft, labelSize)
    drawRect(Palette.Black.color, labelTopLeft, labelSize, style = Stroke(stroke))

    listOf(.36f, .5f, .64f).forEach { x ->
        drawLine(
            Palette.Black.color,
            start = fromPercents(Offset(x, .7f)),
            end = fromPercents(Offset(x, .82f)),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/** Saved for every game. */
fun DrawScope.drawGlobe() {
    val stroke = 2.dp.toPx()
    val radius = .4f * size.minDimension
    val globe = Path().apply { addOval(Rect(center, radius)) }
    drawPath(globe, Palette.Cyan.color)
    clipPath(globe) {
        drawOval(
            Palette.Green.color,
            topLeft = fromPercents(Offset(.16f, .22f)),
            size = fromPercents(Size(.34f, .26f)),
        )
        drawOval(
            Palette.Green.color,
            topLeft = fromPercents(Offset(.5f, .52f)),
            size = fromPercents(Size(.36f, .3f)),
        )
    }
    drawOval(
        Palette.Black.color,
        topLeft = Offset(center.x - radius * .45f, center.y - radius),
        size = Size(radius * .9f, radius * 2),
        style = Stroke(stroke),
    )
    drawLine(
        Palette.Black.color,
        start = Offset(center.x - radius, center.y),
        end = Offset(center.x + radius, center.y),
        strokeWidth = stroke,
    )
    drawPath(globe, Palette.Black.color, style = Stroke(stroke))
}

private fun Path.moveTo(point: Offset) = moveTo(point.x, point.y)

private fun Path.lineTo(point: Offset) = lineTo(point.x, point.y)

@Preview
@Composable
fun LibraryIconsPreview() = Row {
    Icon { drawPadlock(open = false) }
    Icon { drawPadlock(open = true) }
    Icon { drawCartridge() }
    Icon { drawGlobe() }
}

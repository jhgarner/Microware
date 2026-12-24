package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

private const val PencilLeft = .34f
private const val PencilRight = .66f
private const val PencilTop = -.1f
private const val EraserBottom = .1f
private const val BodyBottom = .74f
private const val LeadTop = .94f
private const val PencilTip = 1.12f

/** A pencil drawn upright, then tilted so that it writes in the bottom left corner. */
internal fun DrawScope.drawPencilIcon() = rotate(45f) {
    val eraser = fromPercents(Rect(PencilLeft, PencilTop, PencilRight, EraserBottom))
    val body = fromPercents(Rect(PencilLeft, EraserBottom, PencilRight, BodyBottom))
    val sharpened = pencilPoint(top = BodyBottom, halfWidth = (PencilRight - PencilLeft) / 2)
    val lead = pencilPoint(top = LeadTop, halfWidth = .075f)
    val outline = Stroke(2.dp.toPx(), join = StrokeJoin.Round)

    drawRect(Palette.Pink.color, eraser.topLeft, eraser.size)
    drawRect(Palette.Yellow.color, body.topLeft, body.size)
    drawPath(sharpened, Palette.Tan.color)
    drawPath(lead, Palette.Navy.color)

    drawRect(Palette.Navy.color, eraser.topLeft, eraser.size, style = outline)
    drawRect(Palette.Navy.color, body.topLeft, body.size, style = outline)
    drawPath(sharpened, Palette.Navy.color, style = outline)
}

private fun DrawScope.pencilPoint(top: Float, halfWidth: Float): Path {
    val left = fromPercents(Offset(.5f - halfWidth, top))
    val right = fromPercents(Offset(.5f + halfWidth, top))
    val tip = fromPercents(Offset(.5f, PencilTip))
    return Path().apply {
        moveTo(left.x, left.y)
        lineTo(right.x, right.y)
        lineTo(tip.x, tip.y)
        close()
    }
}

@Preview
@Composable
fun PencilIconPreview() = Icon { drawPencilIcon() }

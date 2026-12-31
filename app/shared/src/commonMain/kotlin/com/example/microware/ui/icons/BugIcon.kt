package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

private val LegHeights = listOf(.42f, .6f, .78f)
private val WingSpots = listOf(Offset(.36f, .5f), Offset(.39f, .72f))

/** A ladybug seen from above. */
internal fun DrawScope.drawBugIcon() {
    val stroke = 2.dp.toPx()
    fun line(from: Offset, to: Offset) =
        drawLine(Color.Black, fromPercents(from), fromPercents(to), stroke, StrokeCap.Round)

    fun mirrored(draw: (mirror: (Offset) -> Offset) -> Unit) {
        draw { it }
        draw { Offset(1f - it.x, it.y) }
    }

    mirrored { mirror ->
        for (height in LegHeights) line(mirror(Offset(.3f, height)), mirror(Offset(.08f, height + (height - .6f) * .5f)))
        line(mirror(Offset(.44f, .2f)), mirror(Offset(.3f, .05f)))
    }
    drawCircle(Color.Black, size.minDimension * .17f, fromPercents(Offset(.5f, .27f)))

    val body = fromPercents(Rect(.22f, .28f, .78f, .94f))
    drawOval(Palette.Red.color, body.topLeft, body.size)
    drawOval(Color.Black, body.topLeft, body.size, style = Stroke(stroke))
    line(Offset(.5f, .28f), Offset(.5f, .94f))
    mirrored { mirror ->
        for (spot in WingSpots) drawCircle(Color.Black, size.minDimension * .06f, fromPercents(mirror(spot)))
    }
}

@Preview
@Composable
fun BugIconPreview() = Icon { drawBugIcon() }

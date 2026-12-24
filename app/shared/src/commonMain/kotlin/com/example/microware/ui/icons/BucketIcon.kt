package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

private val Rim = Rect(left = .1f, top = .16f, right = .82f, bottom = .42f)
private val Handle = Rect(left = .16f, top = -.1f, right = .76f, bottom = .58f)

/** A bucket tipped to the right, with paint running over its rim. */
internal fun DrawScope.drawBucketIcon() {
    rotate(35f) { drawBucket() }
    drawLine(
        color = Palette.Red.color,
        start = fromPercents(Offset(.84f, .5f)),
        end = fromPercents(Offset(.84f, .92f)),
        strokeWidth = size.width * .16f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawBucket() {
    val outline = Stroke(2.dp.toPx(), join = StrokeJoin.Round)
    val rim = fromPercents(Rim)
    val handle = fromPercents(Handle)
    val pail = Path().apply {
        moveTo(rim.left, rim.center.y)
        lineTo(size.width * .2f, size.height * .9f)
        lineTo(size.width * .72f, size.height * .9f)
        lineTo(rim.right, rim.center.y)
        close()
    }

    drawArc(
        color = Palette.Navy.color,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = handle.topLeft,
        size = handle.size,
        style = outline,
    )
    drawPath(pail, Palette.LightGray.color)
    drawPath(pail, Palette.Navy.color, style = outline)
    drawOval(Palette.Red.color, rim.topLeft, rim.size)
    drawOval(Palette.Navy.color, rim.topLeft, rim.size, style = outline)
}

@Preview
@Composable
fun BucketIconPreview() = Icon { drawBucketIcon() }

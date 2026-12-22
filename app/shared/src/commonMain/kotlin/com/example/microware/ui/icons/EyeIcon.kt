package com.example.microware.ui.icons

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import kotlin.math.abs

private const val CornerInset = .1f
private const val LidBulge = .4f
private const val LashLength = .14f
private val LashPositions = listOf(.25f, .5f, .75f)

/** An eye that is wide open, lashes up, at [openness] 1 and shut, lashes down, at 0. */
internal fun DrawScope.drawEyeIcon(openness: Float, outline: Color = Color.Black) {
    val left = Offset(size.width * CornerInset, size.height / 2)
    val right = Offset(size.width * (1 - CornerInset), size.height / 2)
    val lowerControl = Offset(size.width / 2, size.height * (.5f + LidBulge))
    val upperControl = Offset(size.width / 2, size.height * (.5f + LidBulge - 2 * LidBulge * openness))
    val stroke = 2.dp.toPx()

    val eye = Path().apply {
        moveTo(left.x, left.y)
        quadraticTo(upperControl.x, upperControl.y, right.x, right.y)
        quadraticTo(lowerControl.x, lowerControl.y, left.x, left.y)
        close()
    }

    clipPath(eye) {
        val center = Offset(size.width / 2, size.height / 2)
        drawCircle(Palette.Cyan.color, size.minDimension * .2f, center)
        drawCircle(Color.Black, size.minDimension * .09f, center)
    }
    drawPath(eye, outline, style = Stroke(stroke))

    val lashDirection = 1 - 2 * openness
    for (t in LashPositions) {
        val root = quadraticPoint(left, upperControl, right, t)
        val lean = (t - .5f) * size.width * LashLength
        val tip = root + Offset(lean, lashDirection * size.height * LashLength * (1 - abs(t - .5f)))
        drawLine(outline, root, tip, stroke, StrokeCap.Round)
    }
}

private fun quadraticPoint(start: Offset, control: Offset, end: Offset, t: Float): Offset =
    start * ((1 - t) * (1 - t)) + control * (2 * (1 - t) * t) + end * (t * t)

@Preview
@Composable
fun EyeIconPreview() = Row {
    Icon { drawEyeIcon(1f) }
    Icon { drawEyeIcon(.75f) }
    Icon { drawEyeIcon(.5f) }
    Icon { drawEyeIcon(.25f) }
    Icon { drawEyeIcon(0f) }
}

@Preview
@Composable
fun BlinkingEyeIconPreview() = Animated(duration = 2000) { drawEyeIcon(abs(1 - 2 * it)) }

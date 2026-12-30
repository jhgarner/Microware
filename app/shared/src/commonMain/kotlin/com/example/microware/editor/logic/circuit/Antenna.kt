package com.example.microware.editor.logic.circuit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

private val MastWidth = 3.dp
private val TipRadius = 5.dp
private val WaveSpacing = 9.dp
private val WaveWidth = 3.dp
private const val WaveCount = 3
private const val WaveSweep = 80f

/** An antenna standing on the middle pin of the chip below it, with waves closing in on its tip. */
@Composable
internal fun Antenna(modifier: Modifier = Modifier) {
    val clock by rememberClock()
    Canvas(modifier.size(width = 64.dp, height = 30.dp)) {
        val tip = Offset(center.x, size.height * .4f)
        drawMast(trace(listOf(Offset(center.x, size.height), tip)))
        drawWaves(tip, clock)
        drawTip(tip)
    }
}

/** An antenna that bends up from the middle pin of the chip to its right. */
@Composable
internal fun SideAntenna(modifier: Modifier = Modifier) =
    Canvas(modifier.width(12.dp).height(44.dp)) {
        val tip = Offset(center.x, TipRadius.toPx() + CircuitOutline.toPx())
        drawMast(trace(listOf(Offset(size.width, center.y), center, tip)))
        drawTip(tip)
    }

private fun DrawScope.drawMast(mast: Path) {
    fun stroke(width: Float) = Stroke(width, cap = StrokeCap.Butt, join = StrokeJoin.Round)
    drawPath(mast, Palette.Black.color, style = stroke((MastWidth + CircuitOutline * 2).toPx()))
    drawPath(mast, Palette.LightGray.color, style = stroke(MastWidth.toPx()))
}

private fun DrawScope.drawTip(center: Offset) {
    drawCircle(Palette.Red.color, TipRadius.toPx(), center)
    drawCircle(Palette.Black.color, TipRadius.toPx(), center, style = Stroke(CircuitOutline.toPx()))
}

/** Waves on both sides of [tip] that start out thin and end up behind it as [clock] goes from 0 to 1. */
private fun DrawScope.drawWaves(tip: Offset, clock: Float) {
    for (wave in 1..WaveCount) {
        val distance = wave - clock
        val radius = distance * WaveSpacing.toPx()
        val width = WaveWidth.toPx() * (WaveCount - distance).coerceAtMost(1f)
        for (side in listOf(0f, 180f)) {
            drawArc(
                color = Palette.Yellow.color,
                startAngle = side - WaveSweep / 2,
                sweepAngle = WaveSweep,
                useCenter = false,
                topLeft = tip - Offset(radius, radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
    }
}

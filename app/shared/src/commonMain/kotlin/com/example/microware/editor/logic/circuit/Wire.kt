package com.example.microware.editor.logic.circuit

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.microware.Palette

internal const val SignalMillis = 900
private val WireWidth = 5.dp
private val SignalLength = 6.dp

/** The distance between two signals, which carry on into the next wire if this is how long a wire is. */
internal val SignalSpacing = 24.dp

/** Runs from 0 to 1 over and over, keeping every signal in step. */
@Composable
internal fun rememberClock(): State<Float> = produceState(0f) {
    while (true) {
        withInfiniteAnimationFrameMillis { value = it % SignalMillis / SignalMillis.toFloat() }
    }
}

/** A wire that carries signals down into whatever is below it. */
@Composable
internal fun Wire(modifier: Modifier = Modifier) {
    val clock by rememberClock()
    Canvas(modifier.fillMaxWidth().height(SignalSpacing)) {
        val wire = trace(listOf(Offset(center.x, 0f), Offset(center.x, size.height)))
        drawWire(wire)
        drawSignals(wire, clock)
    }
}

/** A wire running behind everything in a row, from the first chip to the last. */
internal fun Modifier.wiredTogether(): Modifier = drawBehind {
    drawWire(trace(listOf(Offset(0f, center.y), Offset(size.width, center.y))))
}

internal fun DrawScope.drawWire(route: Path, width: Dp = WireWidth, color: Palette = Palette.Orange) {
    drawPath(route, Palette.Black.color, style = wireStroke(width + CircuitOutline * 2))
    drawPath(route, color.color, style = wireStroke(width))
}

internal fun DrawScope.drawSignals(
    route: Path,
    clock: Float,
    width: Dp = WireWidth,
    color: Palette = Palette.Yellow,
) {
    val spacing = SignalSpacing.toPx()
    val signal = SignalLength.toPx()
    val dashes = PathEffect.dashPathEffect(floatArrayOf(signal, spacing - signal), phase = (1 - clock) * spacing)
    drawPath(route, color.color, style = wireStroke(width, dashes))
}

private fun DrawScope.wireStroke(width: Dp, pattern: PathEffect? = null) =
    Stroke(width.toPx(), cap = StrokeCap.Butt, join = StrokeJoin.Round, pathEffect = pattern)

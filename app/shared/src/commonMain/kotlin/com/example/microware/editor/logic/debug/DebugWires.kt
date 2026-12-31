package com.example.microware.editor.logic.debug

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.roundToIntSize
import com.example.microware.Palette
import com.example.microware.editor.logic.circuit.CircuitOutline
import com.example.microware.editor.logic.circuit.SignalMillis
import com.example.microware.editor.logic.circuit.drawSignals
import com.example.microware.editor.logic.circuit.drawWire
import com.example.microware.game.model.Logic
import com.example.microware.game.runtime.GameFrame
import com.example.microware.game.runtime.ObjectState
import com.example.microware.game.runtime.Player
import com.example.microware.game.runtime.gameFrame
import com.example.microware.util.byId

private val WireWidth = 2.dp
private val LitWireWidth = 4.dp
private val LitHaloWidth = 14.dp
private val PlugRadius = 4.dp
private val PinSpacing = 12.dp
private val MaxBend = 22.dp
private val MaxSag = 70.dp

/** Where wires plug into an object, as fractions of its width, so an input and output sit side by side. */
private const val InputPlug = 1 / 3f
private const val OutputPlug = 2 / 3f

/** The wires between the debugger's chips and the objects of [player], who shares the same canvas. */
@Composable
internal fun DebugWires(debugger: LogicDebugger, logics: List<Logic>, player: Player?) {
    if (debugger.chips.isEmpty()) return

    val frameMillis by produceState(0L, debugger) {
        while (true) withFrameMillis {
            debugger.fade(it - value)
            value = it
        }
    }
    var canvas by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Canvas(Modifier.fillMaxSize().onPlaced { canvas = it }) {
        if (player == null) return@Canvas
        val clock = frameMillis % SignalMillis / SignalMillis.toFloat()
        val frame = gameFrame(size)
        for (chip in debugger.chips) {
            val logic = logics.byId(chip.logic) ?: continue
            val layout = chip.layout?.takeIf { it.isAttached } ?: continue
            val bounds = canvas?.localBoundingBoxOf(layout, clipBounds = false) ?: continue

            drawTargets(chip.glow, player.objects, frame)
            drawWires(logic.wiredTo(player.objects), chip.glow, bounds, frame, clock)
        }
    }
}

private fun DrawScope.drawTargets(glow: Glow, objects: List<ObjectState>, frame: GameFrame) {
    for (obj in objects) {
        val brightness = glow.of(Light.Target(obj))
        if (brightness > 0f) drawLitObject(obj, frame, brightness)
    }
}

/** Inputs come in from the left of the chip at [bounds], and outputs go out to its right. */
private fun DrawScope.drawWires(wiring: Wiring, glow: Glow, bounds: Rect, frame: GameFrame, clock: Float) {
    wiring.inputs.forEachIndexed { index, obj ->
        val route = hangingWire(
            pin = bounds.centerLeft + pinOffset(index),
            outward = Offset(-1f, 0f),
            plug = frame.plugOn(obj, InputPlug),
        )
        drawDebugWire(route.reversed(), Palette.Maroon, Palette.Pink, clock, glow.of(Light.Input(obj)))
        drawPlug(route.last(), Palette.Maroon)
    }
    wiring.outputs.forEachIndexed { index, obj ->
        val route = hangingWire(
            pin = bounds.centerRight + pinOffset(index),
            outward = Offset(1f, 0f),
            plug = frame.plugOn(obj, OutputPlug),
        )
        drawDebugWire(route, Palette.Navy, Palette.Cyan, clock, glow.of(Light.Output(obj)))
        drawPlug(route.last(), Palette.Navy)
    }
}

/** The spot to plug into [obj], or the nearest one at the edge of the game when it has left. */
private fun GameFrame.plugOn(obj: ObjectState, across: Float): Offset {
    val bounds = obj.rect()
    val plug = origin + Offset(bounds.left + bounds.width * across, bounds.center.y) * scale
    return Offset(plug.x.coerceIn(rect.left, rect.right), plug.y.coerceIn(rect.top, rect.bottom))
}

/** Wires take turns on the three pins that a chip has on each side. */
private fun DrawScope.pinOffset(wire: Int) = Offset(0f, (wire % 3 - 1) * PinSpacing.toPx())

/** The control points of a curve leaving a [pin] straight [outward], and sagging before it gets to the [plug]. */
private fun DrawScope.hangingWire(pin: Offset, outward: Offset, plug: Offset): List<Offset> {
    val distance = (plug - pin).getDistance()
    val bend = outward * minOf(distance / 2, MaxBend.toPx())
    val sag = Offset(0f, minOf(distance / 3, MaxSag.toPx()))
    return listOf(pin, pin + bend, plug + sag, plug)
}

private fun DrawScope.drawDebugWire(
    controlPoints: List<Offset>,
    color: Palette,
    signal: Palette,
    clock: Float,
    brightness: Float,
) {
    val (start, startControl, endControl, end) = controlPoints
    val route = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(startControl.x, startControl.y, endControl.x, endControl.y, end.x, end.y)
    }
    fun light(width: Dp, alpha: Float) = drawPath(
        path = route,
        color = Palette.Yellow.color,
        alpha = alpha * brightness,
        style = Stroke(width.toPx(), cap = StrokeCap.Round),
    )

    light(LitHaloWidth, alpha = .4f)
    drawWire(route, WireWidth, color)
    drawSignals(route, clock, WireWidth, signal)
    light(LitWireWidth, alpha = 1f)
}

private fun DrawScope.drawPlug(center: Offset, color: Palette) {
    drawCircle(color.color, PlugRadius.toPx(), center)
    drawCircle(Palette.Black.color, PlugRadius.toPx(), center, style = Stroke(CircuitOutline.toPx()))
}

/** The object at its place in the game, lit up along with the space around it. */
private fun DrawScope.drawLitObject(obj: ObjectState, frame: GameFrame, brightness: Float) {
    val bounds = obj.rect()
    val shown = Rect(frame.origin + bounds.topLeft * frame.scale, bounds.size * frame.scale)
    drawHalo(shown, brightness * .5f)
    drawImage(
        image = obj.bitmap,
        dstOffset = shown.topLeft.round(),
        dstSize = shown.size.roundToIntSize(),
        alpha = brightness,
        colorFilter = ColorFilter.tint(Palette.Yellow.color),
        filterQuality = FilterQuality.None,
    )
}

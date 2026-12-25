package com.example.microware.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.example.microware.Palette
import com.example.microware.util.toDp
import com.example.microware.util.toPx
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

internal fun DrawScope.drawTrack(activeColor: Color, inactiveColor: Color, thumbX: Float) {
    val start = SliderHorizontalPadding.toPx()
    val y = SliderTrackY.toPx()
    val thumbHeight = SliderThumbHeight.toPx()

    drawTrackPiece(inactiveColor, start, width = size.width - start * 2f)
    drawTrackPiece(activeColor, start, width = thumbX - start)
    drawLine(
        color = activeColor,
        start = Offset(thumbX, y - thumbHeight / 2f),
        end = Offset(thumbX, y + thumbHeight / 2f),
        strokeWidth = SliderThumbWidth.toPx(),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawTrackPiece(color: Color, x: Float, width: Float) {
    val thickness = SliderTrackThickness.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(x, SliderTrackY.toPx() - thickness / 2f),
        size = Size(width, thickness),
        cornerRadius = CornerRadius(thickness / 2f),
    )
}

internal enum class SliderEdge { Start, End }

/**
 * Dots past an [edge] of the track show that there are more values before its [limit]. They slide
 * along with the values as [progress] is made toward what [zoom] now shows.
 */
internal fun DrawScope.drawEdgeDots(
    color: Color,
    edge: SliderEdge,
    progress: Float,
    zoom: SliderZoom,
    limit: Int,
) {
    val width = SliderHorizontalPadding.toPx()
    val (thickX, thinX) = when (edge) {
        SliderEdge.Start -> width - width / 1.5f to 0f
        SliderEdge.End -> size.width - width + width / 7f to size.width - width / 4f
    }
    fun drawDots(shift: Float) = clipRect {
        drawTrackPiece(color, thickX + shift * width, width / 2)
        drawTrackPiece(color, thinX + shift * width, width / 4)
    }

    fun IntRange.end() = if (edge == SliderEdge.Start) first else last
    val old = zoom.previouslyShown.end()
    val new = zoom.shown.end()
    val direction = (new - old).sign
    if (old != limit) drawDots(shift = -direction * progress)
    if (new != limit) drawDots(shift = direction * (1f - progress))
}

/** Marks a few of the [shown] values for a moment after they change. */
@Composable
internal fun BoxWithConstraintsScope.SliderTicks(
    activeColor: Palette,
    inactiveColor: Palette,
    shown: IntRange,
    value: Int?,
) {
    val alpha = remember(shown) { Animatable(1f) }
    LaunchedEffect(alpha) {
        delay(1500.milliseconds)
        alpha.animateTo(0f, tween(durationMillis = 500))
    }
    val value = value ?: shown.last
    val padding = SliderHorizontalPadding.toPx()
    val trackY = SliderTrackY.toPx()
    val tickWidth = SliderThumbWidth.toPx() / 2
    val tickHeight = SliderThumbHeight.toPx() / 2
    val distance = shown.last - shown.first
    val fraction = (value - shown.first).toFloat() / distance
    val y = SliderTrackY + SliderTrackThickness
    val range = 0..<min(distance + 1, 5)
    for (i in range) {
        if (abs(fraction - i / range.last().toFloat()) < .1f) continue
        val tickSize = (maxWidth.toPx() - padding * 2f) / range.last()
        val labelWidth = tickSize / 2f
        val tickAt = padding + i * tickSize
        val tickValue = if (i == range.last) shown.last else shown.first + (distance * i / range.last())
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.width(labelWidth.toDp()).fillMaxHeight()
                .offset {
                    IntOffset(
                        (tickAt - labelWidth / 2).roundToInt(),
                        0,
                    )
                }
                .graphicsLayer {
                    this.alpha = alpha.value
                }
                .drawBehind {
                    val color = if (tickValue < value) activeColor else inactiveColor
                    drawLine(
                        color = color.color,
                        start = Offset(size.width / 2, trackY - tickHeight / 2f),
                        end = Offset(size.width / 2, trackY + tickHeight / 2f),
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round,
                    )
                },
        ) {
            BasicText(
                modifier = Modifier.height(this@SliderTicks.maxHeight - y),
                text = tickValue.toString(),
                color = { Palette.Black.color },
                autoSize = TextAutoSize.StepBased(),
                maxLines = 1,
            )
        }
    }
}

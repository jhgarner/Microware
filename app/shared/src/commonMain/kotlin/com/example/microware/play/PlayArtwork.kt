package com.example.microware.play

import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import com.example.microware.Palette
import com.example.microware.ui.icons.Animated
import com.example.microware.ui.icons.Icon
import com.example.microware.ui.icons.within
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

@Composable
internal fun PlayNumber(value: Int, modifier: Modifier, description: String) {
    Canvas(
        modifier.semantics {
            contentDescription = description
            stateDescription = value.toString()
        },
    ) { drawPlayNumber(value) }
}

private val digitSegments =
    listOf("abcdef", "bc", "abdeg", "abcdg", "bcfg", "acdfg", "acdefg", "abc", "abcdefg", "abcdfg")
private val segments = listOf(
    'a' to (Offset(.2f, .12f) to Offset(.8f, .12f)),
    'b' to (Offset(.86f, .2f) to Offset(.86f, .44f)),
    'c' to (Offset(.86f, .56f) to Offset(.86f, .8f)),
    'd' to (Offset(.2f, .88f) to Offset(.8f, .88f)),
    'e' to (Offset(.14f, .56f) to Offset(.14f, .8f)),
    'f' to (Offset(.14f, .2f) to Offset(.14f, .44f)),
    'g' to (Offset(.2f, .5f) to Offset(.8f, .5f)),
)

private fun DrawScope.drawPlayNumber(value: Int) {
    val digits = value.toString()
    val height = min(size.height, size.width / (digits.length * .65f))
    val width = height * .55f
    val spacing = height * .1f
    val origin = Offset(
        (size.width - digits.length * (width + spacing) + spacing) / 2,
        (size.height - height) / 2,
    )
    digits.forEachIndexed { index, digit ->
        within(Rect(origin + Offset(index * (width + spacing), 0f), Size(width, height))) {
            for ((name, points) in segments) {
                if (name in digitSegments[digit.digitToInt()]) {
                    drawLine(
                        Palette.Navy.color,
                        Offset(points.first.x * size.width, points.first.y * size.height),
                        Offset(points.second.x * size.width, points.second.y * size.height),
                        strokeWidth = size.width * .16f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

internal fun DrawScope.drawLife(filled: Boolean) {
    val heart = Path().apply {
        moveTo(size.width * .5f, size.height * .88f)
        cubicTo(
            -size.width * .18f,
            size.height * .35f,
            size.width * .13f,
            -size.height * .1f,
            size.width * .5f,
            size.height * .25f,
        )
        cubicTo(
            size.width * .87f,
            -size.height * .1f,
            size.width * 1.18f,
            size.height * .35f,
            size.width * .5f,
            size.height * .88f,
        )
        close()
    }
    drawPath(heart, if (filled) Palette.Red.color else Palette.LightGray.color)
    drawPath(heart, Palette.Navy.color, style = Stroke(size.minDimension * .06f))
}

internal fun DrawScope.drawPauseIcon() {
    for (x in listOf(.28f, .60f)) {
        drawRect(
            Palette.Navy.color,
            Offset(size.width * x, size.height * .22f),
            Size(size.width * .14f, size.height * .56f),
        )
    }
}

/** An arrow circling back to its start, which spins the way it points. */
internal fun DrawScope.drawReplayIcon(t: Float) = rotate(-360f * EaseInOut.transform(t)) {
    val radius = size.minDimension * .32f
    drawArc(
        color = Palette.Navy.color,
        startAngle = -90f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = center - Offset(radius, radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(size.minDimension * .10f, cap = StrokeCap.Round),
    )
    val top = center.y - radius
    val headLength = size.minDimension * .22f
    val headHalfWidth = size.minDimension * .16f
    val arrowhead = Path().apply {
        moveTo(center.x, top - headHalfWidth)
        lineTo(center.x - headLength, top)
        lineTo(center.x, top + headHalfWidth)
        close()
    }
    drawPath(arrowhead, Palette.Navy.color)
}

@Preview
@Composable
fun ReplayIconPreview() = Icon { drawReplayIcon(0f) }

@Preview
@Composable
fun ReplayAnimationPreview() = Animated { drawReplayIcon(it) }

internal fun DrawScope.drawSpeedIcon(arrowCount: Int, t: Float = 0f) {
    val pulse = 1f + sin(t * PI.toFloat()) * .12f
    val arrowWidth = min(.23f, .72f / (arrowCount + (arrowCount - 1) * .4f))
    val spacing = arrowWidth * 1.4f
    val startX = (1f - arrowWidth - (arrowCount - 1) * spacing) / 2f
    val strokeWidth = size.minDimension * min(.10f, arrowWidth * .4f)
    scale(pulse) {
        repeat(arrowCount) { index ->
            val x = startX + index * spacing
            drawLine(
                Palette.Orange.color,
                Offset(size.width * x, size.height * .24f),
                Offset(size.width * (x + arrowWidth), size.height * .5f),
                strokeWidth,
                StrokeCap.Round,
            )
            drawLine(
                Palette.Orange.color,
                Offset(size.width * (x + arrowWidth), size.height * .5f),
                Offset(size.width * x, size.height * .76f),
                strokeWidth,
                StrokeCap.Round,
            )
        }
    }
}

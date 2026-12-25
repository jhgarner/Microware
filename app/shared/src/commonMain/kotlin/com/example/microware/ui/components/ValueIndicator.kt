package com.example.microware.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.util.toPx
import kotlin.math.roundToInt

internal val ValueIndicatorWidth = 36.dp
internal val ValueIndicatorHeight = 30.dp

@Composable
internal fun ValueIndicator(
    value: Int?,
    color: Color,
    modifier: Modifier = Modifier,
    zoomInModifier: Modifier = Modifier,
    zoomOutModifier: Modifier = Modifier,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
) {
    Box(
        modifier = modifier.size(ValueIndicatorWidth, ValueIndicatorHeight),
        contentAlignment = Alignment.Center,
    ) {
        val zoomButtonDistance = ValueIndicatorWidth.toPx() - 8
        ZoomButton("Zoom out", -zoomButtonDistance, zoomOutModifier, onZoomOut) { drawZoomOutIcon(color) }
        ZoomButton("Zoom in", zoomButtonDistance, zoomInModifier, onZoomIn) { drawZoomInIcon(color) }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arrowHeight = size.height * 0.2f
            drawRoundRect(
                color = color,
                topLeft = Offset.Zero,
                size = Size(size.width, size.height - arrowHeight),
                cornerRadius = CornerRadius(size.height * 0.15f),
            )
            val path = Path().apply {
                moveTo(size.width * 0.35f, size.height - arrowHeight)
                lineTo(size.width * 0.5f, size.height)
                lineTo(size.width * 0.65f, size.height - arrowHeight)
                close()
            }
            drawPath(path, color)
        }
        BasicText(
            modifier = Modifier.padding(4.dp).padding(bottom = 4.dp),
            text = value?.toString() ?: "∞",
            color = { Palette.OffWhite.color },
            autoSize = TextAutoSize.StepBased(),
            maxLines = 1,
        )
    }
}

@Composable
private fun ZoomButton(
    description: String,
    distance: Float,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: DrawScope.() -> Unit,
) = IconButton(
    description = description,
    modifier = Modifier
        .size(ValueIndicatorHeight)
        .offset { IntOffset(distance.roundToInt(), -12) }
        .then(modifier),
    onClick = onClick,
) { icon() }

private fun DrawScope.drawZoomOutIcon(color: Color) {
    drawMagnifier(color)
    drawIconLine(color, from = Offset(-.25f, .25f), to = Offset(.7f, .25f))
}

private fun DrawScope.drawZoomInIcon(color: Color) {
    drawMagnifier(color)
    drawIconLine(color, from = Offset(-.3f, .2f), to = Offset(.7f, .2f))
    drawIconLine(color, from = Offset(.2f, -.3f), to = Offset(.2f, .7f))
}

private fun DrawScope.drawMagnifier(color: Color) {
    drawCircle(
        color,
        radius = size.width * .9f,
        center = Offset(.2f, .2f) * size.width,
        style = Stroke(width = 4f),
    )
    drawIconLine(color, from = Offset(.8f, .8f), to = Offset(1.5f, 1.5f))
}

/** Draws a line between two points that are given as fractions of the icon's width. */
private fun DrawScope.drawIconLine(color: Color, from: Offset, to: Offset) =
    drawLine(color, from * size.width, to * size.width, strokeWidth = 4f)

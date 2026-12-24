package com.example.microware.ui.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

/** A diagonal arrow stretching towards two opposite corners. */
internal fun DrawScope.drawResizeIcon() {
    val near = .14f
    val far = .86f
    val headLength = .3f
    val arrow = Path().apply {
        moveTo(size.width * (far - headLength), size.height * near)
        lineTo(size.width * far, size.height * near)
        lineTo(size.width * far, size.height * (near + headLength))
        moveTo(size.width * far, size.height * near)
        lineTo(size.width * near, size.height * far)
        moveTo(size.width * near, size.height * (far - headLength))
        lineTo(size.width * near, size.height * far)
        lineTo(size.width * (near + headLength), size.height * far)
    }
    drawPath(arrow, Color.Black, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

internal fun DrawScope.drawResetSizeIcon(progress: Float) = scale(1f - bounce(progress) * .25f) {
    drawResizeFrame()
    drawCross()
}

/** The frame that is dragged around a sprite to resize it. */
private fun DrawScope.drawResizeFrame() {
    val strokeWidth = 2.dp.toPx()
    drawRect(
        color = Color.Black,
        topLeft = Offset(size.width * 0.2f, size.height * 0.2f),
        size = Size(size.width * 0.6f, size.height * 0.6f),
        style = Stroke(strokeWidth),
    )
    val handleRadius = 3.dp.toPx()
    listOf(
        Offset(size.width * 0.2f, size.height * 0.2f),
        Offset(size.width * 0.8f, size.height * 0.2f),
        Offset(size.width * 0.2f, size.height * 0.8f),
        Offset(size.width * 0.8f, size.height * 0.8f),
    ).forEach { drawCircle(Color.Black, handleRadius, it) }
}

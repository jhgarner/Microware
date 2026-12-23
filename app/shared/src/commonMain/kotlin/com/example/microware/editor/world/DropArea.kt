package com.example.microware.editor.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.example.microware.Palette
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark
import com.example.microware.util.toDp

/** Outlines the [area] of the world where a guide wants something dropped. */
@Composable
internal fun DropArea(area: Rect, origin: IntOffset, scale: Float) = Canvas(
    Modifier
        .offset { origin + (area.topLeft * scale).round() }
        .requiredSize((area.width * scale).toDp(), (area.height * scale).toDp())
        .landmark(Landmark.DropArea),
) {
    drawRoundRect(
        color = Palette.Yellow.color,
        cornerRadius = CornerRadius(8.dp.toPx()),
        style = Stroke(
            width = 3.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
        ),
    )
}

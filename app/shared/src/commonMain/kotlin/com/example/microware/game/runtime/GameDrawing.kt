package com.example.microware.game.runtime

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.game.model.WorldHeight
import com.example.microware.game.model.WorldWidth
import com.example.microware.game.sprite.scaled
import kotlin.math.min

/** Where the game shows on a canvas, as large as fits. */
internal data class GameFrame(
    val origin: Offset,
    val size: Size,
    val scale: Float,
) {
    val rect: Rect get() = Rect(origin, size)

    /** The spot in the game at a [position] on the canvas, or null outside of the game. */
    fun toGame(position: Offset): Offset? = if (position in rect) (position - origin) / scale else null
}

internal fun gameFrame(canvasSize: Size): GameFrame {
    val scale = min(
        canvasSize.width / WorldWidth,
        canvasSize.height / WorldHeight,
    )
    val renderedSize = Size(WorldWidth * scale, WorldHeight * scale)
    return GameFrame(
        origin = Offset(
            (canvasSize.width - renderedSize.width) / 2f,
            (canvasSize.height - renderedSize.height) / 2f,
        ),
        size = renderedSize,
        scale = scale,
    )
}

/** The bitmaps of [objects], scaled up once for as long as the game keeps its size. */
internal class ScaledSprites(private val objects: List<ObjectState>) {
    private var scale = Float.NaN
    private var bitmaps = emptyList<ImageBitmap>()

    fun at(scale: Float): List<ImageBitmap> {
        if (this.scale != scale) {
            this.scale = scale
            bitmaps = objects.map { it.bitmap.scaledBy(scale) }
        }
        return bitmaps
    }
}

private fun ImageBitmap.scaledBy(scale: Float) = scaled(
    bitmap = this,
    width = (width * scale).toInt().coerceAtLeast(1),
    height = (height * scale).toInt().coerceAtLeast(1),
)

internal fun DrawScope.drawObjects(objects: List<ObjectState>, sprites: ScaledSprites, frame: GameFrame) {
    val bitmaps = sprites.at(frame.scale)
    clipRect(
        left = frame.rect.left,
        top = frame.rect.top,
        right = frame.rect.right,
        bottom = frame.rect.bottom,
    ) {
        for ((obj, bitmap) in objects.zip(bitmaps)) {
            drawImage(bitmap, topLeft = frame.origin + obj.offset * frame.scale)
        }
    }
}

internal fun DrawScope.drawTimerBorder(frame: GameFrame, progress: Float, color: Color) {
    val strokeWidth = 4.dp.toPx()
    val left = frame.rect.left + strokeWidth / 2f
    val top = frame.rect.top + strokeWidth / 2f
    val right = frame.rect.right - strokeWidth / 2f
    val bottom = frame.rect.bottom - strokeWidth / 2f
    val points = listOf(
        Offset((left + right) / 2f, top),
        Offset(left, top),
        Offset(left, bottom),
        Offset(right, bottom),
        Offset(right, top),
        Offset((left + right) / 2f, top),
    )
    val lengths = points.zipWithNext { start, end -> (end - start).getDistance() }

    for ((start, end) in points.zipWithNext()) {
        drawLine(
            color = Palette.Black.color,
            start = start,
            end = end,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt,
        )
    }

    var remaining = lengths.sum() * progress
    for (index in lengths.indices) {
        if (remaining <= 0f) break
        val start = points[index]
        val end = points[index + 1]
        val length = lengths[index]
        val segmentProgress = (remaining / length).coerceAtMost(1f)
        drawLine(
            color = color,
            start = start,
            end = start + (end - start) * segmentProgress,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt,
        )
        remaining -= length
    }
}

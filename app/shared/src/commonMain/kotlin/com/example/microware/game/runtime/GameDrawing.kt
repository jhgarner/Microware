package com.example.microware.game.runtime

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.game.model.GameResult
import com.example.microware.game.model.WorldHeight
import com.example.microware.game.model.WorldWidth
import com.example.microware.game.sprite.scaled
import com.example.microware.ui.icons.drawLoseIcon
import com.example.microware.ui.icons.drawWinIcon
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
internal class ScaledSprites(val objects: List<ObjectState>) {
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

internal fun DrawScope.drawObjects(sprites: ScaledSprites, frame: GameFrame) {
    val bitmaps = sprites.at(frame.scale)
    clipRect(
        left = frame.rect.left,
        top = frame.rect.top,
        right = frame.rect.right,
        bottom = frame.rect.bottom,
    ) {
        for ((obj, bitmap) in sprites.objects.zip(bitmaps)) {
            drawImage(bitmap, topLeft = frame.origin + obj.offset * frame.scale)
        }
    }
}

/** How much of the timer border always shows how the game is about to end. */
private const val EndingShare = .05f

/**
 * A ring that fills up as time passes. Its last stretch has the color of the [ending] from the
 * start, and the rest takes on that color once it reaches it, or as soon as the ending is [decided].
 */
internal fun DrawScope.drawTimerBorder(
    frame: GameFrame,
    progress: Float,
    ending: GameResult,
    decided: Boolean = false,
) {
    val strokeWidth = 4.dp.toPx()
    val border = frame.rect.deflate(strokeWidth / 2f)
    val corners = listOf(border.topLeft, border.bottomLeft, border.bottomRight, border.topRight)
    val ring = Path().apply {
        moveTo(border.topCenter.x, border.topCenter.y)
        corners.forEach { lineTo(it.x, it.y) }
        close()
    }
    val measure = PathMeasure().apply { setPath(ring, forceClosed = false) }

    fun drawStretch(from: Float, to: Float, color: Color) {
        val stretch = Path()
        measure.getSegment(from * measure.length, to * measure.length, stretch)
        drawPath(stretch, color, style = Stroke(strokeWidth))
    }

    val endingColor = when (ending) {
        GameResult.Won -> Palette.Green.color
        GameResult.Lost -> Palette.Red.color
    }
    val endingStart = 1f - EndingShare
    val finished = progress >= 1f
    drawPath(ring, if (finished) endingColor else Palette.Black.color, style = Stroke(strokeWidth))
    if (finished) return
    drawStretch(endingStart, 1f, endingColor)
    drawStretch(0f, endingStart * progress, if (decided) endingColor else Palette.Yellow.color)
}

/** The icon for the [result] over the middle of a game, [t] of the way through its animation. */
internal fun DrawScope.drawResult(result: GameResult, frame: GameFrame, t: Float) {
    val icon = Rect(frame.rect.center, radius = frame.size.width * .3f)
    inset(icon.left, icon.top, size.width - icon.right, size.height - icon.bottom) {
        when (result) {
            GameResult.Won -> {
                drawCircle(Palette.Green.color)
                drawWinIcon(t)
            }

            GameResult.Lost -> drawLoseIcon()
        }
    }
}

@Preview
@Composable
fun TimerBorderPreview() = Column(Modifier.background(Palette.OffWhite.color)) {
    for (ending in GameResult.entries) {
        Row {
            for (progress in listOf(0f, .5f, .97f, 1f)) TimerBorderSample(progress, ending)
            TimerBorderSample(progress = .5f, ending, decided = true)
        }
    }
}

@Composable
private fun TimerBorderSample(progress: Float, ending: GameResult, decided: Boolean = false) =
    Canvas(Modifier.padding(4.dp).size(64.dp, 128.dp)) {
        drawTimerBorder(gameFrame(size), progress, ending, decided)
    }

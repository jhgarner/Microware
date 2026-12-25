package com.example.microware.game.sprite

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.min
import kotlin.math.roundToInt

/** Draws [sprite] in the center, as large as fits. */
internal fun DrawScope.drawFitted(sprite: Sprite) {
    val scale = min(size.width / sprite.width, size.height / sprite.height)
    val width = (sprite.width * scale).roundToInt().coerceAtLeast(1)
    val height = (sprite.height * scale).roundToInt().coerceAtLeast(1)
    drawImage(
        image = sprite.bitmap,
        dstOffset = IntOffset(
            ((size.width - width) / 2f).roundToInt(),
            ((size.height - height) / 2f).roundToInt(),
        ),
        dstSize = IntSize(width, height),
        filterQuality = FilterQuality.None,
    )
}

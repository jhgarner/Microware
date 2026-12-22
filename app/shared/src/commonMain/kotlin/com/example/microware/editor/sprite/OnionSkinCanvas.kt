package com.example.microware.editor.sprite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Paint
import com.example.microware.game.sprite.Sprite

private const val OnionSkinOpacity = .4f

/** Draws [onionSkin] faintly at the scale of [sprite], with their middles lined up. */
@Composable
internal fun OnionSkinCanvas(onionSkin: Sprite, sprite: Sprite, pan: Offset, zoom: Float) {
    val paint = remember {
        Paint().apply {
            filterQuality = FilterQuality.None
            alpha = OnionSkinOpacity
        }
    }
    Canvas(Modifier.fillMaxSize().clipToBounds()) {
        drawPixels(
            image = onionSkin.bitmap,
            geometry = spriteGeometry(size, sprite, pan, zoom),
            paint = paint,
            cell = Cell(
                row = (sprite.height - onionSkin.height) / 2,
                col = (sprite.width - onionSkin.width) / 2,
            ),
        )
    }
}

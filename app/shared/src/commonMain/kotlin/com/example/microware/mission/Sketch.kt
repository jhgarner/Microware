package com.example.microware.mission

import com.example.microware.Palette
import com.example.microware.game.sprite.Sprite

/** Paints each pixel by how far it is from the middle of the sprite, across and down. */
internal fun sketch(
    width: Int = ObjectPlan.Size,
    height: Int = ObjectPlan.Size,
    paint: (x: Float, y: Float) -> Palette,
): Sprite = Sprite.pattern(width, height) { index ->
    paint(index % width - (width - 1) / 2f, index / width - (height - 1) / 2f)
}

/** What pointed up now points right. */
internal fun Sprite.turnedRight(): Sprite = Sprite.pattern(height, width) { index ->
    this[height - 1 - index % height, index / height]
}

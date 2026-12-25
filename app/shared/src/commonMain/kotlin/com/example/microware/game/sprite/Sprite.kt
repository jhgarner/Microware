package com.example.microware.game.sprite

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import com.example.microware.Palette
import com.example.microware.core.Model
import com.example.microware.core.PackedPixels

class Sprite private constructor(
    val width: Int,
    val height: Int,
    private val pixels: PackedPixels,
) {
    init {
        require(width in 1..MaxSpriteWidth)
        require(height in 1..MaxSpriteHeight)
    }

    fun toModel(): Model.Sprite = Model.Sprite(width, height, packedBytes())

    fun isFullyTransparent(): Boolean {
        for (index in 0 until width * height) {
            if (pixels[index] != Palette.Clear.code) return false
        }
        return true
    }

    val bitmap: ImageBitmap by lazy {
        val paint = Paint()
        render(width, height) {
            for (index in 0 until width * height) {
                paint.color = Palette.fromCode(pixels[index]).color
                val col = index % width
                val row = index / width
                drawRect(
                    left = col.toFloat(),
                    top = row.toFloat(),
                    right = (col + 1).toFloat(),
                    bottom = (row + 1).toFloat(),
                    paint = paint,
                )
            }
        }
    }

    operator fun get(row: Int, col: Int): Palette = Palette.fromCode(pixels[row * width + col])

    internal fun packedBytes(): ByteArray = pixels.copyBytes()

    internal fun paletteCodes(): ByteArray = ByteArray(width * height) { index ->
        pixels[index].toByte()
    }

    sealed interface Edits {
        data class Write(val row: Int, val col: Int, val color: Palette) : Edits
        data class WriteMany(val edits: List<Write>) : Edits
    }

    override fun equals(other: Any?): Boolean {
        return this === other || (other is Sprite &&
                width == other.width &&
                height == other.height &&
                pixels == other.pixels)
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + pixels.hashCode()
        return result
    }

    companion object {

        fun Model.Sprite.load(): Sprite = try {
            fromPackedBytes(width, height, pixels)
        } catch (_: Exception) {
            empty(width.coerceAtLeast(1), height.coerceAtLeast(1))
        }

        internal fun fromPaletteCodes(width: Int, height: Int, codes: ByteArray): Sprite {
            require(codes.size == width * height)
            return Sprite(width, height, PackedPixels.fromPaletteCodes(codes))
        }

        internal fun fromPackedBytes(width: Int, height: Int, bytes: ByteArray): Sprite {
            return Sprite(width, height, PackedPixels.fromBytes(width, height, bytes))
        }

        fun empty(w: Int, h: Int): Sprite {
            return solid(w, h, Palette.Clear)
        }

        fun solid(w: Int, h: Int, color: Palette): Sprite {
            return fromPaletteCodes(w, h, ByteArray(w * h) { color.code.toByte() })
        }

        fun pattern(w: Int, h: Int, draw: (Int) -> Palette): Sprite {
            return fromPaletteCodes(w, h, ByteArray(w * h) { draw(it).code.toByte() })
        }
    }
}

const val MaxSpriteWidth = 128
const val MaxSpriteHeight = 256

data class SpriteBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    init {
        require(right > left)
        require(bottom > top)
    }

    val width: Int get() = right - left
    val height: Int get() = bottom - top

    companion object {
        fun original(sprite: Sprite) = SpriteBounds(
            left = 0,
            top = 0,
            right = sprite.width,
            bottom = sprite.height,
        )
    }
}

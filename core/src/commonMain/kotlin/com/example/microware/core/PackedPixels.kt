package com.example.microware.core

/** How many palette codes there are. The app's palette numbers its colors from zero. */
const val PaletteSize = 17

private const val BitsPerPixel = 5
private const val PixelMask = (1 shl BitsPerPixel) - 1

/** The palette codes of a sprite's pixels, row by row, packed tightly together. */
class PackedPixels private constructor(private val bytes: ByteArray) {
    operator fun get(index: Int): Int {
        val bitOffset = index * BitsPerPixel
        val byteIndex = bitOffset / 8
        val bitShift = bitOffset % 8
        val nextByte = bytes.getOrElse(byteIndex + 1) { 0 }
        val packed = bytes[byteIndex].toUByte().toInt() or (nextByte.toUByte().toInt() shl 8)
        return (packed ushr bitShift) and PixelMask
    }

    fun copyBytes(): ByteArray = bytes.copyOf()

    override fun equals(other: Any?): Boolean =
        this === other || (other is PackedPixels && bytes.contentEquals(other.bytes))

    override fun hashCode(): Int = bytes.contentHashCode()

    companion object {
        fun fromPaletteCodes(codes: ByteArray): PackedPixels {
            val bytes = ByteArray(packedSize(codes.size))
            codes.forEachIndexed { index, code ->
                val bitOffset = index * BitsPerPixel
                val byteIndex = bitOffset / 8
                val bitShift = bitOffset % 8
                val packed = code.toInt() shl bitShift
                bytes[byteIndex] = (bytes[byteIndex].toInt() or packed).toByte()
                if (bitShift + BitsPerPixel > 8) bytes[byteIndex + 1] = (packed ushr 8).toByte()
            }
            return PackedPixels(bytes)
        }

        /** Reads packed pixels from outside the app, refusing any that can't be drawn. */
        fun fromBytes(width: Int, height: Int, bytes: ByteArray): PackedPixels {
            require(width > 0 && height > 0) { "Empty sprite" }
            require(bytes.size == packedSize(width * height)) { "Wrong number of pixels" }
            val pixels = PackedPixels(bytes.copyOf())
            require((0 until width * height).all { pixels[it] < PaletteSize }) { "Unknown palette code" }
            return pixels
        }

        private fun packedSize(pixelCount: Int) = (pixelCount * BitsPerPixel + 7) / 8
    }
}

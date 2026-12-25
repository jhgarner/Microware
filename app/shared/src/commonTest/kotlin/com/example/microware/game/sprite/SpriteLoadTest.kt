package com.example.microware.game.sprite

import com.example.microware.Palette
import com.example.microware.core.Model
import com.example.microware.core.PaletteSize
import com.example.microware.game.sprite.Sprite.Companion.load
import kotlin.test.Test
import kotlin.test.assertEquals

class SpriteLoadTest {
    @Test
    fun spritesSurviveBeingSent() {
        val sprite = Sprite.pattern(5, 3) { Palette.fromCode(it) }

        assertEquals(sprite, sprite.toModel().load())
    }

    @Test
    fun malformedSpritesLoadBlank() {
        assertEquals(Sprite.empty(1, 1), Model.Sprite(1, 1, byteArrayOf(31)).load())
        assertEquals(Sprite.empty(8, 8), Model.Sprite(8, 8, ByteArray(1)).load())
        assertEquals(Sprite.empty(1, 1), Model.Sprite(0, 0, ByteArray(0)).load())
    }

    @Test
    fun theServerAcceptsExactlyTheColorsInThePalette() {
        assertEquals((0 until PaletteSize).toSet(), Palette.entries.map { it.code }.toSet())
    }
}

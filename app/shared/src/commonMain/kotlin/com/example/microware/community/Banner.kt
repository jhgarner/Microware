package com.example.microware.community

import com.example.microware.Palette
import com.example.microware.core.BannerHeight
import com.example.microware.core.BannerWidth
import com.example.microware.core.validateBanner
import com.example.microware.game.sprite.Sprite

data class Banner(val sprite: Sprite) {
    init {
        validateBanner(sprite.width, sprite.height)
    }

    /** Whether nothing has been drawn on it yet. */
    val isBlank: Boolean by lazy { sprite.isFullyTransparent() }
}

fun blankBanner() = Banner(Sprite.empty(BannerWidth, BannerHeight))

fun defaultBanner() = Banner(Sprite.solid(128, 32, Palette.Forest))

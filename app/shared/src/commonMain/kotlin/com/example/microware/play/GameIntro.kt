package com.example.microware.play

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.example.microware.community.Banner
import com.example.microware.game.sprite.drawFitted
import com.example.microware.ui.icons.animate
import com.example.microware.ui.icons.drawTapIcon

/** Gets the player ready with the game's [banner], or a tapping hand if nobody has drawn one. */
@Composable
internal fun GameIntro(banner: Banner, progress: () -> Float) {
    if (banner.isBlank) {
        Canvas(Modifier.size(160.dp)) { drawTapIcon(progress()) }
    } else {
        Canvas(Modifier.fillMaxSize().padding(16.dp)) {
            val pop = animate(progress(), initial = .6f) {
                anim(1.05f, .15f)
                anim(1f, .1f)
                hold()
            }
            scale(pop) { drawFitted(banner.sprite) }
        }
    }
}

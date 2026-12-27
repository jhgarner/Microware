package com.example.microware.mission

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.community.Banner
import com.example.microware.core.BannerHeight
import com.example.microware.core.BannerWidth
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.drawFitted
import kotlin.math.abs
import kotlin.math.hypot

/** A [sprite] with its middle at a place in a collage. */
internal class Cutout(private val sprite: Sprite, x: Int, y: Int) {
    private val left = x - sprite.width / 2
    private val top = y - sprite.height / 2

    fun colorAt(x: Int, y: Int): Palette {
        val col = x - left
        val row = y - top
        return if (col in 0..<sprite.width && row in 0..<sprite.height) sprite[row, col] else Palette.Clear
    }
}

internal fun Sprite.at(x: Int, y: Int) = Cutout(this, x, y)

/** Lays [cutouts] over each other, the last one in front. */
private fun collage(width: Int, height: Int, vararg cutouts: Cutout) = Sprite.pattern(width, height) { index ->
    cutouts.reversed()
        .map { it.colorAt(index % width, index / width) }
        .firstOrNull { it != Palette.Clear }
        ?: Palette.Clear
}

/** Shows without words what to do in a mission's game. */
internal fun missionBanner(vararg cutouts: Cutout) = Banner(collage(BannerWidth, BannerHeight, *cutouts))

/** The background of a banner. */
internal fun backdrop(paint: (x: Float, y: Float) -> Palette) =
    sketch(BannerWidth, BannerHeight, paint).at(BannerWidth / 2, BannerHeight / 2)

private val Hand = handDrawn(
    """
    ...NN........
    ..NWWN.......
    ..NWWN.......
    ..NWWN.......
    ..NWWN.......
    ..NWWNNN.....
    ..NWWNWWNNN..
    ..NWWNWWNWWN.
    NNNWWNWWNWWN.
    NWNWWWWWWWWWN
    NWWWWWWWWWWWN
    NWWWWWWWWWWWN
    .NWWWWWWWWWWN
    .NWWWWWWWWWN.
    ..NWWWWWWWWN.
    ..NWWWWWWWWN.
    """,
    mapOf('N' to Palette.Navy, 'W' to Palette.OffWhite),
)

/** A finger pressing down here, with a ring around its tip that is wide enough to see what it presses. */
internal fun pressAt(x: Int, y: Int, radius: Float): Array<Cutout> {
    val ring = sketch(width = 32, height = 32) { fromTipX, fromTipY ->
        if (hypot(fromTipX, fromTipY) in radius - 2f..radius) Palette.Yellow else Palette.Clear
    }
    return arrayOf(ring.at(x, y), Hand.at(x + 2, y + 8))
}

internal fun arrowRight(color: Palette) = sketch(width = 14, height = 12) { x, y -> arrow(x, y, color) }

internal fun arrowLeft(color: Palette) = sketch(width = 14, height = 12) { x, y -> arrow(-x, y, color) }

private fun arrow(x: Float, y: Float, color: Palette) = when {
    x > 0f && abs(y) <= 6.5f - x -> color
    x < 0f && abs(y) < 2f -> color
    else -> Palette.Clear
}

/** Reads a picture with a character for every pixel. Any that isn't one of the [colors] is clear. */
private fun handDrawn(picture: String, colors: Map<Char, Palette>): Sprite {
    val rows = picture.trimIndent().lines()
    val width = rows.first().length
    return Sprite.pattern(width, rows.size) { index -> colors[rows[index / width][index % width]] ?: Palette.Clear }
}

@Preview
@Composable
fun MissionBannersPreview() = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (mission in Missions) {
        Canvas(Modifier.size(512.dp, 128.dp)) { drawFitted(mission.start.banner.sprite) }
    }
}

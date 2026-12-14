package com.example.microware.ui.icons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.User
import kotlin.uuid.Uuid

private const val UserIconSide = 6

/** A uuid has 32 nibbles to fill the 36 pixels, so the corners stay empty. */
private val emptyPixels = listOf(0, UserIconSide - 1, UserIconSide * (UserIconSide - 1), UserIconSide * UserIconSide - 1)

/** Every 4 bits of the user's uuid, from the most significant, pick the color of one pixel. */
private val User.iconPixels: List<Palette?>
    get() = uuid.toByteArray()
        .flatMap { byte -> listOf(byte.toInt() shr 4 and 0xF, byte.toInt() and 0xF) }
        .map(Palette::fromCode)
        .toMutableList<Palette?>()
        .apply { emptyPixels.forEach { add(it, null) } }

internal fun DrawScope.drawUserIcon(user: User) {
    val pixel = size.minDimension / UserIconSide
    val origin = Offset(size.width - pixel * UserIconSide, size.height - pixel * UserIconSide) / 2f
    user.iconPixels.forEachIndexed { index, color ->
        if (color == null) return@forEachIndexed
        val cell = Offset((index % UserIconSide).toFloat(), (index / UserIconSide).toFloat())
        drawRect(color.color, topLeft = origin + cell * pixel, size = Size(pixel, pixel))
    }
}

private val sampleUsers = listOf(
    "3f2504e04f8941d39a0c0305e82c3301",
    "9b1deb4d3b7d4bad9bdd2b0d7b3dcb6d",
    "1b9d6bcdbbfd4b2d9b5dab8dfbbd4bed",
    "6ec0bd7f11c043da975e2a8ad9ebae0b",
    "c56a418065aa42eca9455fd21dec0538",
    "00000000000040008000000000000000",
    "ffffffffffff4fffbfffffffffffffff",
    "a8098c1af86e41dabd1a00112444be1e",
).map { User(Uuid.parseHex(it)) }

@Preview
@Composable
internal fun UserIconPreview() = Icon(size = 96.dp) { drawUserIcon(sampleUsers.first()) }

@Preview
@Composable
internal fun UserIconSamplesPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in sampleUsers.chunked(4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (user in row) Icon(size = 48.dp) { drawUserIcon(user) }
            }
        }
    }
}

@Preview
@Composable
internal fun UserIconSizesPreview() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (size in listOf(18.dp, 24.dp, 36.dp, 64.dp)) Icon(size = size) { drawUserIcon(sampleUsers[3]) }
    }
}

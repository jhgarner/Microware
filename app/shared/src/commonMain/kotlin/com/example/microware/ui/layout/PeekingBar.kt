package com.example.microware.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor

/**
 * A bar of [items], each [itemSize] long, running [AlongToolbar]. When they don't all fit, they
 * spread out until the edge cuts one in half, showing that the bar scrolls.
 *
 * Items scroll through the [bleed] past the bar's ends, but rest clear of it once scrolled all the way.
 */
@Composable
fun <T> PeekingBar(
    items: List<T>,
    itemSize: Dp,
    modifier: Modifier = Modifier,
    bleed: EndRoom = EndRoom(),
    itemContent: @Composable (T) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val length = lengthAlongToolbar
        val fits = itemSize * items.size <= length
        val gap = if (fits) 0.dp else peekingGap(length + bleed.end, itemSize, items.size)
        AlongToolbar(
            modifier = Modifier
                .bleedAlongToolbar(bleed)
                .scrollAlongToolbar(rememberScrollState())
                .paddingAlongToolbar(bleed),
            arrangement = Arrangement.spacedBy(gap),
        ) {
            for (item in items) itemContent(item)
        }
    }
}

/** The gap that puts the middle of an item exactly [length] along the bar. */
private fun peekingGap(length: Dp, itemSize: Dp, itemCount: Int): Dp {
    val lengthBeforePeek = length - itemSize / 2
    val wholeItems = floor(lengthBeforePeek / itemSize).coerceAtMost(itemCount - 1f)
    return lengthBeforePeek / wholeItems - itemSize
}

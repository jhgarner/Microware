package com.example.microware.editor.world

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.microware.game.model.Obj
import com.example.microware.ui.components.ItemLook
import com.example.microware.ui.gestures.DragSource
import com.example.microware.ui.gestures.DragTarget
import kotlin.math.min
import kotlin.math.roundToInt

val ObjectLook = ItemLook<Obj>(size = { DpSize(64.dp, 64.dp) }, preview = { ItemPreview(it) })

@Composable
fun ObjectTable(
    items: List<Obj>,
    dragSource: DragSource<Obj>,
    dragTarget: DragTarget<Obj>,
    sourceId: Any,
) = ObjectLook.Grid(items, dragSource, dragTarget, sourceId)

@Composable
private fun ItemPreview(obj: Obj) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(6.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scale = min(
                size.width / obj.sprite.width,
                size.height / obj.sprite.height
            )
            val width = (obj.sprite.width * scale).roundToInt().coerceAtLeast(1)
            val height = (obj.sprite.height * scale).roundToInt().coerceAtLeast(1)
            drawImage(
                image = obj.sprite.bitmap,
                dstOffset = IntOffset(
                    ((size.width - width) / 2f).roundToInt(),
                    ((size.height - height) / 2f).roundToInt()
                ),
                dstSize = IntSize(width, height),
                filterQuality = FilterQuality.None
            )
        }
    }
}

package com.example.microware.community

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import com.example.microware.core.BannerHeight
import com.example.microware.core.BannerWidth
import com.example.microware.util.toDp
import com.example.microware.util.toPx

@Composable
fun DrawBanner(banner: Banner) {
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val scale = minOf(
            (maxWidth.toPx() / BannerWidth).toInt(),
            (maxHeight.toPx() / BannerHeight).toInt(),
        )
        val canvasSize = IntSize(BannerWidth * scale, BannerHeight * scale)
        val canvasWidth = canvasSize.width.toDp()
        val canvasHeight = canvasSize.height.toDp()
        Canvas(modifier = Modifier.requiredSize(canvasWidth, canvasHeight)) {
            drawImage(
                image = banner.sprite.bitmap,
                dstSize = canvasSize,
                filterQuality = FilterQuality.None,
            )
        }
    }
}
package com.example.microware.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

@Composable
fun LibraryTarget(foreground: Color) {
    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        val strokeWidth = 2.dp.toPx()
        val bookWidth = size.width * .18f
        val bottom = size.height * .88f
        val cornerRadius = CornerRadius(strokeWidth * 1.5f)

        fun drawBook(centerX: Float, top: Float, rotation: Float = 0f) {
            rotate(rotation, pivot = Offset(centerX, bottom)) {
                drawRoundRect(
                    color = foreground,
                    topLeft = Offset(centerX - bookWidth / 2f, top),
                    size = Size(bookWidth, bottom - top),
                    cornerRadius = cornerRadius,
                    style = Stroke(strokeWidth),
                )
            }
        }

        drawBook(size.width * .86f, size.height * .23f, rotation = -10f)
        drawBook(size.width * .18f, size.height * .16f)
        drawBook(size.width * .38f, size.height * .22f)
        drawBook(size.width * .58f, size.height * .14f)
    }
}

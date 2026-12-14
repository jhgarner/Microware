package com.example.microware.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.ui.icons.drawWinIcon

private val desaturateFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.5f) })

@Composable
internal fun IconButton(
    description: String = "",
    modifier: Modifier = Modifier,
    padding: Dp = 4.dp,
    selected: Boolean = false,
    enabled: Boolean = true,
    aspectRatio: Float? = 1f,
    enabledBorder: Boolean = enabled,
    onClick: () -> Unit,
    icon: DrawScope.(Float) -> Unit,
) {
    val iconAnimation = remember { Animatable(0f) }
    var animationRequest by remember { mutableStateOf(0) }

    LaunchedEffect(animationRequest) {
        iconAnimation.snapTo(0f)
        iconAnimation.animateTo(
            1f,
            animationSpec = tween(durationMillis = 800, easing = LinearEasing),
        )
    }

    Button(
        onClick = {
            animationRequest++
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .padding(padding)
            .semantics {
                contentDescription = description
            },
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Palette.LightGray.color else Palette.OffWhite.color,
            contentColor = Color.Black,
            disabledContainerColor = Palette.OffWhite.color,
        ),
        border = BorderStroke(
            2.dp,
            if (enabledBorder) Color.Black else Palette.LightGray.color,
        ),
        shape = RectangleShape,
        contentPadding = PaddingValues(8.dp),
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .wrapContentSize(Alignment.Center)
                .graphicsLayer {
                    if (!enabled) colorFilter = desaturateFilter
                }
                .then(aspectRatio?.let { Modifier.aspectRatio(it) } ?: Modifier),
        ) {
            icon(iconAnimation.value)
        }
    }
}

@Preview
@Composable
private fun Standard() {
    Column(Modifier.background(Palette.OffWhite.color).padding(20.dp)) {
        IconButton(modifier = Modifier.size(100.dp), onClick = {}) {
            drawWinIcon(0f)
        }
        IconButton(selected = true, modifier = Modifier.size(100.dp), onClick = {}) {
            drawWinIcon(0f)
        }
        IconButton(enabled = false, modifier = Modifier.size(100.dp), onClick = {}) {
            drawWinIcon(0f)
        }
    }
}

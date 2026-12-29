package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import com.example.microware.Palette

internal fun DrawScope.drawCollisionIcon() {
    drawCollisionIcon(0f)
}

internal fun DrawScope.drawCollisionIcon(t: Float) {
    val separation = animate(t, 0f) {
        anim(.45f, 0.4f)
        anim(.05f, .15f)
        anim(.35f, .3f)
        anim(.0f, .15f)
    }
    drawCircle(
        Palette.Cyan.color,
        size.minDimension * .22f,
        Offset(size.width * (.29f - separation), size.height * .36f),
    )
    drawCircle(
        Palette.Red.color,
        size.minDimension * .22f,
        Offset(size.width * (.71f + separation), size.height * .36f),
    )
    drawArrow(start = Offset(.08f, .8f), end = Offset(.42f, .8f))
    drawArrow(start = Offset(.92f, .8f), end = Offset(.58f, .8f))
}

@Preview
@Composable
fun CollisionIconPreview() = Icon { drawCollisionIcon() }

@Preview
@Composable
fun CollisionAnimationPreview() = Animated { drawCollisionIcon(it) }

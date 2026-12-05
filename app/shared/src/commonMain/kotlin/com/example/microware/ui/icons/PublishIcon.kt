package com.example.microware.ui.icons

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.tooling.preview.Preview
import com.example.microware.Palette
import kotlin.math.cos

internal fun DrawScope.drawPublishIcon(t: Float = 0f) {
    val drift = animate(t) {
        anim(1f, .4f)
        anim(0f, .4f)
        hold()
    }
    val strokeWidth = size.minDimension * .035f
    val stroke = Stroke(strokeWidth, cap = StrokeCap.Round)
    translate(top = -drift * size.height * .025f + size.height * .04f) {
        rotate(-18f + drift * 6f) {
            drawLine(
                Palette.Navy.color,
                fromPercents(Offset(.25f, .59f)),
                fromPercents(Offset(.75f, .59f)),
                strokeWidth = strokeWidth * 2f,
            )
            for (x in listOf(.08f, .65f)) {
                val panel = fromPercents(Rect(Offset(x, .46f), Size(.27f, .26f)))
                within(panel.inflate(strokeWidth / 2f)) {
                    inset(strokeWidth / 2f) {
                        drawSolarPanel(strokeWidth, tilt = drift * 1.2f)
                    }
                }
            }
            drawRoundRect(
                Palette.Yellow.color,
                fromPercents(Offset(.39f, .43f)),
                fromPercents(Size(.22f, .32f)),
                cornerRadius = CornerRadius(size.minDimension * .04f),
            )
            drawRoundRect(
                Palette.Navy.color,
                fromPercents(Offset(.39f, .43f)),
                fromPercents(Size(.22f, .32f)),
                cornerRadius = CornerRadius(size.minDimension * .04f),
                style = stroke,
            )
            drawLine(
                Palette.Navy.color,
                fromPercents(Offset(.5f, .39f)),
                fromPercents(Offset(.5f, .43f)),
                strokeWidth = strokeWidth,
            )
            drawArc(
                Palette.OffWhite.color,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = fromPercents(Offset(.35f, .09f)),
                size = fromPercents(Size(.30f, .30f)),
            )
            drawArc(
                Palette.Navy.color,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = fromPercents(Offset(.35f, .09f)),
                size = fromPercents(Size(.30f, .30f)),
                style = stroke,
            )
            drawLine(
                Palette.Navy.color,
                fromPercents(Offset(.5f, .31f)),
                fromPercents(Offset(.5f, .21f)),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
            drawCircle(
                Palette.Orange.color,
                radius = strokeWidth,
                center = fromPercents(Offset(.5f, .21f)),
            )
            repeat(3) { wave ->
                val progress = (t + wave / 3f + 1f / 6f) % 1f
                val radius = .06f + .18f * progress
                val opacity = (progress / .15f).coerceIn(0f, 1f) *
                    ((1f - progress) / .4f).coerceIn(0f, 1f)
                drawArc(
                    Palette.Cyan.color.copy(alpha = opacity),
                    startAngle = 230f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = fromPercents(Offset(.5f - radius, .24f - radius)),
                    size = fromPercents(Size(radius * 2f, radius * 2f)),
                    style = stroke,
                )
            }
        }
    }
}

private fun DrawScope.drawSolarPanel(strokeWidth: Float, tilt: Float) {
    val height = size.height * cos(tilt)
    val panel = Rect(Offset(0f, (size.height - height) / 2f), Size(size.width, height))
    drawRect(Palette.Cyan.color, panel.topLeft, panel.size)
    drawRect(Palette.Navy.color, panel.topLeft, panel.size, style = Stroke(strokeWidth))
    for (column in 1..2) {
        val x = size.width * column / 3f
        drawLine(Palette.Navy.color, Offset(x, panel.top), Offset(x, panel.bottom), strokeWidth * .6f)
    }
    drawLine(Palette.Navy.color, panel.centerLeft, panel.centerRight, strokeWidth * .6f)
}

@Preview
@Composable
private fun PublishIconPreview() = Icon { drawPublishIcon() }

@Preview
@Composable
private fun PublishIconAnimationPreview() = Animated { drawPublishIcon(it) }

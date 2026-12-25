package com.example.microware.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.ui.icons.drawDecrementIcon
import com.example.microware.ui.icons.drawIncrementIcon

private val IncrementButtonWidth = 36.dp
private val IncrementButtonHeight = 42.dp

enum class IntegerSliderDimension {
    Width,
    Height,
    X,
    Y,
    Speed,
    BrushSize;

    val label: String
        get() = if (this == BrushSize) "Brush size" else name
}

@Composable
fun IntegerSliderControl(
    dimension: IntegerSliderDimension,
    value: Int?,
    maxValue: Int,
    onValueChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Palette = Palette.Navy,
    inactiveColor: Palette = Palette.LightGray,
    allowInfinity: Boolean = false,
    minValue: Int = 1,
) = IntegerSliderControl(
    label = dimension.label,
    value = value,
    maxValue = maxValue,
    onValueChange = onValueChange,
    modifier = modifier,
    activeColor = activeColor,
    inactiveColor = inactiveColor,
    allowInfinity = allowInfinity,
    minValue = minValue,
) { drawDimensionIcon(dimension, activeColor.color) }

@Composable
fun IntegerSliderControl(
    label: String,
    value: Int?,
    maxValue: Int,
    onValueChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Palette = Palette.Navy,
    inactiveColor: Palette = Palette.LightGray,
    allowInfinity: Boolean = false,
    minValue: Int = 1,
    icon: DrawScope.() -> Unit,
) {
    require(maxValue >= minValue) { "maxValue must be at least minValue" }
    require(allowInfinity || value != null) { "value cannot be infinity for this slider" }
    val finiteValue = value?.coerceIn(minValue, maxValue)
    val hasPreviousValue = finiteValue != minValue
    val hasNextValue = finiteValue != null && (finiteValue < maxValue || allowInfinity)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
    ) {
        Row(
            modifier = Modifier.height(IncrementButtonHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SliderIcon(label, icon)
            IconButton(
                description = "Decrease ${label.lowercase()}",
                onClick = {
                    onValueChange(if (finiteValue == null) maxValue else finiteValue - 1)
                },
                enabled = hasPreviousValue,
                modifier = Modifier
                    .requiredSize(IncrementButtonWidth, IncrementButtonHeight)
                    .align(Alignment.Bottom),
            ) { _ -> drawDecrementIcon() }
        }
        IntegerSlider(
            value = finiteValue,
            maxValue = maxValue,
            onValueChange = onValueChange,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            allowInfinity = allowInfinity,
            minValue = minValue,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            description = "Increase ${label.lowercase()}",
            onClick = { onValueChange(finiteValue?.takeIf { it < maxValue }?.plus(1)) },
            enabled = hasNextValue,
            modifier = Modifier
                .requiredSize(IncrementButtonWidth, IncrementButtonHeight)
                .align(Alignment.Bottom),
        ) { _ -> drawIncrementIcon() }
    }
}

@Composable
private fun RowScope.SliderIcon(label: String, icon: DrawScope.() -> Unit) {
    Canvas(
        modifier = Modifier
            .size(24.dp)
            .align(Alignment.CenterVertically)
            .semantics { contentDescription = label },
        onDraw = icon,
    )
}

@Preview
@Composable
fun SliderPreviews() {
    @Composable
    fun control(value: Int?, maxValue: Int) {
        var v by remember { mutableStateOf(value) }
        IntegerSliderControl(
            dimension = IntegerSliderDimension.Speed,
            value = v,
            maxValue = maxValue,
            onValueChange = { v = it },
        )
    }
    Column(modifier = Modifier.background(color = Palette.OffWhite.color)) {
        control(
            value = 1,
            maxValue = 2000,
        )
        control(
            value = 2,
            maxValue = 2000,
        )
        control(
            value = 10,
            maxValue = 2000,
        )
        control(
            value = 88,
            maxValue = 2000,
        )
        control(
            value = 200,
            maxValue = 2000,
        )
        control(
            value = 999,
            maxValue = 2000,
        )
        control(
            value = 1000,
            maxValue = 2000,
        )
        control(
            value = 9999,
            maxValue = 10000,
        )
        control(
            value = 99999,
            maxValue = 100000,
        )
    }
}

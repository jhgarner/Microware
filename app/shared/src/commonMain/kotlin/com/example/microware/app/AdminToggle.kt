package com.example.microware.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.AdminMode
import com.example.microware.ui.components.IconCheckbox
import com.example.microware.ui.icons.drawCrownIcon

/** Lets an admin act as the owner of every community and game for the rest of the session. */
@Composable
fun AdminToggle(mode: AdminMode, onModeChange: (AdminMode) -> Unit, modifier: Modifier = Modifier) {
    if (mode == AdminMode.Unavailable) return
    val twinkle by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2400, easing = LinearEasing)),
    )
    IconCheckbox(
        description = "Admin mode",
        checked = mode == AdminMode.On,
        onCheckedChange = { onModeChange(if (it) AdminMode.On else AdminMode.Off) },
        modifier = modifier.size(104.dp, 64.dp),
    ) {
        drawCrownIcon(if (mode == AdminMode.On) twinkle else 0f)
    }
}

@Preview
@Composable
internal fun AdminTogglePreview() {
    Column {
        AdminToggle(AdminMode.Off, {})
        AdminToggle(AdminMode.On, {})
    }
}

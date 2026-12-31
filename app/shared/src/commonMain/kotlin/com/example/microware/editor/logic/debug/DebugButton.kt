package com.example.microware.editor.logic.debug

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.microware.editor.logic.circuit.Flow
import com.example.microware.editor.logic.circuit.TriggerCasing
import com.example.microware.editor.logic.circuit.chip
import com.example.microware.ui.icons.drawBugIcon

/** As wide as fits beside the trigger's chip on a phone. */
private val ButtonSize = DpSize(width = 40.dp, height = 48.dp)

/** A loose chip that asks to be taken along to the player, telling [onClick] where in the window it is. */
@Composable
internal fun DebugButton(modifier: Modifier = Modifier, onClick: (Offset) -> Unit) {
    var position by remember { mutableStateOf(Offset.Zero) }
    Canvas(
        modifier
            .size(ButtonSize)
            .onGloballyPositioned { position = it.positionInWindow() }
            .semantics { contentDescription = "Debug logic" }
            .clickable { onClick(position) }
            .chip(TriggerCasing, Flow.Down)
            .padding(2.dp),
    ) { drawBugIcon() }
}

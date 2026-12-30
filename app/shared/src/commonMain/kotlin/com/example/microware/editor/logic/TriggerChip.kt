package com.example.microware.editor.logic

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import com.example.microware.editor.logic.circuit.Antenna
import com.example.microware.editor.logic.circuit.Flow
import com.example.microware.editor.logic.circuit.TriggerCasing
import com.example.microware.editor.logic.circuit.chip
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark
import com.example.microware.ui.components.IconButton
import com.example.microware.ui.icons.drawCollisionIcon
import com.example.microware.ui.icons.drawPressIcon
import com.example.microware.ui.icons.drawReleaseIcon
import com.example.microware.ui.icons.drawSeparationIcon
import com.example.microware.ui.icons.drawStartIcon

/** A kind of trigger to choose, starting out [blank]. */
private class TriggerChoice(
    val description: String,
    val blank: Trigger,
    val icon: DrawScope.(Float) -> Unit,
) {
    fun makes(trigger: Trigger?) = blank::class.isInstance(trigger)
}

private val TriggerChoices = listOf(
    TriggerChoice("Game start trigger", Trigger.Start) { drawStartIcon(it) },
    TriggerChoice("Press trigger", Trigger.Press(TagFilter.Empty)) { drawPressIcon(it) },
    TriggerChoice("Release trigger", Trigger.Release(TagFilter.Empty)) { drawReleaseIcon(it) },
    TriggerChoice("Collision trigger", Trigger.Collision(TagFilter.Empty, TagFilter.Empty)) { drawCollisionIcon(it) },
    TriggerChoice("Separation trigger", Trigger.Separation(TagFilter.Empty, TagFilter.Empty)) {
        drawSeparationIcon(it)
    },
)

internal val TriggerChoiceCount = TriggerChoices.size

/** The chip that picks up on [trigger] happening, along with everything there is to choose about it. */
@Composable
internal fun TriggerChip(
    trigger: Trigger?,
    usedTags: Set<LogicTag>,
    buttonSize: Dp,
    buttonSpacing: Dp,
    onChange: (Trigger) -> Unit,
) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Antenna()
    Column(Modifier.chip(TriggerCasing, Flow.Down), horizontalAlignment = Alignment.CenterHorizontally) {
        TriggerButtons(trigger, buttonSize, buttonSpacing, onChange)
        AnimatedContent(trigger, contentKey = { it?.let { trigger -> trigger::class } }) {
            if (it != null) TriggerParameters(it, usedTags, onChange)
        }
    }
}

@Composable
private fun TriggerButtons(
    trigger: Trigger?,
    buttonSize: Dp,
    spacing: Dp,
    onSelect: (Trigger) -> Unit,
) = Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
    for (choice in TriggerChoices) {
        IconButton(
            description = choice.description,
            modifier = Modifier.size(buttonSize)
                .landmark(Landmark.NewTrigger(choice.blank::class).takeIf { trigger == null }),
            selected = choice.makes(trigger),
            onClick = { onSelect(choice.blank) },
            icon = choice.icon,
        )
    }
}

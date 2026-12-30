package com.example.microware.editor.logic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.microware.Palette
import com.example.microware.editor.logic.circuit.circuitBoard
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.guide.Landmark
import com.example.microware.guide.landmark
import com.example.microware.ui.components.IconPopupButton
import com.example.microware.ui.components.IntegerSliderControl
import com.example.microware.ui.icons.drawLogicTags
import com.example.microware.ui.icons.drawNumberIcon
import com.example.microware.ui.icons.drawTrigger

private const val MaxCollisionCount = 100

/** The same as the padding that an icon button already has. */
private val ParameterPadding = 4.dp

/** What there is to choose about [trigger], apart from what kind it is. */
@Composable
internal fun TriggerParameters(
    trigger: Trigger,
    usedTags: Set<LogicTag>,
    onChange: (Trigger) -> Unit,
) = when (trigger) {
    Trigger.Start -> Unit
    is Trigger.Press -> TriggerTagPicker(trigger.target, usedTags, Landmark.TriggerTags) {
        onChange(Trigger.Press(it))
    }

    is Trigger.Release -> TriggerTagPicker(trigger.target, usedTags, Landmark.TriggerTags) {
        onChange(Trigger.Release(it))
    }

    is Trigger.Collision -> ContactParameters(
        trigger = trigger,
        usedTags = usedTags,
        createTrigger = Trigger::Collision,
        onChange = onChange,
    )

    is Trigger.Separation -> ContactParameters(
        trigger = trigger,
        usedTags = usedTags,
        createTrigger = Trigger::Separation,
        onChange = onChange,
    )
}

@Composable
private fun TriggerTagPicker(
    filter: TagFilter,
    usedTags: Set<LogicTag>,
    landmark: Landmark,
    onChange: (TagFilter) -> Unit,
) = TagFilterPicker(filter, usedTags, Modifier.padding(ParameterPadding).landmark(landmark), onChange)

@Composable
private fun ContactParameters(
    trigger: Trigger.Contact,
    usedTags: Set<LogicTag>,
    createTrigger: (TagFilter, TagFilter, Int) -> Trigger,
    onChange: (Trigger) -> Unit,
) = Row(verticalAlignment = Alignment.CenterVertically) {
    fun change(
        firstTarget: TagFilter = trigger.firstTarget,
        secondTarget: TagFilter = trigger.secondTarget,
        count: Int = trigger.firstTargetCount,
    ) = onChange(createTrigger(firstTarget, secondTarget, count))

    ContactCountPicker(trigger.firstTargetCount, trigger.firstTarget) { change(count = it) }
    TriggerTagPicker(trigger.firstTarget, usedTags, Landmark.TriggerTags) {
        change(firstTarget = it)
    }
    Canvas(Modifier.padding(ParameterPadding).size(32.dp)) { drawTrigger(trigger) }
    TriggerTagPicker(trigger.secondTarget, usedTags, Landmark.SecondTriggerTags) {
        change(secondTarget = it)
    }
}

@Composable
private fun ContactCountPicker(
    count: Int,
    counted: TagFilter,
    onChange: (Int) -> Unit,
) {
    val textMeasurer = rememberTextMeasurer()
    IconPopupButton(
        description = "Colliding objects needed: $count",
        modifier = Modifier.size(48.dp),
        icon = { drawNumberIcon(count, textMeasurer) },
    ) {
        IntegerSliderControl(
            label = "Colliding objects needed",
            value = count,
            maxValue = MaxCollisionCount,
            onValueChange = { onChange(it!!) },
            modifier = Modifier.width(280.dp).padding(8.dp),
            activeColor = Palette.Black,
        ) { drawLogicTags(counted.tags) }
    }
}

@Preview(widthDp = 360)
@Composable
fun CollisionTriggerParametersPreview() {
    var trigger: Trigger by remember {
        mutableStateOf(
            Trigger.Collision(
                firstTarget = TagFilter(LogicTag(0), LogicTag(5)),
                secondTarget = TagFilter(LogicTag(9)),
                firstTargetCount = 2,
            ),
        )
    }
    Box(Modifier.circuitBoard().padding(8.dp)) {
        TriggerChip(trigger, usedTags = emptySet(), buttonSize = 48.dp, buttonSpacing = 0.dp) { trigger = it }
    }
}

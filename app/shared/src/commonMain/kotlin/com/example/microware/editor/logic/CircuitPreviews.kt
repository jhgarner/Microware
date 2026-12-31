package com.example.microware.editor.logic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import com.example.microware.Palette
import com.example.microware.editor.logic.circuit.circuitBoard
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Parameter
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.ui.gestures.DragController
import com.example.microware.ui.layout.Insets
import com.example.microware.ui.layout.LocalInsets

private val Ship = TagFilter(LogicTag(2))
private val Rock = TagFilter(LogicTag(9), LogicTag(20))

private val SampleLogics = listOf(
    Logic(Trigger.Start, listOf(Action.Move(Rock, Direction.S, 50))),
    Logic(Trigger.Press(Ship), listOf(Action.MoveTo(Ship, Rock, 200), Action.Win)),
    Logic(
        Trigger.Collision(Ship, Rock, firstTargetCount = 2),
        listOf(
            Action.Move(Parameter.SecondTarget, Direction.N, 20),
            Action.MoveWithin(Ship, TagFilter.Empty, null),
            Action.Lose,
        ),
    ),
    Logic(Trigger.Release(TagFilter.Empty)),
    Logic(Trigger.Start, List(6) { Action.MoveTo(Ship, Rock, 50) }),
)

@Preview(widthDp = 360, heightDp = 640)
@Composable
fun LogicTablePreview() = BoxWithConstraints(Modifier.fillMaxSize().background(Palette.OffWhite.color)) {
    LogicTable(SampleLogics, remember { DragController() }, LogicListDragSource)
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
fun LogicBuilderPreview() = BuilderPreview(SampleLogics[2])

@Preview(widthDp = 700, heightDp = 340)
@Composable
fun WideLogicBuilderPreview() = BuilderPreview(SampleLogics[1])

@Preview(widthDp = 360, heightDp = 500)
@Composable
fun NewLogicPreview() = BuilderPreview(null)

@Composable
private fun BuilderPreview(initial: Logic?) {
    var logic by remember { mutableStateOf(initial) }
    CompositionLocalProvider(LocalInsets provides Insets(WindowInsets(0), LocalDensity.current)) {
        Box(Modifier.fillMaxSize().circuitBoard()) {
            LogicBuilder(
                logic = logic,
                usedTags = emptySet(),
                create = { logic = Logic(it) },
                update = { event -> logic = logic?.let(event::modifyLogic) },
                onDebug = {},
            )
        }
    }
}

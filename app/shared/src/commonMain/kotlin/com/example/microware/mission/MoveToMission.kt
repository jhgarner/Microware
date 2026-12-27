package com.example.microware.mission

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.microware.Palette
import com.example.microware.game.model.Action
import com.example.microware.game.model.Game
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.game.model.TagFilter
import com.example.microware.game.model.Trigger
import com.example.microware.game.model.World
import com.example.microware.game.model.WorldHeight
import com.example.microware.game.model.WorldWidth
import kotlin.math.abs
import kotlin.math.hypot
import kotlinx.collections.immutable.persistentListOf

private val Ball = ObjectPlan(
    tag = LogicTag(8),
    sketch = sketch { x, y ->
        when {
            hypot(x, y) > 9f -> Palette.Clear
            hypot(x + 3f, y + 3f) < 2.5f -> Palette.OffWhite
            else -> Palette.Orange
        }
    },
    area = Rect(center = Offset(64f, 204f), radius = 28f),
)

private val Goal = ObjectPlan(
    tag = LogicTag(23),
    sketch = sketch { x, y ->
        when {
            y < -7f || abs(x) > 7f -> Palette.Red
            (x + 9.5f) % 4 == 1f || (y + 9.5f) % 4 == 1f -> Palette.OffWhite
            else -> Palette.Clear
        }
    },
    area = Rect(center = Offset(64f, 52f), radius = 28f),
)

private val Field = Obj(
    offset = Offset.Zero,
    sprite = sketch(WorldWidth, WorldHeight) { x, y ->
        val fromEdge = minOf(WorldWidth / 2 - abs(x), WorldHeight / 2 - abs(y))
        when {
            fromEdge < 6f -> Palette.Forest
            fromEdge < 8f || abs(y) < 1f || hypot(x, y) in 26f..28f -> Palette.OffWhite
            else -> Palette.Forest
        }
    },
)

private val WinInGoal = Logic(
    trigger = Trigger.Collision(TagFilter(Ball.tag), TagFilter(Goal.tag)),
    actions = listOf(Action.Win),
)

/**
 * A game lasts 3 seconds. At the minimum speed the ball reaches the goal from even the far corners
 * of their areas with a second to spare, unlike at the 50 a new movement starts with.
 */
private val SlideToGoal = RulePlan(
    trigger = Trigger.Release(TagFilter(Ball.tag)),
    actions = listOf(Action.MoveTo(TagFilter(Ball.tag), TagFilter(Goal.tag), speed = 150)),
    speeds = 100..300,
)

private val TapBallIntoGoal = missionBanner(
    backdrop { x, y ->
        val fromEdge = minOf(64f - abs(x), 16f - abs(y))
        if (fromEdge in 2f..3f || abs(x) < 1f) Palette.OffWhite else Palette.Forest
    },
    Ball.sketch.at(24, 16),
    *pressAt(24, 16, radius = 13f),
    Goal.sketch.at(104, 16),
)

/** Tapping a ball slides it into a goal, which teaches moving one object to another and how fast. */
val MoveToMission = Mission(
    id = "move-to",
    banner = TapBallIntoGoal,
    start = Game(world = World(persistentListOf(Field)), logics = persistentListOf(WinInGoal)),
    parts = listOf(Ball, Goal, SlideToGoal),
)

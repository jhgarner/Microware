package com.example.microware.mission

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.microware.Palette
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
import com.example.microware.game.model.Game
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

private val Arrow = ObjectPlan(
    tag = LogicTag(8),
    sketch = sketch { x, y ->
        when {
            y < -2f && abs(x) < (y + 10f) * .8f -> Palette.DarkGray
            y > 4f && abs(x) in 1f..4f -> Palette.Red
            y >= -2f && abs(x) < 1f -> Palette.Orange
            else -> Palette.Clear
        }
    },
    area = Rect(center = Offset(88f, 182f), radius = 14f),
)

/** Starts far enough left that there is time to aim before it passes over the bow. */
private val Target = ObjectPlan(
    tag = LogicTag(23),
    sketch = sketch { x, y ->
        when (hypot(x, y)) {
            in 0f..3f, in 6f..9.5f -> Palette.Red
            in 3f..6f -> Palette.OffWhite
            else -> Palette.Clear
        }
    },
    area = Rect(center = Offset(24f, 60f), radius = 14f),
)

private val Bow = Obj(
    offset = Offset(66f, 188f),
    sprite = sketch(width = 44, height = 24) { x, y ->
        when {
            hypot(x / 21f, (y - 9f) / 20f) in .85f..1f && y < 10f -> Palette.Rust
            y in 8f..10f && abs(x) < 20f -> Palette.OffWhite
            else -> Palette.Clear
        }
    },
)

private val TagBow = TagPlan(Bow, LogicTag(26))

private val Meadow = Obj(
    offset = Offset.Zero,
    sprite = sketch(WorldWidth, WorldHeight) { x, y ->
        when {
            hypot(x / 2f + 20f, y - 90f) < 26f || y > 84f -> Palette.Forest
            hypot(x - 26f, (y + 100f) * 2f) < 20f || hypot(x - 40f, (y + 96f) * 2f) < 16f -> Palette.OffWhite
            else -> Palette.Cyan
        }
    },
)

private val DriftAcross = RulePlan(
    trigger = Trigger.Start,
    actions = listOf(Action.Move(TagFilter(Target.tag), Direction.E, speed = 50)),
)

private val Shoot = RulePlan(
    trigger = Trigger.Release(TagFilter(TagBow.tag)),
    actions = listOf(Action.Move(TagFilter(Arrow.tag), Direction.N, speed = 300)),
    speeds = 200..600,
)

private val HitTarget = RulePlan(
    trigger = Trigger.Collision(TagFilter(Arrow.tag), TagFilter(Target.tag)),
    actions = listOf(Action.Win),
)

/**
 * Tapping a bow shoots an arrow at a passing target, which teaches moving in a direction, acting
 * as soon as the game starts, and winning when objects touch.
 */
val ArrowMission = Mission(
    id = "arrow",
    start = Game(world = World(persistentListOf(Meadow, Bow)), logics = persistentListOf()),
    parts = listOf(TagBow, Arrow, Target, DriftAcross, Shoot, HitTarget),
)

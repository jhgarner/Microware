package com.example.microware.mission

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.microware.Palette
import com.example.microware.game.model.Action
import com.example.microware.game.model.Direction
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
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.collections.immutable.persistentListOf

/** Shared by everything the ship flies past, so that a single rule can move it all. */
private val Drifting = LogicTag(13)

/** Light enough for asteroids drawn in the brush's first color to stand out. */
private val Space = Obj(
    offset = Offset.Zero,
    sprite = sketch(WorldWidth, WorldHeight) { x, y ->
        when {
            hypot(x - 58f, y + 116f) < 30f -> Palette.Tan
            abs(hypot(x - 58f, (y + 116f) * 2f) - 42f) < 2f -> Palette.Pink
            else -> Palette.Purple
        }
    },
)

/** Where the asteroids scatter, which is below the astronaut and clear of the ship. */
private val Stars = Obj(
    offset = Offset(0f, 48f),
    sprite = sketch(width = WorldWidth, height = 148) { x, y ->
        val noise = (sin(x * 12.9898 + y * 78.233) * 43758.5453).mod(1.0)
        if (noise < .004) Palette.OffWhite else Palette.Clear
    },
    tags = setOf(LogicTag(24)),
)

/**
 * Where to hold a finger, with room to stray up and down while dodging. Asteroids hardly ever reach
 * the very edges of the world, so the ship stays away from them to leave no safe spot.
 */
private val Ship = Obj(
    offset = Offset(20f, 204f),
    sprite = sketch(width = 88, height = 48, ::paintShip),
)

private fun paintShip(x: Float, y: Float): Palette {
    val fromEnd = 44f - abs(x)
    return when {
        hypot(maxOf(24f - fromEnd, 0f), y) > 24f -> Palette.Clear
        hypot(abs(x).mod(20f) - 10f, y) < 6f -> Palette.Cyan
        abs(y) > 18f -> Palette.Red
        else -> Palette.LightGray
    }
}

private val TagShip = TagPlan(Ship, LogicTag(26))

private val Asteroid = ObjectPlan(
    tag = LogicTag(8),
    sharedTag = Drifting,
    sketch = sketch { x, y ->
        val edge = 8.5f + sin(atan2(y, x) * 5f)
        when {
            hypot(x, y) > edge -> Palette.Clear
            hypot(x + 3f, y + 2f) < 2.5f || hypot(x - 3.5f, y - 3f) < 2f -> Palette.Rust
            else -> Palette.Maroon
        }
    },
    area = Rect(center = Offset(28f, 80f), radius = 14f),
)

private val MoreAsteroids = SwarmPlan(
    original = Asteroid,
    areas = listOf(Offset(94f, 76f), Offset(62f, 112f), Offset(30f, 150f), Offset(98f, 160f))
        .map { Rect(center = it, radius = 14f) },
)

private val Astronaut = ObjectPlan(
    tag = LogicTag(23),
    sharedTag = Drifting,
    sketch = sketch { x, y ->
        when {
            hypot(x / 1.4f, y + 4f) < 2.8f -> Palette.Cyan
            hypot(x, y + 4f) < 5.8f -> Palette.OffWhite
            abs(x) < 1.5f && y in 3f..5f -> Palette.Red
            abs(x) < 4f && y in 1f..6f -> Palette.OffWhite
            abs(x) < 8f && y in 2f..4f -> Palette.LightGray
            abs(x) in 1f..4f && y > 6f -> Palette.LightGray
            else -> Palette.Clear
        }
    },
    area = Rect(left = 24f, top = 12f, right = 104f, bottom = 36f),
)

private val Scatter = Logic(
    trigger = Trigger.Start,
    actions = listOf(Action.MoveWithin(TagFilter(Asteroid.tag), TagFilter(Stars.tags), speed = null)),
)

private val Rescue = Logic(
    trigger = Trigger.Collision(TagFilter(Astronaut.tag), TagFilter(TagShip.tag)),
    actions = listOf(
        Action.Move(TagFilter(Astronaut.tag), Direction.S, speed = 0),
        Action.Win,
    ),
)

/** At the minimum speed the astronaut reaches the ship with a second to spare for finding a way through. */
private val Fly = RulePlan(
    trigger = Trigger.Press(TagFilter(TagShip.tag)),
    actions = listOf(Action.Move(TagFilter(Drifting), Direction.S, speed = 120)),
    speeds = 100..200,
)

/** Losing leaves the player without a ship, so that it is clear what happened. */
private val RunAway = listOf(
    Action.Move(TagFilter(TagShip.tag), Direction.S, speed = 50),
    Action.Lose,
)

private val LetGo = RulePlan(
    trigger = Trigger.Release(TagFilter(TagShip.tag)),
    actions = RunAway,
)

private val Crash = RulePlan(
    trigger = Trigger.Press(TagFilter(Asteroid.tag)),
    actions = RunAway,
)

/** The arrows are on the ship, since the finger has to dodge without leaving it. */
private val HoldAndDodge = missionBanner(
    backdrop { _, _ -> Palette.Purple },
    sketch(width = 88, height = 30) { x, y ->
        if (abs(x) < 22f && abs(y) < 10f) Palette.LightGray else paintShip(x, y * 1.6f)
    }.at(64, 16),
    arrowLeft(Palette.Navy).at(45, 16),
    arrowRight(Palette.Navy).at(83, 16),
    *pressAt(64, 14, radius = 9f),
    Asteroid.sketch.at(10, 10),
    Asteroid.sketch.at(118, 22),
)

/**
 * Holding a finger on a ship flies it past asteroids, which the finger has to dodge without letting
 * go, to pick up an astronaut. This teaches sharing tags: one rule moves everything there is, and one more makes every
 * asteroid dangerous. The scattering and the rescue use what earlier missions taught, so they are
 * there from the start.
 *
 * The astronaut has to reach the ship, since one that could be tapped would be won right away.
 */
val SpaceMission = Mission(
    id = "space",
    banner = HoldAndDodge,
    start = Game(
        world = World(persistentListOf(Space, Stars, Ship)),
        logics = persistentListOf(Scatter, Rescue),
    ),
    parts = listOf(TagShip, Asteroid, MoreAsteroids, Astronaut, Fly, LetGo, Crash),
)

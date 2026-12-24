package com.example.microware.mission

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.microware.editor.GameEditorPage
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.game.model.Game
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.game.sprite.Sprite
import com.example.microware.guide.Cue
import com.example.microware.guide.Landmark
import com.example.microware.guide.Step

/**
 * An object to make: anything drawn over the [sketch], tagged with [tag] and centered in [area]. The
 * [tag] tells it apart from other plans, unlike the [sharedTag] it can have in common with them.
 */
internal class ObjectPlan(
    val tag: LogicTag,
    val sketch: Sprite,
    val area: Rect,
    sharedTag: LogicTag? = null,
) : MissionPart {
    val tags = setOfNotNull(tag, sharedTag)

    override fun addTo(game: Game) = game.copy(world = game.world.addObject(asDrawn()))

    private fun asDrawn() = sketch.centeredIn(area, tags)

    override fun nextStep(made: Game, game: Game): Step? {
        val drawn = made.world.objects.filterNot { it.sprite.isFullyTransparent() }
        val obj = drawn.find { tag in it.tags } ?: drawn.find { it.tags.isEmpty() }
        val missingTag = (tags - obj?.tags.orEmpty()).firstOrNull()
        return when {
            obj == null -> draw()
            missingTag != null -> chooseTag(obj, missingTag)
            obj.center !in area -> place(obj)
            else -> null
        }
    }

    /** Draws on a blank canvas, closing whatever else is being edited. */
    private fun draw() = Step(
        listOf(
            Cue.Scribble(Landmark.DrawingCanvas(isBlank = true), sketch, DrawingTools),
            Cue.Tap(Landmark.DrawingTool(SpriteEditorTool.Pen), given = Landmark.SelectionCanvas(isBlank = true)),
            Cue.Tap(Landmark.CloseEditor),
            GoToWorld,
            Cue.Tap(Landmark.OpenEditor),
        ),
    )

    private fun chooseTag(obj: Obj, tag: LogicTag) = Step(
        route = obj.tagWith(tag),
        free = DrawingTools,
        sketch = sketch,
    )

    private fun place(obj: Obj) = Step(
        route = obj.dragTo(Landmark.DropArea),
        free = DrawingTools,
        sketch = sketch,
        dropArea = area,
    )

    companion object {
        /** The width and height of a new object. */
        const val Size = 20

        private val DrawingTools = setOf(
            Landmark.DrawingCanvas(isBlank = true),
            Landmark.DrawingCanvas(isBlank = false),
            Landmark.SelectionCanvas(isBlank = false),
            Landmark.DrawingTool(SpriteEditorTool.Pen),
            Landmark.DrawingTool(SpriteEditorTool.Bucket),
            Landmark.DrawingTool(SpriteEditorTool.Select),
            Landmark.DrawingOptions,
            Landmark.DrawingHistory,
        )
    }
}

internal val GoToWorld = Cue.Tap(Landmark.EditorTab(GameEditorPage.World))

/** Picks [tag] in this object's editor, which is opened by dropping the object on the handle. */
internal fun Obj.tagWith(tag: LogicTag): List<Cue> = listOf(
    Cue.Tap(Landmark.TagOption(tag)),
    Cue.Tap(Landmark.ObjectTags),
    GoToWorld,
    Cue.Drag(Landmark.Item(id), Landmark.OpenEditor),
)

/** Drops this object somewhere, once any editor has been closed. */
internal fun Obj.dragTo(landmark: Landmark): List<Cue> = listOf(
    Cue.Tap(Landmark.CloseEditor),
    GoToWorld,
    Cue.Drag(Landmark.Item(id), landmark),
)

internal fun Sprite.centeredIn(area: Rect, tags: Set<LogicTag>) = Obj(
    offset = area.center - Offset(width / 2f, height / 2f),
    sprite = this,
    tags = tags,
)

internal val Obj.center: Offset get() = offset + Offset(sprite.width / 2f, sprite.height / 2f)

package com.example.microware.guide

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.microware.editor.GameEditorPage
import com.example.microware.editor.logic.ActionChoice
import com.example.microware.editor.sprite.SpriteEditorTool
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Trigger
import com.example.microware.ui.components.GridPageDirection
import com.example.microware.util.Id
import kotlin.reflect.KClass

/** A place in the editor that a [Guide] can lead to. */
sealed interface Landmark {
    /** The way out, which a guide never blocks. */
    data object Exit : Landmark

    /** The tab of a page other than the one showing. */
    data class EditorTab(val page: GameEditorPage) : Landmark
    data object OpenEditor : Landmark
    data object CloseEditor : Landmark
    data object OpenLibrary : Landmark
    data object CloseLibrary : Landmark

    data class DrawingCanvas(val isBlank: Boolean) : Landmark

    /** Takes the place of the [DrawingCanvas] while the tool in hand selects instead of draws. */
    data class SelectionCanvas(val isBlank: Boolean) : Landmark
    data object ResizeCanvas : Landmark

    /** Whatever gets a drawing closer to its goal: a button, or else a place on the canvas. */
    data object DrawingMove : Landmark

    /** Where a drag that begins at the [DrawingMove] has to go. */
    data object StrokeEnd : Landmark

    /** What to pinch while a drawing's canvas shows too much, or too little if it has to zoom [out]. */
    data class PinchArea(val out: Boolean) : Landmark
    data class DrawingTool(val tool: SpriteEditorTool) : Landmark
    data object DrawingOptions : Landmark
    data object DrawingHistory : Landmark
    data object ObjectTags : Landmark

    /** An object in the world, or an item in a grid. */
    data class Item(val id: Id) : Landmark
    data object DropArea : Landmark

    /** Turns to another page of a grid, also when something is held over it. */
    data class PageButton(val direction: GridPageDirection) : Landmark

    /** The button for a [kind] of trigger, in the editor of a logic that has none yet. */
    data class NewTrigger(val kind: KClass<out Trigger>) : Landmark

    /** The tags a trigger watches, or the first of the two it brings together. */
    data object TriggerTags : Landmark
    data object SecondTriggerTags : Landmark
    data class AddAction(val choice: ActionChoice) : Landmark
    data object MoverTags : Landmark
    data object DestinationTags : Landmark
    data object DirectionButton : Landmark
    data object SpeedSlider : Landmark

    /** The part of a slider's track to aim for, or else the button that brings it within reach. */
    data object SliderGoal : Landmark
    data object ZoomIn : Landmark
    data object ZoomOut : Landmark
    data class TagOption(val tag: LogicTag) : Landmark

    data object RunningGame : Landmark
}

/** Tells the guide, if there is one, that this element is the [landmark]. */
fun Modifier.landmark(landmark: Landmark?): Modifier = composed {
    val guide = LocalGuide.current
    val surface = LocalGuideSurface.current
    if (guide == null || surface == null || landmark == null) return@composed Modifier

    val owner = remember { Any() }
    DisposableEffect(guide, landmark) {
        onDispose { guide.forget(landmark, owner) }
    }
    Modifier.onGloballyPositioned { guide.locate(landmark, Place(surface, surface.boundsOf(it), owner)) }
}

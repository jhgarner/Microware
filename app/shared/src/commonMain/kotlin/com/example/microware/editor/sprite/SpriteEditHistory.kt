package com.example.microware.editor.sprite

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.SpriteBounds
import kotlin.collections.ArrayDeque

internal data class SpriteEditChange(
    val sprite: Sprite,
    val resize: SpriteResizeChange? = null,
)

/** A resize to [bounds], and how far that moved the sprite in the world. */
internal data class SpriteResizeChange(
    val bounds: SpriteBounds,
    val shift: Offset,
)

internal class SpriteEditHistory(initial: Sprite) {
    private data class Edit(
        val before: SpriteEditChange,
        val after: SpriteEditChange,
    )

    private val undoStack = ArrayDeque<Edit>()
    private val redoStack = ArrayDeque<Edit>()
    private val currentState = mutableStateOf(initial)
    private val canUndoState = mutableStateOf(false)
    private val canRedoState = mutableStateOf(false)

    val current: Sprite get() = currentState.value
    val canUndo: Boolean get() = canUndoState.value
    val canRedo: Boolean get() = canRedoState.value

    /** Every sprite that can still be undone to. */
    val past: List<Sprite> get() = undoStack.map { it.before.sprite }

    fun record(sprite: Sprite, resize: SpriteResizeChange? = null): Boolean {
        if (sprite == current && resize == null) return false

        val inverseResize = resize?.let { (bounds, shift) ->
            SpriteResizeChange(
                bounds = SpriteBounds(
                    -bounds.left,
                    -bounds.top,
                    current.width - bounds.left,
                    current.height - bounds.top,
                ),
                shift = -shift,
            )
        }
        undoStack.addLast(
            Edit(SpriteEditChange(current, inverseResize), SpriteEditChange(sprite, resize)),
        )
        redoStack.clear()
        currentState.value = sprite
        updateAvailability()
        return true
    }

    fun undo(): SpriteEditChange {
        val edit = undoStack.removeLast()
        redoStack.addLast(edit)
        currentState.value = edit.before.sprite
        updateAvailability()

        return edit.before
    }

    fun redo(): SpriteEditChange {
        val edit = redoStack.removeLast()
        undoStack.addLast(edit)
        currentState.value = edit.after.sprite
        updateAvailability()
        return edit.after
    }

    fun synchronize(sprite: Sprite) {
        if (sprite == current) return

        undoStack.clear()
        redoStack.clear()
        currentState.value = sprite
        updateAvailability()
    }

    private fun updateAvailability() {
        canUndoState.value = undoStack.isNotEmpty()
        canRedoState.value = redoStack.isNotEmpty()
    }
}

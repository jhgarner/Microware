package com.example.microware.editor.sprite.goal

import com.example.microware.editor.sprite.Cell
import com.example.microware.editor.sprite.selection.PixelBlock
import com.example.microware.game.sprite.Sprite
import com.example.microware.game.sprite.SpriteBounds

internal fun Sprite.cells(): List<Cell> = cells(width, height)

internal fun PixelBlock.cells(): List<Cell> = cells(width, height)

private fun cells(width: Int, height: Int) = List(width * height) { Cell(row = it / width, col = it % width) }

/** The smallest bounds covering all of these cells, of which there must be some. */
internal fun List<Cell>.bounds() = SpriteBounds(
    left = minOf { it.col },
    top = minOf { it.row },
    right = maxOf { it.col } + 1,
    bottom = maxOf { it.row } + 1,
)

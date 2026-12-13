package com.example.microware.library

import com.example.microware.util.Id
import com.example.microware.util.Identifiable
import kotlinx.collections.immutable.PersistentList

enum class Shelf { Local, Global }

/** Both halves of a library. Every item lives on exactly one shelf, so placing an item moves it. */
data class Shelves<T : Identifiable<T>>(
    val local: PersistentList<T>,
    val global: PersistentList<T>,
) {
    operator fun get(shelf: Shelf): PersistentList<T> = when (shelf) {
        Shelf.Local -> local
        Shelf.Global -> global
    }

    fun removing(id: Id): Shelves<T> = Shelves(
        local = local.removingAll { it.id == id },
        global = global.removingAll { it.id == id },
    )

    fun placing(item: T, shelf: Shelf, index: Int): Shelves<T> {
        val remaining = removing(item.id)
        val items = remaining[shelf].let { it.addingAt(index.coerceAtMost(it.size), item) }
        return when (shelf) {
            Shelf.Local -> remaining.copy(local = items)
            Shelf.Global -> remaining.copy(global = items)
        }
    }

    fun moving(id: Id, shelf: Shelf, index: Int): Shelves<T> =
        placing(this[shelf].first { it.id == id }, shelf, index)

    fun saving(item: T, shelf: Shelf): Shelves<T> = placing(item.newId(), shelf, this[shelf].size)
}

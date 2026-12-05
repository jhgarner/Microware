package com.example.microware.library

import com.example.microware.ui.components.ItemLook
import com.example.microware.util.Identifiable
import kotlinx.collections.immutable.PersistentList

/** One game's own shelf alongside the global shelf for the same kind of item. */
class Library<T : Identifiable<T>>(
    private val local: PersistentList<T>,
    private val saveLocal: (PersistentList<T>) -> Unit,
    private val global: GlobalShelf<T>,
    val look: ItemLook<T>,
) {
    val shelves: Shelves<T> get() = Shelves(local, global.items)

    fun update(change: Shelves<T>.() -> Shelves<T>) {
        val updated = shelves.change()
        global.replace(updated.global)
        if (updated.local != local) saveLocal(updated.local)
    }
}

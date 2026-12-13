package com.example.microware.library

import com.example.microware.ui.components.ItemLook
import com.example.microware.util.Identifiable
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

/** The items saved with one game, kept apart from the global shelf. */
class LocalShelf<T>(val items: PersistentList<T>, val save: (PersistentList<T>) -> Unit)

/** The global shelf for one kind of item, and that item's game's own shelf when it has one. */
class Library<T : Identifiable<T>>(
    private val global: GlobalShelf<T>,
    val look: ItemLook<T>,
    private val local: LocalShelf<T>? = null,
) {
    val available: List<Shelf> = listOfNotNull(Shelf.Local.takeIf { local != null }, Shelf.Global)

    val shelves: Shelves<T> get() = Shelves(local?.items ?: persistentListOf(), global.items)

    fun update(change: Shelves<T>.() -> Shelves<T>) {
        val updated = shelves.change()
        global.replace(updated.global)
        if (local != null && updated.local != local.items) local.save(updated.local)
    }

    /** Keeps a copy of [item] on the nearest shelf. */
    fun save(item: T) = update { saving(item, available.first()) }
}

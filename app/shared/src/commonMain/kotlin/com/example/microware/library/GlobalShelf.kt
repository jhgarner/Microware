package com.example.microware.library

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.microware.util.Identifiable
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList

/** Items saved for use in every game. */
class GlobalShelf<T : Identifiable<T>>(
    load: () -> List<T>,
    private val save: (List<T>) -> Unit,
) {
    var items by mutableStateOf(load().toPersistentList())
        private set

    fun replace(newItems: PersistentList<T>) {
        if (newItems == items) return
        items = newItems
        save(newItems)
    }
}

val GlobalObjects = GlobalShelf(::loadObjLibrary, ::saveObjLibrary)
val GlobalLogics = GlobalShelf(::loadLogicLibrary, ::saveLogicLibrary)
val GlobalGames = GlobalShelf(::loadGameLibrary, ::saveGameLibrary)

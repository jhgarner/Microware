package com.example.microware.library

import com.example.microware.ui.components.ItemLook
import com.example.microware.util.Id
import com.example.microware.util.Identifiable
import kotlinx.collections.immutable.persistentListOf
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

private data class Card(val name: String, override val id: Id = Identifiable.nextId()) : Identifiable<Card> {
    override val self = this
    override fun newId(id: Id) = copy(id = id)
}

class LibraryTest {
    private val look = ItemLook<Card>(size = { DpSize(1.dp, 1.dp) }, preview = {})

    @Test
    fun aLibraryWithoutALocalShelfSavesToTheGlobalShelf() {
        val global = GlobalShelf({ listOf(Card("a")) }, {})
        val library = Library(global, look)

        library.save(Card("b"))

        assertEquals(listOf(Shelf.Global), library.available)
        assertEquals(listOf("a", "b"), global.items.map { it.name })
    }

    @Test
    fun aLibraryWithALocalShelfSavesToIt() {
        var local = persistentListOf<Card>()
        val global = GlobalShelf({ emptyList<Card>() }, {})
        val library = Library(global, look, LocalShelf(local) { local = it })

        library.save(Card("b"))

        assertEquals(listOf("b"), local.map { it.name })
        assertEquals(emptyList(), global.items)
    }
}

package com.example.microware.library

import com.example.microware.util.Id
import com.example.microware.util.Identifiable
import kotlinx.collections.immutable.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

private data class Book(val title: String, override val id: Id = Identifiable.nextId()) : Identifiable<Book> {
    override val self = this
    override fun newId(id: Id) = copy(id = id)
}

class ShelvesTest {
    private val a = Book("a")
    private val b = Book("b")
    private val c = Book("c")
    private val shelves = Shelves(local = persistentListOf(a, b), global = persistentListOf(c))

    private fun Shelves<Book>.titles() = local.map { it.title } to global.map { it.title }

    @Test
    fun placingOnTheOtherShelfMovesTheItem() {
        assertEquals(listOf("b") to listOf("a", "c"), shelves.placing(a, Shelf.Global, 0).titles())
        assertEquals(listOf("a", "b", "c") to emptyList(), shelves.placing(c, Shelf.Local, 5).titles())
    }

    @Test
    fun movingReordersWithinAShelf() {
        assertEquals(listOf("b", "a") to listOf("c"), shelves.moving(a.id, Shelf.Local, 1).titles())
    }

    @Test
    fun removingTakesTheItemOffEitherShelf() {
        assertEquals(listOf("a", "b") to emptyList(), shelves.removing(c.id).titles())
    }

    @Test
    fun savingAddsACopyToTheEndOfAShelf() {
        val saved = shelves.saving(c, Shelf.Local)

        assertEquals(listOf("a", "b", "c") to listOf("c"), saved.titles())
        assertNotEquals(c.id, saved.local.last().id)
    }
}

package com.example.microware.util

import kotlinx.collections.immutable.PersistentList
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.jvm.JvmInline

@JvmInline
value class Id(val value: Int)

interface Identifiable<Self : Identifiable<Self>> {
    val self: Self
    val id: Id
    fun newId(id: Id): Self
    fun newId(): Self = newId(nextId())

    @OptIn(ExperimentalAtomicApi::class)
    companion object {
        private val nextId = AtomicInt(0)

        fun nextId(): Id = Id(nextId.fetchAndAdd(1));
    }
}

fun <T : Identifiable<T>> List<T>.byId(id: Id): T? = firstOrNull { it.id == id }

/** [item] itself when it is already in this list, or otherwise a copy that can be added to it. */
fun <T : Identifiable<T>> List<T>.ownOrCopy(item: T): T = if (byId(item.id) != null) item else item.newId()

fun <T : Identifiable<T>> PersistentList<T>.upserting(item: T): PersistentList<T> {
    val i = indexOfFirst { it.id == item.id }.takeIf { it >= 0 }
    return if (i != null) {
        replacingAt(i, item)
    } else {
        adding(item)
    }
}

/** This list's version of [item], or [item] as it was if the list no longer has it. */
fun <T : Identifiable<T>> List<T>.latest(item: T): T = byId(item.id) ?: item

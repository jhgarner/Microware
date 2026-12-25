package com.example.microware.community

import kotlin.random.Random

/** A random 64 bit ID. It's like a UUID, but being smaller makes it easier to share. */
data class DurableId(val bits: Long) {
    constructor() : this(Random.nextLong())

    init {
        require(bits != 0L)
    }
}

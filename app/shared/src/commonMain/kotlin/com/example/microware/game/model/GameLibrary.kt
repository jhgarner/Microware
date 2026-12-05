package com.example.microware.game.model

import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf

/** The objects and logic saved alongside one game, as opposed to the global library. */
data class GameLibrary(
    val objects: PersistentList<Obj> = persistentListOf(),
    val logics: PersistentList<Logic> = persistentListOf(),
)

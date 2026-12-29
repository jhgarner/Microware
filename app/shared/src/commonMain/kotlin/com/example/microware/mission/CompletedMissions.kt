package com.example.microware.mission

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.microware.platform.StoredList
import kotlinx.serialization.builtins.serializer

private val SavedCompletions = StoredList<String, String>(
    key = "microware.missions.v1",
    field = "completed",
    serializer = String.serializer(),
    toItem = { it },
    toRecord = { it },
)

/** Remembers which missions have been finished on this device. */
internal object CompletedMissions {
    private var ids by mutableStateOf(SavedCompletions.load().toSet())

    fun isEmpty() = ids.isEmpty()

    operator fun contains(mission: Mission) = mission.id in ids

    fun add(mission: Mission) {
        ids += mission.id
        SavedCompletions.save(ids.toList())
    }
}

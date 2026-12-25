package com.example.microware.platform

import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.moveTo
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Keeps each value in a file of its own, named after its key. */
internal class FileStorage(private val directory: Path) {
    fun read(key: String): String? = directory.resolve(key).takeIf { it.exists() }?.readText()

    /** Replaces the old value all at once, so being interrupted never leaves half of the new one. */
    fun write(key: String, value: String) {
        directory.createDirectories()
        val unfinished = directory.resolve("$key.unfinished")
        unfinished.writeText(value)
        unfinished.moveTo(directory.resolve(key), ATOMIC_MOVE, REPLACE_EXISTING)
    }
}

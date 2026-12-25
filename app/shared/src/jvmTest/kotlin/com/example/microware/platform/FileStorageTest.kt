package com.example.microware.platform

import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FileStorageTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun storage() = FileStorage(folder.root.toPath().resolve("microware"))

    @Test
    fun valuesOfAnySizeAreKept() {
        val large = "game".repeat(100_000)

        storage().write("games", "small")
        storage().write("games", large)

        assertEquals(large, storage().read("games"))
    }

    @Test
    fun nothingIsReadBeforeItIsWritten() {
        assertNull(storage().read("games"))
    }
}

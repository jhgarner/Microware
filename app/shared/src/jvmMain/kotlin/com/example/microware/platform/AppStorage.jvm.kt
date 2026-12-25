package com.example.microware.platform

import java.util.prefs.Preferences
import kotlin.io.path.Path

actual fun initializeAppStorage(context: Any?) = Unit

actual object AppStorage {
    private val files = FileStorage(Path(System.getProperty("user.home"), ".microware"))

    /** Everything used to be kept here, but preferences are too small to hold most games. */
    private val legacyPreferences = Preferences.userRoot().node("com.example.microware")

    actual fun read(key: String): String? = files.read(key) ?: legacyPreferences.get(key, null)

    actual fun write(key: String, value: String) = files.write(key, value)
}

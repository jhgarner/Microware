package com.example.microware

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Admins act as the owner of every community and game, but only while they turn it on. */
enum class AdminMode { Unavailable, Off, On }

/** Kept in memory only, so every session starts with admin mode off. */
var adminMode by mutableStateOf(AdminMode.Unavailable)

val isAdmin: Boolean get() = adminMode != AdminMode.Unavailable

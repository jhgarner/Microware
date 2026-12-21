package com.example.microware.core

object Headers {
    /** Identifies the user sending a request. */
    const val USER = "userUuid"

    /** Proves that a request comes from the device the user belongs to. */
    const val SECRET = "userSecret"

    /** Asks the server to treat an admin as the owner of every community and game. */
    const val ADMIN_MODE = "adminMode"

    /** Sent back by the version check when the requesting user is an admin. */
    const val ADMIN = "admin"
}

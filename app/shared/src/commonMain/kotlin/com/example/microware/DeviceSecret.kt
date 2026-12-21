package com.example.microware

import com.example.microware.platform.AppStorage
import kotlin.jvm.JvmInline
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** A random secret that only this device knows, proving to the server that it is this device's [User]. */
@JvmInline
value class DeviceSecret(val value: String) {
    companion object {
        private const val STORAGE_KEY = "UserSecret"

        @OptIn(ExperimentalUuidApi::class)
        fun loadOrCreate(): DeviceSecret = DeviceSecret(
            AppStorage.read(STORAGE_KEY)
                ?: Uuid.generateV4().toHexString().also { AppStorage.write(STORAGE_KEY, it) },
        )
    }
}

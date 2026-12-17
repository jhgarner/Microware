package com.example.microware.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException

sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data object Failed : Loadable<Nothing>
    data class Loaded<out T>(val value: T) : Loadable<T>
}

fun <T> Loadable<T>.getOrElse(default: T): T = when (this) {
    Loadable.Loading, Loadable.Failed -> default
    is Loadable.Loaded -> value
}

inline fun <T, R> Loadable<T>.map(transform: (T) -> R): Loadable<R> = when (this) {
    Loadable.Loading -> Loadable.Loading
    Loadable.Failed -> Loadable.Failed
    is Loadable.Loaded -> Loadable.Loaded(transform(value))
}

/** Starts as [Loadable.Loading] and keeps the last loaded value while reloading for new [keys]. */
@Composable
fun <T : Any> produceLoadable(vararg keys: Any?, load: suspend () -> T): Loadable<T> =
    produceState<Loadable<T>>(Loadable.Loading, *keys) {
        value = attempt(load)?.let { Loadable.Loaded(it) } ?: Loadable.Failed
    }.value

/** The result of [request], or null when it fails, such as when the server can't be reached. */
suspend fun <T : Any> attempt(request: suspend () -> T): T? = try {
    request()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Throwable) {
    null
}

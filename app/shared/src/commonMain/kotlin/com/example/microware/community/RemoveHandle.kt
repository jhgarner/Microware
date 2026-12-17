package com.example.microware.community

import com.example.microware.ui.components.Handle

/** A trash that comes out while something [removable] is dragged, and removes what it's given. */
internal fun <T> removeHandle(
    wouldRemove: (Boolean) -> Unit,
    onRemove: (T) -> Unit,
    removable: (T) -> Boolean = { true },
) = Handle<T>(
    onDrop = { onRemove(it.item) },
    accepts = removable,
    onHover = wouldRemove,
)

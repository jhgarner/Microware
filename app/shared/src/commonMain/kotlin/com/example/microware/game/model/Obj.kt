package com.example.microware.game.model

import androidx.compose.ui.geometry.Offset
import com.example.microware.game.sprite.Sprite
import com.example.microware.util.Id
import com.example.microware.util.Identifiable
import com.example.microware.util.Identifiable.Companion.nextId

data class Obj(
    val offset: Offset,
    val sprite: Sprite,
    val tags: Set<LogicTag> = emptySet(),
    override val id: Id = nextId(),
) : Identifiable<Obj> {
    constructor(width: Int, height: Int, offset: Offset = Offset.Zero) : this(
        offset,
        Sprite.empty(width, height)
    )

    override val self = this
    override fun newId(id: Id): Obj = copy(id = id)

    fun toggleTag(tag: LogicTag): Obj = copy(tags = if (tag in tags) tags - tag else tags + tag)
}

package com.example.microware.game.model

import com.example.microware.community.Banner
import com.example.microware.community.blankBanner
import com.example.microware.core.Model
import com.example.microware.game.sprite.Sprite.Companion.load
import com.example.microware.util.Id
import com.example.microware.util.Identifiable
import com.example.microware.util.Identifiable.Companion.nextId
import com.example.microware.util.toModel
import com.example.microware.util.toUi
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.serialization.Transient

data class Game(
    val world: World,
    val logics: PersistentList<Logic>,
    val library: GameLibrary = GameLibrary(),
    val settings: GameSettings = GameSettings(),
    val banner: Banner = blankBanner(),
    val dbId: Long? = null,
    @Transient
    override val id: Id = nextId(),
) : Identifiable<Game> {
    override val self = this
    override fun newId(id: Id): Game = copy(id = id)

    fun toModel(): Model.Game = Model.Game(
        id = dbId,
        world = Model.World(
            objects = world.objects.map { it.toModel() },
        ),
        logics = logics.map { it.toModel() },
        library = Model.Library(
            objects = library.objects.map { it.toModel() },
            logics = library.logics.map { it.toModel() },
        ),
        settings = settings,
        banner = banner.takeUnless { it.isBlank }?.sprite?.toModel(),
    )
}

fun Model.Game.fromModel(): Game = Game(
    world = World(objects = world.objects.map { it.toUi() }.toPersistentList()),
    logics = logics.map { it.toUi() }.toPersistentList(),
    library = GameLibrary(
        objects = library.objects.map { it.toUi() }.toPersistentList(),
        logics = library.logics.map { it.toUi() }.toPersistentList(),
    ),
    settings = settings,
    banner = banner?.let { Banner(it.load()) } ?: blankBanner(),
    dbId = id,
)

private fun Obj.toModel(): Model.Obj = Model.Obj(
    offset = offset.toModel(),
    sprite = sprite.toModel(),
    tags = tags.map(LogicTag::tag).toSet(),
)

private fun Model.Obj.toUi(): Obj = Obj(
    offset = offset.toUi(),
    sprite = sprite.load(),
    tags = tags.map(::LogicTag).toSet(),
)

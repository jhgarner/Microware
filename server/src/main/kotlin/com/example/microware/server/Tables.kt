package com.example.microware.server

import com.example.microware.game.model.GameResult
import com.example.microware.game.model.GameSettings
import com.example.microware.game.model.Parameter
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.lessEq


object Tables {
    object User : LongIdTable() {
        val lower = long("lower")
        val upper = long("upper")

        /** Users who predate secrets have none until their device claims the account. */
        val secretHash = binary("secretHash", 32).nullable()

        init {
            index("uuid", isUnique = true, lower, upper)
        }
    }

    /** Users who may act as the owner of every community and game. */
    object Admin : Table() {
        val user = cascadeReference("user", User)

        override val primaryKey = PrimaryKey(user)
    }

    object Sprite : LongIdTable() {
        val hash = binary("hash", 32).uniqueIndex()
        val width = integer("width").check { it lessEq 128 }
        val height = integer("height").check { it lessEq 256 }
        val pixels = binary("pixels", 128 * 256)
    }

    object Community : LongIdTable() {
        val banner = spriteReference("banner")
        val avatar = spriteReference("avatar")
        val durableId = long("durableId").uniqueIndex()
    }

    object CommunityUserJoin : Table() {
        val community = cascadeReference("community", Community)
        val user = cascadeReference("user", User)
        val owner = bool("owner").default(false)

        init {
            index("CUjoined", isUnique = true, community, user)
        }
    }

    object Experience : LongIdTable() {
        val banner = spriteReference("banner")
        val community = cascadeReference("community", Community).index()
        val index = integer("index")
        val playable = bool("playable").default(true)
        val publishable = bool("publishable").default(true)
    }

    object Game : LongIdTable() {
        val owner = cascadeReference("owner", User).index()
        val deciseconds = integer("deciseconds").default(GameSettings().deciseconds)
        val timeoutResult = enumerationByName<GameResult>("timeoutResult", length = 32)
            .default(GameSettings().timeoutResult)
        val banner = spriteReference("banner").nullable()
    }

    object ExperienceGameJoin : Table() {
        val experience = cascadeReference("experience", Experience).index()
        val game = cascadeReference("game", Game).index()

        init {
            index("EGjoined", isUnique = true, experience, game)
        }
    }

    object Obj : LongIdTable() {
        val game = cascadeReference("game", Game).index()
        val index = integer("index")
        val sprite = spriteReference("sprite")
        val xOffset = float("xOffset")
        val yOffset = float("yOffset")
        val tags = tagSet("tags")
        val shelved = shelved()
    }

    object Trigger : LongIdTable() {
        val game = cascadeReference("game", Game).index()
        val index = integer("index")
        val variant = integer("variant")
        val tapTargetTags = tagSet("tapTargetTags")
        val collisionFirstTargetTags = tagSet("collisionFirstTargetTags")
        val collisionSecondTargetTags = tagSet("collisionSecondTargetTags")
        val collisionFirstTargetCount = integer("collisionFirstTargetCount").default(1)
        val shelved = shelved()
    }

    object Action : Table() {
        val trigger = cascadeReference("trigger", Trigger).index()
        val index = integer("index")
        val variant = integer("variant")
        val moveMoverTags = tagSet("moveMoverTags")
        val moveMoverParameter = parameter("moveMoverParameter")
        val moveTarget = integer("moveTarget").nullable()
        val moveSpeed = integer("moveSpeed").nullable()
        val moveToMoverTags = tagSet("moveToMoverTags")
        val moveToMoverParameter = parameter("moveToMoverParameter")
        val moveToTargetTags = tagSet("moveToTargetTags")
        val moveToTargetParameter = parameter("moveToTargetParameter")
        val moveToSpeed = integer("moveToSpeed").nullable()
        val moveWithinMoverTags = tagSet("moveWithinMoverTags")
        val moveWithinMoverParameter = parameter("moveWithinMoverParameter")
        val moveWithinTargetTags = tagSet("moveWithinTargetTags")
        val moveWithinTargetParameter = parameter("moveWithinTargetParameter")
        val moveWithinSpeed = integer("moveWithinSpeed").nullable()
    }

    /** Every column that uses a sprite, which keeps that sprite from being released. */
    val spriteReferences
        get() = listOf(Community.banner, Community.avatar, Experience.banner, Game.banner, Obj.sprite)

    private fun Table.tagSet(name: String): Column<List<Int>> =
        array<Int>(name).default(emptyList())

    /** Whether a row belongs to its game's library rather than to the game itself. */
    private fun Table.shelved(): Column<Boolean> = bool("shelved").default(false)

    private fun Table.parameter(name: String): Column<Parameter?> =
        enumerationByName<Parameter>(name, length = 32).nullable()

    private fun Table.spriteReference(name: String): Column<EntityID<Long>> =
        reference(name, Sprite, onDelete = ReferenceOption.RESTRICT)

    private fun <T : Any> Table.cascadeReference(
        name: String,
        type: IdTable<T>,
    ): Column<EntityID<T>> = reference(name, type, onDelete = ReferenceOption.CASCADE)
}

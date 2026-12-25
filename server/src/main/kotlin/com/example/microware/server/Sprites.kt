package com.example.microware.server

import com.example.microware.core.Model.Sprite
import com.example.microware.core.PackedPixels
import java.nio.ByteBuffer
import java.security.MessageDigest
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.compoundAnd
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.notExists
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.select

/**
 * Sprites are immutable and shared by everything that shows the same image, so each distinct
 * image is stored once however many objects, banners and avatars use it.
 */
internal object Sprites {
    /** Players would fail to draw a malformed sprite, so none are stored. */
    fun intern(sprite: Sprite): EntityID<Long> {
        PackedPixels.fromBytes(sprite.width, sprite.height, sprite.pixels)
        val digest = sprite.contentHash()
        Tables.Sprite.insertIgnore {
            it[hash] = digest
            it[width] = sprite.width
            it[height] = sprite.height
            it[pixels] = sprite.pixels
        }
        return Tables.Sprite
            .select(Tables.Sprite.id)
            .where { Tables.Sprite.hash eq digest }
            .single()[Tables.Sprite.id]
    }

    /** Deletes those of [candidates] that nothing uses any more. */
    fun release(candidates: Collection<EntityID<Long>>) {
        Tables.Sprite.deleteWhere { (id inList candidates) and unused() }
    }

    fun releaseAllUnused() {
        Tables.Sprite.deleteWhere { unused() }
    }

    private fun unused(): Op<Boolean> = Tables.spriteReferences
        .map { reference ->
            notExists(reference.table.select(reference).where { reference eq Tables.Sprite.id })
        }
        .compoundAnd()
}

internal fun Sprite.contentHash(): ByteArray = MessageDigest.getInstance("SHA-256").run {
    update(ByteBuffer.allocate(2 * Int.SIZE_BYTES).putInt(width).putInt(height).array())
    digest(pixels)
}

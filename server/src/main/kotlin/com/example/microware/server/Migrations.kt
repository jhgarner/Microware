package com.example.microware.server

import com.example.microware.core.Model
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

internal fun migrateExperienceFlags() {
    transaction {
        exec("ALTER TABLE EXPERIENCE ADD COLUMN IF NOT EXISTS PLAYABLE BOOLEAN DEFAULT TRUE NOT NULL")
        exec("ALTER TABLE EXPERIENCE ADD COLUMN IF NOT EXISTS PUBLISHABLE BOOLEAN DEFAULT TRUE NOT NULL")
    }
}

private val legacyTagColumns = mapOf(
    Tables.Obj.tags to "tag",
    Tables.Trigger.tapTargetTags to "tapTarget",
    Tables.Trigger.collisionFirstTargetTags to "collisionFirstTarget",
    Tables.Trigger.collisionSecondTargetTags to "collisionSecondTarget",
    Tables.Action.moveMoverTags to "moveMover",
    Tables.Action.moveToMoverTags to "moveToMover",
    Tables.Action.moveToTargetTags to "moveToTarget",
    Tables.Action.moveWithinMoverTags to "moveWithinMover",
    Tables.Action.moveWithinTargetTags to "moveWithinTarget",
)

/**
 * Objects, triggers and actions used to reference a single tag each. Databases that predate tag
 * sets gain the tag set columns, seeded from the single tag columns. Those are left in place but
 * are no longer read or written.
 */
internal fun migrateTagSets() {
    transaction {
        for ((tagSet, legacyName) in legacyTagColumns) {
            if (hasColumn(tagSet.table, tagSet.name)) continue

            tagSet.createStatement().forEach { exec(it) }
            if (hasColumn(tagSet.table, legacyName)) {
                val legacyTag = db.identifierManager.quoteIdentifierWhenWrongCaseOrNecessary(legacyName)
                exec(
                    """
                    UPDATE ${identity(tagSet.table)} SET ${identity(tagSet)} = ARRAY[$legacyTag]
                    WHERE $legacyTag IS NOT NULL
                    """.trimIndent(),
                )
            }
        }
    }
}

private val addedColumns = listOf(
    Tables.Trigger.collisionFirstTargetCount,
    Tables.Action.moveMoverParameter,
    Tables.Action.moveToMoverParameter,
    Tables.Action.moveToTargetParameter,
    Tables.Action.moveWithinMoverParameter,
    Tables.Action.moveWithinTargetParameter,
    Tables.Obj.shelved,
    Tables.Trigger.shelved,
    Tables.User.secretHash,
    Tables.Game.deciseconds,
    Tables.Game.timeoutResult,
    Tables.Game.banner,
)

/**
 * Databases that predate collision counts, action parameters, game libraries, user secrets and game
 * settings and banners gain their columns. Existing collisions need one object, existing actions keep selecting
 * by tag, existing objects and logic belong to their game rather than its library, existing users
 * are claimed by the first secret they send and existing games are lost after three seconds.
 */
internal fun migrateAddedColumns() {
    transaction {
        addedColumns
            .filterNot { hasColumn(it.table, it.name) }
            .flatMap { it.createStatement() + it.foreignKey?.createStatement().orEmpty() }
            .forEach { exec(it) }
    }
}

/**
 * Databases that predate shared sprites stored a copy of an image for every use of it. They gain
 * content hashes, every use moves to the oldest copy of its image and the other copies are released.
 * H2 commits after each schema change, so every step can be repeated after an interrupted attempt
 * until the unique hash constraint marks the migration as finished.
 */
internal fun migrateSharedSprites() {
    transaction {
        val sprite = Tables.Sprite
        val uniqueHash = sprite.indices.single()
        if (hasConstraint(sprite, uniqueHash.indexName)) return@transaction
        val (spriteTable, id, hash) = listOf(identity(sprite), identity(sprite.id), identity(sprite.hash))

        exec("ALTER TABLE $spriteTable ADD COLUMN IF NOT EXISTS $hash ${sprite.hash.columnType.sqlType()}")
        sprite.select(sprite.id, sprite.width, sprite.height, sprite.pixels)
            .where { sprite.hash.isNull() }
            .map { row ->
                row[sprite.id] to Model.Sprite(row[sprite.width], row[sprite.height], row[sprite.pixels]).contentHash()
            }
            .forEach { (spriteId, digest) -> sprite.update({ sprite.id eq spriteId }) { it[sprite.hash] = digest } }
        for (reference in Tables.spriteReferences) {
            val referencingColumn = "${identity(reference.table)}.${identity(reference)}"
            exec(
                """
                UPDATE ${identity(reference.table)} SET ${identity(reference)} = (
                    SELECT MIN(original.$id) FROM $spriteTable original
                    JOIN $spriteTable copy ON original.$hash = copy.$hash
                    WHERE copy.$id = $referencingColumn
                )
                """.trimIndent(),
            )
        }
        Sprites.releaseAllUnused()
        exec("ALTER TABLE $spriteTable ALTER COLUMN $hash SET NOT NULL")
        uniqueHash.createStatement().forEach { exec(it) }
    }
}

/**
 * Communities used to have a single owner, kept on the community itself. Ownership now belongs to
 * memberships, so each former owner's membership is marked as owning and the old column is dropped.
 * H2 commits after each schema change, so the steps repeat until the old column is gone.
 */
internal fun migrateCommunityOwners() {
    transaction {
        val join = Tables.CommunityUserJoin
        if (!hasColumn(Tables.Community, LEGACY_OWNER)) return@transaction
        if (!hasColumn(join, join.owner.name)) join.owner.createStatement().forEach { exec(it) }

        val legacyOwner = db.identifierManager.quoteIdentifierWhenWrongCaseOrNecessary(LEGACY_OWNER)
        val community = identity(Tables.Community)
        exec(
            """
            UPDATE ${identity(join)} SET ${identity(join.owner)} = TRUE
            WHERE EXISTS (
                SELECT 1 FROM $community
                WHERE $community.${identity(Tables.Community.id)} = ${identity(join)}.${identity(join.community)}
                AND $community.$legacyOwner = ${identity(join)}.${identity(join.user)}
            )
            """.trimIndent(),
        )
        exec("ALTER TABLE $community DROP COLUMN $legacyOwner")
    }
}

private const val LEGACY_OWNER = "owner"

private fun JdbcTransaction.hasColumn(table: Table, name: String): Boolean = exec(
    """
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE UPPER(TABLE_NAME) = UPPER('${table.tableName}') AND UPPER(COLUMN_NAME) = UPPER('$name')
    """.trimIndent(),
) { it.next() } == true

private fun JdbcTransaction.hasConstraint(table: Table, name: String): Boolean = exec(
    """
    SELECT 1 FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE UPPER(TABLE_NAME) = UPPER('${table.tableName}') AND UPPER(CONSTRAINT_NAME) = UPPER('$name')
    """.trimIndent(),
) { it.next() } == true

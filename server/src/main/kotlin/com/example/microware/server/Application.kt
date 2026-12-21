package com.example.microware.server

import com.example.microware.APP_VERSION
import com.example.microware.core.Headers
import com.example.microware.core.Model
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.header
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.delete
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.query
import io.ktor.server.routing.routing
import org.h2.tools.Server
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import kotlin.uuid.Uuid

fun main() {
    prepareDb()
    startDbToolServer()
    embeddedServer(Netty, port = 8040, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

/** Exposes the open database to local tools such as the H2 shell; only localhost may connect. */
private fun startDbToolServer() {
    Server.createTcpServer("-tcpPort", "9092").start()
}

private fun prepareDb() {
    Database.connect(
        "jdbc:h2:/var/db/microware/microwaredb;MODE=MYSQL",
        driver = "org.h2.Driver",
    )
    transaction {
        SchemaUtils.create(Tables.Sprite)
        SchemaUtils.create(Tables.User)
        SchemaUtils.create(Tables.Admin)
        SchemaUtils.create(Tables.Community)
        SchemaUtils.create(Tables.CommunityUserJoin)
        SchemaUtils.create(Tables.Experience)
        SchemaUtils.create(Tables.ExperienceGameJoin)
        SchemaUtils.create(Tables.Game)
        SchemaUtils.create(Tables.Trigger)
        SchemaUtils.create(Tables.Action)
        SchemaUtils.create(Tables.Obj)
    }
    migrateExperienceFlags()
    migrateTagSets()
    migrateAddedColumns()
    migrateSharedSprites()
    migrateCommunityOwners()
}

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
)

/**
 * Databases that predate collision counts, action parameters, game libraries and user secrets gain
 * their columns. Existing collisions need one object, existing actions keep selecting by tag,
 * existing objects and logic belong to their game rather than its library and existing users are
 * claimed by the first secret they send.
 */
internal fun migrateAddedColumns() {
    transaction {
        addedColumns
            .filterNot { hasColumn(it.table, it.name) }
            .flatMap { it.createStatement() }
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

fun Application.module() {
    install(ContentNegotiation) { json() }
    routing {
        query("/version") {
            val caller = callerOrNull()
            if (caller != null && transaction { Dao.isAdmin(caller) }) {
                call.response.header(Headers.ADMIN, "true")
            }
            call.respond(APP_VERSION)
        }
        post("/publish") {
            val caller = caller()
            val publish = call.receive<Model.Publish>()
            val gameId = transaction {
                Dao.publishGame(caller, publish.experience, publish.game)
            }
            call.respond(gameId.value)
        }
        delete("/publish") {
            val caller = caller()
            val unpublish = call.receive<Model.Unpublish>()
            transaction {
                Dao.unpublishGame(caller, unpublish.experience, unpublish.game)
            }
            call.respond(HttpStatusCode.OK, Unit)
        }
        query("/publishedAt") {
            val caller = caller()
            val gameId = call.receive<Long>()
            val publishedAt = transaction {
                Dao.publishedAt(caller, gameId)
            }.map { it.value }
            call.respond(publishedAt)
        }
        query("/publishableExperiences") {
            val caller = caller()
            val publishableExperiences = transaction {
                Dao.publishableExperiences(caller)
            }
            call.respond(publishableExperiences)
        }
        query("/experienceMetadatas") {
            val caller = caller()
            val communityId = call.receive<Long>()
            val experienceMetadatas = transaction {
                Dao.getExperienceMetadatas(caller, communityId)
            }
            call.respond(experienceMetadatas)
        }
        query("/experiences") {
            val caller = caller()
            val communityId = call.receive<Long>()
            val experiences = transaction {
                Dao.experiences(caller, communityId)
            }
            call.respond(experiences)
        }
        query("/experienceGames") {
            val caller = caller()
            val experienceId = call.receive<Long>()
            val games = transaction {
                Dao.experienceGames(caller, experienceId)
            }
            call.respond(games)
        }
        post("/experienceMetadata") {
            val caller = caller()
            val metadata = call.receive<Model.SaveExperienceMetadata>()
            val experienceId = transaction {
                Dao.saveExperienceMetadata(caller, metadata)
            }
            call.respond(experienceId.value)
        }
        query("/banners") {
            val caller = caller()
            val banners = transaction {
                Dao.getBanners(caller)
            }
            call.respond(banners)
        }
        query("/communityMetadata") {
            val caller = caller()
            val metadata = transaction {
                Dao.getCommunityMetadata(caller)
            }
            call.respond(metadata)
        }
        post("/createCommunity") {
            val caller = caller()
            val communityId = transaction {
                Dao.createCommunity(caller)
            }
            call.respond(communityId.value)
        }
        this.patch("/updateCommunity") {
            val caller = caller()
            val metadata = call.receive<Model.CommunityMetadata>()
            transaction {
                Dao.updateCommunityAvatar(caller, metadata.id, metadata.icon)
                Dao.updateCommunityBanner(caller, metadata.id, metadata.banner)
                Dao.updateDurableId(caller, metadata.id, metadata.code)
            }
            call.respond(HttpStatusCode.OK, Unit)
        }

        query("/communityMembers") {
            val caller = caller()
            val communityId = call.receive<Long>()
            val members = transaction {
                Dao.communityMembers(caller, communityId)
            }
            call.respond(members)
        }
        post("/communityOwner") {
            setOwner(owner = true)
        }
        delete("/communityOwner") {
            setOwner(owner = false)
        }
        delete("/communityMember") {
            val caller = caller()
            val member = call.receive<Model.CommunityMember>()
            transaction {
                Dao.removeMember(caller, member.community, Uuid.parseHex(member.uuid))
            }
            call.respond(HttpStatusCode.OK, Unit)
        }
        query("/memberGames") {
            val caller = caller()
            val member = call.receive<Model.CommunityMember>()
            val games = transaction {
                Dao.memberGames(caller, member.community, Uuid.parseHex(member.uuid))
            }
            call.respond(games)
        }
        delete("/communityGame") {
            val caller = caller()
            val communityGame = call.receive<Model.CommunityGame>()
            transaction {
                Dao.removeCommunityGame(caller, communityGame.community, communityGame.game)
            }
            call.respond(HttpStatusCode.OK, Unit)
        }

        post("/joinCommunity") {
            val caller = caller()
            val communityDurableId = call.receive<Long>()
            transaction {
                Dao.joinCommunity(caller, communityDurableId)
            }
            call.respond(HttpStatusCode.OK, Unit)
        }
    }
}

private suspend fun RoutingContext.setOwner(owner: Boolean) {
    val caller = caller()
    val member = call.receive<Model.CommunityMember>()
    transaction {
        Dao.setOwner(caller, member.community, Uuid.parseHex(member.uuid), owner)
    }
    call.respond(HttpStatusCode.OK, Unit)
}

private fun RoutingContext.caller(): Caller = callerOrNull() ?: throw Exception("No user provided")

private fun RoutingContext.callerOrNull(): Caller? {
    val uuid = call.request.header(Headers.USER) ?: return null
    val secret = call.request.header(Headers.SECRET) ?: return null
    return Caller(Uuid.parseHex(uuid), secret, adminMode = call.request.header(Headers.ADMIN_MODE) == "true")
}

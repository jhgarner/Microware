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
import kotlin.uuid.Uuid
import org.h2.tools.Server
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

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
        SchemaUtils.create(
            Tables.Sprite,
            Tables.User,
            Tables.Admin,
            Tables.Community,
            Tables.CommunityUserJoin,
            Tables.Experience,
            Tables.ExperienceGameJoin,
            Tables.Game,
            Tables.Trigger,
            Tables.Action,
            Tables.Obj,
        )
    }
    migrateExperienceFlags()
    migrateTagSets()
    migrateAddedColumns()
    migrateSharedSprites()
    migrateCommunityOwners()
}

fun Application.module() {
    install(ContentNegotiation) { json() }
    routing {
        query("/version") {
            val caller = callerOrNull()
            if (caller != null && transaction { Users.isAdmin(caller) }) {
                call.response.header(Headers.ADMIN, "true")
            }
            call.respond(APP_VERSION)
        }
        post("/publish") {
            val caller = caller()
            val publish = call.receive<Model.Publish>()
            val gameId = transaction {
                GameDao.publishGame(caller, publish.experience, publish.game)
            }
            call.respond(gameId.value)
        }
        delete("/publish") {
            val caller = caller()
            val unpublish = call.receive<Model.Unpublish>()
            transaction {
                GameDao.unpublishGame(caller, unpublish.experience, unpublish.game)
            }
            call.respond(HttpStatusCode.OK, Unit)
        }
        query("/publishedAt") {
            val caller = caller()
            val gameId = call.receive<Long>()
            val publishedAt = transaction {
                GameDao.publishedAt(caller, gameId)
            }.map { it.value }
            call.respond(publishedAt)
        }
        query("/publishableExperiences") {
            val caller = caller()
            val publishableExperiences = transaction {
                ExperienceDao.publishableExperiences(caller)
            }
            call.respond(publishableExperiences)
        }
        query("/experienceMetadatas") {
            val caller = caller()
            val communityId = call.receive<Long>()
            val experienceMetadatas = transaction {
                ExperienceDao.getExperienceMetadatas(caller, communityId)
            }
            call.respond(experienceMetadatas)
        }
        query("/experiences") {
            val caller = caller()
            val communityId = call.receive<Long>()
            val experiences = transaction {
                ExperienceDao.experiences(caller, communityId)
            }
            call.respond(experiences)
        }
        query("/experienceGames") {
            val caller = caller()
            val experienceId = call.receive<Long>()
            val games = transaction {
                GameDao.experienceGames(caller, experienceId)
            }
            call.respond(games)
        }
        post("/experienceMetadata") {
            val caller = caller()
            val metadata = call.receive<Model.SaveExperienceMetadata>()
            val experienceId = transaction {
                ExperienceDao.saveExperienceMetadata(caller, metadata)
            }
            call.respond(experienceId.value)
        }
        query("/banners") {
            val caller = caller()
            val banners = transaction {
                CommunityDao.getBanners(caller)
            }
            call.respond(banners)
        }
        query("/communityMetadata") {
            val caller = caller()
            val metadata = transaction {
                CommunityDao.getCommunityMetadata(caller)
            }
            call.respond(metadata)
        }
        post("/createCommunity") {
            val caller = caller()
            val communityId = transaction {
                CommunityDao.createCommunity(caller)
            }
            call.respond(communityId.value)
        }
        patch("/updateCommunity") {
            val caller = caller()
            val metadata = call.receive<Model.CommunityMetadata>()
            transaction {
                CommunityDao.updateCommunityAvatar(caller, metadata.id, metadata.icon)
                CommunityDao.updateCommunityBanner(caller, metadata.id, metadata.banner)
                CommunityDao.updateDurableId(caller, metadata.id, metadata.code)
            }
            call.respond(HttpStatusCode.OK, Unit)
        }

        query("/communityMembers") {
            val caller = caller()
            val communityId = call.receive<Long>()
            val members = transaction {
                CommunityDao.communityMembers(caller, communityId)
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
                CommunityDao.removeMember(caller, member.community, Uuid.parseHex(member.uuid))
            }
            call.respond(HttpStatusCode.OK, Unit)
        }
        query("/memberGames") {
            val caller = caller()
            val member = call.receive<Model.CommunityMember>()
            val games = transaction {
                GameDao.memberGames(caller, member.community, Uuid.parseHex(member.uuid))
            }
            call.respond(games)
        }
        delete("/communityGame") {
            val caller = caller()
            val communityGame = call.receive<Model.CommunityGame>()
            transaction {
                GameDao.removeCommunityGame(caller, communityGame.community, communityGame.game)
            }
            call.respond(HttpStatusCode.OK, Unit)
        }

        post("/joinCommunity") {
            val caller = caller()
            val communityDurableId = call.receive<Long>()
            transaction {
                CommunityDao.joinCommunity(caller, communityDurableId)
            }
            call.respond(HttpStatusCode.OK, Unit)
        }
    }
}

private suspend fun RoutingContext.setOwner(owner: Boolean) {
    val caller = caller()
    val member = call.receive<Model.CommunityMember>()
    transaction {
        CommunityDao.setOwner(caller, member.community, Uuid.parseHex(member.uuid), owner)
    }
    call.respond(HttpStatusCode.OK, Unit)
}

private fun RoutingContext.caller(): Caller = callerOrNull() ?: throw Exception("No user provided")

private fun RoutingContext.callerOrNull(): Caller? {
    val uuid = call.request.header(Headers.USER) ?: return null
    val secret = call.request.header(Headers.SECRET) ?: return null
    return Caller(Uuid.parseHex(uuid), secret, adminMode = call.request.header(Headers.ADMIN_MODE) == "true")
}

package com.example.microware

import com.example.microware.community.Avatar
import com.example.microware.community.Banner
import com.example.microware.community.DurableId
import com.example.microware.core.Headers
import com.example.microware.core.Model
import com.example.microware.game.model.Game
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.query
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.contentType
import io.ktor.http.path
import io.ktor.serialization.kotlinx.json.json

private val user: User = User.loadOrCreate()

private val client = HttpClient() {
    install(ContentNegotiation) {
        json()
    }
}

private fun URLBuilder.server(path: String) {
    protocol = serverAddress.protocol
    host = serverAddress.host
    port = serverAddress.port
    path(path)
}

private fun HttpRequestBuilder.asUser() {
    header(Headers.USER, user.uuid.toHexString())
    if (adminMode == AdminMode.On) header(Headers.ADMIN_MODE, "true")
}

class ServerVersion(val version: String, val isAdmin: Boolean)

suspend fun getVersion(): ServerVersion {
    val response = client.query {
        url { server("version") }
        asUser()
    }
    return ServerVersion(response.body(), isAdmin = response.headers[Headers.ADMIN] == "true")
}

suspend fun getBanners(): List<Model.Sprite> = client.query {
    url { server("banners") }
    asUser()
}.body()

suspend fun getExperienceMetadatas(communityId: Long): List<Model.ExperienceMetadata> =
    client.query {
        url { server("experienceMetadatas") }
        asUser()
        contentType(ContentType.Application.Json)
        setBody(communityId)
    }.body()

suspend fun getExperiences(communityId: Long): List<Model.Experience> = client.query {
    url { server("experiences") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(communityId)
}.body()

suspend fun getExperienceGames(experienceId: Long): List<Model.Game> = client.query {
    url { server("experienceGames") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(experienceId)
}.body()

suspend fun saveExperienceMetadata(
    id: Long?,
    communityId: Long,
    banner: Banner,
    playable: Boolean,
    publishable: Boolean,
): Long = client.post {
    url { server("experienceMetadata") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(Model.SaveExperienceMetadata(id, communityId, banner.sprite.toModel(), playable, publishable))
}.body()

suspend fun publishGame(experienceId: Long, game: Game): Long = client.post {
    url { server("publish") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(Model.Publish(game.toModel(), experienceId))
}.body()

suspend fun publishableExperiences(): List<Model.PublishableExperience> = client.query {
    url { server("publishableExperiences") }
    asUser()
}.body()

suspend fun publishedAt(gameId: Long): List<Long> = client.query {
    url { server("publishedAt") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(gameId)
}.body()

suspend fun unpublishGame(experienceId: Long, gameId: Long): HttpStatusCode = client.delete {
    url { server("publish") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(Model.Unpublish(gameId, experienceId))
}.status

suspend fun getCommunityMetadata(): List<Model.CommunityMetadata> = client.query {
    url { server("communityMetadata") }
    asUser()
}.body()

suspend fun joinCommunity(id: DurableId): HttpStatusCode = client.post {
    url { server("joinCommunity") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(id.bits)
}.status

suspend fun createCommunity(): Long = client.post {
    url { server("createCommunity") }
    asUser()
}.body()

suspend fun updateCommunity(
    id: Long,
    code: DurableId,
    avatar: Avatar,
    banner: Banner,
): HttpStatusCode = client.patch {
    url { server("updateCommunity") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(
        Model.CommunityMetadata(
            id,
            code.bits,
            avatar.sprite.toModel(),
            banner.sprite.toModel(),
        ),
    )
}.status

suspend fun getCommunityMembers(communityId: Long): List<Model.Member> = client.query {
    url { server("communityMembers") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(communityId)
}.body()

suspend fun removeMember(communityId: Long, member: User): HttpStatusCode = client.delete {
    url { server("communityMember") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(Model.CommunityMember(communityId, member.uuid.toHexString()))
}.status

suspend fun setCommunityOwner(communityId: Long, member: User, owner: Boolean): HttpStatusCode = client.request {
    method = if (owner) HttpMethod.Post else HttpMethod.Delete
    url { server("communityOwner") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(Model.CommunityMember(communityId, member.uuid.toHexString()))
}.status

suspend fun getMemberGames(communityId: Long, member: User): List<Model.Game> = client.query {
    url { server("memberGames") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(Model.CommunityMember(communityId, member.uuid.toHexString()))
}.body()

suspend fun removeCommunityGame(communityId: Long, gameId: Long): HttpStatusCode = client.delete {
    url { server("communityGame") }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(Model.CommunityGame(communityId, gameId))
}.status

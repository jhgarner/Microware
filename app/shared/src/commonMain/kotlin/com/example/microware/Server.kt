package com.example.microware

import com.example.microware.community.Banner
import com.example.microware.community.DurableId
import com.example.microware.core.Headers
import com.example.microware.core.Model
import com.example.microware.game.model.Game
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.contentType
import io.ktor.http.path
import io.ktor.serialization.kotlinx.json.json

private val user: User = User.loadOrCreate()
private val secret: DeviceSecret = DeviceSecret.loadOrCreate()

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

/** Asks [path] for something as the current user, sending [body] along. */
private suspend inline fun <reified Body> request(
    method: HttpMethod,
    path: String,
    body: Body,
): HttpResponse = client.request {
    this.method = method
    url { server(path) }
    asUser()
    contentType(ContentType.Application.Json)
    setBody(body)
}

private suspend fun request(method: HttpMethod, path: String): HttpResponse = client.request {
    this.method = method
    url { server(path) }
    asUser()
}

private fun HttpRequestBuilder.asUser() {
    header(Headers.USER, user.uuid.toHexString())
    header(Headers.SECRET, secret.value)
    if (adminMode == AdminMode.On) header(Headers.ADMIN_MODE, "true")
}

class ServerVersion(val version: String, val isAdmin: Boolean)

suspend fun getVersion(): ServerVersion {
    val response = request(HttpMethod.Query, "version")
    return ServerVersion(response.body(), isAdmin = response.headers[Headers.ADMIN] == "true")
}

suspend fun getBanners(): List<Model.Sprite> = request(HttpMethod.Query, "banners").body()

suspend fun getExperienceMetadatas(communityId: Long): List<Model.ExperienceMetadata> =
    request(HttpMethod.Query, "experienceMetadatas", communityId).body()

suspend fun getExperienceGames(experienceId: Long): List<Model.Game> =
    request(HttpMethod.Query, "experienceGames", experienceId).body()

suspend fun saveExperienceMetadata(
    id: Long?,
    communityId: Long,
    banner: Banner,
    playable: Boolean,
    publishable: Boolean,
): Long = request(
    method = HttpMethod.Post,
    path = "experienceMetadata",
    body = Model.SaveExperienceMetadata(id, communityId, banner.sprite.toModel(), playable, publishable),
).body()

suspend fun publishGame(experienceId: Long, game: Game): Long =
    request(HttpMethod.Post, "publish", Model.Publish(game.toModel(), experienceId)).body()

suspend fun publishableExperiences(): List<Model.PublishableExperience> =
    request(HttpMethod.Query, "publishableExperiences").body()

suspend fun publishedAt(gameId: Long): List<Long> = request(HttpMethod.Query, "publishedAt", gameId).body()

suspend fun unpublishGame(experienceId: Long, gameId: Long): HttpStatusCode =
    request(HttpMethod.Delete, "publish", Model.Unpublish(gameId, experienceId)).status

suspend fun getCommunityMetadata(): List<Model.CommunityMetadata> =
    request(HttpMethod.Query, "communityMetadata").body()

suspend fun joinCommunity(id: DurableId): HttpStatusCode =
    request(HttpMethod.Post, "joinCommunity", id.bits).status

suspend fun createCommunity(): Long = request(HttpMethod.Post, "createCommunity").body()

suspend fun updateCommunity(community: Model.CommunityMetadata): HttpStatusCode =
    request(HttpMethod.Patch, "updateCommunity", community).status

suspend fun getCommunityMembers(communityId: Long): List<Model.Member> =
    request(HttpMethod.Query, "communityMembers", communityId).body()

suspend fun removeMember(communityId: Long, member: User): HttpStatusCode =
    request(HttpMethod.Delete, "communityMember", Model.CommunityMember(communityId, member.uuid.toHexString())).status

suspend fun setCommunityOwner(communityId: Long, member: User, owner: Boolean): HttpStatusCode = request(
    method = if (owner) HttpMethod.Post else HttpMethod.Delete,
    path = "communityOwner",
    body = Model.CommunityMember(communityId, member.uuid.toHexString()),
).status

suspend fun getMemberGames(communityId: Long, member: User): List<Model.Game> =
    request(HttpMethod.Query, "memberGames", Model.CommunityMember(communityId, member.uuid.toHexString())).body()

suspend fun removeCommunityGame(communityId: Long, gameId: Long): HttpStatusCode =
    request(HttpMethod.Delete, "communityGame", Model.CommunityGame(communityId, gameId)).status

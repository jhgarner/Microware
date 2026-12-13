package com.example.microware.library

import androidx.compose.ui.geometry.Offset
import com.example.microware.game.model.Game
import com.example.microware.game.model.Logic
import com.example.microware.game.model.LogicTag
import com.example.microware.game.model.Obj
import com.example.microware.game.sprite.SpriteCodec
import com.example.microware.game.sprite.StoredSprite
import com.example.microware.games.store.GameStoredLogic
import com.example.microware.games.store.StoredGame
import com.example.microware.games.store.toGame
import com.example.microware.games.store.toStoredGame
import com.example.microware.games.store.toLogic
import com.example.microware.games.store.toStoredLogic
import com.example.microware.platform.AppStorage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val ObjLibraryStorageKey = "microware.library.obj.v1"
private const val LogicLibraryStorageKey = "microware.library.logic.v1"
private const val GameLibraryStorageKey = "microware.library.game.v1"

@Serializable
private data class ObjStoredLibrary(
    val objects: List<StoredObj> = emptyList(),
)

@Serializable
private data class LogicStoredLibrary(
    val logics: List<GameStoredLogic> = emptyList(),
)

@Serializable
private data class GameStoredShelf(
    val games: List<StoredGame> = emptyList(),
)

@Serializable
private data class StoredObj(
    val offsetX: Float,
    val offsetY: Float,
    val sprite: StoredSprite? = null,
    val width: Int? = null,
    val height: Int? = null,
    val pixels: List<Int>? = null,
    val tags: Set<Int> = emptySet(),
)

private val libraryJson = Json { ignoreUnknownKeys = true }

internal fun loadObjLibrary(): List<Obj> {
    val encoded = AppStorage.read(ObjLibraryStorageKey) ?: return emptyList()
    return runCatching {
        libraryJson.decodeFromString<ObjStoredLibrary>(encoded).objects.mapNotNull { it.toObj() }
    }.getOrDefault(emptyList())
}

internal fun loadLogicLibrary(): List<Logic> {
    val encoded = AppStorage.read(LogicLibraryStorageKey) ?: return emptyList()
    return runCatching {
        libraryJson.decodeFromString<LogicStoredLibrary>(encoded).logics.map { it.toLogic() }
    }.getOrDefault(emptyList())
}

internal fun loadGameLibrary(): List<Game> {
    val encoded = AppStorage.read(GameLibraryStorageKey) ?: return emptyList()
    return runCatching {
        libraryJson.decodeFromString<GameStoredShelf>(encoded).games.map { it.toGame() }
    }.getOrDefault(emptyList())
}

internal fun saveObjLibrary(objects: List<Obj>) {
    val stored = ObjStoredLibrary(objects = objects.map { it.toStoredObj() })
    AppStorage.write(ObjLibraryStorageKey, libraryJson.encodeToString(stored))
}

internal fun saveLogicLibrary(logics: List<Logic>) {
    val stored = LogicStoredLibrary(logics = logics.map { it.toStoredLogic() })
    AppStorage.write(LogicLibraryStorageKey, libraryJson.encodeToString(stored))
}

internal fun saveGameLibrary(games: List<Game>) {
    val stored = GameStoredShelf(games = games.map { it.toStoredGame() })
    AppStorage.write(GameLibraryStorageKey, libraryJson.encodeToString(stored))
}

private fun Obj.toStoredObj(): StoredObj = StoredObj(
    offsetX = offset.x,
    offsetY = offset.y,
    sprite = SpriteCodec.encode(sprite),
    tags = tags.map(LogicTag::tag).toSet(),
)

private fun StoredObj.toObj(): Obj? {
    val decodedSprite = sprite?.let(SpriteCodec::decode) ?: return null
    return Obj(
        offset = Offset(offsetX, offsetY),
        sprite = decodedSprite,
        tags = tags.map(::LogicTag).toSet(),
    )
}

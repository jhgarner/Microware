package com.example.microware.library

import com.example.microware.game.model.Game
import com.example.microware.game.model.Logic
import com.example.microware.game.model.Obj
import com.example.microware.games.store.GameStoredLogic
import com.example.microware.games.store.GameStoredObj
import com.example.microware.games.store.StoredGame
import com.example.microware.games.store.toGame
import com.example.microware.games.store.toLogic
import com.example.microware.games.store.toObj
import com.example.microware.games.store.toStoredGame
import com.example.microware.games.store.toStoredLogic
import com.example.microware.games.store.toStoredObj
import com.example.microware.platform.StoredList

internal val SavedObjects = StoredList(
    key = "microware.library.obj.v1",
    field = "objects",
    serializer = GameStoredObj.serializer(),
    toItem = GameStoredObj::toObj,
    toRecord = Obj::toStoredObj,
)

internal val SavedLogics = StoredList(
    key = "microware.library.logic.v1",
    field = "logics",
    serializer = GameStoredLogic.serializer(),
    toItem = GameStoredLogic::toLogic,
    toRecord = Logic::toStoredLogic,
)

internal val SavedLibraryGames = StoredList(
    key = "microware.library.game.v1",
    field = "games",
    serializer = StoredGame.serializer(),
    toItem = StoredGame::toGame,
    toRecord = Game::toStoredGame,
)

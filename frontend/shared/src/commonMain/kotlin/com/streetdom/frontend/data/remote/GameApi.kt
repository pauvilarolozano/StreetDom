package com.streetdom.frontend.data.remote

import com.streetdom.frontend.data.request.CreateGameRequest
import com.streetdom.frontend.data.request.FinishGameRequest
import com.streetdom.frontend.data.request.RecordMovementsRequest
import com.streetdom.frontend.data.request.StartGameRequest
import com.streetdom.frontend.data.response.CreateGameResponse
import com.streetdom.frontend.data.response.CurrentGameResponse
import com.streetdom.frontend.data.response.FinishGameResponse
import com.streetdom.frontend.data.response.GameSegmentsResponse
import com.streetdom.frontend.data.response.MovementsResponse
import com.streetdom.frontend.data.response.StartGameResponse

interface GameApi {
    suspend fun fetchCurrentGame(): CurrentGameResponse?
    suspend fun fetchGameSegments(gameId: String): GameSegmentsResponse
    suspend fun createGame(request: CreateGameRequest): CreateGameResponse
    suspend fun startGame(request: StartGameRequest): StartGameResponse
    suspend fun finishGame(request: FinishGameRequest): FinishGameResponse
    suspend fun sendMovements(gameId: String, request: RecordMovementsRequest): MovementsResponse
}

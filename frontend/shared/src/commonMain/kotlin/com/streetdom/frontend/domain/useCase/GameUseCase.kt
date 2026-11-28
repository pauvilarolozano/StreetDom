package com.streetdom.frontend.domain.useCase

import com.streetdom.frontend.domain.model.CurrentGame
import com.streetdom.frontend.domain.model.GpsPosition
import com.streetdom.frontend.domain.repository.GameRepository
import com.streetdom.frontend.domain.repository.LocationRepository
import com.streetdom.frontend.domain.result.CreateGameResult
import com.streetdom.frontend.domain.result.FinishGameResult
import com.streetdom.frontend.domain.result.GetCurrentGameResult
import com.streetdom.frontend.domain.result.GetGameSegmentsResult
import com.streetdom.frontend.domain.result.SendMovementsResult
import com.streetdom.frontend.domain.result.StartGameResult
import kotlinx.coroutines.flow.StateFlow

class GameUseCase(
    private val locationRepository: LocationRepository,
    private val gameRepository: GameRepository,
) {

    val currentGame : StateFlow<CurrentGame?> = gameRepository.currentGame

    suspend fun loadCurrentGame(): GetCurrentGameResult {
        return gameRepository.loadCurrentGame()
    }

    suspend fun loadGameSegments(gameId: String): GetGameSegmentsResult {
        return gameRepository.loadGameSegments(gameId)
    }

    suspend fun createGame(): CreateGameResult {
        val currentGpsPosition = locationRepository.getCurrentLocation()
            ?: return CreateGameResult.NoLocationAvailable

        val createResult = gameRepository.createGame(currentGpsPosition)
        if (createResult !is CreateGameResult.Success) return createResult

        val segmentsResult = gameRepository.loadGameSegments(createResult.game.gameId)
        return if (segmentsResult is GetGameSegmentsResult.Success) {
            val updatedGame = currentGame.value ?: createResult.game
            CreateGameResult.Success(updatedGame)
        } else {
            CreateGameResult.SegmentsLoadError
        }
    }

    suspend fun startGame(): StartGameResult {
        val currentGame = currentGame.value
            ?: return StartGameResult.NoGameIdAvailable

        if (currentGame.state.equals("IN_PROGRESS", ignoreCase = true)) {
            return StartGameResult.Success(currentGame)
        }

        return gameRepository.startGame(currentGame.gameId)
    }

    suspend fun finishGame(): FinishGameResult {
        val currentGame = currentGame.value
            ?: return FinishGameResult.NoGameIdAvailable

        return gameRepository.finishGame(currentGame.gameId)
    }


    suspend fun sendMovements(gameId: String, positions: List<GpsPosition>): SendMovementsResult {
        val currentGame = currentGame.value
            ?: return SendMovementsResult.NoGameIdAvailable

        if (currentGame.gameId != gameId) {
            return SendMovementsResult.NoGameIdAvailable
        }

        if (positions.isEmpty()) {
            return SendMovementsResult.EmptyPositions
        }

        return gameRepository.sendMovements(gameId, positions)
    }

    fun clearCurrentGame() {
        gameRepository.clearCurrentGame()
    }
}

package com.streetdom.frontend.data.repository

import com.streetdom.frontend.data.mapper.toDomain
import com.streetdom.frontend.data.remote.GameApi
import com.streetdom.frontend.data.request.CreateGameRequest
import com.streetdom.frontend.data.request.FinishGameRequest
import com.streetdom.frontend.data.request.GpsPositionRequest
import com.streetdom.frontend.data.request.RecordMovementsRequest
import com.streetdom.frontend.data.request.StartGameRequest
import com.streetdom.frontend.data.response.ErrorResponse
import com.streetdom.frontend.domain.model.CurrentGame
import com.streetdom.frontend.domain.model.GpsPosition
import com.streetdom.frontend.domain.model.Player
import com.streetdom.frontend.domain.model.PlayerRole
import com.streetdom.frontend.domain.model.StreetSegment
import com.streetdom.frontend.domain.model.StreetSegmentState
import com.streetdom.frontend.domain.repository.GameRepository
import com.streetdom.frontend.domain.result.CreateGameResult
import com.streetdom.frontend.domain.result.FinishGameResult
import com.streetdom.frontend.domain.result.GetCurrentGameResult
import com.streetdom.frontend.domain.result.GetGameSegmentsResult
import com.streetdom.frontend.domain.result.SendMovementsResult
import com.streetdom.frontend.domain.result.StartGameResult
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GameRepositoryImpl(
    private val gameApi: GameApi,
) : GameRepository {

    private val _currentGame = MutableStateFlow<CurrentGame?>(null)
    override val currentGame: StateFlow<CurrentGame?> = _currentGame.asStateFlow()

    override suspend fun createGame(gpsPosition: GpsPosition): CreateGameResult {
        return try {
            val request = CreateGameRequest(
                gpsPosition = GpsPositionRequest(
                    latitude = gpsPosition.latitude,
                    longitude = gpsPosition.longitude,
                    recordedAt = gpsPosition.recordedAt ?: "",
                    accuracyMeters = gpsPosition.accuracyMeters ?: 0.0,
                ),
            )

            val response = gameApi.createGame(request)

            val game = CurrentGame(
                gameId = response.gameId,
                state = response.state,
            )

            _currentGame.value = game
            CreateGameResult.Success(game)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: ClientRequestException) {
            CreateGameResult.ServerError
        } catch (_: ServerResponseException) {
            CreateGameResult.ServerError
        } catch (_: Exception) {
            CreateGameResult.NetworkError
        }
    }

    override suspend fun startGame(gameId: String): StartGameResult {
        return try {
            val request = StartGameRequest(gameId = gameId)
            val response = gameApi.startGame(request)

            _currentGame.update { activeGame ->
                if (activeGame?.gameId == gameId) {
                    activeGame.copy(
                        state = response.state,
                        startedAt = response.startedAt ?: activeGame.startedAt,
                        player = response.player?.let { p ->
                            Player(
                                userId = p.userId,
                                gameId = p.gameId,
                                role = PlayerRole.fromString(p.role),
                                joinedAt = p.joinedAt,
                            )
                        } ?: activeGame.player,
                    )
                } else {
                    activeGame
                }
            }

            val updatedGame = _currentGame.value
            if (updatedGame != null) StartGameResult.Success(updatedGame) else StartGameResult.ServerError
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: ClientRequestException) {
            StartGameResult.ServerError
        } catch (_: ServerResponseException) {
            StartGameResult.ServerError
        } catch (_: Exception) {
            StartGameResult.NetworkError
        }
    }

    override suspend fun finishGame(gameId: String): FinishGameResult {
        return try {
            val request = FinishGameRequest(gameId = gameId)
            val response = gameApi.finishGame(request)

            clearCurrentGame()

            FinishGameResult.Success(response)
        } catch (exception: CancellationException) {
            throw exception
        } catch (e: ClientRequestException) {
            try {
                val errorBody = e.response.body<ErrorResponse>()
                when (errorBody.code) {
                    "GAME_CANNOT_BE_FINISHED" -> FinishGameResult.GameCannotBeFinished(
                        errorBody.message ?: "Only a game in CREATED or IN_PROGRESS state can be finished",
                    )
                    "PLAYER_NOT_FOUND" -> FinishGameResult.PlayerNotFound(
                        errorBody.message ?: "The player was not found in the requested game",
                    )
                    "GAME_NOT_FOUND" -> FinishGameResult.GameNotFound(
                        errorBody.message ?: "The requested game was not found",
                    )
                    else -> FinishGameResult.ServerError
                }
            } catch (_: Exception) {
                FinishGameResult.ServerError
            }
        } catch (_: ServerResponseException) {
            FinishGameResult.ServerError
        } catch (_: Exception) {
            FinishGameResult.NetworkError
        }
    }

    override suspend fun loadCurrentGame(): GetCurrentGameResult {
        return try {
            val game = gameApi.fetchCurrentGame()?.toDomain()
            _currentGame.value = game
            if (game == null) GetCurrentGameResult.NotFound else GetCurrentGameResult.Success(game)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: ClientRequestException) {
            GetCurrentGameResult.ServerError
        } catch (_: ServerResponseException) {
            GetCurrentGameResult.ServerError
        } catch (_: Exception) {
            GetCurrentGameResult.NetworkError
        }
    }

    override suspend fun loadGameSegments(gameId: String): GetGameSegmentsResult {
        return try {
            val response = gameApi.fetchGameSegments(gameId)
            val segments = response.segments.map { it.toDomain() }

            _currentGame.update { activeGame ->
                if (activeGame?.gameId == gameId) activeGame.copy(segments = segments) else activeGame
            }

            GetGameSegmentsResult.Success(segments)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: ClientRequestException) {
            GetGameSegmentsResult.NotFound
        } catch (_: ServerResponseException) {
            GetGameSegmentsResult.ServerError
        } catch (_: Exception) {
            GetGameSegmentsResult.NetworkError
        }
    }


    override suspend fun sendMovements(gameId: String, positions: List<GpsPosition>): SendMovementsResult {
        if (positions.isEmpty()) {
            return SendMovementsResult.EmptyPositions
        }

        val activeGame = _currentGame.value
        if (activeGame == null || activeGame.gameId != gameId) {
            return SendMovementsResult.NoGameIdAvailable
        }

        val validPositions = positions.filter {
            it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
        }
        if (validPositions.isEmpty()) {
            return SendMovementsResult.EmptyPositions
        }

        val limitedPositions = validPositions.take(50)

        val request = RecordMovementsRequest(
            positions = limitedPositions.map { pos ->
                GpsPositionRequest(
                    latitude = pos.latitude,
                    longitude = pos.longitude,
                    recordedAt = if (!pos.recordedAt.isNullOrBlank()) pos.recordedAt else "1970-01-01T00:00:00Z",
                    accuracyMeters = pos.accuracyMeters?.takeIf { it > 0 },
                )
            }
        )

        return try {
            val response = gameApi.sendMovements(gameId, request)

            _currentGame.update { currentGame ->
                if (currentGame?.gameId == gameId) {
                    val updatedSegments = currentGame.segments.map { segment ->
                        val changed = response.changedSegments.firstOrNull { it.streetSegmentId == segment.streetSegmentId }
                        if (changed != null) {
                            segment.copy(state = StreetSegmentState.fromString(changed.state))
                        } else {
                            segment
                        }
                    }
                    currentGame.copy(segments = updatedSegments)
                } else {
                    currentGame
                }
            }

            val changedSegmentsDomain = response.changedSegments.map { changed ->
                StreetSegment(
                    streetSegmentId = changed.streetSegmentId,
                    state = StreetSegmentState.fromString(changed.state),
                    geometry = emptyList()
                )
            }

            SendMovementsResult.Success(changedSegmentsDomain)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: ClientRequestException) {
            SendMovementsResult.ServerError
        } catch (_: ServerResponseException) {
            SendMovementsResult.ServerError
        } catch (_: Exception) {
            SendMovementsResult.NetworkError
        }
    }

    override fun clearCurrentGame() {
        _currentGame.value = null
    }

}

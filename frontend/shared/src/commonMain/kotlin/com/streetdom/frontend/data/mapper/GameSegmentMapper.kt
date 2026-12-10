package com.streetdom.frontend.data.mapper

import com.streetdom.frontend.data.response.CurrentGameResponse
import com.streetdom.frontend.data.response.PlayerResponse
import com.streetdom.frontend.data.response.StreetSegmentResponse
import com.streetdom.frontend.domain.model.CurrentGame
import com.streetdom.frontend.domain.model.GpsPosition
import com.streetdom.frontend.domain.model.Player
import com.streetdom.frontend.domain.model.PlayerRole
import com.streetdom.frontend.domain.model.PlayerType
import com.streetdom.frontend.domain.model.StreetSegment
import com.streetdom.frontend.domain.model.StreetSegmentState

fun StreetSegmentResponse.toDomain(): StreetSegment = StreetSegment(
    streetSegmentId = streetSegmentId,
    state = StreetSegmentState.fromString(state),
    geometry = geometry.map { GpsPosition(latitude = it.latitude, longitude = it.longitude) }
)

fun PlayerResponse.toDomain(): Player = Player(
    id = id,
    gameId = gameId,
    type = PlayerType.fromString(type),
    role = PlayerRole.fromString(role),
    joinedAt = joinedAt,
)

fun CurrentGameResponse.toDomain(): CurrentGame = CurrentGame(
    gameId = gameId,
    state = state,
    segments = segments.map { it.toDomain() },
    currentPlayer = currentPlayer.toDomain(),
    otherPlayers = otherPlayers.map { it.toDomain() },
    createdAt = createdAt,
    startedAt = startedAt,
    finishedAt = finishedAt,
)

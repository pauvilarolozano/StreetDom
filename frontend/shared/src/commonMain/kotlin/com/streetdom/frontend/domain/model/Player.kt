package com.streetdom.frontend.domain.model

data class Player(
    val id: String,
    val gameId: String,
    val type: PlayerType,
    val role: PlayerRole,
    val joinedAt: String,
)

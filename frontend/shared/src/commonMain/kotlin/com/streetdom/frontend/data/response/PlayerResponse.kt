package com.streetdom.frontend.data.response

import kotlinx.serialization.Serializable

@Serializable
data class PlayerResponse(
    val id: String,
    val gameId: String,
    val role: String,
    val joinedAt: String,
    val type: String,
)

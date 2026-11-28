package com.streetdom.frontend.data.response

import kotlinx.serialization.Serializable

@Serializable
data class ChangedSegmentResponse(
    val gameId: String? = null,
    val streetSegmentId: String,
    val state: String,
)

package com.streetdom.frontend.data.response

import kotlinx.serialization.Serializable

@Serializable
data class MovementsResponse(
    val changedSegments: List<ChangedSegmentResponse> = emptyList(),
)

package com.streetdom.frontend.data.request

import kotlinx.serialization.Serializable

@Serializable
data class RecordMovementsRequest(
    val positions: List<GpsPositionRequest>
)

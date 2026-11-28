package com.streetdom.frontend.domain.repository

import com.streetdom.frontend.domain.model.GpsPosition
import kotlinx.coroutines.flow.Flow

interface LocationRepository {

    suspend fun getCurrentLocation(): GpsPosition?
    fun locationStream(): Flow<GpsPosition>
    fun isLocationEnabled(): Boolean
}

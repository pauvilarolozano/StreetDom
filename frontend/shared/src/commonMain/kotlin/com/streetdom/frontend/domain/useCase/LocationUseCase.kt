package com.streetdom.frontend.domain.useCase

import com.streetdom.frontend.domain.model.GpsPosition
import com.streetdom.frontend.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow

class LocationUseCase(
    private val locationRepository: LocationRepository
) {

    suspend fun getCurrentLocation(): GpsPosition? {
        return locationRepository.getCurrentLocation()
    }
    fun locationUpdates(): Flow<GpsPosition> {
        return locationRepository.locationStream()
    }

    fun isLocationEnabled(): Boolean {
        return locationRepository.isLocationEnabled()
    }

}

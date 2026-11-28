package com.streetdom.frontend.presentation.screens.play

import com.streetdom.frontend.domain.model.CurrentGame
import com.streetdom.frontend.domain.model.GpsPosition
import com.streetdom.frontend.domain.model.GpsSignalQuality

data class PlayUiState(
    val currentGame: CurrentGame? = null,
    val currentGpsPosition: GpsPosition? = null,
    val isTrackingActive: Boolean = false,
    val isLoading: Boolean = false,
    val signalQuality: GpsSignalQuality = GpsSignalQuality.GOOD,
    val errorMessage: String? = null,
)

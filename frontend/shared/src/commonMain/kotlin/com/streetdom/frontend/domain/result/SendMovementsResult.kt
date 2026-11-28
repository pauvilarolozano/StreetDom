package com.streetdom.frontend.domain.result

import com.streetdom.frontend.domain.model.StreetSegment

sealed interface SendMovementsResult {
    data class Success(val changedSegments: List<StreetSegment>) : SendMovementsResult
    data object NoGameIdAvailable : SendMovementsResult
    data object EmptyPositions : SendMovementsResult
    data object NetworkError : SendMovementsResult
    data object ServerError : SendMovementsResult
}

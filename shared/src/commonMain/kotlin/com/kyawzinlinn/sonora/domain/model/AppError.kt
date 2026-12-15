package com.kyawzinlinn.sonora.domain.model

import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts

sealed interface AppError {
    val userMessage: String

    data class Offline(
        override val userMessage: String = SharedTexts.get(SharedText.ERROR_OFFLINE),
    ) : AppError

    data class NetworkFailure(
        override val userMessage: String = SharedTexts.get(SharedText.ERROR_NETWORK),
    ) : AppError

    data class UnavailableSource(
        override val userMessage: String = SharedTexts.get(SharedText.ERROR_UNAVAILABLE),
    ) : AppError

    /** YouTube is refusing stream requests from this network or device (its bot check). Usually temporary. */
    data class BlockedByYouTube(
        override val userMessage: String = SharedTexts.get(SharedText.ERROR_YOUTUBE_BLOCKED),
    ) : AppError

    data class RateLimited(
        override val userMessage: String = SharedTexts.get(SharedText.ERROR_RATE_LIMITED),
    ) : AppError

    data class InvalidInput(
        override val userMessage: String = SharedTexts.get(SharedText.ERROR_INVALID),
    ) : AppError

    data class Unknown(
        override val userMessage: String = SharedTexts.get(SharedText.ERROR_UNKNOWN),
    ) : AppError
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

package com.kyawzinlinn.sonora.domain.model

import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText

sealed interface AppError {
    val userMessage: String

    data class Offline(
        override val userMessage: String = AppText.get(R.string.error_offline),
    ) : AppError

    data class NetworkFailure(
        override val userMessage: String = AppText.get(R.string.error_network),
    ) : AppError

    data class UnavailableSource(
        override val userMessage: String = AppText.get(R.string.error_unavailable),
    ) : AppError

    /** YouTube is refusing stream requests from this network or device (its bot check). Usually temporary. */
    data class BlockedByYouTube(
        override val userMessage: String = AppText.get(R.string.error_youtube_blocked),
    ) : AppError

    data class RateLimited(
        override val userMessage: String = AppText.get(R.string.error_rate_limited),
    ) : AppError

    data class InvalidInput(
        override val userMessage: String = AppText.get(R.string.error_invalid),
    ) : AppError

    data class Unknown(
        override val userMessage: String = AppText.get(R.string.error_unknown),
    ) : AppError
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

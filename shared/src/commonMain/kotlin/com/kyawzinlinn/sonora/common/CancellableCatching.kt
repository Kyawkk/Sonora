package com.kyawzinlinn.sonora.common

import kotlinx.coroutines.TimeoutCancellationException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Like [runCatching], but lets coroutine cancellation through. Plain `runCatching` around a
 * suspend call also catches [CancellationException], so a cancelled job (lyrics for a song the
 * user already skipped, a page that was closed) carried on and wrote stale results.
 * A timeout from `withTimeout` is still reported as a failure, as before.
 */
inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: TimeoutCancellationException) {
        Result.failure(e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }

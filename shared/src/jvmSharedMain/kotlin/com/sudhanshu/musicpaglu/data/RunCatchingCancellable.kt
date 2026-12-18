package com.sudhanshu.musicpaglu.data

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * [runCatching] for suspend code. When the calling coroutine has been
 * cancelled, the [CancellationException] is thrown on and not turned into a
 * failure, so the coroutine stops instead of carrying on as if the call had
 * only found nothing.
 *
 * A timeout inside [block] is a [CancellationException] too, but the caller is
 * still active then, so it stays a failure like any other.
 */
suspend inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: Throwable) {
        if (e is CancellationException) currentCoroutineContext().ensureActive()
        Result.failure(e)
    }

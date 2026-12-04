package com.hidaka.klaro

import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Tunggu ListenableFuture (CameraX) tanpa memblokir thread. */
suspend fun <T> ListenableFuture<T>.awaitOn(ex: Executor): T =
    suspendCancellableCoroutine { c ->
        addListener({
            try { c.resume(get()) } catch (e: Throwable) { c.resumeWithException(e) }
        }, ex)
    }

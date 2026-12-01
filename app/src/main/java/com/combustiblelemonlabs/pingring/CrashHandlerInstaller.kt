package com.combustiblelemonlabs.pingring

import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Installs the process-wide uncaught-exception logger exactly once.
 *
 * The guard is deliberately static: an Activity field is per-instance, so a
 * rotation installs a second handler that delegates to the first, and every
 * further recreation adds another link to the chain.
 */
object CrashHandlerInstaller {
    private val installed = AtomicBoolean(false)

    fun install(): Boolean = installIfNeeded(
        flag = installed,
        currentHandler = { Thread.getDefaultUncaughtExceptionHandler() },
        setHandler = { handler -> Thread.setDefaultUncaughtExceptionHandler(handler) },
        log = { thread, throwable ->
            Log.e("PingRingCrash", "Unhandled exception on thread ${thread.name}", throwable)
        },
    )

    /** Injectable seam so the once-only rule can be tested without touching the JVM's handler. */
    internal fun installIfNeeded(
        flag: AtomicBoolean,
        currentHandler: () -> Thread.UncaughtExceptionHandler?,
        setHandler: (Thread.UncaughtExceptionHandler) -> Unit,
        log: (Thread, Throwable) -> Unit,
    ): Boolean {
        if (!flag.compareAndSet(false, true)) return false
        val original = currentHandler()
        setHandler { thread, throwable ->
            log(thread, throwable)
            original?.uncaughtException(thread, throwable)
        }
        return true
    }
}

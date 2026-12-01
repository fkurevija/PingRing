package com.combustiblelemonlabs.pingring

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class CrashHandlerInstallerTest {
    @Test
    fun `the process-wide guard installs the handler only once`() {
        val flag = AtomicBoolean(false)
        var installations = 0
        var installed: Thread.UncaughtExceptionHandler? = null

        assertTrue(CrashHandlerInstaller.installIfNeeded(
            flag,
            { null },
            { handler -> installations++; installed = handler },
            { _, _ -> },
        ))
        assertFalse(CrashHandlerInstaller.installIfNeeded(
            flag,
            { null },
            { handler -> installations++; installed = handler },
            { _, _ -> },
        ))

        assertEquals(1, installations)
        assertTrue(installed != null)
    }

    @Test
    fun `the installed handler logs the crash and delegates to the previous handler`() {
        val failures = mutableListOf<Throwable>()
        val previous = Thread.UncaughtExceptionHandler { _, throwable -> failures += throwable }
        var installed: Thread.UncaughtExceptionHandler? = null
        var logged = 0

        CrashHandlerInstaller.installIfNeeded(
            AtomicBoolean(false),
            { previous },
            { handler -> installed = handler },
            { _, _ -> logged++ },
        )

        val boom = IllegalStateException("boom")
        installed!!.uncaughtException(Thread.currentThread(), boom)
        assertEquals(1, logged)
        assertEquals(listOf(boom), failures)
    }
}

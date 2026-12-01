package com.combustiblelemonlabs.pingring.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class RepositoryOwnerTest {
    @Test
    fun `replacing the owner stops the previous radios before publishing the new instance`() {
        val stopped = mutableListOf<String>()
        val owner = RepositoryOwner<String> { stopped += it ?: "none" }

        val first = owner.replace("first")
        val second = owner.replace("second")

        assertSame(second, owner.current)
        assertEquals(listOf("none", "first"), stopped)
        assertSame(first, stopped[1])
    }

    @Test
    fun `clearing the owner stops the current instance`() {
        val stopped = mutableListOf<String>()
        val owner = RepositoryOwner<String> { stopped += it ?: "none" }
        owner.replace("active")

        owner.clear()

        assertNull(owner.current)
        assertEquals(listOf("none", "active"), stopped)
    }
}

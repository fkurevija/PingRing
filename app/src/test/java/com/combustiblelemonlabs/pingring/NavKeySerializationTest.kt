package com.combustiblelemonlabs.pingring

import com.combustiblelemonlabs.pingring.ui.navigation.AboutKey
import com.combustiblelemonlabs.pingring.ui.navigation.AppSettingsKey
import com.combustiblelemonlabs.pingring.ui.navigation.HomeKey
import com.combustiblelemonlabs.pingring.ui.navigation.HostSetupKey
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Navigation 3 saves the back stack with kotlinx.serialization; every key must opt in. */
class NavKeySerializationTest {
    @Test
    fun `AboutKey carries the Serializable annotation like every other saved destination`() {
        val annotation = AboutKey::class.java.getAnnotation(Serializable::class.java)

        assertNotNull("AboutKey must be @Serializable so the back stack can be saved", annotation)
    }

    @Test
    fun `AboutKey has a generated serializer for back-stack save and restore`() {
        // Compiles only when AboutKey is @Serializable; the generated serializer
        // is what Navigation 3 uses to save and restore the back stack.
        val serializer = AboutKey.serializer()

        assertTrue(serializer.descriptor.serialName.contains("AboutKey"))
    }

    @Test
    fun `all navigation keys are annotated`() {
        listOf(HomeKey, AppSettingsKey, AboutKey, HostSetupKey("E1")).forEach { key ->
            assertNotNull(
                "${key::class.simpleName} must be @Serializable",
                key::class.java.getAnnotation(Serializable::class.java),
            )
        }
        assertEquals(HomeKey, HomeKey)
    }
}

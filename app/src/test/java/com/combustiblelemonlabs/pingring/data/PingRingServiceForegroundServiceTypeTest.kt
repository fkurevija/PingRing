package com.combustiblelemonlabs.pingring.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for foreground-service-type selection.
 *
 * Extracted from [PingRingService.onStartCommand] so the emulator crash
 * boundary can be verified on the JVM without a device or emulator:
 * the emulator AMS rejects hardware-backed foreground service types and
 * `type none` (0) is prohibited on targetSDK 33+.
 *
 * The constants below mirror their Android framework equivalents so the test
 * stays self-contained (no Robolectric dependency):
 *   CONNECTED_DEVICE = ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE (8)
 *   LOCATION         = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION (4)
 *   UPSIDE_DOWN_CAKE = Build.VERSION_CODES.UPSIDE_DOWN_CAKE (34)
 *   TIRAMISU         = Build.VERSION_CODES.TIRAMISU (33)
 */
class PingRingServiceForegroundServiceTypeTest {

    companion object {
        private const val CONNECTED_DEVICE = 16
        private const val LOCATION = 8
        private const val API_UPSIDE_DOWN_CAKE = 34
        private const val API_TIRAMISU = 33
    }

    @Test
    fun `debug build uses connected-device only`() {
        assertEquals(
            CONNECTED_DEVICE,
            foregroundServiceType(debug = true, sdkInt = API_UPSIDE_DOWN_CAKE)
        )
    }

    @Test
    fun `release build at or above upside-down-cake uses connected-device plus location`() {
        assertEquals(
            CONNECTED_DEVICE or LOCATION,
            foregroundServiceType(debug = false, sdkInt = API_UPSIDE_DOWN_CAKE)
        )
    }

    @Test
    fun `release build below upside-down-cake uses connected-device only`() {
        assertEquals(
            CONNECTED_DEVICE,
            foregroundServiceType(debug = false, sdkInt = API_TIRAMISU)
        )
    }
}

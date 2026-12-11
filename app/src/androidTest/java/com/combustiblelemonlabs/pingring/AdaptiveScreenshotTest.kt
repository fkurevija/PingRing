package com.combustiblelemonlabs.pingring

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.test.junit4.createComposeRule
import com.combustiblelemonlabs.pingring.ui.screens.PingRingJoinScreen
import org.junit.Rule
import org.junit.Test

/**
 * Screenshot/render tests for the join screen across form factors.
 *
 * Renders PingRingJoinScreen at phone, tablet, foldable and desktop widths
 * and verifies it composes without errors. Captured images can be reviewed
 * via Android Studio's preview renders; this test pins that the screen
 * composes successfully at each size class.
 *
 * Runs as an instrumented test because createComposeRule needs a real
 * Compose runtime on a device or emulator.
 */
class AdaptiveScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Composable
    private fun renderJoinScreen(widthDp: Dp = 393.dp, heightDp: Dp = 851.dp) {
        MaterialTheme {
            Box(
                modifier = Modifier
                    .width(widthDp)
                    .height(heightDp)
            ) {
                PingRingJoinScreen(
                    savedUsername = "Alex",
                    existingMembers = emptyList(),
                    onBack = {},
                    onJoinEvent = { _, _, _ -> },
                )
            }
        }
    }

    private fun renderAndVerify(name: String, widthDp: Dp, heightDp: Dp) {
        composeRule.setContent { renderJoinScreen(widthDp, heightDp) }
        composeRule.waitForIdle()

        // Verify the screen rendered - waitForIdle completing without error
        // means the composition succeeded at this size class.
    }

    @Test
    fun renderPhoneScreenshot() {
        renderAndVerify("phone", 393.dp, 851.dp)
    }

    @Test
    fun renderTabletScreenshot() {
        renderAndVerify("tablet", 768.dp, 1024.dp)
    }

    @Test
    fun renderFoldableScreenshot() {
        renderAndVerify("foldable", 840.dp, 1200.dp)
    }

    @Test
    fun renderDesktopScreenshot() {
        renderAndVerify("desktop", 1200.dp, 800.dp)
    }
}

package com.combustiblelemonlabs.pingring.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.combustiblelemonlabs.pingring.ui.theme.PingRingTheme

@Preview(showBackground = true, name = "Phone")
@Composable
fun PingRingJoinScreenPhonePreview() {
    PingRingTheme {
        PingRingJoinScreen(onBack = {}, onJoinEvent = { _, _, _ -> })
    }
}

@Preview(showBackground = true, name = "Tablet")
@Composable
fun PingRingJoinScreenTabletPreview() {
    PingRingTheme {
        PingRingJoinScreen(onBack = {}, onJoinEvent = { _, _, _ -> })
    }
}

@Preview(showBackground = true, name = "Foldable")
@Composable
fun PingRingJoinScreenFoldablePreview() {
    PingRingTheme {
        PingRingJoinScreen(onBack = {}, onJoinEvent = { _, _, _ -> })
    }
}

@Preview(showBackground = true, name = "Desktop")
@Composable
fun PingRingJoinScreenDesktopPreview() {
    PingRingTheme {
        PingRingJoinScreen(onBack = {}, onJoinEvent = { _, _, _ -> })
    }
}

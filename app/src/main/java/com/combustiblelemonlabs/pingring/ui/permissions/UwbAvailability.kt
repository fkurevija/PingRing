package com.combustiblelemonlabs.pingring.ui.permissions

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.combustiblelemonlabs.pingring.R
import com.combustiblelemonlabs.pingring.data.DiscoveryRepository

class UwbAvailability(
    val hardwareSupported: Boolean,
    val permissionGranted: Boolean,
    val onRequestAccess: () -> Unit
) {
    val isUsable: Boolean get() = hardwareSupported && permissionGranted

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UwbAvailability) return false
        return hardwareSupported == other.hardwareSupported &&
            permissionGranted == other.permissionGranted
    }

    override fun hashCode(): Int =
        31 * hardwareSupported.hashCode() + permissionGranted.hashCode()

    override fun toString(): String =
        "UwbAvailability(hardwareSupported=$hardwareSupported, permissionGranted=$permissionGranted)"
}

@Composable
fun rememberUwbAvailability(hardwareSupported: Boolean): UwbAvailability {
    val context = LocalContext.current
    val unsupportedMessage = stringResource(R.string.uwb_not_supported)
    val unsupportedOsMessage = stringResource(R.string.uwb_os_too_old)

    val initialGranted = if (hardwareSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.checkSelfPermission(Manifest.permission.UWB_RANGING) == PackageManager.PERMISSION_GRANTED
    } else {
        !hardwareSupported
    }
    val permissionGrantedState = remember { mutableStateOf(initialGranted) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGrantedState.value = granted
    }

    return remember(hardwareSupported, permissionGrantedState.value, context, unsupportedMessage, unsupportedOsMessage) {
        UwbAvailability(
            hardwareSupported = hardwareSupported,
            permissionGranted = permissionGrantedState.value,
            onRequestAccess = {
                if (!hardwareSupported || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    Toast.makeText(
                        context,
                        if (!hardwareSupported) unsupportedMessage else unsupportedOsMessage,
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val currentStatus = context.checkSelfPermission(Manifest.permission.UWB_RANGING)
                    if (currentStatus == PackageManager.PERMISSION_GRANTED) {
                        permissionGrantedState.value = true
                    } else {
                        launcher.launch(Manifest.permission.UWB_RANGING)
                    }
                }
            }
        )
    }
}

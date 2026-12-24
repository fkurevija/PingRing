package com.combustiblelemonlabs.pingring.ui.permissions

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.combustiblelemonlabs.pingring.BuildConfig
import com.combustiblelemonlabs.pingring.R
import kotlinx.coroutines.delay

private fun isPermissionDeclaredOnDevice(packageManager: PackageManager, permission: String): Boolean {
    return try {
        packageManager.getPermissionInfo(permission, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}

@Composable
fun PermissionWrapper(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val packageManager = context.packageManager

    val hasBluetooth = remember(packageManager) {
        packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) ||
                packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
    }
    val hasWifi = remember(packageManager) {
        packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI) ||
                packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
    }
    val hasLocation = remember(packageManager) {
        packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION) ||
                packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS) ||
                packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_NETWORK)
    }

    val permissions = remember(hasBluetooth, hasWifi, hasLocation) {
        val list = mutableListOf<String>()
        if (hasLocation) {
            list.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (hasBluetooth && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list.add(Manifest.permission.BLUETOOTH_SCAN)
            list.add(Manifest.permission.BLUETOOTH_CONNECT)
            list.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        }
        if (hasWifi && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            isPermissionDeclaredOnDevice(packageManager, Manifest.permission.ACCESS_LOCAL_NETWORK)
        ) {
            list.add(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
        list.toTypedArray()
    }

    if (permissions.isEmpty()) {
        content()
        return
    }

    var allGranted by remember { mutableStateOf(
        BuildConfig.DEBUG || permissions.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    ) }

    LaunchedEffect(permissions) {
        while (true) {
            val now = BuildConfig.DEBUG || permissions.all {
                context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
            }
            if (now != allGranted) {
                allGranted = now
            }
            delay(1000)
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        // Permissions may have changed; LaunchedEffect above will detect and update allGranted
    }

    if (allGranted) {
        content()
    } else {
        PermissionRationale(permissions, launcher)
    }
}

@Composable
fun PermissionRationale(
    permissions: Array<String>,
    launcher: androidx.activity.result.ActivityResultLauncher<Array<String>>,
) {
    val context = LocalContext.current

    val anyNotGranted = permissions.any { permission ->
        context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (anyNotGranted) {
            Text(
                text = stringResource(R.string.permissions_required),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.permissions_permanently_denied),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        .addCategory(Intent.CATEGORY_DEFAULT)
                        .setData(android.net.Uri.parse("package:${context.packageName}"))
                    context.startActivity(intent)
                }
            ) {
                Text(stringResource(R.string.open_app_settings))
            }
        } else {
            Text(
                text = stringResource(R.string.permissions_required),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.permissions_rationale),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = { launcher.launch(permissions) }) {
                Text(stringResource(R.string.grant_permissions))
            }
        }
    }
}

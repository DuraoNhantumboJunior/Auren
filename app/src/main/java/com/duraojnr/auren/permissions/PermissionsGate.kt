package com.duraojnr.auren.permissions

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.duraojnr.auren.R
import com.duraojnr.auren.ui.designsystem.PrimaryButton
import com.duraojnr.auren.ui.theme.AppColors

/** The only permission the app can't work without: reading local audio. */
fun libraryPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
    else Manifest.permission.READ_EXTERNAL_STORAGE

/** Playback notification controls. Null where the permission doesn't exist. */
fun notificationPermission(): String? =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null

/** Bluetooth output names. Null where the permission doesn't exist. */
fun bluetoothPermission(): String? =
    if (Build.VERSION.SDK_INT >= 31) Manifest.permission.BLUETOOTH_CONNECT else null

private fun isGranted(context: android.content.Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Shows [content] once the library permission is granted. Until then,
 * shows a short explanation screen with a button that triggers the
 * system permission dialog. Optional permissions are asked for later,
 * in context — see [rememberOptionalPermissionRequest].
 */
@Composable
fun PermissionsGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(isGranted(context, libraryPermission())) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { result ->
        granted = result
    }

    if (granted) {
        content()
    } else {
        PermissionRationale(onRequest = { launcher.launch(libraryPermission()) })
    }
}

/**
 * Returns a function that asks for [permission] the first time it's called
 * (once per screen session) if it isn't granted yet. Call it at the moment
 * the feature that needs the permission is actually used.
 */
@Composable
fun rememberOptionalPermissionRequest(
    permission: String?,
    onResult: (Boolean) -> Unit = {},
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onResult)
    var asked by rememberSaveable { mutableStateOf(false) }
    return {
        if (permission != null && !asked && !isGranted(context, permission)) {
            asked = true
            launcher.launch(permission)
        }
    }
}

@Composable
private fun PermissionRationale(onRequest: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .padding(28.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.permissions_title),
            style = MaterialTheme.typography.titleLarge,
            color = AppColors.TextPrimary,
            textAlign = TextAlign.Start,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.permissions_body),
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.Muted,
            textAlign = TextAlign.Start,
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton(text = stringResource(R.string.permissions_grant), onClick = onRequest)
    }
}

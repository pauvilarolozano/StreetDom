package com.streetdom.frontend.presentation.permissions

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.RequestCanceledException
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import dev.icerock.moko.permissions.location.LOCATION
import kotlinx.coroutines.launch

@Composable
internal fun rememberPlayLocationAction(onGranted: () -> Unit): () -> Unit {
    val factory = rememberPermissionsControllerFactory()
    val controller = remember(factory) { factory.createPermissionsController() }
    BindEffect(controller)

    val scope = rememberCoroutineScope()
    val play by rememberUpdatedState(onGranted)
    var showExplanation by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var requestingPermission by remember { mutableStateOf(false) }

    LocationAccessInfoDialog(
        visible = showExplanation,
        onDismiss = { showExplanation = false },
        onContinue = {
            showExplanation = false
            requestingPermission = true
            scope.launch {
                try {
                    controller.providePermission(Permission.LOCATION)
                    if (controller.isPermissionGranted(Permission.LOCATION)) {
                        play()
                    }
                } catch (_: DeniedAlwaysException) {
                    showSettings = true
                } catch (_: DeniedException) {
                    // Stay on this screen when the user declines precise location.
                } catch (_: RequestCanceledException) {
                    // Stay on this screen when the permission prompt is dismissed.
                } finally {
                    requestingPermission = false
                }
            }
        }
    )

    LocationPermissionBlockedDialog(
        visible = showSettings,
        onDismiss = { showSettings = false },
        onOpenSettings = {
            showSettings = false
            controller.openAppSettings()
        }
    )

    return {
        if (!requestingPermission) {
            scope.launch {
                when (controller.getPermissionState(Permission.LOCATION)) {
                    PermissionState.Granted -> play()
                    PermissionState.DeniedAlways -> showSettings = true
                    else -> showExplanation = true
                }
            }
        }
    }
}

@Composable
private fun LocationAccessInfoDialog(
    onDismiss: () -> Unit,
    visible: Boolean,
    onContinue: () -> Unit
) {
    if (!visible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Precise Location Required")
        },
        text = {
            Text(
                "StreetDom needs precise location to tell which streets you walk along. Choose Precise to play."
            )
        },
        confirmButton = {
            TextButton(onClick = onContinue) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun LocationPermissionBlockedDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    if (!visible) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Precise Location Required")
        },
        text = {
            Text(
                "Enable precise location in the app settings to play StreetDom."
            )
        },
        confirmButton = {
            TextButton(onClick = onOpenSettings) {
                Text("Open Settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

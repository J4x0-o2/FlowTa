package com.j4x.flowta.feature.debts.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Returns a function that makes sure POST_NOTIFICATIONS is granted (asking on Android 13+) and
 * then calls its callback with the result. Denial never blocks the caller: reminders are still
 * saved, they just do not show until notifications are allowed.
 */
@Composable
fun rememberNotificationPermissionRequest(): (onResult: (granted: Boolean) -> Unit) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val callback = pending
        pending = null
        callback?.invoke(granted)
    }
    return remember(launcher, context) {
        { onResult ->
            val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) {
                onResult(true)
            } else {
                pending = onResult
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

const val NOTIFICATIONS_BLOCKED_MESSAGE =
    "Guardado. Los recordatorios no se mostrarán hasta que permitas las notificaciones."

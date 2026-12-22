package com.srtech.messwise.ui.update

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.srtech.messwise.AppState
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.DialogLead
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessDialog
import com.srtech.messwise.ui.components.ProgressBar
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.update.AppUpdater
import com.srtech.messwise.update.UpdateOffer
import kotlinx.coroutines.launch
import java.io.File

private sealed interface Phase {
    data object Idle : Phase
    data class Downloading(val progress: Float) : Phase
    data class Ready(val file: File) : Phase
    data class NeedsPermission(val file: File) : Phase
}

private tailrec fun Context.activity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/**
 * Checks for a newer APK once when the app opens. An update below the server's minimum
 * version cannot be dismissed; any other newer version can be skipped.
 */
@Composable
fun UpdatePrompt(app: AppState) {
    val context = LocalContext.current
    val updater = remember { AppUpdater(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var offer by remember { mutableStateOf<UpdateOffer?>(null) }
    var phase by remember { mutableStateOf<Phase>(Phase.Idle) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { offer = updater.check(app.api) }

    // Returning from the "install unknown apps" settings page continues the install.
    val activity = remember(context) { context.activity() }
    DisposableEffect(activity, phase) {
        val current = phase
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && current is Phase.NeedsPermission && updater.canInstall()) {
                phase = Phase.Ready(current.file)
                updater.install(current.file)
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    val shown = offer ?: return
    val info = shown.info
    val busy = phase is Phase.Downloading

    fun start() {
        error = ""
        if (!info.canDownload) {
            if (!updater.openUpdatePage(info)) error = "The update link is not available. Please try again later."
            return
        }
        scope.launch {
            try {
                val file = updater.pendingApk(info) ?: run {
                    phase = Phase.Downloading(-1f)
                    updater.download(info) { progress -> phase = Phase.Downloading(progress) }
                }
                if (updater.canInstall()) {
                    phase = Phase.Ready(file)
                    updater.install(file)
                } else {
                    phase = Phase.NeedsPermission(file)
                }
            } catch (e: Exception) {
                phase = Phase.Idle
                error = e.messageOr("The update failed. Please try again.")
            }
        }
    }

    MessDialog(
        title = if (shown.forced) "Update required" else "Update available",
        onClose = {
            if (!shown.forced && !busy) {
                updater.skip(info)
                offer = null
            }
        },
        dismissible = !shown.forced && !busy,
        icon = Lucide.Download,
    ) {
        DialogLead(
            info.message.ifBlank {
                if (shown.forced) "This version of MessWise is no longer supported. Update to keep using the app."
                else "A new version of MessWise is ready to install."
            },
        )

        if (error.isNotEmpty()) Alert(error, modifier = Modifier.padding(top = 8.dp))

        when (val current = phase) {
            is Phase.Downloading -> Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (current.progress in 0f..1f) ProgressBar(current.progress)
                Text(
                    if (current.progress in 0f..1f) "Downloading… ${(current.progress * 100).toInt()}%" else "Downloading…",
                    style = ts(13f, 500, C.secondary),
                )
            }
            is Phase.NeedsPermission -> Alert(
                "Allow MessWise to install updates, then come back here. Android asks for this once.",
                success = true,
                modifier = Modifier.padding(top = 8.dp),
            )
            is Phase.Ready -> Alert(
                "The update is ready. If the installer did not open, tap Install update.",
                success = true,
                modifier = Modifier.padding(top = 8.dp),
            )
            Phase.Idle -> Unit
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, androidx.compose.ui.Alignment.End),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            if (!shown.forced) {
                MessButton(
                    "Not now",
                    { updater.skip(info); offer = null },
                    kind = ButtonKind.Text,
                    enabled = !busy,
                    horizontalPadding = 16.dp,
                )
            }
            when (val current = phase) {
                is Phase.NeedsPermission -> MessButton(
                    "Allow installs",
                    { updater.openInstallPermissionSettings() },
                    icon = Lucide.ShieldCheck,
                    horizontalPadding = 16.dp,
                )
                is Phase.Ready -> MessButton(
                    "Install update",
                    { updater.install(current.file) },
                    icon = Lucide.Download,
                    horizontalPadding = 16.dp,
                )
                else -> MessButton(
                    if (busy) "Downloading…" else "Update now",
                    ::start,
                    icon = Lucide.Download,
                    enabled = !busy,
                    loading = busy,
                    horizontalPadding = 16.dp,
                )
            }
        }
    }
}

package com.srtech.messwise.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class FabSpec(val label: String, val icon: Lucide, val onClick: () -> Unit)

/** Screen-wide UI that pages contribute to: snackbar messages, the FAB, and pull-to-refresh. */
class ScreenHost(val snackbar: SnackbarHostState, private val scope: CoroutineScope) {
    var fab by mutableStateOf<FabSpec?>(null)
    var refreshing by mutableStateOf(false)
        private set
    var refreshTick by mutableIntStateOf(0)
        private set

    fun notify(message: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    fun refresh() {
        refreshing = true
        refreshTick++
    }

    fun refreshed() {
        refreshing = false
    }
}

val LocalScreenHost = staticCompositionLocalOf<ScreenHost?> { null }

@Composable
fun rememberScreenHost(): ScreenHost {
    val scope = rememberCoroutineScope()
    return remember { ScreenHost(SnackbarHostState(), scope) }
}

/** Shows a snackbar message on the current screen. */
@Composable
fun rememberNotify(): (String) -> Unit {
    val host = LocalScreenHost.current
    return remember(host) { { message: String -> host?.notify(message) } }
}

/** Makes this the screen's floating action button while the calling composable is shown. */
@Composable
fun ScreenFab(label: String, icon: Lucide, visible: Boolean = true, onClick: () -> Unit) {
    val host = LocalScreenHost.current ?: return
    val click by rememberUpdatedState(onClick)
    DisposableEffect(host, label, icon, visible) {
        val spec = if (visible) FabSpec(label, icon) { click() } else null
        host.fab = spec
        onDispose { if (host.fab === spec) host.fab = null }
    }
}

@Composable
fun HostFab(host: ScreenHost) {
    val spec = host.fab ?: return
    ExtendedFloatingActionButton(
        onClick = spec.onClick,
        containerColor = C.fill,
        contentColor = C.onFill,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp, pressedElevation = 6.dp),
        icon = { LIcon(spec.icon, 20.dp) },
        text = { Text(spec.label, style = ts(15f, 600, C.onFill)) },
    )
}

@Composable
fun HostSnackbar(host: ScreenHost) {
    SnackbarHost(host.snackbar) { data ->
        Snackbar(
            data,
            modifier = Modifier.padding(horizontal = 12.dp),
            containerColor = C.ink,
            contentColor = C.canvas,
            actionColor = C.brand,
        )
    }
}

/** Status and navigation bar icons that follow the theme. */
@Composable
fun ThemedSystemBars() {
    val view = LocalView.current
    val dark = C.isDark
    DisposableEffect(view, dark) {
        view.context.findActivity()?.window?.let { window ->
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
        onDispose { }
    }
}

/** White status bar icons while shown, for screens with a dark image behind the status bar. */
@Composable
fun LightStatusBarIcons() {
    val view = LocalView.current
    val dark = C.isDark
    DisposableEffect(view, dark) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose { controller?.isAppearanceLightStatusBars = !dark }
    }
}

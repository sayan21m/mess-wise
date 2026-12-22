package com.srtech.messwise

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.srtech.messwise.ui.auth.ForgotPasswordScreen
import com.srtech.messwise.ui.auth.LoginScreen
import com.srtech.messwise.ui.auth.RegisterScreen
import com.srtech.messwise.ui.components.ThemedSystemBars
import com.srtech.messwise.ui.home.MessesScreen
import com.srtech.messwise.ui.mess.MessScreen
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.DarkPalette
import com.srtech.messwise.ui.theme.LightPalette
import com.srtech.messwise.ui.theme.MessWiseTheme
import com.srtech.messwise.ui.update.UpdatePrompt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        C.palette = if (night) DarkPalette else LightPalette
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            MessWiseTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val app = rememberSaveable(
        saver = Saver(
            save = { state: AppState -> ArrayList(state.saveStack()) },
            restore = { saved: ArrayList<String> -> AppState(context.applicationContext).apply { restoreStack(saved) } },
        ),
    ) { AppState(context.applicationContext) }

    ThemedSystemBars()
    BackHandler(enabled = app.stack.size > 1) { app.back() }

    Box(Modifier.fillMaxSize().background(C.canvas)) {
        when (val route = app.current) {
            is Route.Login -> LoginScreen(app, route.notice)
            Route.Register -> RegisterScreen(app)
            is Route.ForgotPassword -> ForgotPasswordScreen(app, route.email)
            Route.Messes -> MessesScreen(app)
            is Route.MessPage -> MessScreen(app, route.messId, route.section)
        }
        UpdatePrompt(app)
    }
}

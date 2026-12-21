package com.srtech.messwise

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.srtech.messwise.ui.auth.ForgotPasswordScreen
import com.srtech.messwise.ui.auth.LoginScreen
import com.srtech.messwise.ui.auth.RegisterScreen
import com.srtech.messwise.ui.home.MessesScreen
import com.srtech.messwise.ui.mess.MessScreen
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.MessWiseTheme
import com.srtech.messwise.ui.update.UpdatePrompt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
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
    val app = remember { AppState(context.applicationContext) }

    BackHandler(enabled = app.stack.size > 1) { app.back() }

    Box(
        Modifier
            .fillMaxSize()
            .background(C.surface)
            .systemBarsPadding()
            .imePadding()
            .background(C.canvas),
    ) {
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

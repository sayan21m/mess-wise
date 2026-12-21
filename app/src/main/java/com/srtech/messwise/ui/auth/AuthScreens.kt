package com.srtech.messwise.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.Route
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(app: AppState, notice: String?) {
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var remember by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf(notice.orEmpty()) }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    fun submit() {
        message = ""
        error = ""
        if (email.isBlank() || password.isEmpty()) {
            error = "Please enter your login credentials."
            return
        }
        loading = true
        scope.launch {
            try {
                app.startSession(app.api.login(email.trim(), password, remember))
            } catch (err: Exception) {
                error = err.messageOr("Unable to sign in.")
            } finally {
                loading = false
            }
        }
    }

    AuthLayout {
        AuthHeader("WELCOME BACK", "Sign in", "Sign in to see your meals, payments and mess updates.")
        AuthField("Email", Lucide.Mail, email, { email = it }, "Enter your email", keyboardType = KeyboardType.Email)
        AuthField("Password", Lucide.Lock, password, { password = it }, "Enter your password", password = true)

        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RememberCheck(remember, { remember = it }, "Remember me")
            Text(
                "Forgot password?",
                style = ts(13f, 650, C.brandDark),
                modifier = Modifier.clickable { app.navigate(Route.ForgotPassword(email.trim())) },
            )
        }

        AuthButton(if (loading) "Signing in…" else "Sign in", loading, ::submit)

        if (error.isNotEmpty()) AuthFeedback(error, FeedbackTone.Error)
        if (message.isNotEmpty()) AuthFeedback(message)

        OrDivider()
        GoogleButton(app) {
            message = ""
            error = it
        }
        AuthSwitch("Don't have an account?", "Create account") { app.navigate(Route.Register) }
        SecurityNote()
    }
}

@Composable
fun RegisterScreen(app: AppState) {
    val scope = rememberCoroutineScope()
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf(false) }

    LaunchedEffect(created) {
        if (created) {
            delay(1800)
            app.resetTo(Route.Login())
        }
    }

    fun submit() {
        message = ""
        error = ""
        if (password != confirm) {
            error = "Passwords do not match."
            return
        }
        if (!agreed) {
            error = "Please agree to the terms and privacy policy."
            return
        }
        loading = true
        scope.launch {
            try {
                app.api.register(firstName.trim(), lastName.trim(), email.trim(), password)
                message = "Account created. Check your email to verify before signing in."
                created = true
            } catch (err: Exception) {
                error = err.messageOr("Unable to create account.")
            } finally {
                loading = false
            }
        }
    }

    AuthLayout {
        AuthHeader("GET STARTED", "Create your account", "Enter your details to get started with MessWise.")

        BoxWithConstraints {
            if (maxWidth > 360.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AuthField("First name", Lucide.User, firstName, { firstName = it }, "Enter first name", Modifier.weight(1f))
                    AuthField("Last name", Lucide.User, lastName, { lastName = it }, "Enter last name", Modifier.weight(1f))
                }
            } else {
                androidx.compose.foundation.layout.Column {
                    AuthField("First name", Lucide.User, firstName, { firstName = it }, "Enter first name")
                    AuthField("Last name", Lucide.User, lastName, { lastName = it }, "Enter last name")
                }
            }
        }
        AuthField("Email", Lucide.Mail, email, { email = it }, "Enter your email", keyboardType = KeyboardType.Email)
        AuthField("Password", Lucide.Lock, password, { password = it }, "Enter your password", password = true)
        AuthField("Confirm password", Lucide.Lock, confirm, { confirm = it }, "Confirm your password", password = true)

        Row(Modifier.padding(top = 4.dp, bottom = 16.dp)) {
            RememberCheck(agreed, { agreed = it }, "I agree to the terms and privacy policy")
        }

        AuthButton(if (loading) "Creating account…" else "Create account", loading, ::submit)

        if (error.isNotEmpty()) AuthFeedback(error, FeedbackTone.Error)
        if (message.isNotEmpty()) AuthFeedback(message)

        OrDivider()
        GoogleButton(app) {
            message = ""
            error = it
        }
        AuthSwitch("Already have an account?", "Sign in") { app.resetTo(Route.Login()) }
        SecurityNote()
    }
}

@Composable
fun ForgotPasswordScreen(app: AppState, initialEmail: String) {
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var message by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    fun submit() {
        message = ""
        error = ""
        if (email.isBlank()) {
            error = "Please enter your email."
            return
        }
        loading = true
        scope.launch {
            try {
                message = "${app.api.requestPasswordReset(email.trim())} The link works for 1 hour."
            } catch (err: Exception) {
                error = err.messageOr("Unable to send the reset link.")
            } finally {
                loading = false
            }
        }
    }

    AuthLayout {
        AuthHeader(
            "ACCOUNT HELP",
            "Forgot password?",
            "Enter the email you signed up with and we'll send you a link to choose a new password.",
        )
        AuthField("Email", Lucide.Mail, email, { email = it }, "Enter your email", keyboardType = KeyboardType.Email)
        AuthButton(if (loading) "Sending link…" else "Send reset link", loading, ::submit)

        if (error.isNotEmpty()) AuthFeedback(error, FeedbackTone.Error)
        if (message.isNotEmpty()) AuthFeedback(message)

        AuthSwitch("Remembered it?", "Back to sign in") { if (!app.back()) app.resetTo(Route.Login()) }
        SecurityNote()
    }
}

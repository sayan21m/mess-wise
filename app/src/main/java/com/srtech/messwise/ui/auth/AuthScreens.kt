package com.srtech.messwise.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.Route
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessTextField
import com.srtech.messwise.ui.components.TextAction
import com.srtech.messwise.ui.icons.Lucide
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(app: AppState, notice: String?) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var remember by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf(notice.orEmpty()) }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }

    val emailError = emailError(email)
    val passwordError = if (password.isEmpty()) "Enter your password." else null

    fun submit() {
        message = ""
        error = ""
        showErrors = true
        if (emailError != null || passwordError != null || loading) return
        focus.clearFocus()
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
        AuthHeader("Welcome back", "Sign in to see your meals, payments and mess updates.")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MessTextField(
                email, { email = it }, "Email",
                leadingIcon = Lucide.Mail,
                keyboardType = KeyboardType.Email,
                error = if (showErrors) emailError else null,
            )
            MessTextField(
                password, { password = it }, "Password",
                leadingIcon = Lucide.Lock,
                password = true,
                imeAction = ImeAction.Go,
                onImeAction = ::submit,
                error = if (showErrors) passwordError else null,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CheckRow(remember, { remember = it }, "Remember me")
            TextAction("Forgot password?", { app.navigate(Route.ForgotPassword(email.trim())) })
        }

        MessButton(
            if (loading) "Signing in…" else "Sign in", ::submit,
            Modifier.fillMaxWidth(),
            kind = ButtonKind.BrandDark, loading = loading, height = 52.dp,
            trailingIcon = if (loading) null else Lucide.ArrowRight,
        )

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
    val focus = LocalFocusManager.current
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
    var showErrors by remember { mutableStateOf(false) }

    LaunchedEffect(created) {
        if (created) {
            delay(2200)
            app.resetTo(Route.Login("Account created. Check your email to verify it, then sign in."))
        }
    }

    val firstError = when {
        firstName.isBlank() -> "Enter your first name."
        firstName.trim().length < 2 -> "At least 2 characters."
        else -> null
    }
    val lastError = if (lastName.isBlank()) "Enter your last name." else null
    val mailError = emailError(email)
    val passwordError = when {
        password.length < 8 -> "Use at least 8 characters."
        password.length > 72 -> "Use 72 characters or fewer."
        else -> null
    }
    val confirmError = if (confirm != password) "Passwords do not match." else null

    fun submit() {
        message = ""
        error = ""
        showErrors = true
        if (listOf(firstError, lastError, mailError, passwordError, confirmError).any { it != null } || loading) return
        if (!agreed) {
            error = "Please agree to the terms and privacy policy."
            return
        }
        focus.clearFocus()
        loading = true
        scope.launch {
            try {
                app.api.register(firstName.trim(), lastName.trim(), email.trim(), password)
                message = "Account created. Check your email to verify it before signing in."
                created = true
            } catch (err: Exception) {
                error = err.messageOr("Unable to create account.")
            } finally {
                loading = false
            }
        }
    }

    AuthLayout {
        AuthHeader("Create your account", "Enter your details to get started with MessWise.")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MessTextField(
                    firstName, { if (it.length <= 50) firstName = it }, "First name",
                    Modifier.weight(1f),
                    capitalization = KeyboardCapitalization.Words,
                    error = if (showErrors) firstError else null,
                )
                MessTextField(
                    lastName, { if (it.length <= 50) lastName = it }, "Last name",
                    Modifier.weight(1f),
                    capitalization = KeyboardCapitalization.Words,
                    error = if (showErrors) lastError else null,
                )
            }
            MessTextField(
                email, { email = it }, "Email",
                leadingIcon = Lucide.Mail,
                keyboardType = KeyboardType.Email,
                error = if (showErrors) mailError else null,
            )
            MessTextField(
                password, { password = it }, "Password",
                leadingIcon = Lucide.Lock,
                password = true,
                error = if (showErrors) passwordError else null,
                supportingText = "At least 8 characters",
            )
            MessTextField(
                confirm, { confirm = it }, "Confirm password",
                leadingIcon = Lucide.Lock,
                password = true,
                imeAction = ImeAction.Done,
                onImeAction = { focus.clearFocus() },
                error = if (showErrors) confirmError else null,
            )
        }
        CheckRow(agreed, { agreed = it }, "I agree to the terms and privacy policy", Modifier.padding(vertical = 4.dp))

        MessButton(
            if (loading) "Creating account…" else "Create account", ::submit,
            Modifier.fillMaxWidth(),
            kind = ButtonKind.BrandDark, loading = loading, height = 52.dp, enabled = !created,
            trailingIcon = if (loading) null else Lucide.ArrowRight,
        )

        if (error.isNotEmpty()) AuthFeedback(error, FeedbackTone.Error)
        if (message.isNotEmpty()) AuthFeedback(message)

        OrDivider()
        GoogleButton(app) {
            message = ""
            error = it
        }
        AuthSwitch("Already have an account?", "Sign in") { if (!app.back()) app.resetTo(Route.Login()) }
        SecurityNote()
    }
}

@Composable
fun ForgotPasswordScreen(app: AppState, initialEmail: String) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var message by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }
    val mailError = emailError(email)

    fun submit() {
        message = ""
        error = ""
        showErrors = true
        if (mailError != null || loading) return
        focus.clearFocus()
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
            "Forgot password?",
            "Enter the email you signed up with and we'll send you a link to choose a new password.",
        )
        MessTextField(
            email, { email = it }, "Email",
            leadingIcon = Lucide.Mail,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Send,
            onImeAction = ::submit,
            error = if (showErrors) mailError else null,
        )
        MessButton(
            if (loading) "Sending link…" else "Send reset link", ::submit,
            Modifier.fillMaxWidth().padding(top = 16.dp),
            kind = ButtonKind.BrandDark, loading = loading, height = 52.dp,
            icon = if (loading) null else Lucide.Send,
        )

        if (error.isNotEmpty()) AuthFeedback(error, FeedbackTone.Error)
        if (message.isNotEmpty()) AuthFeedback(message)

        AuthSwitch("Remembered it?", "Back to sign in") { if (!app.back()) app.resetTo(Route.Login()) }
        SecurityNote()
    }
}

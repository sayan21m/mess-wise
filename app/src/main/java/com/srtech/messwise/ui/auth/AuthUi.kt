package com.srtech.messwise.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.srtech.messwise.AppState
import com.srtech.messwise.BuildConfig
import com.srtech.messwise.R
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.components.LightStatusBarIcons
import com.srtech.messwise.ui.components.Pill
import com.srtech.messwise.ui.components.SpinningIcon
import com.srtech.messwise.ui.components.findActivity
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.launch

private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

fun emailError(value: String): String? = when {
    value.isBlank() -> "Enter your email address."
    !EMAIL.matches(value.trim()) -> "Enter a valid email address."
    else -> null
}

/** The brand photo header behind the status bar, with the form on a rounded sheet below it. */
@Composable
fun AuthLayout(content: @Composable ColumnScope.() -> Unit) {
    LightStatusBarIcons()
    Column(
        Modifier
            .fillMaxSize()
            .background(C.surface)
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        BrandHeader()
        Column(
            Modifier
                .offset(y = (-20).dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(C.surface)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 28.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun BrandHeader() {
    Box(Modifier.fillMaxWidth().background(Color(0xFF052A1B))) {
        Image(
            painter = painterResource(R.drawable.brand_food),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, -0.1f),
            modifier = Modifier.matchParentSize(),
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.linearGradient(
                    0f to Color(0xE0052A1B),
                    0.5f to Color(0xA60A2F1C),
                    1f to Color(0xF2032013),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 1100f),
                ),
            ),
        )
        Column(
            Modifier
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(ControlShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), ControlShape),
                    contentAlignment = Alignment.Center,
                ) {
                    LIcon(Lucide.Utensils, 22.dp, Color.White)
                }
                Column {
                    Text(
                        buildAnnotatedString {
                            append("Mess")
                            withStyle(SpanStyle(color = Color(0xFFA7EFBA))) { append("Wise") }
                        },
                        style = ts(22f, 750, Color.White, lineHeight = 1.15f, letter = -0.04f),
                    )
                    Text("Mess management", style = ts(13f, 400, Color(0xFFE1EEE4)))
                }
            }
            Text(
                buildAnnotatedString {
                    append("Good food. ")
                    withStyle(SpanStyle(color = Color(0xFFA7EFBA))) { append("Brighter days.") }
                },
                style = ts(26f, 700, Color.White, lineHeight = 1.15f, letter = -0.03f),
            )
        }
    }
}

@Composable
fun AuthHeader(title: String, subtitle: String) {
    Column(Modifier.padding(bottom = 20.dp)) {
        Text(title, style = ts(26f, 700, C.ink, lineHeight = 1.2f, letter = -0.02f))
        Text(subtitle, style = ts(15f, 400, C.secondary, lineHeight = 1.5f), modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun CheckRow(checked: Boolean, onChange: (Boolean) -> Unit, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(ControlShape)
            .clickable { onChange(!checked) }
            .semantics { role = Role.Checkbox }
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = C.fill, uncheckedColor = C.outline, checkmarkColor = C.onFill),
            modifier = Modifier.padding(start = 2.dp, end = 12.dp),
        )
        Text(text, style = ts(14f, 400, C.secondary))
    }
}

enum class FeedbackTone { Success, Error, Loading }

@Composable
fun AuthFeedback(text: String, tone: FeedbackTone = FeedbackTone.Success, modifier: Modifier = Modifier.padding(top = 12.dp)) {
    val (fg, bg) = when (tone) {
        FeedbackTone.Error -> C.danger to C.dangerSoft
        FeedbackTone.Loading -> C.secondary to C.soft
        FeedbackTone.Success -> C.brandDark to C.brandSoft
    }
    Row(
        modifier.fillMaxWidth().clip(ControlShape).background(bg).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (tone) {
            FeedbackTone.Error -> LIcon(Lucide.CircleAlert, 18.dp, fg)
            FeedbackTone.Loading -> SpinningIcon(size = 18.dp, tint = fg)
            FeedbackTone.Success -> LIcon(Lucide.CircleCheck, 18.dp, fg)
        }
        Text(text, style = ts(14f, 400, fg, lineHeight = 1.45f))
    }
}

@Composable
fun OrDivider() {
    Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f).height(1.dp).background(C.line))
        Text("or", style = ts(13f, 400, C.muted))
        Box(Modifier.weight(1f).height(1.dp).background(C.line))
    }
}

@Composable
fun AuthSwitch(prompt: String, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(prompt, style = ts(15f, 400, C.secondary))
        Text(
            label,
            style = ts(15f, 700, C.brandDark),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(Pill)
                .clickable(onClick = onClick)
                .semantics { role = Role.Button }
                .padding(horizontal = 8.dp, vertical = 13.dp),
        )
    }
}

@Composable
fun SecurityNote() {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LIcon(Lucide.Lock, 13.dp, C.muted)
        Text("Your information stays secure.", style = ts(12f, 400, C.muted))
    }
}

/** "Continue with Google" via Credential Manager, styled per Google's branding for light and dark. */
@Composable
fun GoogleButton(app: AppState, onError: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID

    if (clientId.isBlank()) {
        AuthFeedback("Google sign-in is unavailable. Use your email instead.", FeedbackTone.Error, Modifier)
        return
    }
    val (bg, border, fg) = if (C.isDark) {
        Triple(Color(0xFF131314), Color(0xFF8E918F), Color(0xFFE3E3E3))
    } else {
        Triple(Color.White, Color(0xFF747775), Color(0xFF1F1F1F))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(ControlShape)
            .background(bg)
            .border(1.dp, border, ControlShape)
            .clickable(enabled = !busy) {
                scope.launch {
                    busy = true
                    try {
                        val activity = context.findActivity() ?: return@launch
                        val request = GetCredentialRequest.Builder()
                            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
                            .build()
                        val result = CredentialManager.create(activity).getCredential(activity, request)
                        val credential = result.credential
                        if (credential is CustomCredential &&
                            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                        ) {
                            val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                            app.startSession(app.api.googleLogin(token))
                        } else {
                            onError("Google did not return a sign-in credential.")
                        }
                    } catch (_: GetCredentialCancellationException) {
                        // The user closed the account picker.
                    } catch (_: NoCredentialException) {
                        onError("No Google account is available on this device.")
                    } catch (error: GetCredentialException) {
                        onError(error.message ?: "Unable to start Google sign-in.")
                    } catch (error: Exception) {
                        onError(error.messageOr("Google sign-in failed."))
                    } finally {
                        busy = false
                    }
                }
            }
            .semantics { role = Role.Button }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        if (busy) SpinningIcon(size = 18.dp, tint = fg)
        else Image(painterResource(R.drawable.ic_google), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            if (busy) "Signing in…" else "Continue with Google",
            style = ts(15f, 500, fg),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.width(4.dp))
    }
}

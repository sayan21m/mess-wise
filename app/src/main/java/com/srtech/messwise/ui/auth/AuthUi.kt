package com.srtech.messwise.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
import com.srtech.messwise.ui.components.SpinningIcon
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Dim
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.launch

/** AuthLayout: the brand panel on top of the form on phones. */
@Composable
fun AuthLayout(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(C.surface)) {
        val narrow = maxWidth <= 420.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            BrandPanel(narrow)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (narrow) 16.dp else 24.dp, vertical = if (narrow) 24.dp else 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 400.dp).fillMaxWidth(), content = content)
            }
        }
    }
}

@Composable
private fun BrandPanel(narrow: Boolean) {
    Box(Modifier.fillMaxWidth().background(C.brandDark)) {
        Image(
            painter = painterResource(R.drawable.brand_food),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = androidx.compose.ui.BiasAlignment(0f, -0.1f),
            modifier = Modifier.matchParentSize(),
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.linearGradient(
                    0f to Color(0xE0052A1B),
                    0.48f to Color(0xA10A2F1C),
                    1f to Color(0xF2032013),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(600f, 1100f),
                ),
            ),
        )
        Column(
            Modifier.padding(horizontal = if (narrow) 16.dp else 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(ControlShape)
                        .background(Color.White.copy(alpha = 0.13f))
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
                        style = ts(24f, 750, Color.White, lineHeight = 1.15f, letter = -0.05f),
                    )
                    Text("Mess management", style = ts(13f, 400, Color(0xFFE1EEE4)))
                }
            }
            Text(
                buildAnnotatedString {
                    append("Good food. ")
                    withStyle(SpanStyle(color = Color(0xFFA7EFBA))) { append("Brighter days.") }
                },
                style = ts(25f, 700, Color.White, lineHeight = 1.15f, letter = -0.045f),
            )
        }
    }
}

@Composable
fun AuthHeader(tag: String, title: String, subtitle: String) {
    Column(Modifier.padding(bottom = 24.dp)) {
        Row(
            Modifier.padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.width(24.dp).height(2.dp).background(C.brandDark))
            Text(tag, style = ts(11.5f, 750, C.brandDark, letter = 0.13f))
        }
        Text(title, style = ts(25.6f, 720, C.ink, lineHeight = 1.15f, letter = -0.045f))
        Text(subtitle, style = ts(15f, 400, C.secondary, lineHeight = 1.55f), modifier = Modifier.padding(top = 8.dp))
    }
}

/** The Field component: label, then an input with a leading icon. */
@Composable
fun AuthField(
    label: String,
    icon: Lucide,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    var focused by remember { mutableStateOf(false) }
    Column(modifier.padding(bottom = 16.dp)) {
        Text(label, style = ts(13f, 650, C.secondary), modifier = Modifier.padding(bottom = 4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Dim.control)
                .clip(ControlShape)
                .background(C.field)
                .border(1.dp, if (focused) C.brandDark else C.authBorder, ControlShape)
                .padding(start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            LIcon(icon, 18.dp, if (focused) C.brandDark else C.secondary)
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) Text(placeholder, style = ts(16f, 400, C.authPlaceholder), maxLines = 1)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = ts(16f, 400, C.ink),
                    cursorBrush = SolidColor(C.brandDark),
                    visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                )
            }
        }
    }
}

@Composable
fun RememberCheck(checked: Boolean, onChange: (Boolean) -> Unit, text: String) {
    Row(
        Modifier.heightIn(min = 32.dp).clickable(interactionSource = null, indication = null) { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = C.brandDark, uncheckedColor = C.muted),
            modifier = Modifier.size(18.dp),
        )
        Text(text, style = ts(13f, 400, C.secondary))
    }
}

/** PrimaryButton: dark green, with an arrow or a spinner. */
@Composable
fun AuthButton(text: String, loading: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dim.control)
            .clip(ControlShape)
            .background(if (loading) C.brandDark.copy(alpha = 0.7f).compositeOver(Color.White) else C.brandDark)
            .clickable(enabled = !loading, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = ts(15f, 650, Color.White))
        if (loading) SpinningIcon(size = 18.dp, tint = Color.White) else LIcon(Lucide.ArrowRight, 18.dp, Color.White)
    }
}

enum class FeedbackTone { Success, Error, Loading }

@Composable
fun AuthFeedback(text: String, tone: FeedbackTone = FeedbackTone.Success, modifier: Modifier = Modifier.padding(vertical = 12.dp)) {
    val (fg, bg) = when (tone) {
        FeedbackTone.Error -> C.danger to C.dangerSoft
        FeedbackTone.Loading -> C.secondary to C.soft
        FeedbackTone.Success -> C.brandDark to C.brandSoft
    }
    Row(
        modifier.fillMaxWidth().clip(ControlShape).background(bg).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (tone) {
            FeedbackTone.Error -> LIcon(Lucide.CircleAlert, 18.dp, fg)
            FeedbackTone.Loading -> SpinningIcon(size = 18.dp, tint = fg)
            FeedbackTone.Success -> LIcon(Lucide.CircleCheck, 18.dp, fg)
        }
        Text(text, style = ts(13f, 400, fg, lineHeight = 1.5f))
    }
}

@Composable
fun OrDivider() {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f).height(1.dp).background(C.line))
        Text("or", style = ts(13f, 400, C.secondary))
        Box(Modifier.weight(1f).height(1.dp).background(C.line))
    }
}

@Composable
fun AuthSwitch(prompt: String, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalArrangement = Arrangement.Center) {
        Text("$prompt ", style = ts(15f, 400, C.secondary))
        Text(label, style = ts(15f, 650, C.brandDark), modifier = Modifier.clickable(onClick = onClick))
    }
}

@Composable
fun SecurityNote() {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LIcon(Lucide.Lock, 12.dp, C.secondary)
        Text("Your information stays secure.", style = ts(13f, 400, C.secondary))
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** The "Continue with Google" button, backed by Credential Manager. */
@Composable
fun GoogleButton(app: AppState, onError: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val clientId = BuildConfig.GOOGLE_WEB_CLIENT_ID

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (clientId.isBlank()) {
            AuthFeedback("Google sign-in is unavailable. Use your email instead.", FeedbackTone.Error, Modifier)
            return@Column
        }
        Row(
            Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFDADCE0), RoundedCornerShape(4.dp))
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
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painterResource(R.drawable.ic_google),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                alpha = if (busy) 0.65f else 1f,
            )
            Text("Continue with Google", style = ts(14f, 500, Color(0xFF3C4043).copy(alpha = if (busy) 0.65f else 1f)))
            Spacer(Modifier.width(8.dp))
        }
        if (busy) Text("Signing in with Google…", style = ts(13f, 400, C.secondary), textAlign = TextAlign.Center)
    }
}

package com.srtech.messwise.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.Route
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.Chip
import com.srtech.messwise.ui.components.HostFab
import com.srtech.messwise.ui.components.HostSnackbar
import com.srtech.messwise.ui.components.ListRow
import com.srtech.messwise.ui.components.LocalScreenHost
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessSheet
import com.srtech.messwise.ui.components.MessTextField
import com.srtech.messwise.ui.components.RowDivider
import com.srtech.messwise.ui.components.ScreenFab
import com.srtech.messwise.ui.components.SectionHeader
import com.srtech.messwise.ui.components.ToneIcon
import com.srtech.messwise.ui.components.rememberScreenHost
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.shell.TopBarActions
import com.srtech.messwise.ui.shell.Wordmark
import com.srtech.messwise.ui.shell.messSubtitle
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Calendar

fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessesScreen(app: AppState) {
    val host = rememberScreenHost()
    var loading by remember { mutableStateOf(app.messes.isEmpty()) }
    var loadError by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    LaunchedEffect(host.refreshTick) {
        try {
            coroutineScope {
                val messes = async { app.api.listMesses() }
                val invites = async { app.api.listInvitations() }
                app.messes = messes.await()
                app.invitations = invites.await()
            }
            loadError = ""
        } catch (err: Exception) {
            loadError = err.messageOr("Unable to load your messes and invitations.")
        } finally {
            loading = false
            host.refreshed()
        }
    }

    CompositionLocalProvider(LocalScreenHost provides host) {
        ScreenFab("New mess", Lucide.Plus, visible = !loading) { creating = true }
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = C.canvas,
            topBar = {
                TopAppBar(
                    title = { Wordmark() },
                    actions = { TopBarActions(app) },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = C.canvas, scrolledContainerColor = C.surface),
                )
            },
            floatingActionButton = { HostFab(host) },
            snackbarHost = { HostSnackbar(host) },
        ) { padding ->
            PullToRefreshBox(
                isRefreshing = host.refreshing,
                onRefresh = host::refresh,
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                    Column(
                        Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column {
                            Text("${greeting()}, ${app.user?.firstName ?: "there"}", style = ts(24f, 700, lineHeight = 1.2f, letter = -0.02f))
                            Text(
                                "Your shared kitchens and invitations, all in one place.",
                                style = ts(14f, 400, C.secondary, lineHeight = 1.45f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        when {
                            loading -> MessCard { Loading("Loading your messes…") }
                            loadError.isNotEmpty() && app.messes.isEmpty() -> {
                                Alert(loadError)
                                MessButton("Try again", host::refresh, kind = ButtonKind.Secondary, icon = Lucide.History)
                            }
                            app.messes.isEmpty() -> Welcome { creating = true }
                            else -> MessList(app)
                        }
                        if (!loading && app.invitations.isNotEmpty()) InvitationList(app)
                    }
                }
            }
        }
    }

    if (creating) CreateMessSheet(app, onClose = { creating = false }) { name ->
        creating = false
        host.notify("\"$name\" created. You're its admin.")
    }
}

@Composable
private fun MessList(app: AppState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionHeader("Your messes")
        MessCard(padding = PaddingValues(0.dp)) {
            app.messes.forEachIndexed { index, mess ->
                if (index > 0) RowDivider(72.dp)
                ListRow(
                    mess.messName,
                    subtitle = messSubtitle(mess),
                    leading = { ToneIcon(Lucide.CookingPot, Tone.Green, 44.dp, 22.dp) },
                    trailing = { LIcon(Lucide.ChevronRight, 20.dp, C.muted) },
                    onClick = { app.navigate(Route.MessPage(mess.messId)) },
                )
            }
        }
    }
}

@Composable
private fun InvitationList(app: AppState) {
    val host = LocalScreenHost.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionHeader("Pending invitations")
        MessCard(padding = PaddingValues(0.dp)) {
            app.invitations.forEachIndexed { index, invite ->
                if (index > 0) RowDivider(72.dp)
                val sender = invite.invitedBy?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ") }.orEmpty()
                ListRow(
                    invite.messName ?: "Mess invitation",
                    subtitle = listOfNotNull(
                        sender.takeIf { it.isNotEmpty() }?.let { "From $it" },
                        invite.messCode?.let { "Code $it" },
                    ).joinToString(" · "),
                    leading = { ToneIcon(Lucide.Mail, Tone.Amber, 44.dp, 22.dp) },
                    trailing = { Chip("Pending", C.amber, C.amberSoft) },
                    onClick = { host?.notify("Open the invitation link in your email to join this mess.") },
                )
            }
        }
    }
}

/** First-run state: what MessWise does and a way to create the first mess. */
@Composable
private fun Welcome(onCreate: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF145B3E), Color(0xFF20835B))))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LIcon(Lucide.Sparkles, 15.dp, Color(0xFFB5E8C2))
            Text("GET STARTED", style = ts(11f, 800, Color(0xFFB5E8C2), letter = 0.12f))
        }
        Text(
            "Manage your mess smarter with MessWise",
            style = ts(21f, 800, Color.White, lineHeight = 1.25f, letter = -0.02f),
            modifier = Modifier.padding(top = 10.dp, bottom = 16.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Track shared expenses", "Record everyone's meals", "See who owes what each month").forEach {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LIcon(Lucide.CircleCheck, 18.dp, Color(0xFFB6EDC1))
                    Text(it, style = ts(14f, 500, Color(0xFFF0FFF4)))
                }
            }
        }
        Text(
            "Create a mess to become its admin, or open an invitation link from your email to join one.",
            style = ts(13f, 400, Color(0xFFD7F0DF), lineHeight = 1.45f),
            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
        )
        MessButton("Create a mess", onCreate, Modifier.fillMaxWidth(), kind = ButtonKind.SoftBrand, icon = Lucide.Plus)
    }
}

@Composable
private fun CreateMessSheet(app: AppState, onClose: () -> Unit, onCreated: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun create() {
        val value = name.trim()
        if (value.length < 3) {
            error = "Use at least 3 characters."
            return
        }
        error = null
        focus.clearFocus()
        saving = true
        scope.launch {
            try {
                val mess = app.api.createMess(value)
                app.messes = app.messes + mess.copy(role = "ADMIN")
                onCreated(mess.messName)
            } catch (err: Exception) {
                error = err.messageOr("Unable to create the mess.")
                saving = false
            }
        }
    }

    MessSheet("Create a mess", onClose, subtitle = "Start a new shared kitchen. You'll be its admin.") {
        MessTextField(
            name, { if (it.length <= 50) name = it; error = null }, "Mess name",
            placeholder = "e.g. North Hostel Mess",
            leadingIcon = Lucide.CookingPot,
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done,
            onImeAction = ::create,
            error = error,
            supportingText = "${name.length} / 50",
        )
        MessButton(
            if (saving) "Creating…" else "Create mess", ::create,
            Modifier.fillMaxWidth().padding(top = 20.dp),
            kind = ButtonKind.BrandDark, icon = Lucide.Plus, loading = saving,
        )
    }
}

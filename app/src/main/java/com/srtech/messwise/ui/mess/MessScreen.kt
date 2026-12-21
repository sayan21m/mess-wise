package com.srtech.messwise.ui.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.Route
import com.srtech.messwise.Section
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.components.EmptyState
import com.srtech.messwise.ui.components.FormSelect
import com.srtech.messwise.ui.components.IconCircleButton
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.PopoverMenu
import com.srtech.messwise.ui.components.initialsOf
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Dim
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.util.Calendar

private data class NavItem(val label: String, val icon: Lucide, val section: Section?)

private val NAV = listOf(
    NavItem("Dashboard", Lucide.House, Section.Dashboard),
    NavItem("Transactions", Lucide.ArrowLeftRight, Section.Transactions),
    NavItem("Meals", Lucide.UtensilsCrossed, Section.Meals),
    NavItem("Members", Lucide.Users, Section.Members),
    NavItem("Menu", Lucide.ClipboardList, null),
    NavItem("Monthly Summary", Lucide.CalendarDays, Section.Summary),
    NavItem("Settings", Lucide.Settings, null),
)

@Composable
fun MessScreen(app: AppState, messId: String, section: Section) {
    var loading by remember { mutableStateOf(app.messes.none { it.messId == messId }) }
    var loadError by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try {
            val messes = async { app.api.listMesses() }
            val invites = async { app.api.listInvitations() }
            app.messes = messes.await()
            app.invitations = invites.await()
        } catch (err: Exception) {
            loadError = err.messageOr("Unable to load your messes.")
        } finally {
            loading = false
        }
    }

    val mess = app.messes.firstOrNull { it.messId == messId }

    Column(Modifier.fillMaxSize()) {
        MessTopNav(app, messId, section)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(key(section) { rememberScrollState() })
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            val (title, subtitle) = when (section) {
                Section.Dashboard -> null to null
                Section.Transactions -> "Transactions" to "Track mess expenses and contributions"
                Section.Meals -> "Meals" to "Track, manage and update member meal counts."
                Section.Members -> "Members" to "Manage mess members, view details and contributions."
                Section.Summary -> "Monthly Summary" to "Financial and meal summary for your mess."
            }
            MessHeader(app, if (mess != null) messId else null, title, subtitle) { id ->
                app.replace(Route.MessPage(id, section))
            }

            when {
                loading -> MessCard { Loading(if (section == Section.Dashboard) "Loading your mess…" else loadingText(section)) }
                mess == null -> MessCard {
                    EmptyState(
                        Lucide.CookingPot,
                        "Mess not found",
                        loadError.ifEmpty { "You are not a member of this mess, or it no longer exists." },
                    ) {
                        MessButton("Back to my messes", { app.resetTo(Route.Messes) }, icon = Lucide.ArrowLeft)
                    }
                }
                else -> androidx.compose.runtime.key(messId) {
                    when (section) {
                        Section.Dashboard -> OverviewPage(app, mess)
                        Section.Transactions -> TransactionsPage(app, mess)
                        Section.Meals -> MealsPage(app, mess)
                        Section.Members -> MembersPage(app, mess)
                        Section.Summary -> SummaryPage(app, mess)
                    }
                }
            }
        }
    }
}

private fun loadingText(section: Section) = when (section) {
    Section.Transactions -> "Loading transactions…"
    Section.Meals -> "Loading meals…"
    Section.Members -> "Loading members…"
    Section.Summary -> "Loading summary…"
    Section.Dashboard -> "Loading your mess…"
}

/** The sidebar as it collapses on small screens: brand, back link, then a scrolling nav row. */
@Composable
private fun MessTopNav(app: AppState, messId: String, section: Section) {
    val scroll = rememberScrollState()
    val positions = remember { mutableStateMapOf<Section, IntRange>() }

    LaunchedEffect(section, positions[section], scroll.viewportSize) {
        val item = positions[section] ?: return@LaunchedEffect
        val viewport = scroll.viewportSize
        if (viewport == 0) return@LaunchedEffect
        when {
            item.first < scroll.value -> scroll.animateScrollTo(item.first)
            item.last > scroll.value + viewport -> scroll.animateScrollTo(item.last - viewport)
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .background(C.surface)
            .drawBehind {
                drawLine(C.line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx())
            }
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(C.brandDark).clickable { app.resetTo(Route.Messes) },
            contentAlignment = Alignment.Center,
        ) {
            LIcon(Lucide.UtensilsCrossed, 20.dp, Color.White)
        }
        Row(
            Modifier.horizontalScroll(scroll).padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                Modifier
                    .padding(end = 12.dp)
                    .heightIn(min = 40.dp)
                    .clip(ControlShape)
                    .background(C.brandSoft)
                    .border(1.dp, C.tipBorder, ControlShape)
                    .clickable { app.resetTo(Route.Messes) }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LIcon(Lucide.ArrowLeft, 16.dp, C.brandDark)
                Text("Back to my messes", style = ts(13f, 600, C.brandDark), maxLines = 1)
            }
            NAV.forEach { item ->
                val active = item.section == section
                val enabled = item.section != null
                Row(
                    Modifier
                        .onGloballyPositioned { coords ->
                            if (item.section != null) {
                                val start = coords.positionInParent().x.toInt()
                                positions[item.section] = start..(start + coords.size.width)
                            }
                        }
                        .heightIn(min = 44.dp)
                        .clip(ControlShape)
                        .background(if (active) C.brandDark else Color.Transparent)
                        .clickable(enabled = enabled && !active) {
                            app.replace(Route.MessPage(messId, item.section!!))
                        }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LIcon(item.icon, 19.dp, if (active) Color.White else if (enabled) C.secondary else C.muted)
                    Text(
                        item.label,
                        style = ts(14f, if (active) 600 else 500, if (active) Color.White else if (enabled) C.ink else C.muted),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun greetingFor(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good Morning"
        hour < 17 -> "Good Afternoon"
        else -> "Good Evening"
    }
}

@Composable
private fun MessHeader(app: AppState, activeMessId: String?, title: String?, subtitle: String?, onSelectMess: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val user = app.user
    val fullName = listOfNotNull(user?.firstName, user?.lastName).joinToString(" ")
    var invitesOpen by remember { mutableStateOf(false) }
    var accountOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text(
                title ?: "${greetingFor()}, ${user?.firstName ?: "there"} 👋",
                style = ts(25.6f, 700, C.ink, letter = -0.02f, lineHeight = 1.2f),
            )
            Text(
                subtitle ?: "Here's what's happening in your mess today.",
                style = ts(15f, 400, C.secondary, lineHeight = 1.4f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (app.messes.isNotEmpty()) {
                FormSelect(
                    value = activeMessId,
                    options = app.messes.map { it.messId to it.messName },
                    onSelect = { id -> if (id != null && id != activeMessId) onSelectMess(id) },
                    leadingIcon = Lucide.Users,
                    background = C.surface,
                    fontWeight = 600,
                    fontSize = 14f,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Box(Modifier.weight(1f))
            }
            Box {
                IconCircleButton(Lucide.Bell, { invitesOpen = true }, iconSize = 20.dp, dot = app.invitations.isNotEmpty())
                PopoverMenu(invitesOpen, { invitesOpen = false }) {
                    Text("Pending invitations", style = ts(15f, 700), modifier = Modifier.padding(bottom = 12.dp))
                    if (app.invitations.isNotEmpty()) {
                        Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            app.invitations.forEach { invite ->
                                Row(
                                    Modifier.fillMaxWidth().clip(ControlShape).background(C.soft).padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    LIcon(Lucide.Mail, 16.dp, C.brand, Modifier.padding(top = 2.dp))
                                    Column {
                                        Text(invite.messName ?: "Mess invite", style = ts(13f, 700))
                                        invite.invitedBy?.firstName?.let { Text("From $it", style = ts(12f, 400, C.secondary)) }
                                    }
                                }
                            }
                        }
                        Text("Open the invitation link from your email to join.", style = ts(12f, 400, C.secondary))
                    } else {
                        Text("You're all caught up.", style = ts(12f, 400, C.secondary))
                    }
                }
            }
            Box {
                Box(
                    Modifier
                        .size(Dim.control)
                        .clip(CircleShape)
                        .background(C.brandDark)
                        .clickable { accountOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initialsOf(user?.firstName, user?.lastName, user?.mail), style = ts(14f, 700, Color.White))
                }
                PopoverMenu(accountOpen, { accountOpen = false }, width = 256.dp) {
                    Text(fullName.ifEmpty { "Member" }, style = ts(15f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(user?.mail.orEmpty(), style = ts(12f, 400, C.secondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(
                        Modifier
                            .padding(top = 12.dp)
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .clip(ControlShape)
                            .background(C.dangerSoft)
                            .clickable {
                                accountOpen = false
                                scope.launch { app.logout() }
                            },
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LIcon(Lucide.LogOut, 16.dp, C.danger)
                        Text("Logout", style = ts(13f, 600, C.danger))
                    }
                }
            }
        }
    }
}
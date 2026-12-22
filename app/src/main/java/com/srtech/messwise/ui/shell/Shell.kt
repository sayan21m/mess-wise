package com.srtech.messwise.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.BuildConfig
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.Roles
import com.srtech.messwise.ui.components.AppIconButton
import com.srtech.messwise.ui.components.Avatar
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.Chip
import com.srtech.messwise.ui.components.EmptyState
import com.srtech.messwise.ui.components.ListRow
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessSheet
import com.srtech.messwise.ui.components.MutedText
import com.srtech.messwise.ui.components.RowDivider
import com.srtech.messwise.ui.components.ToneIcon
import com.srtech.messwise.ui.components.initialsOf
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.launch

/** Phones in landscape and tablets get a navigation rail and a centred content column. */
@Composable
fun isWideScreen(): Boolean = LocalConfiguration.current.screenWidthDp >= 600

@Composable
fun BrandMark(size: Int = 34) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)).background(C.fill),
        contentAlignment = Alignment.Center,
    ) {
        LIcon(Lucide.UtensilsCrossed, (size * 0.5f).dp, C.onFill)
    }
}

@Composable
fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BrandMark()
        Text(
            buildAnnotatedString {
                append("Mess")
                withStyle(SpanStyle(color = C.brand)) { append("Wise") }
            },
            style = ts(21f, 800, C.ink, letter = -0.03f),
        )
    }
}

/** Invitations and account actions shared by every signed-in top app bar. */
@Composable
fun RowScope.TopBarActions(app: AppState) {
    var invitesOpen by remember { mutableStateOf(false) }
    var accountOpen by remember { mutableStateOf(false) }
    val user = app.user

    AppIconButton(
        Lucide.Bell,
        if (app.invitations.isEmpty()) "Invitations" else "Invitations, ${app.invitations.size} pending",
        { invitesOpen = true },
        badge = app.invitations.isNotEmpty(),
    )
    Box(
        Modifier
            .padding(end = 4.dp)
            .size(48.dp)
            .clip(CircleShape)
            .clickable { accountOpen = true }
            .semantics {
                role = Role.Button
                contentDescription = "Account"
            },
        contentAlignment = Alignment.Center,
    ) {
        Avatar(initialsOf(user?.firstName, user?.lastName, user?.mail), C.fill, 34.dp, 13f)
    }

    if (invitesOpen) InvitationsSheet(app) { invitesOpen = false }
    if (accountOpen) AccountSheet(app) { accountOpen = false }
}

@Composable
fun InvitationsSheet(app: AppState, onClose: () -> Unit) {
    MessSheet("Invitations", onClose, subtitle = "Messes that have invited you to join.") {
        if (app.invitations.isEmpty()) {
            EmptyState(Lucide.Mail, "You're all caught up", "When a mess admin invites you, the invitation shows up here.")
        } else {
            MessCard(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                app.invitations.forEachIndexed { index, invite ->
                    if (index > 0) RowDivider(72.dp)
                    val sender = invite.invitedBy?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ") }.orEmpty()
                    ListRow(
                        invite.messName ?: "Mess invitation",
                        subtitle = listOfNotNull(
                            sender.takeIf { it.isNotEmpty() }?.let { "From $it" },
                            invite.messCode?.let { "Code $it" },
                        ).joinToString(" · "),
                        leading = { ToneIcon(Lucide.Mail, Tone.Green) },
                        trailing = { Chip("Pending", C.amber, C.amberSoft) },
                    )
                }
            }
            Row(
                Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.brandSoft).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LIcon(Lucide.Lightbulb, 18.dp, C.brandDark)
                Text(
                    "To join, open the invitation link from the email we sent you. The link is valid for 7 days.",
                    style = ts(13f, 400, C.brandDark, lineHeight = 1.45f),
                )
            }
        }
    }
}

@Composable
fun AccountSheet(app: AppState, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val user = app.user
    var signingOut by remember { mutableStateOf(false) }
    MessSheet("Account", onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Avatar(initialsOf(user?.firstName, user?.lastName, user?.mail), C.fill, 56.dp, 20f)
            Column(Modifier.weight(1f)) {
                Text(user?.fullName?.ifBlank { null } ?: "Member", style = ts(17f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(user?.mail.orEmpty(), style = ts(14f, 400, C.secondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        MessButton(
            if (signingOut) "Signing out…" else "Sign out",
            {
                signingOut = true
                scope.launch { app.logout() }
            },
            Modifier.fillMaxWidth().padding(top = 24.dp),
            kind = ButtonKind.Secondary,
            icon = Lucide.LogOut,
            loading = signingOut,
        )
        MutedText("MessWise ${BuildConfig.VERSION_NAME}", Modifier.fillMaxWidth().padding(top = 16.dp), androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun MessSwitcherSheet(app: AppState, currentId: String, onSelect: (String) -> Unit, onAllMesses: () -> Unit, onClose: () -> Unit) {
    MessSheet("Switch mess", onClose) {
        MessCard(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            app.messes.forEachIndexed { index, mess ->
                if (index > 0) RowDivider(72.dp)
                val active = mess.messId == currentId
                ListRow(
                    mess.messName,
                    subtitle = messSubtitle(mess),
                    leading = { ToneIcon(Lucide.CookingPot, if (active) Tone.Green else Tone.Blue) },
                    trailing = { if (active) LIcon(Lucide.Check, 20.dp, C.brand, contentDescription = "Current mess") },
                    onClick = { onSelect(mess.messId) },
                )
            }
        }
        MessButton(
            "All messes", onAllMesses,
            Modifier.fillMaxWidth().padding(top = 16.dp),
            kind = ButtonKind.Secondary, icon = Lucide.House,
        )
    }
}

fun messSubtitle(mess: Mess): String =
    Roles.label(mess.role) + (mess.messCode?.let { " · Code $it" } ?: "")

/** The mess name in the top bar; tapping it opens the mess switcher. */
@Composable
fun MessTitle(name: String, section: String, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, style = ts(17f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            LIcon(Lucide.ChevronDown, 16.dp, C.secondary, contentDescription = "Switch mess")
        }
        Text(section, style = ts(12f, 500, C.secondary), maxLines = 1)
    }
}

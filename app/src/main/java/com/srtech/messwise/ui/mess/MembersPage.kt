package com.srtech.messwise.ui.mess

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.data.DueMonth
import com.srtech.messwise.data.MealRecord
import com.srtech.messwise.data.Member
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.Roles
import com.srtech.messwise.data.Transaction
import com.srtech.messwise.data.User
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.data.personName
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.Avatar
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.components.DialogActions
import com.srtech.messwise.ui.components.DialogLead
import com.srtech.messwise.ui.components.FormInput
import com.srtech.messwise.ui.components.FormLabel
import com.srtech.messwise.ui.components.FormSelect
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MenuAction
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessDialog
import com.srtech.messwise.ui.components.MutedText
import com.srtech.messwise.ui.components.PopoverMenu
import com.srtech.messwise.ui.components.ToneIcon
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Dim
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.dateLabel
import com.srtech.messwise.util.inr
import com.srtech.messwise.util.monthLabel
import com.srtech.messwise.util.parseIso
import com.srtech.messwise.util.thisMonthKey
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.abs

fun avatarToneFor(userId: Int) = AVATAR_TONES[abs(userId) % AVATAR_TONES.size]

@Composable
private fun RoleChip(role: String) {
    val isAdmin = role == Roles.ADMIN
    val icon = when (role) {
        Roles.ADMIN -> Lucide.Crown
        Roles.MEMBER -> Lucide.Users
        else -> Lucide.ShieldCheck
    }
    val fg = if (isAdmin) Color(0xFF8A5A00) else C.secondary
    Row(
        Modifier.clip(ControlShape).background(if (isAdmin) C.amberSoft else C.soft).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        LIcon(icon, 14.dp, fg)
        Text(Roles.label(role), style = ts(12f, 600, fg), maxLines = 1)
    }
}

@Composable
private fun MemberAvatar(user: User, large: Boolean = false) {
    if (large) Avatar(initialsOfName(personName(user)), avatarToneFor(user.userId), 72.dp, 22f)
    else Avatar(initialsOfName(personName(user)), avatarToneFor(user.userId))
}

private class MembersDetails(
    val members: List<Member>?,
    val transactions: List<Transaction>?,
    val meals: List<MealRecord>?,
    val error: String,
)

private data class Notice(val text: String, val success: Boolean = true)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun MembersPage(app: AppState, mess: Mess) {
    val user = app.user
    var details by remember { mutableStateOf<MembersDetails?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var due by remember { mutableStateOf<Pair<String, Double?>>("" to null) }
    var query by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    var selectedId by remember { mutableStateOf<Int?>(null) }
    var inviting by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Member?>(null) }
    var removing by remember { mutableStateOf<Member?>(null) }
    var dueMember by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var notice by remember { mutableStateOf(Notice("")) }
    val panelRequester = remember { BringIntoViewRequester() }

    val isAdmin = mess.role == Roles.ADMIN
    val canSeeAllMeals = isAdmin || mess.role == Roles.MEAL_MANAGER
    val canSeeAllDues = isAdmin || mess.role == Roles.FUND_MANAGER

    LaunchedEffect(mess.messId, version) {
        details = coroutineScope {
            val members = async { runCatching { app.api.listMembers(mess.messId) } }
            val transactions = async { runCatching { app.api.listTransactions(mess.messId) } }
            val meals = async { runCatching { app.api.listMeals(mess.messId) } }
            val m = members.await()
            MembersDetails(
                m.getOrNull(),
                transactions.await().getOrNull(),
                meals.await().getOrNull(),
                m.exceptionOrNull()?.messageOr("Unable to load members.") ?: "",
            )
        }
    }

    val dueUserId = selectedId?.takeIf { it == user?.userId || canSeeAllDues }
    LaunchedEffect(mess.messId, dueUserId, version) {
        if (dueUserId == null) return@LaunchedEffect
        val key = "${mess.messId}:$dueUserId:$version"
        due = try {
            key to app.api.due(mess.messId, if (dueUserId == user?.userId) null else dueUserId, thisMonthKey())
        } catch (_: Exception) {
            key to null
        }
    }

    LaunchedEffect(selectedId) {
        if (selectedId != null) {
            kotlinx.coroutines.delay(50)
            panelRequester.bringIntoView()
        }
    }

    fun reload(text: String, success: Boolean = true) {
        inviting = false
        editing = null
        removing = null
        notice = Notice(text, success)
        version++
    }

    val ready = details != null
    val members = details?.members.orEmpty()
    val transactions = details?.transactions
    val meals = details?.meals
    val thisMonth = thisMonthKey()

    val contributions = HashMap<Int, Double>()
    transactions.orEmpty().filter { it.isCashIn }.forEach { contributions[it.userId] = (contributions[it.userId] ?: 0.0) + it.amount }

    val adminCount = members.count { it.role == Roles.ADMIN }
    val memberCount = members.count { it.role == Roles.MEMBER }
    val managerCount = members.size - adminCount - memberCount
    val roles = members.map { it.role }.distinct()
    val needle = query.trim().lowercase()

    val rows = members
        .filter { roleFilter == "ALL" || it.role == roleFilter }
        .filter { needle.isEmpty() || personName(it.user).lowercase().contains(needle) || (it.user.mail ?: "").lowercase().contains(needle) }
        .sortedWith(compareBy<Member>({ if (it.role == Roles.ADMIN) 0 else 1 }, { parseIso(it.joinedAt)?.time ?: 0L }))

    val selected = selectedId?.let { id -> members.firstOrNull { it.user.userId == id } }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (notice.text.isNotEmpty()) Alert(notice.text, success = notice.success)
        details?.error?.takeIf { it.isNotEmpty() }?.let { Alert(it) }

        MessCard(padding = PaddingValues(horizontal = 8.dp, vertical = 16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SummaryStat(Lucide.Users, Tone.Green, if (ready) members.size.toString() else "—", "Total Members")
                SummaryStat(Lucide.Crown, Tone.Purple, if (ready) adminCount.toString() else "—", if (adminCount == 1) "Admin" else "Admins")
                SummaryStat(Lucide.User, Tone.Blue, if (ready) memberCount.toString() else "—", if (memberCount == 1) "Member" else "Members")
                SummaryStat(Lucide.ShieldCheck, Tone.Amber, if (ready) managerCount.toString() else "—", if (managerCount == 1) "Manager" else "Managers")
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FormInput(
                query, { query = it },
                placeholder = "Search member (name, email...)",
                leadingIcon = Lucide.Search,
                background = C.surface,
            )
            FormSelect(
                roleFilter,
                listOf("ALL" to "All Roles") + roles.map { it to Roles.label(it) },
                { roleFilter = it },
                background = C.surface,
                fontWeight = 500,
                fontSize = 14f,
                modifier = Modifier.weight(1f),
            )
            MessButton(
                "Add Member",
                { notice = Notice(""); inviting = true },
                icon = Lucide.UserPlus,
                enabled = isAdmin,
            )
        }

        MessCard(padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            when {
                !ready -> Loading("Loading…")
                rows.isEmpty() -> Text(
                    if (members.isEmpty()) "No members to show." else "No members match your search.",
                    style = ts(13f, 400, C.muted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 24.dp),
                )
                else -> Column(Modifier.horizontalScroll(rememberScrollState())) {
                    Row(Modifier.clip(ControlShape).background(C.soft)) {
                        HeadCell("#", 48.dp)
                        HeadCell("Member", 250.dp)
                        HeadCell("Role", 150.dp)
                        HeadCell("Joined On", 120.dp)
                        Box(Modifier.width(48.dp))
                    }
                    rows.forEachIndexed { index, member ->
                        val own = member.user.userId == user?.userId
                        val isSelected = selected?.user?.userId == member.user.userId
                        val canManage = isAdmin && !own
                        val name = personName(member.user)
                        Row(
                            Modifier
                                .padding(top = 8.dp)
                                .clip(ControlShape)
                                .background(if (isSelected) Color(0xFFD3EBDD) else Color.Transparent)
                                .clickable { selectedId = member.user.userId },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${index + 1}", style = ts(13f, 400, C.secondary), modifier = Modifier.width(48.dp).padding(16.dp))
                            Row(
                                Modifier.width(250.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MemberAvatar(member.user)
                                Column {
                                    Text(
                                        buildAnnotatedString {
                                            append(name)
                                            if (own) withStyle(SpanStyle(color = C.muted, fontWeight = FontWeight.Normal)) { append(" (you)") }
                                        },
                                        style = ts(14f, 700),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(member.user.mail.orEmpty(), style = ts(12f, 400, C.secondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Box(Modifier.width(150.dp).padding(horizontal = 16.dp)) { RoleChip(member.role) }
                            BodyCell(dateLabel(member.joinedAt), 120.dp)
                            Box(Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                                if (canManage) MemberRowMenu(
                                    onEdit = { notice = Notice(""); editing = member },
                                    onRemove = { notice = Notice(""); removing = member },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (transactions == null && ready) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LIcon(Lucide.Receipt, 14.dp, C.muted)
                MutedText("Contribution totals are unavailable right now.")
            }
        }

        if (selected != null) {
            val own = selected.user.userId == user?.userId
            val canManage = isAdmin && !own
            val name = personName(selected.user)
            val contributed = contributions[selected.user.userId] ?: 0.0
            val canSeeMeals = canSeeAllMeals || own
            val monthMeals = if (canSeeMeals && meals != null) {
                meals.filter { it.userId == selected.user.userId && it.monthKey == thisMonth }.sumOf { it.mealCount }
            } else null
            val dueReady = due.first == "${mess.messId}:${selected.user.userId}:$version"
            val totalDue = if (dueReady) due.second else null
            val days = maxOf(0L, ((Date().time - (parseIso(selected.joinedAt)?.time ?: Date().time)) / 86_400_000L)).toInt()

            MessCard(Modifier.bringIntoViewRequester(panelRequester)) {
                Box(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            Modifier.padding(end = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            MemberAvatar(selected.user, large = true)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    buildAnnotatedString {
                                        append(name)
                                        if (own) withStyle(SpanStyle(color = C.muted, fontWeight = FontWeight.Normal)) { append(" (you)") }
                                    },
                                    style = ts(18f, 700),
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LIcon(Lucide.Mail, 14.dp, C.secondary)
                                    Text(selected.user.mail.orEmpty(), style = ts(13f, 400, C.secondary))
                                }
                                RoleChip(selected.role)
                            }
                        }

                        Column(Modifier.drawBehind { drawLine(C.line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }) {
                            Fact(Lucide.CalendarDays, "Joining Date", dateLabel(selected.joinedAt))
                            Fact(Lucide.Users, "Role", Roles.label(selected.role))
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Metric(Tone.Green, Lucide.Coins, "Total Contribution", if (transactions != null) inr(contributed) else "—")
                            Metric(Tone.Purple, Lucide.Utensils, "This Month Meal Count", monthMeals?.toString() ?: "—")
                            if (totalDue == null) {
                                Metric(Tone.Red, Lucide.Wallet, "This Month Due", "—")
                            } else {
                                Metric(
                                    if (totalDue > 0) Tone.Green else Tone.Red,
                                    Lucide.Wallet,
                                    "This Month Due",
                                    inr(abs(totalDue)),
                                    valueColor = if (totalDue > 0) C.brandDark else C.ink,
                                    link = "See other months",
                                ) { dueMember = selected.user.userId to name }
                            }
                            Metric(Tone.Blue, Lucide.CalendarDays, "Member Since", "$days ${if (days == 1) "day" else "days"}")
                        }

                        if (canManage) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                MessButton(
                                    "Edit Member",
                                    { notice = Notice(""); editing = selected },
                                    Modifier.weight(1f),
                                    kind = ButtonKind.Secondary,
                                    icon = Lucide.Pencil,
                                    horizontalPadding = 12.dp,
                                    fontSize = 13f,
                                )
                                Box(
                                    Modifier
                                        .size(Dim.control)
                                        .clip(ControlShape)
                                        .background(C.dangerSoft)
                                        .border(1.dp, Color(0xFFF3C7C7), ControlShape)
                                        .clickable { notice = Notice(""); removing = selected },
                                    contentAlignment = Alignment.Center,
                                ) { LIcon(Lucide.Trash2, 18.dp, C.danger) }
                            }
                        } else {
                            MutedText(
                                if (own) "You can't change or remove your own membership." else "Only mess admins can edit or remove members.",
                                Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).size(32.dp).clip(CircleShape).clickable { selectedId = null },
                        contentAlignment = Alignment.Center,
                    ) { LIcon(Lucide.X, 18.dp, C.secondary) }
                }
            }
        }
    }

    dueMember?.let { (userId, name) ->
        DueHistoryDialog(app, mess.messId, userId, name, canSeeAllDues, onCleared = {
            notice = Notice(it)
            version++
        }) { dueMember = null }
    }
    if (inviting) {
        InviteMemberDialog(app, mess.messId, onClose = { inviting = false }) { sent, email ->
            if (sent) reload("Invitation sent to $email.")
            else reload("Invitation created for $email, but the email could not be sent. Ask them to check later or try again.", success = false)
        }
    }
    editing?.let { member ->
        ChangeRoleDialog(app, mess.messId, member, personName(member.user), onClose = { editing = null }) { name, role ->
            reload("$name is now ${Roles.label(role)}.")
        }
    }
    removing?.let { member ->
        RemoveMemberDialog(app, mess.messId, member, personName(member.user), onClose = { removing = null }) { name ->
            selectedId = null
            reload("$name was removed from the mess.")
        }
    }
}

@Composable
private fun SummaryStat(icon: Lucide, tone: Tone, value: String, label: String) {
    Row(
        Modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ToneIcon(icon, tone, 44.dp, 22.dp)
        Column {
            Text(value, style = ts(24f, 700, lineHeight = 1.1f))
            Text(label, style = ts(12f, 400, C.secondary))
        }
    }
}

@Composable
private fun Fact(icon: Lucide, label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(C.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LIcon(icon, 16.dp, C.secondary)
            Text(label, style = ts(13f, 400, C.secondary))
        }
        Text(value, style = ts(13f, 600))
    }
}

@Composable
private fun Metric(
    tone: Tone,
    icon: Lucide,
    label: String,
    value: String,
    valueColor: Color = C.ink,
    link: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .background(tone.bg)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LIcon(icon, 20.dp, tone.fg)
        Text(label, style = ts(12f, 400, C.secondary))
        Text(value, style = ts(20f, 700, valueColor, lineHeight = 1.2f))
        if (link != null) Text(link, style = ts(11f, 400, C.secondary).copy(textDecoration = TextDecoration.Underline))
    }
}

@Composable
private fun MemberRowMenu(onEdit: () -> Unit, onRemove: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.size(32.dp).clip(CircleShape).clickable { open = true }, contentAlignment = Alignment.Center) {
            LIcon(Lucide.Ellipsis, 18.dp, C.secondary)
        }
        PopoverMenu(open, { open = false }, width = 144.dp, padding = 8.dp) {
            MenuAction(Lucide.Pencil, "Edit role") { open = false; onEdit() }
            MenuAction(Lucide.Trash2, "Remove", danger = true) { open = false; onRemove() }
        }
    }
}

@Composable
private fun InviteMemberDialog(app: AppState, messId: String, onClose: () -> Unit, onSent: (Boolean, String) -> Unit) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    MessDialog("Add member", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogLead("Enter their email. They'll get a link to join this mess, valid for 7 days.")
            FormLabel("Email address")
            FormInput(email, { email = it }, placeholder = "name@example.com", keyboardType = KeyboardType.Email)
            if (error.isNotEmpty()) Alert(error)
            DialogActions {
                MessButton("Cancel", onClose, kind = ButtonKind.Secondary, enabled = !saving)
                MessButton(
                    if (saving) "Sending…" else "Send invitation",
                    {
                        error = ""
                        if (email.isBlank()) {
                            error = "Please enter an email address."
                            return@MessButton
                        }
                        saving = true
                        scope.launch {
                            try {
                                val sent = app.api.sendInvitation(messId, email.trim())
                                onSent(sent, email.trim())
                            } catch (err: Exception) {
                                error = err.messageOr("Unable to send the invitation.")
                                saving = false
                            }
                        }
                    },
                    icon = Lucide.Send,
                    enabled = !saving,
                )
            }
        }
    }
}

private val ROLE_OPTIONS = listOf(
    Roles.MEMBER to "Member",
    Roles.MEAL_MANAGER to "Meal manager",
    Roles.FUND_MANAGER to "Fund manager",
    Roles.ADMIN to "Admin",
)

@Composable
private fun ChangeRoleDialog(app: AppState, messId: String, member: Member, name: String, onClose: () -> Unit, onSaved: (String, String) -> Unit) {
    val scope = rememberCoroutineScope()
    var role by remember { mutableStateOf(if (ROLE_OPTIONS.any { it.first == member.role }) member.role else "") }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    MessDialog("Edit member", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                buildAnnotatedString {
                    append("Choose what ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.ink)) { append(name) }
                    append(
                        " can do in this mess. Admins manage members and transactions, meal managers manage meal records, " +
                            "and fund managers manage other members' transactions.",
                    )
                },
                style = ts(13f, 400, C.secondary, lineHeight = 1.5f),
                modifier = Modifier.padding(bottom = 8.dp),
            )
            FormLabel("Role")
            FormSelect(role, ROLE_OPTIONS, { role = it }, placeholder = "Select a role")
            if (error.isNotEmpty()) Alert(error)
            DialogActions {
                MessButton("Cancel", onClose, kind = ButtonKind.Secondary, enabled = !saving)
                MessButton(
                    if (saving) "Saving…" else "Save role",
                    {
                        error = ""
                        saving = true
                        scope.launch {
                            try {
                                app.api.updateMemberRole(messId, member.user.userId, role)
                                onSaved(name, role)
                            } catch (err: Exception) {
                                error = err.messageOr("Unable to update the role.")
                                saving = false
                            }
                        }
                    },
                    icon = Lucide.Save,
                    enabled = !saving && role.isNotEmpty() && role != member.role,
                )
            }
        }
    }
}

@Composable
private fun RemoveMemberDialog(app: AppState, messId: String, member: Member, name: String, onClose: () -> Unit, onRemoved: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf(false) }

    MessDialog("Remove from mess", onClose) {
        Text(
            buildAnnotatedString {
                append("Remove ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.ink)) { append(name) }
                append(" from this mess? They will lose access immediately. Their past transactions stay in the history.")
            },
            style = ts(13f, 400, C.secondary, lineHeight = 1.5f),
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (error.isNotEmpty()) Alert(error)
        DialogActions {
            MessButton("Cancel", onClose, kind = ButtonKind.Secondary, enabled = !removing)
            MessButton(
                if (removing) "Removing…" else "Remove",
                {
                    error = ""
                    removing = true
                    scope.launch {
                        try {
                            app.api.removeMember(messId, member.user.userId)
                            onRemoved(name)
                        } catch (err: Exception) {
                            error = err.messageOr("Unable to remove this member.")
                            removing = false
                        }
                    }
                },
                kind = ButtonKind.Danger,
                icon = Lucide.Trash2,
                enabled = !removing,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DueHistoryDialog(
    app: AppState,
    messId: String,
    userId: Int,
    name: String,
    canClear: Boolean,
    onCleared: (String) -> Unit,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var months by remember { mutableStateOf<List<DueMonth>?>(null) }
    var loadError by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var confirming by remember { mutableStateOf("") }
    var clearing by remember { mutableStateOf(false) }
    var clearError by remember { mutableStateOf("") }

    LaunchedEffect(refresh) {
        try {
            months = app.api.dueHistory(messId, userId)
            loadError = ""
        } catch (err: Exception) {
            months = emptyList()
            loadError = err.messageOr("Unable to load the due history.")
        }
    }

    MessDialog("Monthly dues – $name", onClose, maxWidth = 448.dp) {
        DialogLead("Each month is calculated on its own: cash paid minus the cost of meals.")
        when {
            months == null -> Loading("Loading…")
            loadError.isNotEmpty() -> Alert(loadError)
            else -> {
                if (clearError.isNotEmpty()) Alert(clearError, modifier = Modifier.padding(bottom = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    months.orEmpty().forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clip(ControlShape).background(C.soft).padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(monthLabel(item.month), style = ts(14f, 700))
                                val parts = buildString {
                                    append("${item.totalMealCount} ${if (item.totalMealCount == 1) "meal" else "meals"} · ")
                                    append("${inr(item.mealCost)} cost · ${inr(item.totalCashIn)} paid")
                                    if (item.totalCleared > 0) append(" · ${inr(item.totalCleared)} cleared")
                                    if (item.totalCleared < 0) append(" · ${inr(abs(item.totalCleared))} credit cleared")
                                }
                                Text(parts, style = ts(12f, 400, C.secondary))
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.width(IntrinsicDueWidth),
                            ) {
                                DueAmount(item.due)
                                if (canClear && item.due != 0.0 && confirming != item.month) {
                                    MessButton(
                                        if (item.due < 0) "Clear due" else "Clear credit",
                                        { clearError = ""; confirming = item.month },
                                        kind = ButtonKind.Secondary,
                                        height = 30.dp,
                                        horizontalPadding = 12.dp,
                                        fontSize = 13f,
                                    )
                                }
                                if (canClear && item.due != 0.0 && confirming == item.month) {
                                    MessButton(
                                        if (clearing) "Clearing…" else "Confirm ${inr(abs(item.due))}",
                                        {
                                            clearing = true
                                            clearError = ""
                                            scope.launch {
                                                try {
                                                    app.api.clearDue(messId, userId, item.month)
                                                    confirming = ""
                                                    refresh++
                                                    onCleared(
                                                        "Cleared ${inr(abs(item.due))} ${if (item.due < 0) "due" else "credit"} for ${monthLabel(item.month)}.",
                                                    )
                                                } catch (err: Exception) {
                                                    clearError = err.messageOr("Unable to clear the due.")
                                                } finally {
                                                    clearing = false
                                                }
                                            }
                                        },
                                        enabled = !clearing,
                                        height = 30.dp,
                                        horizontalPadding = 12.dp,
                                        fontSize = 13f,
                                    )
                                    MessButton(
                                        "Cancel", { confirming = "" },
                                        kind = ButtonKind.Secondary, enabled = !clearing,
                                        height = 30.dp, horizontalPadding = 12.dp, fontSize = 13f,
                                    )
                                }
                            }
                        }
                    }
                }
                if (canClear) {
                    Text(
                        "Clearing only settles this member's due or credit for that month. It doesn't change the mess balance, transactions or meal rate.",
                        style = ts(12f, 400, C.secondary, lineHeight = 1.4f),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }
}

private val IntrinsicDueWidth = 150.dp

@Composable
private fun DueAmount(due: Double) {
    val (text, fg, bg) = when {
        due == 0.0 -> Triple("Settled", C.secondary, C.surface)
        due > 0 -> Triple("${inr(due)} credit", C.brandDark, C.brandSoft)
        else -> Triple("${inr(abs(due))} due", C.danger, C.dangerSoft)
    }
    Text(
        text,
        style = ts(13f, 700, fg),
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(bg).padding(horizontal = 12.dp, vertical = 4.dp),
    )
}
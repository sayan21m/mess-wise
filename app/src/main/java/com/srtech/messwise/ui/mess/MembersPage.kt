package com.srtech.messwise.ui.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.srtech.messwise.ui.auth.emailError
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.AppIconButton
import com.srtech.messwise.ui.components.Avatar
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.ConfirmDialog
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.components.EmptyState
import com.srtech.messwise.ui.components.FilterChips
import com.srtech.messwise.ui.components.ListRow
import com.srtech.messwise.ui.components.LocalScreenHost
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessSheet
import com.srtech.messwise.ui.components.MessTextField
import com.srtech.messwise.ui.components.Pill
import com.srtech.messwise.ui.components.RowDivider
import com.srtech.messwise.ui.components.ScreenFab
import com.srtech.messwise.ui.components.SheetActions
import com.srtech.messwise.ui.components.TextAction
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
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
        Roles.MEMBER -> Lucide.User
        else -> Lucide.ShieldCheck
    }
    val fg = if (isAdmin) C.amber else C.secondary
    Row(
        Modifier.clip(Pill).background(if (isAdmin) C.amberSoft else C.soft).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LIcon(icon, 13.dp, fg)
        Text(Roles.label(role), style = ts(12f, 600, fg), maxLines = 1)
    }
}

@Composable
private fun MemberAvatar(user: User, size: Int = 40) {
    Avatar(initialsOfName(personName(user)), avatarToneFor(user.userId), size.dp, if (size >= 64) 22f else 14f)
}

@Composable
private fun NameWithYou(name: String, own: Boolean, size: Float = 15f) {
    Text(
        buildAnnotatedString {
            append(name)
            if (own) withStyle(SpanStyle(color = C.muted, fontWeight = FontWeight.Normal)) { append(" (you)") }
        },
        style = ts(size, 600),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private class MembersDetails(
    val members: List<Member>?,
    val transactions: List<Transaction>?,
    val meals: List<MealRecord>?,
    val error: String,
)

@Composable
fun MembersPage(app: AppState, mess: Mess) {
    val host = LocalScreenHost.current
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
    val focus = LocalFocusManager.current

    val isAdmin = mess.role == Roles.ADMIN
    val canSeeAllMeals = isAdmin || mess.role == Roles.MEAL_MANAGER
    val canSeeAllDues = isAdmin || mess.role == Roles.FUND_MANAGER

    LaunchedEffect(mess.messId, version, host?.refreshTick) {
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
        host?.refreshed()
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

    fun reload(text: String) {
        inviting = false
        editing = null
        removing = null
        host?.notify(text)
        version++
    }

    ScreenFab("Invite", Lucide.UserPlus, visible = isAdmin && details != null) { inviting = true }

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
    val roles = members.map { it.role }.distinct().sortedBy { ROLE_ORDER.indexOf(it) }
    val needle = query.trim().lowercase()

    val rows = members
        .filter { roleFilter == "ALL" || it.role == roleFilter }
        .filter { needle.isEmpty() || personName(it.user).lowercase().contains(needle) || (it.user.mail ?: "").lowercase().contains(needle) }
        .sortedWith(compareBy<Member>({ if (it.role == Roles.ADMIN) 0 else 1 }, { parseIso(it.joinedAt)?.time ?: 0L }))

    val selected = selectedId?.let { id -> members.firstOrNull { it.user.userId == id } }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        details?.error?.takeIf { it.isNotEmpty() }?.let { Alert(it) }

        MessCard(padding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                CountCell(if (ready) members.size else null, "Total", Modifier.weight(1f))
                CountCell(if (ready) adminCount else null, if (adminCount == 1) "Admin" else "Admins", Modifier.weight(1f))
                CountCell(if (ready) managerCount else null, if (managerCount == 1) "Manager" else "Managers", Modifier.weight(1f))
                CountCell(if (ready) memberCount else null, if (memberCount == 1) "Member" else "Members", Modifier.weight(1f))
            }
        }

        MessTextField(
            query, { query = it }, "Search members",
            placeholder = "Name or email",
            leadingIcon = Lucide.Search,
            trailing = if (query.isNotEmpty()) ({ AppIconButton(Lucide.X, "Clear search", { query = "" }, tint = C.secondary, iconSize = 20.dp) }) else null,
            imeAction = ImeAction.Search,
            onImeAction = { focus.clearFocus() },
        )
        if (roles.size > 1) {
            FilterChips(listOf("ALL" to "All roles") + roles.map { it to Roles.label(it) }, roleFilter, { roleFilter = it })
        }

        MessCard(padding = PaddingValues(0.dp)) {
            when {
                !ready -> Loading("Loading members…")
                rows.isEmpty() -> EmptyState(
                    Lucide.Users,
                    if (members.isEmpty()) "No members to show" else "No matches",
                    if (members.isEmpty()) "Members will appear here once they join." else "Try a different name, email or role.",
                )
                else -> rows.forEachIndexed { index, member ->
                    if (index > 0) RowDivider(70.dp)
                    val own = member.user.userId == user?.userId
                    ListRow(
                        personName(member.user),
                        subtitle = member.user.mail,
                        leading = { MemberAvatar(member.user) },
                        trailing = { RoleChip(member.role) },
                        titleContent = { NameWithYou(personName(member.user), own) },
                        onClick = { selectedId = member.user.userId },
                    )
                }
            }
        }

        if (transactions == null && ready) {
            Text("Contribution totals are unavailable right now.", style = ts(13f, 400, C.muted))
        }
    }

    if (selected != null) {
        val own = selected.user.userId == user?.userId
        val canSeeMeals = canSeeAllMeals || own
        val monthMeals = if (canSeeMeals && meals != null) {
            meals.filter { it.userId == selected.user.userId && it.monthKey == thisMonth }.sumOf { it.mealCount }
        } else null
        val dueReady = due.first == "${mess.messId}:${selected.user.userId}:$version"
        MemberSheet(
            selected,
            own = own,
            canManage = isAdmin && !own,
            contributed = if (transactions != null) contributions[selected.user.userId] ?: 0.0 else null,
            monthMeals = monthMeals,
            canSeeDue = own || canSeeAllDues,
            totalDue = if (dueReady) due.second else null,
            onDueHistory = {
                dueMember = selected.user.userId to personName(selected.user)
                selectedId = null
            },
            onChangeRole = {
                editing = selected
                selectedId = null
            },
            onRemove = { removing = selected },
            onClose = { selectedId = null },
        )
    }
    dueMember?.let { (userId, name) ->
        DueHistorySheet(app, mess.messId, userId, name, canSeeAllDues, onCleared = {
            host?.notify(it)
            version++
        }) { dueMember = null }
    }
    if (inviting) {
        InviteSheet(app, mess.messId, onClose = { inviting = false }) { sent, email ->
            if (sent) reload("Invitation sent to $email.")
            else reload("Invitation created for $email, but the email couldn't be sent. Try again later.")
        }
    }
    editing?.let { member ->
        RoleSheet(app, mess.messId, member, personName(member.user), onClose = { editing = null }) { name, role ->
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
private fun CountCell(value: Int?, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value?.toString() ?: "—", style = ts(20f, 700, lineHeight = 1.2f))
        Text(label, style = ts(12f, 400, C.secondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MemberSheet(
    member: Member,
    own: Boolean,
    canManage: Boolean,
    contributed: Double?,
    monthMeals: Int?,
    canSeeDue: Boolean,
    totalDue: Double?,
    onDueHistory: () -> Unit,
    onChangeRole: () -> Unit,
    onRemove: () -> Unit,
    onClose: () -> Unit,
) {
    val name = personName(member.user)
    val days = maxOf(0L, ((Date().time - (parseIso(member.joinedAt)?.time ?: Date().time)) / 86_400_000L)).toInt()
    MessSheet(if (own) "Your membership" else "Member details", onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MemberAvatar(member.user, 64)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                NameWithYou(name, own, 18f)
                member.user.mail?.let { Text(it, style = ts(14f, 400, C.secondary), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                RoleChip(member.role)
            }
        }
        Column(Modifier.padding(top = 12.dp)) {
            Fact("Joined", dateLabel(member.joinedAt))
            Fact("Member for", "$days ${if (days == 1) "day" else "days"}")
            Fact("Total contribution", contributed?.let { inr(it) } ?: "—")
            Fact("Meals this month", monthMeals?.toString() ?: "—")
            if (canSeeDue) {
                Fact(
                    "Due this month",
                    when {
                        totalDue == null -> "—"
                        totalDue > 0 -> "${inr(totalDue)} credit"
                        totalDue == 0.0 -> "Settled"
                        else -> "${inr(abs(totalDue))} due"
                    },
                    valueColor = when {
                        totalDue == null || totalDue == 0.0 -> C.ink
                        totalDue > 0 -> C.brandDark
                        else -> C.danger
                    },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextAction("See other months", onDueHistory, icon = Lucide.History)
                }
            }
        }
        if (canManage) {
            SheetActions {
                MessButton("Remove", onRemove, Modifier.weight(1f), kind = ButtonKind.Secondary, icon = Lucide.Trash2)
                MessButton("Change role", onChangeRole, Modifier.weight(1f), kind = ButtonKind.BrandDark, icon = Lucide.Pencil, horizontalPadding = 12.dp)
            }
        } else {
            Text(
                if (own) "You can't change or remove your own membership." else "Only mess admins can change roles or remove members.",
                style = ts(13f, 400, C.muted),
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun InviteSheet(app: AppState, messId: String, onClose: () -> Unit, onSent: (Boolean, String) -> Unit) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var email by remember { mutableStateOf("") }
    var fieldError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun send() {
        error = ""
        fieldError = if (email.isBlank()) "Enter their email address." else emailError(email)
        if (fieldError != null) return
        focus.clearFocus()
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
    }

    MessSheet(
        "Invite a member",
        onClose,
        subtitle = "They'll get an email with a link to join this mess. The link is valid for 7 days.",
        dismissible = !saving,
    ) {
        MessTextField(
            email, { email = it; fieldError = null }, "Email address",
            placeholder = "name@example.com",
            leadingIcon = Lucide.Mail,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Send,
            onImeAction = ::send,
            error = fieldError,
        )
        if (error.isNotEmpty()) Alert(error, modifier = Modifier.padding(top = 12.dp))
        SheetActions {
            MessButton("Cancel", onClose, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = !saving)
            MessButton(
                if (saving) "Sending…" else "Send invite", ::send, Modifier.weight(1f),
                kind = ButtonKind.BrandDark, icon = Lucide.Send, loading = saving, horizontalPadding = 12.dp,
            )
        }
    }
}

private val ROLE_ORDER = listOf(Roles.ADMIN, Roles.FUND_MANAGER, Roles.MEAL_MANAGER, Roles.MEMBER)

private val ROLE_OPTIONS = listOf(
    Triple(Roles.MEMBER, "Member", "Sees the mess and records their own cash in and out."),
    Triple(Roles.MEAL_MANAGER, "Meal manager", "Records and edits meals for everyone."),
    Triple(Roles.FUND_MANAGER, "Fund manager", "Manages everyone's transactions and dues."),
    Triple(Roles.ADMIN, "Admin", "Full control, including members and roles."),
)

@Composable
private fun RoleSheet(app: AppState, messId: String, member: Member, name: String, onClose: () -> Unit, onSaved: (String, String) -> Unit) {
    val scope = rememberCoroutineScope()
    var role by remember { mutableStateOf(member.role) }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    MessSheet("Change role", onClose, subtitle = "Choose what $name can do in this mess.", dismissible = !saving) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ROLE_OPTIONS.forEach { (key, label, description) ->
                val active = key == role
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(ControlShape)
                        .background(if (active) C.brandSoft else Color.Transparent)
                        .border(1.dp, if (active) C.brand.copy(alpha = 0.5f) else C.line, ControlShape)
                        .selectable(selected = active, enabled = !saving, role = Role.RadioButton) { role = key }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RadioButton(
                        selected = active,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = C.brand, unselectedColor = C.outline),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(label, style = ts(15f, 600, if (active) C.brandDark else C.ink))
                        Text(description, style = ts(13f, 400, C.secondary, lineHeight = 1.4f))
                    }
                }
            }
        }
        if (error.isNotEmpty()) Alert(error, modifier = Modifier.padding(top = 12.dp))
        SheetActions {
            MessButton("Cancel", onClose, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = !saving)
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
                Modifier.weight(1f),
                kind = ButtonKind.BrandDark,
                loading = saving,
                enabled = role != member.role,
                horizontalPadding = 12.dp,
            )
        }
    }
}

@Composable
private fun RemoveMemberDialog(app: AppState, messId: String, member: Member, name: String, onClose: () -> Unit, onRemoved: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf(false) }

    ConfirmDialog(
        "Remove member?",
        buildAnnotatedString {
            append("Remove ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.ink)) { append(name) }
            append(" from this mess? They lose access immediately. Their past transactions stay in the history.")
        },
        "Remove",
        onConfirm = {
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
        onDismiss = onClose,
        busy = removing,
        error = error,
    )
}

@Composable
private fun DueHistorySheet(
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
    var confirming by remember { mutableStateOf<DueMonth?>(null) }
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

    MessSheet("Monthly dues", onClose, subtitle = "$name · each month is cash paid minus the cost of meals.") {
        when {
            months == null -> Loading("Loading…")
            loadError.isNotEmpty() -> Alert(loadError)
            months.isNullOrEmpty() -> Text("No months to show yet.", style = ts(14f, 400, C.muted))
            else -> {
                Column(Modifier.clip(ControlShape).border(1.dp, C.line, ControlShape)) {
                    months.orEmpty().forEachIndexed { index, item ->
                        if (index > 0) RowDivider(0.dp)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(monthLabel(item.month), style = ts(15f, 600))
                                val parts = buildString {
                                    append("${item.totalMealCount} ${if (item.totalMealCount == 1) "meal" else "meals"} · ")
                                    append("${inr(item.mealCost)} cost · ${inr(item.totalCashIn)} paid")
                                    if (item.totalCleared > 0) append(" · ${inr(item.totalCleared)} cleared")
                                    if (item.totalCleared < 0) append(" · ${inr(abs(item.totalCleared))} credit cleared")
                                }
                                Text(parts, style = ts(12f, 400, C.secondary, lineHeight = 1.4f))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                DueAmount(item.due)
                                if (canClear && item.due != 0.0) {
                                    TextAction(if (item.due < 0) "Clear due" else "Clear credit", { clearError = ""; confirming = item })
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

    confirming?.let { item ->
        val kind = if (item.due < 0) "due" else "credit"
        ConfirmDialog(
            "Clear $kind?",
            "Mark ${inr(abs(item.due))} $kind for ${monthLabel(item.month)} as settled for $name?",
            "Clear $kind",
            onConfirm = {
                clearing = true
                clearError = ""
                scope.launch {
                    try {
                        app.api.clearDue(messId, userId, item.month)
                        confirming = null
                        refresh++
                        onCleared("Cleared ${inr(abs(item.due))} $kind for ${monthLabel(item.month)}.")
                    } catch (err: Exception) {
                        clearError = err.messageOr("Unable to clear the due.")
                    } finally {
                        clearing = false
                    }
                }
            },
            onDismiss = { confirming = null },
            icon = Lucide.CircleCheck,
            destructive = false,
            busy = clearing,
            error = clearError,
        )
    }
}

@Composable
private fun DueAmount(due: Double) {
    val (text, fg, bg) = when {
        due == 0.0 -> Triple("Settled", C.secondary, C.soft)
        due > 0 -> Triple("${inr(due)} credit", C.brandDark, C.brandSoft)
        else -> Triple("${inr(abs(due))} due", C.danger, C.dangerSoft)
    }
    Text(
        text,
        style = ts(13f, 700, fg),
        maxLines = 1,
        textAlign = TextAlign.End,
        modifier = Modifier.clip(Pill).background(bg).padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

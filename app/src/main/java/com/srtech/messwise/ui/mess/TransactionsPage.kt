package com.srtech.messwise.ui.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.data.Member
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.Roles
import com.srtech.messwise.data.Transaction
import com.srtech.messwise.data.User
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.data.personName
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.Avatar
import com.srtech.messwise.ui.components.AvatarAmber
import com.srtech.messwise.ui.components.AvatarBlue
import com.srtech.messwise.ui.components.AvatarGreen
import com.srtech.messwise.ui.components.AvatarPurple
import com.srtech.messwise.ui.components.AvatarTeal
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.CardTitle
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.components.DateField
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
import com.srtech.messwise.ui.components.PanelShape
import com.srtech.messwise.ui.components.Pill
import com.srtech.messwise.ui.components.PopoverMenu
import com.srtech.messwise.ui.components.ProgressBar
import com.srtech.messwise.ui.components.StatCard
import com.srtech.messwise.ui.components.TxPill
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.dateLabel
import com.srtech.messwise.util.inr
import com.srtech.messwise.util.jsNumber
import com.srtech.messwise.util.localDayKey
import com.srtech.messwise.util.noonIso
import com.srtech.messwise.util.parseIso
import com.srtech.messwise.util.todayKey
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val PAGE_SIZE = 6

private enum class TxFilter(val label: String) { This("This Month"), Last("Last Month"), All("All Time") }

val AVATAR_TONES = listOf(AvatarGreen, AvatarBlue, AvatarPurple, AvatarAmber, AvatarTeal)

private fun monthIndex(value: String?): Int {
    val date = parseIso(value) ?: return -1
    val cal = Calendar.getInstance().apply { time = date }
    return cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
}

private fun dayOf(value: String?): Int =
    parseIso(value)?.let { Calendar.getInstance().apply { time = it }.get(Calendar.DAY_OF_MONTH) } ?: 0

private fun sumBy(transactions: List<Transaction>, cashIn: Boolean, key: Int, upToDay: Int = 31): Double =
    transactions
        .filter { it.isCashIn == cashIn && monthIndex(it.date) == key && dayOf(it.date) <= upToDay }
        .sumOf { it.amount }

private fun changeLabel(current: Double, previous: Double): String {
    if (previous == 0.0) return if (current == 0.0) "No change vs this time last month" else "New this month"
    val pct = ((current - previous) / previous * 100).roundToInt()
    if (pct == 0) return "Same as this time last month"
    return "${abs(pct)}% ${if (pct > 0) "more" else "less"} than this time last month"
}

fun initialsOfName(name: String): String {
    val parts = name.split(Regex("\\s+")).filter { it.isNotEmpty() }
    return ((parts.getOrNull(0)?.firstOrNull()?.toString() ?: "M") + (parts.getOrNull(1)?.firstOrNull()?.toString() ?: "")).uppercase()
}

private class TxDetails(
    val balance: Double?,
    val transactions: List<Transaction>?,
    val members: List<Member>?,
    val error: String,
)

private sealed interface TxDialogState {
    data class Add(val cashIn: Boolean) : TxDialogState
    data class Edit(val transaction: Transaction) : TxDialogState
}

@Composable
fun TransactionsPage(app: AppState, mess: Mess) {
    val user = app.user
    var details by remember { mutableStateOf<TxDetails?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(TxFilter.This) }
    var page by remember { mutableIntStateOf(1) }
    var dialog by remember { mutableStateOf<TxDialogState?>(null) }
    var deleting by remember { mutableStateOf<Transaction?>(null) }
    var notice by remember { mutableStateOf("") }

    val canManage = mess.role == Roles.ADMIN || mess.role == Roles.FUND_MANAGER
    val canDelete = mess.role == Roles.ADMIN

    LaunchedEffect(mess.messId, version) {
        var firstError: Throwable? = null
        suspend fun <T> attempt(block: suspend () -> T): T? = try {
            block()
        } catch (err: Exception) {
            if (firstError == null) firstError = err
            null
        }
        details = coroutineScope {
            val balance = async { attempt { app.api.messBalance(mess.messId) } }
            val transactions = async { attempt { app.api.listTransactions(mess.messId) } }
            val members = async { attempt { app.api.listMembers(mess.messId) } }
            val b = balance.await()
            val t = transactions.await()
            val m = members.await()
            TxDetails(b, t, m, firstError?.messageOr("Some mess data could not be loaded.") ?: "")
        }
    }

    fun reload(message: String) {
        dialog = null
        deleting = null
        notice = message
        version++
    }

    val transactions = details?.transactions
    val members = details?.members.orEmpty()
    val balance = details?.balance

    val now = Calendar.getInstance()
    val thisKey = now.get(Calendar.YEAR) * 12 + now.get(Calendar.MONTH)
    val lastKey = thisKey - 1
    val today = now.get(Calendar.DAY_OF_MONTH)

    val all = transactions.orEmpty()
    val monthIn = sumBy(all, true, thisKey)
    val monthOut = sumBy(all, false, thisKey)
    val lastIn = sumBy(all, true, lastKey, today)
    val lastOut = sumBy(all, false, lastKey, today)
    val monthNet = monthIn - monthOut

    val chronological = all.sortedWith(compareBy<Transaction>({ parseIso(it.date)?.time ?: 0L }, { it.transactionId }))
    val runningBalance = HashMap<Int, Double>()
    var running = 0.0
    chronological.forEach { tx ->
        running += if (tx.isCashIn) tx.amount else -tx.amount
        runningBalance[tx.transactionId] = running
    }

    val filtered = chronological.reversed().filter {
        when (filter) {
            TxFilter.All -> true
            TxFilter.This -> monthIndex(it.date) == thisKey
            TxFilter.Last -> monthIndex(it.date) == lastKey
        }
    }
    val pageCount = maxOf(1, ceil(filtered.size / PAGE_SIZE.toDouble()).toInt())
    val currentPage = minOf(page, pageCount)
    val start = (currentPage - 1) * PAGE_SIZE
    val pageRows = filtered.drop(start).take(PAGE_SIZE)

    val memberById = HashMap<Int, User>()
    members.forEach { memberById[it.user.userId] = it.user }
    val contributions = LinkedHashMap<Int, Double>()
    all.forEach { tx ->
        if (!tx.isCashIn || monthIndex(tx.date) != thisKey) return@forEach
        if (!memberById.containsKey(tx.userId) && tx.user != null) memberById[tx.userId] = tx.user
        contributions[tx.userId] = (contributions[tx.userId] ?: 0.0) + tx.amount
    }
    val contributors = contributions.entries
        .map { (userId, total) -> Triple(userId, total, personName(memberById[userId])) }
        .sortedByDescending { it.second }
    val topContributor = contributors.firstOrNull()?.second ?: 1.0

    fun describe(tx: Transaction): String {
        tx.description?.let { return it }
        if (tx.category != null && tx.category != "Others") return tx.category
        val who = memberById[tx.userId] ?: tx.user ?: return "—"
        return "${if (tx.isCashIn) "From" else "Paid by"} ${personName(who)}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (notice.isNotEmpty()) Alert(notice, success = true)
        details?.error?.takeIf { it.isNotEmpty() }?.let { Alert(it) }

        StatCard(
            Lucide.Wallet, Tone.Green, "Mess Fund Balance", balance?.let { inr(it) } ?: "—",
            footer = if (transactions != null) ({
                TxPill("${if (monthNet >= 0) "+" else "−"}${inr(abs(monthNet))} this month", up = monthNet >= 0, modifier = Modifier.padding(top = 8.dp))
            }) else null,
        )
        StatCard(
            Lucide.ArrowDown, Tone.Green, "Cash In (This Month)", if (transactions != null) inr(monthIn) else "—",
            footer = if (transactions != null) ({ TxPill(changeLabel(monthIn, lastIn), up = true, modifier = Modifier.padding(top = 8.dp)) }) else null,
        )
        StatCard(
            Lucide.ArrowUp, Tone.Red, "Cash Out (This Month)", if (transactions != null) inr(monthOut) else "—",
            footer = if (transactions != null) ({ TxPill(changeLabel(monthOut, lastOut), up = false, modifier = Modifier.padding(top = 8.dp)) }) else null,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MessButton(
                "Add Cash In", { notice = ""; dialog = TxDialogState.Add(true) },
                Modifier.weight(1f), kind = ButtonKind.BrandDark, icon = Lucide.ArrowDown,
                height = 52.dp, horizontalPadding = 8.dp, fontSize = 15f,
            )
            MessButton(
                "Add Cash Out", { notice = ""; dialog = TxDialogState.Add(false) },
                Modifier.weight(1f), kind = ButtonKind.SoftBrand, icon = Lucide.ArrowUp,
                height = 52.dp, horizontalPadding = 8.dp, fontSize = 15f,
            )
        }

        MessCard {
            CardTitle(Lucide.History, "Transaction History", bottom = 12.dp)
            Row(
                Modifier.padding(bottom = 16.dp).clip(Pill).background(C.soft).padding(3.dp),
            ) {
                TxFilter.entries.forEach { option ->
                    val active = option == filter
                    Text(
                        option.label,
                        style = ts(12f, 600, if (active) Color.White else C.secondary),
                        modifier = Modifier
                            .clip(Pill)
                            .background(if (active) C.brandDark else Color.Transparent)
                            .clickable { filter = option; page = 1 }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            when {
                details == null -> Loading("Loading…")
                filtered.isEmpty() -> Text(
                    if (all.isEmpty()) "No transactions yet. Add the first cash in to start the fund." else "No transactions in this period.",
                    style = ts(13f, 400, C.muted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 24.dp),
                )
                else -> {
                    Column(Modifier.horizontalScroll(rememberScrollState())) {
                        Row(Modifier.clip(ControlShape).background(C.soft)) {
                            HeadCell("Date", 112.dp)
                            HeadCell("Type", 112.dp)
                            HeadCell("Description", 176.dp)
                            HeadCell("Amount", 112.dp, TextAlign.End)
                            HeadCell("Balance", 112.dp, TextAlign.End)
                            Box(Modifier.width(48.dp))
                        }
                        pageRows.forEachIndexed { index, tx ->
                            val last = index == pageRows.lastIndex
                            Row(
                                Modifier.drawBehind {
                                    if (!last) drawLine(C.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BodyCell(dateLabel(tx.date), 112.dp)
                                Box(Modifier.width(112.dp).padding(12.dp)) { TypeChip(tx.isCashIn) }
                                BodyCell(describe(tx), 176.dp)
                                BodyCell(
                                    (if (tx.isCashIn) "+" else "−") + inr(tx.amount), 112.dp, TextAlign.End,
                                    color = if (tx.isCashIn) C.brandDark else C.danger, weight = 700,
                                )
                                BodyCell(inr(runningBalance[tx.transactionId] ?: 0.0), 112.dp, TextAlign.End)
                                Box(Modifier.width(48.dp).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    if (canManage) RowMenu(
                                        canDelete,
                                        onEdit = { notice = ""; dialog = TxDialogState.Edit(tx) },
                                        onDelete = { notice = ""; deleting = tx },
                                    )
                                }
                            }
                        }
                    }

                    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Pagination(currentPage, pageCount) { page = it }
                        MutedText(
                            "Showing ${start + 1}–${start + pageRows.size} of ${filtered.size} " +
                                if (filtered.size == 1) "transaction" else "transactions",
                        )
                    }
                }
            }
        }

        MessCard {
            Row(Modifier.padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LIcon(Lucide.Users, 22.dp, C.ink)
                Column {
                    Text("Member Contributions", style = ts(18f, 700, lineHeight = 1.2f))
                    MutedText("This Month's Contributions")
                }
            }
            if (contributors.isEmpty()) {
                Text(
                    "No contributions recorded this month.",
                    style = ts(13f, 400, C.muted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 24.dp),
                )
            } else {
                Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    contributors.take(5).forEachIndexed { index, (_, total, name) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Avatar(initialsOfName(name), AVATAR_TONES[index % AVATAR_TONES.size])
                            Column(Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(name, style = ts(13f, 500), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(inr(total), style = ts(13f, 700))
                                }
                                ProgressBar((total / topContributor).toFloat(), height = 6.dp)
                            }
                        }
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().clip(ControlShape).background(C.brandSoft).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text("Total Contributions", style = ts(12f, 600, C.brandDark))
                Text(inr(monthIn), style = ts(24f, 700, C.brandDark))
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .clip(PanelShape)
                .background(C.brandSoft)
                .border(1.dp, C.tipBorder, PanelShape)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LIcon(Lucide.Lightbulb, 26.dp, Color(0xFFD99A1C))
            Column {
                Text("Quick Info", style = ts(14f, 700, C.brandDark))
                Text(
                    "Keep the mess fund positive for smooth operations. Add contributions regularly!",
                    style = ts(13f, 400, C.secondary, lineHeight = 1.4f),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }

    dialog?.let { state ->
        TransactionDialog(app, mess.messId, state, members, user?.userId, canManage, onClose = { dialog = null }) {
            reload("Transaction saved.")
        }
    }
    deleting?.let { tx ->
        DeleteTransactionDialog(app, mess.messId, tx, describe(tx), onClose = { deleting = null }) {
            reload("Transaction deleted.")
        }
    }
}

@Composable
fun HeadCell(text: String, width: Dp, align: TextAlign = TextAlign.Start) {
    Text(
        text,
        style = ts(12f, 600, C.secondary),
        textAlign = align,
        maxLines = 1,
        modifier = Modifier.width(width).padding(12.dp),
    )
}

@Composable
fun BodyCell(text: String, width: Dp, align: TextAlign = TextAlign.Start, color: Color = C.ink, weight: Int = 400) {
    Text(
        text,
        style = ts(13f, weight, color),
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(12.dp),
    )
}

@Composable
private fun TypeChip(isIn: Boolean) {
    Row(
        Modifier.clip(Pill).background(if (isIn) C.brandSoft else C.dangerSoft).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val color = if (isIn) C.brandDark else C.danger
        LIcon(if (isIn) Lucide.ArrowDown else Lucide.ArrowUp, 14.dp, color)
        Text(if (isIn) "Cash In" else "Cash Out", style = ts(12f, 600, color), maxLines = 1)
    }
}

@Composable
private fun RowMenu(canDelete: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.size(32.dp).clip(CircleShape).clickable { open = true },
            contentAlignment = Alignment.Center,
        ) { LIcon(Lucide.EllipsisVertical, 18.dp, C.secondary) }
        PopoverMenu(open, { open = false }, width = 144.dp, padding = 8.dp) {
            MenuAction(Lucide.Pencil, "Edit") { open = false; onEdit() }
            if (canDelete) MenuAction(Lucide.Trash2, "Delete", danger = true) { open = false; onDelete() }
        }
    }
}

/** .tx-pages: first, last and neighbours of the current page, with gaps. */
@Composable
fun Pagination(current: Int, count: Int, onPage: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PageButton(enabled = current > 1, onClick = { onPage(current - 1) }) { LIcon(Lucide.ChevronLeft, 16.dp, C.ink) }
        val numbers = (1..count).filter { it == 1 || it == count || abs(it - current) <= 1 }
        numbers.forEachIndexed { index, number ->
            if (index > 0 && number - numbers[index - 1] > 1) Text("…", style = ts(13f, 400, C.muted))
            val active = number == current
            PageButton(active = active, onClick = { onPage(number) }) {
                Text(number.toString(), style = ts(13f, 600, if (active) Color.White else C.ink))
            }
        }
        PageButton(enabled = current < count, onClick = { onPage(current + 1) }) { LIcon(Lucide.ChevronRight, 16.dp, C.ink) }
    }
}

@Composable
private fun PageButton(enabled: Boolean = true, active: Boolean = false, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .widthIn(min = 32.dp)
            .heightIn(min = 32.dp)
            .clip(ControlShape)
            .background(if (active) C.brandDark else C.surface)
            .border(1.dp, if (active) C.brandDark else C.line, ControlShape)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun TransactionDialog(
    app: AppState,
    messId: String,
    state: TxDialogState,
    members: List<Member>,
    currentUserId: Int?,
    canChooseMember: Boolean,
    onClose: () -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val editing = state as? TxDialogState.Edit
    val isCashIn = editing?.transaction?.isCashIn ?: (state as TxDialogState.Add).cashIn
    val title = if (editing != null) "Edit transaction" else if (isCashIn) "Add cash in" else "Add cash out"

    var amount by remember(state) { mutableStateOf(editing?.let { jsNumber(it.transaction.amount) } ?: "") }
    var category by remember(state) {
        mutableStateOf(editing?.transaction?.category?.takeIf { it != "Others" } ?: "")
    }
    var description by remember(state) { mutableStateOf(editing?.transaction?.description ?: "") }
    var date by remember(state) { mutableStateOf(editing?.let { localDayKey(it.transaction.date) } ?: todayKey()) }
    var memberId by remember(state) { mutableStateOf(currentUserId) }
    var error by remember(state) { mutableStateOf("") }
    var saving by remember(state) { mutableStateOf(false) }

    fun submit() {
        error = ""
        val value = amount.trim().toDoubleOrNull()
        if (value == null || !value.isFinite() || value <= 0) {
            error = "Enter an amount greater than zero."
            return
        }
        val payload = JSONObject().put("amount", value).put("transaction_date", noonIso(date))
        if (category.isNotBlank()) payload.put("category", category.trim())
        if (editing != null) {
            payload.put("description", description.trim().ifEmpty { null } ?: JSONObject.NULL)
        } else if (description.isNotBlank()) {
            payload.put("description", description.trim())
        }
        if (editing == null && canChooseMember && memberId != null && memberId != currentUserId) {
            payload.put("user_id", memberId)
        }
        saving = true
        scope.launch {
            try {
                when {
                    editing != null -> app.api.updateTransaction(messId, editing.transaction.transactionId, payload)
                    isCashIn -> app.api.cashIn(messId, payload)
                    else -> app.api.cashOut(messId, payload)
                }
                onSaved()
            } catch (err: Exception) {
                error = err.messageOr("Unable to save the transaction.")
                saving = false
            }
        }
    }

    MessDialog(title, onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogLead(
                when {
                    editing != null -> "Update the details of this transaction."
                    isCashIn -> "Record money added to the mess fund."
                    else -> "Record money spent from the mess fund."
                },
            )
            FormLabel("Amount (₹)")
            FormInput(amount, { amount = it }, placeholder = "0.00", keyboardType = KeyboardType.Decimal)

            if (editing == null && canChooseMember && members.isNotEmpty()) {
                FormLabel(if (isCashIn) "Contributed by" else "Paid by")
                FormSelect(
                    memberId,
                    members.map { member ->
                        member.user.userId as Int? to personName(member.user) + if (member.user.userId == currentUserId) " (you)" else ""
                    },
                    { memberId = it },
                )
            }

            FormLabel("Category (optional)")
            FormInput(category, { if (it.length <= 50) category = it }, placeholder = if (isCashIn) "e.g. Contribution" else "e.g. Gas, Electricity")

            FormLabel("Description (optional)")
            FormInput(
                description, { if (it.length <= 500) description = it },
                placeholder = if (isCashIn) "e.g. Contributions from members" else "e.g. Electricity bill",
            )

            FormLabel("Date")
            DateField(date, { date = it }, maxKey = todayKey())

            if (error.isNotEmpty()) Alert(error)

            DialogActions {
                MessButton("Cancel", onClose, kind = ButtonKind.Secondary)
                MessButton(
                    if (saving) "Saving…" else if (editing != null) "Save changes" else if (isCashIn) "Add cash in" else "Add cash out",
                    ::submit,
                    icon = if (editing != null) Lucide.Save else if (isCashIn) Lucide.ArrowDownCircle else Lucide.ArrowUpCircle,
                    enabled = !saving,
                )
            }
        }
    }
}

@Composable
private fun DeleteTransactionDialog(
    app: AppState,
    messId: String,
    transaction: Transaction,
    summary: String,
    onClose: () -> Unit,
    onDeleted: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var error by remember(transaction) { mutableStateOf("") }
    var deleting by remember(transaction) { mutableStateOf(false) }

    MessDialog("Delete transaction", onClose) {
        Text(
            buildAnnotatedString {
                append("Delete ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.ink)) { append(summary) }
                append("? This changes the mess balance and cannot be undone.")
            },
            style = ts(13f, 400, C.secondary, lineHeight = 1.5f),
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (error.isNotEmpty()) Alert(error)
        DialogActions {
            MessButton("Cancel", onClose, kind = ButtonKind.Secondary)
            MessButton(
                if (deleting) "Deleting…" else "Delete",
                {
                    deleting = true
                    error = ""
                    scope.launch {
                        try {
                            app.api.deleteTransaction(messId, transaction.transactionId)
                            onDeleted()
                        } catch (err: Exception) {
                            error = err.messageOr("Unable to delete the transaction.")
                            deleting = false
                        }
                    }
                },
                kind = ButtonKind.Danger,
                icon = Lucide.Trash2,
                enabled = !deleting,
            )
        }
    }
}
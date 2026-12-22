package com.srtech.messwise.ui.mess

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import com.srtech.messwise.ui.components.Chip
import com.srtech.messwise.ui.components.ConfirmDialog
import com.srtech.messwise.ui.components.DateField
import com.srtech.messwise.ui.components.EmptyState
import com.srtech.messwise.ui.components.FilterChips
import com.srtech.messwise.ui.components.ListRow
import com.srtech.messwise.ui.components.LocalScreenHost
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessSelect
import com.srtech.messwise.ui.components.MessSheet
import com.srtech.messwise.ui.components.MessTextField
import com.srtech.messwise.ui.components.ProgressBar
import com.srtech.messwise.ui.components.RowDivider
import com.srtech.messwise.ui.components.ScreenFab
import com.srtech.messwise.ui.components.Segmented
import com.srtech.messwise.ui.components.SheetActions
import com.srtech.messwise.ui.components.StatTile
import com.srtech.messwise.ui.components.TileRow
import com.srtech.messwise.ui.components.ToneIcon
import com.srtech.messwise.ui.components.TxPill
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.dateLabel
import com.srtech.messwise.util.inr
import com.srtech.messwise.util.jsNumber
import com.srtech.messwise.util.localDayKey
import com.srtech.messwise.util.noonIso
import com.srtech.messwise.util.parseIso
import com.srtech.messwise.util.shiftDay
import com.srtech.messwise.util.todayKey
import com.srtech.messwise.ui.icons.Lucide
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PAGE_SIZE = 20

private enum class TxFilter(val label: String) { This("This month"), Last("Last month"), All("All time") }

val AVATAR_TONES = listOf(AvatarGreen, AvatarBlue, AvatarPurple, AvatarAmber, AvatarTeal)

fun initialsOfName(name: String): String {
    val parts = name.split(Regex("\\s+")).filter { it.isNotEmpty() }
    return ((parts.getOrNull(0)?.firstOrNull()?.toString() ?: "M") + (parts.getOrNull(1)?.firstOrNull()?.toString() ?: "")).uppercase()
}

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
    if (previous == 0.0) return if (current == 0.0) "Same as last month" else "New this month"
    val pct = ((current - previous) / previous * 100).roundToInt()
    if (pct == 0) return "Same as last month"
    return "${abs(pct)}% ${if (pct > 0) "more" else "less"} than last month"
}

/** Oldest first, ties broken by id, so running balances are stable. */
private fun chronological(transactions: List<Transaction>): List<Transaction> =
    transactions.sortedWith(compareBy<Transaction>({ parseIso(it.date)?.time ?: 0L }, { it.transactionId }))

/** Newest first. */
fun sortTransactions(transactions: List<Transaction>): List<Transaction> = chronological(transactions).reversed()

/** The line a person would recognise a transaction by. */
fun describeTransaction(tx: Transaction): String {
    tx.description?.let { return it }
    if (tx.category != null && tx.category != "Others") return tx.category
    return if (tx.isCashIn) "Cash in" else "Cash out"
}

/** "21 Dec 2026 · Groceries · Sayan Garai" */
fun transactionMeta(tx: Transaction, members: Map<Int, User>, withDate: Boolean = true): String {
    val who = members[tx.userId] ?: tx.user
    return listOfNotNull(
        if (withDate) dateLabel(tx.date) else null,
        tx.category?.takeIf { it != "Others" && tx.description != null && it != tx.description },
        who?.let(::personName),
    ).joinToString(" · ")
}

/** A transaction list row: direction icon, description, meta line and signed amount. */
@Composable
fun TransactionRow(tx: Transaction, title: String, subtitle: String, balance: Double? = null, onClick: (() -> Unit)? = null) {
    ListRow(
        title,
        subtitle = subtitle,
        titleMaxLines = 2,
        leading = {
            ToneIcon(
                if (tx.isCashIn) Lucide.ArrowDown else Lucide.ArrowUp,
                if (tx.isCashIn) Tone.Green else Tone.Red,
                40.dp, 18.dp, CircleShape,
            )
        },
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    (if (tx.isCashIn) "+" else "−") + inr(tx.amount),
                    style = ts(15f, 700, if (tx.isCashIn) C.brandDark else C.danger),
                    maxLines = 1,
                )
                if (balance != null) Text("Bal ${inr(balance)}", style = ts(12f, 400, C.muted), maxLines = 1)
            }
        },
        onClick = onClick,
    )
}

private fun dayHeading(key: String): String = when (key) {
    todayKey() -> "Today"
    shiftDay(todayKey(), -1) -> "Yesterday"
    else -> dateLabel(key)
}

private class TxDetails(
    val balance: Double?,
    val transactions: List<Transaction>?,
    val members: List<Member>?,
    val error: String,
)

private sealed interface TxSheet {
    data object Add : TxSheet
    data class Edit(val transaction: Transaction) : TxSheet
    data class View(val transaction: Transaction) : TxSheet
}

@Composable
fun TransactionsPage(app: AppState, mess: Mess) {
    val host = LocalScreenHost.current
    val user = app.user
    var details by remember { mutableStateOf<TxDetails?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(TxFilter.This) }
    var shown by remember { mutableIntStateOf(PAGE_SIZE) }
    var sheet by remember { mutableStateOf<TxSheet?>(null) }
    var deleting by remember { mutableStateOf<Transaction?>(null) }

    val canManage = mess.role == Roles.ADMIN || mess.role == Roles.FUND_MANAGER
    val canDelete = mess.role == Roles.ADMIN

    LaunchedEffect(mess.messId, version, host?.refreshTick) {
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
        host?.refreshed()
    }

    fun reload(message: String) {
        sheet = null
        deleting = null
        host?.notify(message)
        version++
    }

    ScreenFab("New transaction", Lucide.Plus, visible = details != null) { sheet = TxSheet.Add }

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

    val ordered = chronological(all)
    val runningBalance = HashMap<Int, Double>()
    var running = 0.0
    ordered.forEach { tx ->
        running += if (tx.isCashIn) tx.amount else -tx.amount
        runningBalance[tx.transactionId] = running
    }

    val filtered = ordered.reversed().filter {
        when (filter) {
            TxFilter.All -> true
            TxFilter.This -> monthIndex(it.date) == thisKey
            TxFilter.Last -> monthIndex(it.date) == lastKey
        }
    }
    val visible = filtered.take(shown)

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

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        details?.error?.takeIf { it.isNotEmpty() }?.let { Alert(it) }

        MessCard {
            Text("Mess fund balance", style = ts(13f, 500, C.secondary))
            Text(
                balance?.let { inr(it) } ?: "—",
                style = ts(30f, 700, lineHeight = 1.2f, letter = -0.02f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (transactions != null) {
                TxPill(
                    "${if (monthNet >= 0) "+" else "−"}${inr(abs(monthNet))} this month",
                    up = monthNet >= 0,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        TileRow {
            StatTile(
                Lucide.ArrowDown, Tone.Green, "Cash in this month", if (transactions != null) inr(monthIn) else "—",
                Modifier.weight(1f),
                hint = if (transactions != null) changeLabel(monthIn, lastIn) else null,
            )
            StatTile(
                Lucide.ArrowUp, Tone.Red, "Cash out this month", if (transactions != null) inr(monthOut) else "—",
                Modifier.weight(1f),
                hint = if (transactions != null) changeLabel(monthOut, lastOut) else null,
            )
        }

        FilterChips(TxFilter.entries.map { it to it.label }, filter, { filter = it; shown = PAGE_SIZE })

        when {
            details == null -> MessCard { Loading("Loading transactions…") }
            filtered.isEmpty() -> MessCard(padding = PaddingValues(0.dp)) {
                EmptyState(
                    Lucide.Receipt,
                    if (all.isEmpty()) "No transactions yet" else "Nothing in this period",
                    if (all.isEmpty()) "Add the first cash in to start the mess fund." else "Try another period, or add a new transaction.",
                ) {
                    MessButton("New transaction", { sheet = TxSheet.Add }, kind = ButtonKind.SoftBrand, icon = Lucide.Plus)
                }
            }
            else -> {
                visible.groupBy { localDayKey(it.date) ?: "" }.forEach { (day, rows) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (day.isEmpty()) "Undated" else dayHeading(day),
                            style = ts(13f, 600, C.secondary),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        MessCard(padding = PaddingValues(0.dp)) {
                            rows.forEachIndexed { index, tx ->
                                if (index > 0) RowDivider(70.dp)
                                TransactionRow(
                                    tx,
                                    describeTransaction(tx),
                                    transactionMeta(tx, memberById, withDate = false).ifEmpty { if (tx.isCashIn) "Cash in" else "Cash out" },
                                    runningBalance[tx.transactionId],
                                ) { sheet = TxSheet.View(tx) }
                            }
                        }
                    }
                }
                Text(
                    "Showing ${visible.size} of ${filtered.size} ${if (filtered.size == 1) "transaction" else "transactions"}",
                    style = ts(13f, 400, C.muted),
                    modifier = Modifier.padding(start = 4.dp),
                )
                if (visible.size < filtered.size) {
                    MessButton("Show more", { shown += PAGE_SIZE }, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary, icon = Lucide.ChevronDown)
                }
            }
        }

        if (details != null) {
            MessCard {
                CardTitle(Lucide.Users, "Member contributions", subtitle = "Cash in this month")
                if (contributors.isEmpty()) {
                    Text("No contributions recorded this month.", style = ts(14f, 400, C.muted))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        contributors.take(5).forEachIndexed { index, (_, total, name) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Avatar(initialsOfName(name), AVATAR_TONES[index % AVATAR_TONES.size], 36.dp, 13f)
                                Column(Modifier.weight(1f)) {
                                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(name, style = ts(14f, 500), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text(inr(total), style = ts(14f, 700))
                                    }
                                    ProgressBar((total / topContributor).toFloat(), height = 6.dp)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Total contributions", style = ts(14f, 500, C.secondary), modifier = Modifier.weight(1f))
                        Text(inr(monthIn), style = ts(16f, 700, C.brandDark))
                    }
                }
            }
        }
    }

    when (val current = sheet) {
        is TxSheet.View -> TransactionDetailsSheet(
            current.transaction,
            describeTransaction(current.transaction),
            memberById[current.transaction.userId] ?: current.transaction.user,
            runningBalance[current.transaction.transactionId],
            canEdit = canManage,
            canDelete = canDelete,
            onEdit = { sheet = TxSheet.Edit(current.transaction) },
            onDelete = { sheet = null; deleting = current.transaction },
            onClose = { sheet = null },
        )
        is TxSheet.Add, is TxSheet.Edit -> TransactionFormSheet(
            app, mess.messId, (current as? TxSheet.Edit)?.transaction, members, user?.userId, canManage,
            onClose = { sheet = null },
        ) { reload(if (current is TxSheet.Edit) "Transaction updated." else "Transaction added.") }
        null -> Unit
    }
    deleting?.let { tx ->
        DeleteTransactionDialog(app, mess.messId, tx, describeTransaction(tx), onClose = { deleting = null }) {
            reload("Transaction deleted.")
        }
    }
}

@Composable
private fun TransactionDetailsSheet(
    tx: Transaction,
    title: String,
    person: User?,
    balance: Double?,
    canEdit: Boolean,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    MessSheet(title, onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                (if (tx.isCashIn) "+" else "−") + inr(tx.amount),
                style = ts(30f, 700, if (tx.isCashIn) C.brandDark else C.danger, lineHeight = 1.2f),
                modifier = Modifier.weight(1f),
            )
            if (tx.isCashIn) Chip("Cash in", C.brandDark, C.brandSoft, Lucide.ArrowDown)
            else Chip("Cash out", C.danger, C.dangerSoft, Lucide.ArrowUp)
        }
        Column(Modifier.padding(top = 16.dp)) {
            Fact("Date", dateLabel(tx.date))
            Fact(if (tx.isCashIn) "Contributed by" else "Paid by", person?.let(::personName) ?: "—")
            Fact("Category", tx.category ?: "—")
            tx.description?.let { Fact("Description", it) }
            if (balance != null) Fact("Balance after", inr(balance))
        }
        if (canEdit || canDelete) {
            SheetActions {
                if (canDelete) MessButton("Delete", onDelete, Modifier.weight(1f), kind = ButtonKind.Secondary, icon = Lucide.Trash2)
                if (canEdit) MessButton("Edit", onEdit, Modifier.weight(1f), kind = ButtonKind.BrandDark, icon = Lucide.Pencil)
            }
        } else {
            Text(
                "Only admins and fund managers can change transactions.",
                style = ts(13f, 400, C.muted),
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

/** A label and value line in a details sheet. */
@Composable
fun Fact(label: String, value: String, valueColor: Color = C.ink) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(label, style = ts(14f, 400, C.secondary), modifier = Modifier.weight(0.42f))
        Text(value, style = ts(14f, 600, valueColor), modifier = Modifier.weight(0.58f), textAlign = TextAlign.End)
    }
}

@Composable
private fun TransactionFormSheet(
    app: AppState,
    messId: String,
    editing: Transaction?,
    members: List<Member>,
    currentUserId: Int?,
    canChooseMember: Boolean,
    onClose: () -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var isCashIn by remember { mutableStateOf(editing?.isCashIn ?: true) }
    var amount by remember { mutableStateOf(editing?.let { jsNumber(it.amount) } ?: "") }
    var category by remember { mutableStateOf(editing?.category?.takeIf { it != "Others" } ?: "") }
    var description by remember { mutableStateOf(editing?.description ?: "") }
    var date by remember { mutableStateOf(editing?.let { localDayKey(it.date) } ?: todayKey()) }
    var memberId by remember { mutableStateOf(currentUserId) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun submit() {
        error = ""
        val value = amount.trim().toDoubleOrNull()
        if (value == null || !value.isFinite() || value <= 0) {
            amountError = "Enter an amount greater than zero."
            return
        }
        amountError = null
        focus.clearFocus()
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
                    editing != null -> app.api.updateTransaction(messId, editing.transactionId, payload)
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

    MessSheet(
        if (editing != null) "Edit transaction" else "New transaction",
        onClose,
        subtitle = when {
            editing != null -> "Update the details of this ${if (isCashIn) "cash in" else "cash out"}."
            isCashIn -> "Record money added to the mess fund."
            else -> "Record money spent from the mess fund."
        },
        dismissible = !saving,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (editing == null) {
                Segmented(listOf(true to "Cash in", false to "Cash out"), isCashIn, { isCashIn = it })
            }
            MessTextField(
                amount,
                { value -> if (value.length <= 12 && value.all { it.isDigit() || it == '.' }) amount = value; amountError = null },
                "Amount",
                placeholder = "0.00",
                prefix = "₹ ",
                keyboardType = KeyboardType.Decimal,
                error = amountError,
            )
            if (editing == null && canChooseMember && members.isNotEmpty()) {
                MessSelect(
                    if (isCashIn) "Contributed by" else "Paid by",
                    memberId,
                    members.map { member ->
                        member.user.userId as Int? to personName(member.user) + if (member.user.userId == currentUserId) " (you)" else ""
                    },
                    { memberId = it },
                    leadingIcon = Lucide.User,
                )
            }
            MessTextField(
                category, { if (it.length <= 50) category = it }, "Category (optional)",
                placeholder = if (isCashIn) "e.g. Contribution" else "e.g. Groceries, Gas",
                capitalization = KeyboardCapitalization.Sentences,
            )
            MessTextField(
                description, { if (it.length <= 500) description = it }, "Description (optional)",
                placeholder = if (isCashIn) "e.g. December contribution" else "e.g. Electricity bill",
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
                onImeAction = { focus.clearFocus() },
            )
            DateField("Date", date, { date = it }, maxKey = todayKey())
            if (error.isNotEmpty()) Alert(error)
        }
        SheetActions {
            MessButton("Cancel", onClose, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = !saving)
            MessButton(
                when {
                    saving -> "Saving…"
                    editing != null -> "Save"
                    isCashIn -> "Add cash in"
                    else -> "Add cash out"
                },
                ::submit,
                Modifier.weight(1f),
                kind = ButtonKind.BrandDark,
                loading = saving,
                horizontalPadding = 12.dp,
            )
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

    ConfirmDialog(
        "Delete transaction?",
        buildAnnotatedString {
            append("Delete ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = C.ink)) { append("$summary (${inr(transaction.amount)})") }
            append("? This changes the mess balance and can't be undone.")
        },
        "Delete",
        onConfirm = {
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
        onDismiss = onClose,
        busy = deleting,
        error = error,
    )
}

package com.srtech.messwise.ui.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.Section
import com.srtech.messwise.data.MealRate
import com.srtech.messwise.data.MealRecord
import com.srtech.messwise.data.Member
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.Roles
import com.srtech.messwise.data.Transaction
import com.srtech.messwise.data.User
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.CardTitle
import com.srtech.messwise.ui.components.Chip
import com.srtech.messwise.ui.components.EmptyState
import com.srtech.messwise.ui.components.LocalScreenHost
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.ProgressBar
import com.srtech.messwise.ui.components.RowDivider
import com.srtech.messwise.ui.components.SectionHeader
import com.srtech.messwise.ui.components.StatTile
import com.srtech.messwise.ui.components.TileRow
import com.srtech.messwise.ui.home.greeting
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.fixed
import com.srtech.messwise.util.inr
import com.srtech.messwise.util.monthKeyOf
import com.srtech.messwise.util.parseIso
import com.srtech.messwise.util.thisMonthKey
import com.srtech.messwise.util.todayKey
import com.srtech.messwise.util.todayLongLabel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Calendar

private class OverviewData(
    val balance: Double?,
    val transactions: List<Transaction>?,
    val members: List<Member>?,
    val records: List<MealRecord>?,
    val mealTotal: Int?,
    val mealRate: MealRate?,
    val due: Double?,
    val error: String,
)

private fun mealWord(count: Int?) = if (count == 1) "meal" else "meals"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewPage(app: AppState, mess: Mess, onOpen: (Section) -> Unit) {
    val host = LocalScreenHost.current
    var data by remember { mutableStateOf<OverviewData?>(null) }
    val user = app.user

    LaunchedEffect(mess.messId, host?.refreshTick) {
        val month = thisMonthKey()
        var firstError: Throwable? = null
        suspend fun <T> attempt(block: suspend () -> T): T? = try {
            block()
        } catch (err: Exception) {
            if (firstError == null) firstError = err
            null
        }
        data = coroutineScope {
            val balance = async { attempt { app.api.messBalance(mess.messId) } }
            val transactions = async { attempt { app.api.listTransactions(mess.messId) } }
            val members = async { attempt { app.api.listMembers(mess.messId) } }
            val records = async { attempt { app.api.listMeals(mess.messId) } }
            val mealTotal = async { attempt { app.api.mealTotal(mess.messId, month) } }
            val mealRate = async { attempt { app.api.mealRate(mess.messId, month) } }
            val due = async { attempt { app.api.due(mess.messId, month = month) } }
            OverviewData(
                balance.await(), transactions.await(), members.await(), records.await(),
                mealTotal.await(), mealRate.await(), due.await(),
                firstError?.messageOr("Some mess data could not be loaded.") ?: "",
            )
        }
        host?.refreshed()
    }

    val now = Calendar.getInstance()
    val dayOfMonth = now.get(Calendar.DAY_OF_MONTH)
    val today = todayKey()
    val monthKey = today.take(7)

    val canManageMeals = mess.role == Roles.ADMIN || mess.role == Roles.MEAL_MANAGER
    val records = data?.records
    val members = data?.members
    val todayRecords = records?.filter { it.dayKey == today }
    val todayMeals = todayRecords?.sumOf { it.mealCount }
    val trackedToday = todayRecords?.map { it.userId }?.toSet()?.size ?: 0
    val myTodayMeals = todayRecords?.filter { it.userId == user?.userId }?.sumOf { it.mealCount }
    val myMonthMeals = records?.filter { it.userId == user?.userId && it.monthKey == monthKey }?.sumOf { it.mealCount }
    val monthMeals = data?.mealTotal

    val totalDue = data?.due
    val owed = totalDue?.let { maxOf(-it, 0.0) }
    val dueHint = when {
        totalDue == null -> null
        totalDue > 0 -> "Credit ${inr(totalDue)}"
        totalDue == 0.0 -> "All settled"
        else -> "Meals cost more than you paid"
    }
    val transactions = data?.transactions
    val thisMonth = transactions?.filter { parseIso(it.date)?.let(::monthKeyOf) == monthKey }
    val monthIn = thisMonth?.filter { it.isCashIn }?.sumOf { it.amount }
    val monthOut = thisMonth?.filter { !it.isCashIn }?.sumOf { it.amount }
    val mealRate = data?.mealRate

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("${greeting()}, ${user?.firstName ?: "there"}", style = ts(22f, 700, lineHeight = 1.2f, letter = -0.02f))
            FlowRow(
                Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Chip(Roles.label(mess.role), C.brandDark, C.brandSoft, icon = if (mess.role == Roles.ADMIN) Lucide.Crown else Lucide.ShieldCheck)
                mess.messCode?.let { Chip("Code $it", icon = Lucide.ClipboardList) }
                members?.let { Chip("${it.size} ${if (it.size == 1) "member" else "members"}", icon = Lucide.Users) }
            }
        }

        if (data == null) {
            MessCard { Loading("Loading your mess…") }
            return@Column
        }
        data?.error?.takeIf { it.isNotEmpty() }?.let { Alert(it) }

        BalanceCard(data?.balance, monthIn, monthOut) { onOpen(Section.Transactions) }

        TileRow {
            StatTile(
                Lucide.Utensils, Tone.Green, "Meals this month", monthMeals?.toString() ?: "—",
                Modifier.weight(1f),
                hint = monthMeals?.let { "Avg ${fixed(it.toDouble() / dayOfMonth, 1)} a day" },
                onClick = { onOpen(Section.Meals) },
            )
            StatTile(
                Lucide.IndianRupee, Tone.Purple, "Meal rate", mealRate?.let { inr(it.mealRate) } ?: "—",
                Modifier.weight(1f),
                hint = mealRate?.let { "${inr(it.totalCashOut)} spent" },
                onClick = { onOpen(Section.Summary) },
            )
        }
        TileRow {
            StatTile(
                Lucide.Wallet, if (owed == 0.0) Tone.Green else Tone.Red, "Your due this month", owed?.let { inr(it) } ?: "—",
                Modifier.weight(1f),
                valueColor = if (owed != null && owed > 0) C.red else C.ink,
                hint = dueHint,
            )
            StatTile(
                Lucide.Coins, Tone.Blue, "Your meals this month", myMonthMeals?.toString() ?: "—",
                Modifier.weight(1f),
                hint = "So far in ${now.getDisplayName(Calendar.MONTH, Calendar.LONG, java.util.Locale.ENGLISH)}",
            )
        }

        MessCard {
            CardTitle(Lucide.Sun, "Today's meals", subtitle = todayLongLabel())
            if (records == null) {
                Text("Meal records are unavailable right now.", style = ts(14f, 400, C.muted))
            } else if (canManageMeals) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text((todayMeals ?: 0).toString(), style = ts(30f, 700, lineHeight = 1.1f))
                    Text("${mealWord(todayMeals)} tracked", style = ts(14f, 400, C.secondary), modifier = Modifier.padding(bottom = 4.dp))
                }
                val total = members?.size ?: 0
                if (total > 0) {
                    ProgressBar(trackedToday.toFloat() / total, modifier = Modifier.padding(top = 12.dp))
                    Text(
                        "$trackedToday of $total members recorded today",
                        style = ts(13f, 400, C.secondary),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text((myTodayMeals ?: 0).toString(), style = ts(30f, 700, lineHeight = 1.1f))
                    Text("${mealWord(myTodayMeals)} for you today", style = ts(14f, 400, C.secondary), modifier = Modifier.padding(bottom = 4.dp))
                }
                if ((myTodayMeals ?: 0) == 0) {
                    Text("Your meal manager hasn't recorded today's meals yet.", style = ts(13f, 400, C.muted), modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        RecentTransactions(transactions, members) { onOpen(Section.Transactions) }
    }
}

/** The mess fund balance with this month's money in and out. */
@Composable
private fun BalanceCard(balance: Double?, monthIn: Double?, monthOut: Double?, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(C.fill, C.fillAccent)))
            .clickable(onClick = onClick)
            .semantics { role = Role.Button }
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LIcon(Lucide.Wallet, 18.dp, Color.White.copy(alpha = 0.85f))
            Text("Mess balance", style = ts(14f, 500, Color.White.copy(alpha = 0.85f)), modifier = Modifier.weight(1f))
            LIcon(Lucide.ChevronRight, 18.dp, Color.White.copy(alpha = 0.85f))
        }
        Text(
            balance?.let { inr(it) } ?: "—",
            style = ts(32f, 700, Color.White, lineHeight = 1.2f, letter = -0.02f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowBlock(Lucide.ArrowDown, "Cash in", monthIn, Modifier.weight(1f))
            FlowBlock(Lucide.ArrowUp, "Cash out", monthOut, Modifier.weight(1f))
        }
    }
}

@Composable
private fun FlowBlock(icon: Lucide, label: String, value: Double?, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            LIcon(icon, 14.dp, Color.White.copy(alpha = 0.85f))
            Text("$label · this month", style = ts(12f, 500, Color.White.copy(alpha = 0.85f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            value?.let { inr(it) } ?: "—",
            style = ts(16f, 700, Color.White),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun RecentTransactions(transactions: List<Transaction>?, members: List<Member>?, onSeeAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionHeader("Recent transactions", action = "See all", onAction = onSeeAll)
        MessCard(padding = PaddingValues(0.dp)) {
            when {
                transactions == null -> Text(
                    "Transactions are unavailable right now.",
                    style = ts(14f, 400, C.muted),
                    modifier = Modifier.padding(16.dp),
                )
                transactions.isEmpty() -> EmptyState(Lucide.Receipt, "No transactions yet", "Cash in and cash out entries will appear here.")
                else -> {
                    val byId = HashMap<Int, User>()
                    members.orEmpty().forEach { byId[it.user.userId] = it.user }
                    sortTransactions(transactions).take(5).forEachIndexed { index, tx ->
                        if (index > 0) RowDivider(70.dp)
                        TransactionRow(tx, describeTransaction(tx), transactionMeta(tx, byId), onClick = onSeeAll)
                    }
                }
            }
        }
    }
}

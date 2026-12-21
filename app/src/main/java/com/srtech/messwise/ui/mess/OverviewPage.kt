package com.srtech.messwise.ui.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.data.MealRate
import com.srtech.messwise.data.MealRecord
import com.srtech.messwise.data.Member
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.Roles
import com.srtech.messwise.data.Transaction
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.CardTitle
import com.srtech.messwise.ui.components.Chip
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MutedText
import com.srtech.messwise.ui.components.ProgressBar
import com.srtech.messwise.ui.components.StatCard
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

@Composable
fun OverviewPage(app: AppState, mess: Mess) {
    var data by remember { mutableStateOf<OverviewData?>(null) }
    val user = app.user

    LaunchedEffect(mess.messId) {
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
                mealTotal.await(), mealRate.await(), due.await(), "",
            )
        }.let { result ->
            firstError?.let { OverviewData(result.balance, result.transactions, result.members, result.records, result.mealTotal, result.mealRate, result.due, it.messageOr("Some mess data could not be loaded.")) } ?: result
        }
    }

    val now = Calendar.getInstance()
    val dayOfMonth = now.get(Calendar.DAY_OF_MONTH)
    val daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = todayKey()
    val monthKey = today.take(7)

    val canManageMeals = mess.role == Roles.ADMIN || mess.role == Roles.MEAL_MANAGER
    val records = data?.records
    val todayRecords = records?.filter { it.dayKey == today }
    val todayMeals = todayRecords?.sumOf { it.mealCount }
    val trackedToday = todayRecords?.map { it.userId }?.toSet()?.size ?: 0
    val myMonthMeals = records?.filter { it.userId == user?.userId && it.monthKey == monthKey }?.sumOf { it.mealCount }
    val monthMeals = data?.mealTotal

    val totalDue = data?.due
    val owed = totalDue?.let { maxOf(-it, 0.0) }
    val dueHint = when {
        totalDue == null -> ""
        totalDue > 0 -> "Credit ${inr(totalDue)}"
        totalDue == 0.0 -> "All settled"
        else -> "Meals cost more than your cash in"
    }
    val monthCashIn = data?.transactions
        ?.filter { it.isCashIn && parseIso(it.date)?.let(::monthKeyOf) == monthKey }
        ?.sumOf { it.amount }
    val balance = data?.balance
    val mealRate = data?.mealRate

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        data?.error?.takeIf { it.isNotEmpty() }?.let { Alert(it) }

        StatCard(
            Lucide.Utensils, Tone.Green, "This Month Meal Count",
            monthMeals?.toString() ?: "—",
            hint = if (monthMeals != null) "All members, this month" else null,
        )
        StatCard(
            Lucide.Coins, Tone.Blue, "Total Cash In",
            monthCashIn?.let { inr(it) } ?: "—",
            hint = if (balance == null) "This month" else "This month · Balance ${inr(balance)}",
        )
        StatCard(
            Lucide.Wallet, if (owed == 0.0) Tone.Green else Tone.Red, "Pending Due (This Month)",
            owed?.let { inr(it) } ?: "—",
            valueColor = if (owed == 0.0) C.ink else C.red,
            hint = dueHint.ifEmpty { null },
        )
        StatCard(
            Lucide.IndianRupee, Tone.Purple, "Meal Rate",
            mealRate?.let { "${inr(it.mealRate)} / meal" } ?: "—",
            valueColor = C.purple,
            hint = mealRate?.let { "${inr(it.totalCashOut)} spent this month" },
        )

        MessCard {
            CardTitle(Lucide.CookingPot, "Next Meal")
            Text("No menu planned yet", style = ts(20f, 700), modifier = Modifier.padding(bottom = 4.dp))
            MutedText("Menu planning is coming soon.")
        }

        MessCard {
            CardTitle(Lucide.ChartNoAxesColumnIncreasing, "Meal Status (Today)")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusTile(
                    tracked = (todayMeals ?: 0) > 0,
                    icon = if ((todayMeals ?: 0) > 0) Lucide.CircleCheck else Lucide.Clock,
                    value = todayMeals?.toString() ?: "—",
                    label = if (canManageMeals) "${mealWord(todayMeals)} tracked today" else "your ${mealWord(todayMeals)} today",
                )
                StatusTile(
                    tracked = canManageMeals && trackedToday > 0,
                    icon = Lucide.Users,
                    value = if (canManageMeals) {
                        if (records != null && data?.members != null) "$trackedToday / ${data?.members?.size}" else "—"
                    } else {
                        myMonthMeals?.toString() ?: "—"
                    },
                    label = if (canManageMeals) "members tracked" else "your ${mealWord(myMonthMeals)} this month",
                )
            }
        }

        MessCard {
            CardTitle(Lucide.ClipboardList, "Today's Menu") { Chip(todayLongLabel()) }
            listOf(
                Triple("Breakfast", Lucide.Sunrise, Tone.Amber.fg to Tone.Amber.bg),
                Triple("Lunch", Lucide.Sun, Color(0xFFC98A00) to Color(0xFFFFF9DB)),
                Triple("Dinner", Lucide.Moon, Tone.Purple.fg to Tone.Purple.bg),
            ).forEach { (name, icon, colors) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .drawBehind { drawLine(C.line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(colors.second), contentAlignment = Alignment.Center) {
                        LIcon(icon, 18.dp, colors.first)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(name, style = ts(14f, 700))
                        MutedText("Not set")
                    }
                    LIcon(Lucide.CircleCheck, 20.dp, C.line)
                }
            }
        }

        MessCard {
            CardTitle(Lucide.CalendarDays, "This Month Overview")
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Month progress", style = ts(13f, 400, C.muted))
                Text("$dayOfMonth / $daysInMonth days", style = ts(13f, 700))
            }
            ProgressBar(dayOfMonth.toFloat() / daysInMonth)
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OverviewTile(Tone.Green, Lucide.Utensils, "Meals", monthMeals?.toString() ?: "—")
                OverviewTile(Tone.Blue, Lucide.CalendarDays, "Days", "$dayOfMonth / $daysInMonth")
                OverviewTile(Tone.Purple, Lucide.TrendingUp, "Avg / Day", monthMeals?.let { fixed(it.toDouble() / dayOfMonth, 1) } ?: "—")
            }
        }
    }
}

@Composable
private fun StatusTile(tracked: Boolean, icon: Lucide, value: String, label: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .background(if (tracked) C.brandSoft else C.soft)
            .padding(horizontal = 8.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LIcon(icon, 22.dp, if (tracked) C.brand else C.muted)
        Text(value, style = ts(28f, 700, C.ink, lineHeight = 1.1f), modifier = Modifier.padding(top = 4.dp))
        Text(label, style = ts(12f, 400, if (tracked) C.brand else C.muted), textAlign = TextAlign.Center)
    }
}

@Composable
private fun OverviewTile(tone: Tone, icon: Lucide, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().clip(ControlShape).background(tone.bg).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LIcon(icon, 20.dp, tone.fg)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = ts(12f, 400, C.secondary))
            Text(value, style = ts(20f, 700))
        }
    }
}
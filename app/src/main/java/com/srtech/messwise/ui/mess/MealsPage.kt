package com.srtech.messwise.ui.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.Route
import com.srtech.messwise.Section
import com.srtech.messwise.data.MealRate
import com.srtech.messwise.data.MealRecord
import com.srtech.messwise.data.Member
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.Roles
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
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessDialog
import com.srtech.messwise.ui.components.MutedText
import com.srtech.messwise.ui.components.Pill
import com.srtech.messwise.ui.components.StatCard
import com.srtech.messwise.ui.components.TxPill
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.dateOfKey
import com.srtech.messwise.util.daysInMonth
import com.srtech.messwise.util.fixed
import com.srtech.messwise.util.inr
import com.srtech.messwise.util.monthShortLabel
import com.srtech.messwise.util.shiftDay
import com.srtech.messwise.util.shiftMonth
import com.srtech.messwise.util.thisMonthKey
import com.srtech.messwise.util.todayKey
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

private const val VISIBLE_ROWS = 7
private const val MAX_BULK_DAYS = 31
private val MEAL_AVATARS = listOf(AvatarGreen, AvatarPurple, AvatarBlue, AvatarAmber, AvatarTeal)

private class MealDetails(val records: List<MealRecord>?, val members: List<Member>?, val error: String)
private class MonthData(val key: String, val total: Int?, val rate: MealRate?, val error: String)
private data class MealRow(val userId: Int, val name: String, val former: Boolean, val total: Int, val rank: Int = 0)

private sealed interface MealDialogState {
    data class Single(val userId: Int? = null, val date: String? = null) : MealDialogState
    data object Bulk : MealDialogState
}

private fun sumMonth(records: List<MealRecord>, key: String, upToDay: Int = 31): Int =
    records.filter { it.monthKey == key && (it.recordDate.substring(8, 10).toIntOrNull() ?: 0) <= upToDay }.sumOf { it.mealCount }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealsPage(app: AppState, mess: Mess) {
    val user = app.user
    val currentMonth = thisMonthKey()
    var details by remember { mutableStateOf<MealDetails?>(null) }
    var monthly by remember { mutableStateOf<MonthData?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var month by remember { mutableStateOf(currentMonth) }
    var calendar by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var showAll by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<MealDialogState?>(null) }
    var notice by remember { mutableStateOf("") }

    val canManage = mess.role == Roles.ADMIN || mess.role == Roles.MEAL_MANAGER

    LaunchedEffect(mess.messId, version) {
        details = coroutineScope {
            val records = async { runCatching { app.api.listMeals(mess.messId) } }
            val members = async { runCatching { app.api.listMembers(mess.messId) } }
            val r = records.await()
            val m = members.await()
            val failed = r.exceptionOrNull() ?: m.exceptionOrNull()
            MealDetails(r.getOrNull(), m.getOrNull(), failed?.messageOr("Some meal data could not be loaded.") ?: "")
        }
    }

    LaunchedEffect(mess.messId, month, version) {
        val key = "${mess.messId}:$month"
        monthly = coroutineScope {
            val total = async { runCatching { app.api.mealTotal(mess.messId, month) } }
            val rate = async { runCatching { app.api.mealRate(mess.messId, month) } }
            val t = total.await()
            val r = rate.await()
            val failed = t.exceptionOrNull() ?: r.exceptionOrNull()
            MonthData(key, t.getOrNull(), r.getOrNull(), failed?.messageOr("Unable to load the meal rate.") ?: "")
        }
    }

    fun reload(message: String) {
        dialog = null
        notice = message
        version++
    }

    val ready = details != null
    val records = details?.records.orEmpty()
    val members = details?.members.orEmpty()
    val loaded = ready && details?.records != null
    val isCurrent = month == currentMonth
    val monthReady = monthly?.key == "${mess.messId}:$month"
    val monthTotal = if (monthReady) monthly?.total else null
    val monthRate = if (monthReady) monthly?.rate else null

    val monthList = (0 until 12).map { shiftMonth(currentMonth, -it) }.toMutableSet()
    records.forEach { monthList.add(it.monthKey) }
    val monthOptions = monthList.sorted().reversed()

    val monthRecords = records.filter { it.monthKey == month }
    val totals = HashMap<Int, Int>()
    monthRecords.forEach { totals[it.userId] = (totals[it.userId] ?: 0) + it.mealCount }

    val visible = mutableListOf<Pair<User, Boolean>>()
    if (canManage) members.forEach { visible.add(it.user to false) }
    else members.filter { it.user.userId == user?.userId }.forEach { visible.add(it.user to false) }
    if (canManage) {
        val listed = members.map { it.user.userId }.toMutableSet()
        monthRecords.forEach { record ->
            if (listed.add(record.userId)) visible.add((record.user ?: User(record.userId, null, null, null)) to true)
        }
    }
    val rows = visible
        .map { (person, former) -> MealRow(person.userId, personName(person), former, totals[person.userId] ?: 0) }
        .sortedWith(compareByDescending<MealRow> { it.total }.thenBy { it.name })
        .mapIndexed { index, row -> row.copy(rank = index + 1) }

    val sumVisible = monthRecords.sumOf { it.mealCount }
    val messTotal: Int? = if (canManage) sumVisible else monthTotal
    val activeCount = rows.count { it.total > 0 && !it.former }
    val mealDays = monthRecords.filter { it.mealCount > 0 }.map { it.dayKey }.toSet().size
    val monthDays = daysInMonth(month)

    val lastTotal = if (canManage) {
        sumMonth(records, shiftMonth(month, -1), if (isCurrent) Calendar.getInstance().get(Calendar.DAY_OF_MONTH) else 31)
    } else 0
    var totalHint = ""
    var totalHintUp: Boolean? = null
    if (canManage && loaded) {
        if (lastTotal == 0) {
            totalHint = if (sumVisible == 0) "No meals yet" else "New this month"
            totalHintUp = true
        } else {
            val pct = (sumVisible - lastTotal).toDouble() / lastTotal * 100
            totalHint = "${if (pct >= 0) "+" else "−"}${fixed(abs(pct), 1)}% vs ${if (isCurrent) "this time " else ""}last month"
            totalHintUp = pct >= 0
        }
    }

    val maxTotal = maxOf(1, rows.maxOfOrNull { it.total } ?: 0)
    val shownRows = if (showAll) rows else rows.take(VISIBLE_ROWS)
    val highest = rows.firstOrNull()?.takeIf { it.total > 0 }
    val lowest = rows.lastOrNull()
    val variance = if (highest != null && lowest != null) highest.total - lowest.total else 0

    fun share(row: MealRow): Int? = messTotal?.let { if (it > 0) (row.total.toDouble() / it * 100).roundToInt() else 0 }

    val periodLabel = if (isCurrent) "This Month" else monthShortLabel(month)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (notice.isNotEmpty()) Alert(notice, success = true)
        val error = details?.error?.takeIf { it.isNotEmpty() } ?: monthly?.takeIf { monthReady }?.error?.takeIf { it.isNotEmpty() }
        if (error != null) Alert(error)

        StatCard(
            Lucide.UtensilsCrossed, Tone.Green, "Total Meals ($periodLabel)", messTotal?.toString() ?: "—",
            footer = if (totalHint.isNotEmpty()) ({ TxPill(totalHint, up = totalHintUp, modifier = Modifier.padding(top = 8.dp)) }) else null,
        )
        StatCard(
            Lucide.Users, Tone.Blue, "Active Members",
            if (canManage) (if (loaded) activeCount.toString() else "—") else members.size.takeIf { it > 0 }?.toString() ?: "—",
            footer = { TxPill(if (canManage) "of ${members.size} total" else "in this mess", modifier = Modifier.padding(top = 8.dp)) },
        )
        StatCard(
            Lucide.IndianRupee, Tone.Purple, "Meal Rate ($periodLabel)",
            monthRate?.let { "${inr(it.mealRate)} / meal" } ?: "—",
            footer = monthRate?.let { { TxPill("${inr(it.totalCashOut)} spent", modifier = Modifier.padding(top = 8.dp)) } },
        )
        StatCard(
            Lucide.CalendarDays, Tone.Amber, "Meal Days", if (loaded) "$mealDays / $monthDays" else "—",
            footer = if (!canManage) ({ TxPill("Your days", modifier = Modifier.padding(top = 8.dp)) }) else null,
        )

        MessCard {
            CardTitle(Lucide.ChartNoAxesColumn, "Member Meal Distribution", bottom = 12.dp)
            FormSelect(
                month,
                monthOptions.map { it to monthShortLabel(it) },
                { month = it },
                leadingIcon = Lucide.CalendarDays,
                background = C.surface,
                fontWeight = 600,
                fontSize = 14f,
                modifier = Modifier.padding(bottom = 16.dp).widthIn(min = 144.dp, max = 200.dp),
            )

            when {
                !ready -> Loading("Loading…")
                rows.isEmpty() -> Text(
                    "No members to show yet.",
                    style = ts(13f, 400, C.muted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 24.dp),
                )
                else -> {
                    Row(
                        Modifier.fillMaxWidth().clip(ControlShape).background(C.soft).padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("#", style = ts(12f, 600, C.secondary), modifier = Modifier.width(24.dp))
                        Text("Member", style = ts(12f, 600, C.secondary), modifier = Modifier.weight(1f))
                        Text("Total Meals", style = ts(12f, 600, C.secondary), textAlign = TextAlign.End, modifier = Modifier.width(76.dp))
                    }
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        shownRows.forEach { row ->
                            val percent = share(row)
                            val top = row.rank == 1 && row.total > 0
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(ControlShape)
                                    .background(if (top) C.brandSoft else Color.Transparent)
                                    .clickable { calendar = row.userId to row.name }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(row.rank.toString(), style = ts(14f, 500, C.secondary), modifier = Modifier.width(24.dp))
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Avatar(initialsOfName(row.name), MEAL_AVATARS[(row.rank - 1) % MEAL_AVATARS.size])
                                    Text(
                                        buildAnnotatedString {
                                            append(row.name)
                                            withStyle(SpanStyle(color = C.muted, fontSize = ts(12f).fontSize, fontWeight = FontWeight.Normal)) {
                                                if (row.userId == user?.userId) append(" (you)")
                                                if (row.former) append(" (former member)")
                                            }
                                        },
                                        style = ts(14f, 500),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(row.total.toString(), style = ts(15f, 700), textAlign = TextAlign.End, modifier = Modifier.width(44.dp))
                                Text(percent?.let { "$it%" } ?: "—", style = ts(13f, 600, C.secondary), textAlign = TextAlign.End, modifier = Modifier.width(40.dp))
                                LIcon(Lucide.ChevronRight, 18.dp, C.muted)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End) {
                        Row(
                            Modifier
                                .clip(ControlShape)
                                .clickable {
                                    if (rows.size > VISIBLE_ROWS) showAll = !showAll
                                    else app.replace(Route.MessPage(mess.messId, Section.Members))
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                if (rows.size > VISIBLE_ROWS && showAll) "Show fewer" else "View all members",
                                style = ts(13f, 600, C.brandDark),
                            )
                            LIcon(Lucide.ArrowRight, 16.dp, C.brandDark)
                        }
                    }
                }
            }
        }

        MessCard {
            CardTitle(Lucide.Zap, "Quick Actions")
            if (canManage) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MessButton(
                        "Add / Update Meals", { notice = ""; dialog = MealDialogState.Single() },
                        Modifier.fillMaxWidth(), kind = ButtonKind.BrandDark, icon = Lucide.CirclePlus,
                        height = 52.dp, fontSize = 15f,
                    )
                    MessButton(
                        "Bulk Update (Multiple Days)", { notice = ""; dialog = MealDialogState.Bulk },
                        Modifier.fillMaxWidth(), kind = ButtonKind.Secondary, icon = Lucide.Upload,
                        height = 44.dp, fontSize = 13f,
                    )
                }
            } else {
                Text(
                    "Only admins and meal managers can add or change meals. You can see your own meal records here.",
                    style = ts(13f, 400, C.secondary, lineHeight = 1.5f),
                )
            }
        }

        MessCard {
            CardTitle(Lucide.PieChart, "Meal Insights", bottom = if (canManage) 16.dp else 0.dp)
            if (canManage) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Insight(Lucide.ArrowUp, C.brandDark, C.brandSoft, "Highest Meals", highest?.let { "${it.name} (${it.total})" } ?: "—")
                    Insight(
                        Lucide.ArrowDown, C.danger, C.dangerSoft, "Lowest Meals",
                        if (highest != null && lowest != null) "${lowest.name} (${lowest.total})" else "—",
                    )
                    Insight(Lucide.Activity, C.purple, C.purpleSoft, "Meal Variance", if (highest != null) "$variance meals" else "—")
                }
            }
        }
    }

    calendar?.let { (userId, name) ->
        MealCalendarDialog(name, userId, records, month, canManage, onPickDay = { day ->
            notice = ""
            dialog = MealDialogState.Single(userId, day)
        }) { calendar = null }
    }
    dialog?.let { state ->
        MealDialog(app, mess.messId, state, members, records, user?.userId, onClose = { dialog = null }, onSaved = ::reload)
    }
}

@Composable
private fun Insight(icon: Lucide, fg: Color, bg: Color, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().clip(ControlShape).background(bg).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LIcon(icon, 20.dp, fg)
        Column {
            Text(label, style = ts(12f, 400, C.secondary))
            Text(value, style = ts(15f, 700))
        }
    }
}

private val WEEKDAYS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealCalendarDialog(
    name: String,
    userId: Int,
    records: List<MealRecord>,
    initialMonth: String,
    canEdit: Boolean,
    onPickDay: (String) -> Unit,
    onClose: () -> Unit,
) {
    var cursor by remember(userId, initialMonth) { mutableStateOf(initialMonth) }
    val counts = HashMap<String, Int>()
    records.filter { it.userId == userId }.forEach { counts[it.dayKey] = it.mealCount }
    val total = counts.filterKeys { it.startsWith(cursor) }.values.sum()
    val today = todayKey()

    val first = Calendar.getInstance().apply { time = dateOfKey(cursor) }
    val lead = first.get(Calendar.DAY_OF_WEEK) - 1
    val days = daysInMonth(cursor)
    val cells = mutableListOf<Pair<String, Boolean>>()
    val firstKey = "$cursor-01"
    for (index in lead downTo 1) cells.add(shiftDay(firstKey, -index) to true)
    for (day in 1..days) cells.add(shiftDay(firstKey, day - 1) to false)
    var extra = 0
    while (cells.size % 7 != 0) cells.add(shiftDay(firstKey, days + extra++) to true)

    MessDialog("Meal Calendar – $name", onClose, maxWidth = 480.dp) {
        FlowRow(
            Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(32.dp).clip(CircleShape).clickable { cursor = shiftMonth(cursor, -1) }, contentAlignment = Alignment.Center) {
                    LIcon(Lucide.ChevronLeft, 20.dp, C.ink)
                }
                Text(monthShortLabel(cursor), style = ts(17f, 700), textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 104.dp))
                Box(Modifier.size(32.dp).clip(CircleShape).clickable { cursor = shiftMonth(cursor, 1) }, contentAlignment = Alignment.Center) {
                    LIcon(Lucide.ChevronRight, 20.dp, C.ink)
                }
            }
            Text(
                buildAnnotatedString {
                    append("Total: ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$total ${if (total == 1) "meal" else "meals"}") }
                },
                style = ts(14f, 400, C.brandDark),
                modifier = Modifier.clip(Pill).background(C.brandSoft).padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(ControlShape).background(C.soft).padding(vertical = 8.dp)) {
            WEEKDAYS.forEach { Text(it, style = ts(12f, 600), textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cells.chunked(7).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { (key, outside) ->
                        val count = if (outside) null else counts[key]
                        val (bg, fg) = when {
                            outside -> Color(0xFFF5F7F6) to Color(0xFFB7C0BA)
                            count == null -> C.soft to C.ink
                            count <= 3 -> Color(0xFFFBDADA) to Color(0xFF8F1D1D)
                            count == 4 -> Color(0xFFFDF0C4) to Color(0xFF8A6A12)
                            else -> Color(0xFFD3EFDC) to C.brandDark
                        }
                        val shape = RoundedCornerShape(10.dp)
                        Column(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f / 0.9f)
                                .clip(shape)
                                .background(bg)
                                .border(2.dp, if (key == today) C.brandDark else Color.Transparent, shape)
                                .clickable(enabled = canEdit && !outside) { onPickDay(key) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            val day = key.takeLast(2).trimStart('0')
                            if (outside) {
                                Text(day, style = ts(15f, 400, fg))
                            } else {
                                Text(day, style = ts(15f, 700, C.ink, lineHeight = 1.1f))
                                Text(count?.toString() ?: "", style = ts(14f, 600, fg, lineHeight = 1.1f))
                            }
                        }
                    }
                }
            }
        }

        FlowRow(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(Color(0xFFFBDADA) to "≤ 3 meals", Color(0xFFFDF0C4) to "4 meals", Color(0xFFD3EFDC) to "≥ 5 meals").forEach { (color, label) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(color))
                    Text(label, style = ts(14f))
                }
            }
        }
        if (canEdit) MutedText("Select a day to add or change its meals.", Modifier.fillMaxWidth().padding(top = 12.dp), TextAlign.Center)
    }
}

@Composable
private fun MealDialog(
    app: AppState,
    messId: String,
    state: MealDialogState,
    members: List<Member>,
    records: List<MealRecord>,
    currentUserId: Int?,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val bulk = state is MealDialogState.Bulk
    val single = state as? MealDialogState.Single
    val today = todayKey()

    var memberId by remember(state) { mutableStateOf(single?.userId ?: members.firstOrNull()?.user?.userId ?: currentUserId) }
    var date by remember(state) { mutableStateOf(single?.date ?: today) }
    var endDate by remember(state) { mutableStateOf(today) }
    var count by remember(state) { mutableStateOf("") }
    var error by remember(state) { mutableStateOf("") }
    var saving by remember(state) { mutableStateOf(false) }

    val existing = records.firstOrNull { it.userId == memberId && it.dayKey == date }

    fun daysBetween(from: String, to: String): List<String> {
        val days = mutableListOf<String>()
        var cursor = from
        while (cursor <= to && days.size <= MAX_BULK_DAYS) {
            days.add(cursor)
            cursor = shiftDay(cursor, 1)
        }
        return days
    }

    fun submit() {
        error = ""
        val value = count.trim().toIntOrNull()
        if (count.isBlank() || value == null || value < 0) {
            error = "Enter the meal count as a whole number, 0 or more."
            return
        }
        val userId = memberId ?: return
        val days = if (bulk) daysBetween(date, endDate) else listOf(date)
        if (days.isEmpty()) {
            error = "The end date must be on or after the start date."
            return
        }
        if (days.size > MAX_BULK_DAYS) {
            error = "Choose a range of at most $MAX_BULK_DAYS days."
            return
        }
        saving = true
        scope.launch {
            var saved = 0
            try {
                for (day in days) {
                    val match = records.firstOrNull { it.userId == userId && it.dayKey == day }
                    if (match != null) app.api.updateMeal(messId, match.mealId, value)
                    else app.api.createMeal(messId, userId, day, value)
                    saved++
                }
                onSaved(
                    if (days.size == 1) (if (existing != null) "Meal record updated." else "Meal record added.")
                    else "Meals saved for ${days.size} days.",
                )
            } catch (err: Exception) {
                val message = err.messageOr("Unable to save the meals.")
                error = if (saved > 0) "$message ($saved of ${days.size} days saved.)" else message
                saving = false
            }
        }
    }

    MessDialog(if (bulk) "Bulk update meals" else "Add / update meals", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogLead(
                if (bulk) "Set the same meal count for every day in a range. Existing days are updated."
                else "Record the meals a member had on a day. An existing record is updated.",
            )
            FormLabel("Member")
            FormSelect(
                memberId,
                members.map { (it.user.userId as Int?) to personName(it.user) + if (it.user.userId == currentUserId) " (you)" else "" },
                { memberId = it },
            )
            FormLabel(if (bulk) "From" else "Date")
            DateField(date, { date = it })
            if (bulk) {
                FormLabel("To")
                DateField(endDate, { endDate = it }, minKey = date)
            }
            FormLabel(if (bulk) "Meals per day" else "Meal count")
            FormInput(count, { count = it }, placeholder = "0", keyboardType = KeyboardType.Number)

            if (!bulk && existing != null) {
                Text(
                    "This member already has ${existing.mealCount} ${if (existing.mealCount == 1) "meal" else "meals"} on this date. Saving replaces it.",
                    style = ts(13f, 400, C.amber),
                    modifier = Modifier.padding(top = 4.dp).fillMaxWidth().clip(ControlShape).background(C.amberSoft).padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            if (error.isNotEmpty()) Alert(error)

            DialogActions {
                if (!bulk && existing != null) {
                    MessButton(
                        "Delete",
                        {
                            error = ""
                            saving = true
                            scope.launch {
                                try {
                                    app.api.deleteMeal(messId, existing.mealId)
                                    onSaved("Meal record deleted.")
                                } catch (err: Exception) {
                                    error = err.messageOr("Unable to delete the meal record.")
                                    saving = false
                                }
                            }
                        },
                        kind = ButtonKind.Danger,
                        icon = Lucide.Trash2,
                        enabled = !saving,
                        horizontalPadding = 16.dp,
                    )
                    Box(Modifier.weight(1f))
                }
                MessButton("Cancel", onClose, kind = ButtonKind.Secondary, enabled = !saving, horizontalPadding = if (existing != null && !bulk) 14.dp else 24.dp)
                MessButton(
                    if (saving) "Saving…" else "Save meals", ::submit,
                    icon = Lucide.Save, enabled = !saving,
                    horizontalPadding = if (existing != null && !bulk) 14.dp else 24.dp,
                )
            }
        }
    }
}
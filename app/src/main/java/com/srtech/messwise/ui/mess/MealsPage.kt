package com.srtech.messwise.ui.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.srtech.messwise.data.MealRate
import com.srtech.messwise.data.MealRecord
import com.srtech.messwise.data.Member
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.Roles
import com.srtech.messwise.data.User
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.data.personName
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.AppIconButton
import com.srtech.messwise.ui.components.Avatar
import com.srtech.messwise.ui.components.AvatarAmber
import com.srtech.messwise.ui.components.AvatarBlue
import com.srtech.messwise.ui.components.AvatarGreen
import com.srtech.messwise.ui.components.AvatarPurple
import com.srtech.messwise.ui.components.AvatarTeal
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.CardTitle
import com.srtech.messwise.ui.components.ConfirmDialog
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.components.DateField
import com.srtech.messwise.ui.components.EmptyState
import com.srtech.messwise.ui.components.ListRow
import com.srtech.messwise.ui.components.LocalScreenHost
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessSelect
import com.srtech.messwise.ui.components.MessSheet
import com.srtech.messwise.ui.components.MessTextField
import com.srtech.messwise.ui.components.MonthSwitcher
import com.srtech.messwise.ui.components.Pill
import com.srtech.messwise.ui.components.RowDivider
import com.srtech.messwise.ui.components.ScreenFab
import com.srtech.messwise.ui.components.Segmented
import com.srtech.messwise.ui.components.SheetActions
import com.srtech.messwise.ui.components.StatTile
import com.srtech.messwise.ui.components.TextAction
import com.srtech.messwise.ui.components.TileRow
import com.srtech.messwise.ui.components.ToneIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.dateLabel
import com.srtech.messwise.util.dateOfKey
import com.srtech.messwise.util.daysInMonth
import com.srtech.messwise.util.fixed
import com.srtech.messwise.util.inr
import com.srtech.messwise.util.monthLabel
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
private data class MealForm(val userId: Int? = null, val date: String? = null)

private fun sumMonth(records: List<MealRecord>, key: String, upToDay: Int = 31): Int =
    records.filter { it.monthKey == key && (it.recordDate.substring(8, 10).toIntOrNull() ?: 0) <= upToDay }.sumOf { it.mealCount }

@Composable
fun MealsPage(app: AppState, mess: Mess) {
    val host = LocalScreenHost.current
    val user = app.user
    val currentMonth = thisMonthKey()
    var details by remember { mutableStateOf<MealDetails?>(null) }
    var monthly by remember { mutableStateOf<MonthData?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var month by remember { mutableStateOf(currentMonth) }
    var calendar by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var showAll by remember { mutableStateOf(false) }
    var form by remember { mutableStateOf<MealForm?>(null) }

    val canManage = mess.role == Roles.ADMIN || mess.role == Roles.MEAL_MANAGER

    LaunchedEffect(mess.messId, version, host?.refreshTick) {
        details = coroutineScope {
            val records = async { runCatching { app.api.listMeals(mess.messId) } }
            val members = async { runCatching { app.api.listMembers(mess.messId) } }
            val r = records.await()
            val m = members.await()
            val failed = r.exceptionOrNull() ?: m.exceptionOrNull()
            MealDetails(r.getOrNull(), m.getOrNull(), failed?.messageOr("Some meal data could not be loaded.") ?: "")
        }
        host?.refreshed()
    }

    LaunchedEffect(mess.messId, month, version, host?.refreshTick) {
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
        form = null
        host?.notify(message)
        version++
    }

    ScreenFab("Add meals", Lucide.Plus, visible = canManage && details != null) { form = MealForm() }

    val ready = details != null
    val records = details?.records.orEmpty()
    val members = details?.members.orEmpty()
    val loaded = ready && details?.records != null
    val isCurrent = month == currentMonth
    val monthReady = monthly?.key == "${mess.messId}:$month"
    val monthTotal = if (monthReady) monthly?.total else null
    val monthRate = if (monthReady) monthly?.rate else null
    val latestMonth = maxOf(currentMonth, records.maxOfOrNull { it.monthKey } ?: currentMonth)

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
    val totalHint = when {
        !canManage || !loaded -> null
        lastTotal == 0 -> if (sumVisible == 0) "No meals yet" else "New this month"
        else -> {
            val pct = (sumVisible - lastTotal).toDouble() / lastTotal * 100
            "${if (pct >= 0) "+" else "−"}${fixed(abs(pct), 1)}% vs last month"
        }
    }

    val shownRows = if (showAll) rows else rows.take(VISIBLE_ROWS)
    val highest = rows.firstOrNull()?.takeIf { it.total > 0 }
    val lowest = rows.lastOrNull()
    val variance = if (highest != null && lowest != null) highest.total - lowest.total else 0

    fun share(row: MealRow): Int? = messTotal?.let { if (it > 0) (row.total.toDouble() / it * 100).roundToInt() else 0 }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val error = details?.error?.takeIf { it.isNotEmpty() } ?: monthly?.takeIf { monthReady }?.error?.takeIf { it.isNotEmpty() }
        if (error != null) Alert(error)

        MonthSwitcher(month, { month = it; showAll = false }, maxMonth = latestMonth)

        TileRow {
            StatTile(
                Lucide.UtensilsCrossed, Tone.Green, if (canManage) "Total meals" else "Mess meals",
                messTotal?.toString() ?: "—", Modifier.weight(1f), hint = totalHint,
            )
            StatTile(
                Lucide.IndianRupee, Tone.Purple, "Meal rate", monthRate?.let { inr(it.mealRate) } ?: "—",
                Modifier.weight(1f), hint = monthRate?.let { "${inr(it.totalCashOut)} spent" },
            )
        }
        TileRow {
            StatTile(
                Lucide.Users, Tone.Blue, "Active members",
                if (canManage) (if (loaded) activeCount.toString() else "—") else members.size.takeIf { it > 0 }?.toString() ?: "—",
                Modifier.weight(1f), hint = if (canManage) "of ${members.size} total" else "in this mess",
            )
            StatTile(
                Lucide.CalendarDays, Tone.Amber, if (canManage) "Meal days" else "Your meal days",
                if (loaded) "$mealDays / $monthDays" else "—", Modifier.weight(1f),
            )
        }

        MessCard(padding = PaddingValues(top = 16.dp, bottom = 4.dp)) {
            CardTitle(
                Lucide.ChartNoAxesColumn,
                if (canManage) "Meals by member" else "Your meals",
                Modifier.padding(horizontal = 16.dp),
                subtitle = "Tap ${if (canManage) "a member" else "the row"} to see the calendar",
                bottom = 4.dp,
            )
            when {
                !ready -> Loading("Loading meals…")
                rows.isEmpty() -> EmptyState(Lucide.Users, "No members yet", "Meal records will appear here once members join.")
                else -> {
                    shownRows.forEachIndexed { index, row ->
                        if (index > 0) RowDivider(70.dp)
                        val percent = share(row)
                        ListRow(
                            row.name,
                            subtitle = buildList {
                                if (row.former) add("Former member")
                                if (percent != null) add("$percent% of meals")
                            }.joinToString(" · ").ifEmpty { null },
                            leading = { Avatar(initialsOfName(row.name), MEAL_AVATARS[(row.rank - 1) % MEAL_AVATARS.size]) },
                            titleContent = {
                                Text(
                                    buildAnnotatedString {
                                        append(row.name)
                                        if (row.userId == user?.userId) withStyle(SpanStyle(color = C.muted, fontWeight = FontWeight.Normal)) { append(" (you)") }
                                    },
                                    style = ts(15f, 600),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            trailing = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(row.total.toString(), style = ts(18f, 700, if (row.rank == 1 && row.total > 0) C.brandDark else C.ink))
                                    Text(if (row.total == 1) "meal" else "meals", style = ts(12f, 400, C.muted))
                                }
                            },
                            onClick = { calendar = row.userId to row.name },
                        )
                    }
                    if (rows.size > VISIBLE_ROWS) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                            TextAction(
                                if (showAll) "Show fewer" else "Show all ${rows.size}",
                                { showAll = !showAll },
                                icon = if (showAll) null else Lucide.ChevronDown,
                            )
                        }
                    }
                }
            }
        }

        if (!canManage) {
            Text(
                "Only admins and meal managers can add or change meals. You can see your own meal records here.",
                style = ts(13f, 400, C.muted, lineHeight = 1.5f),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        } else if (loaded) {
            MessCard(padding = PaddingValues(top = 16.dp, bottom = 4.dp)) {
                CardTitle(Lucide.PieChart, "Insights", Modifier.padding(horizontal = 16.dp), bottom = 4.dp)
                ListRow(
                    "Highest meals", subtitle = highest?.let { "${it.name} · ${it.total}" } ?: "—",
                    leading = { ToneIcon(Lucide.TrendingUp, Tone.Green) },
                )
                RowDivider(70.dp)
                ListRow(
                    "Lowest meals",
                    subtitle = if (highest != null && lowest != null) "${lowest.name} · ${lowest.total}" else "—",
                    leading = { ToneIcon(Lucide.TrendingDown, Tone.Red) },
                )
                RowDivider(70.dp)
                ListRow(
                    "Difference", subtitle = if (highest != null) "$variance ${if (variance == 1) "meal" else "meals"} between highest and lowest" else "—",
                    leading = { ToneIcon(Lucide.Activity, Tone.Purple) },
                )
            }
        }
    }

    calendar?.let { (userId, name) ->
        MealCalendarSheet(name, userId, records, month, canManage, onPickDay = { day ->
            calendar = null
            form = MealForm(userId, day)
        }) { calendar = null }
    }
    form?.let { state ->
        MealFormSheet(app, mess.messId, state, members, records, user?.userId, onClose = { form = null }, onSaved = ::reload)
    }
}

private val WEEKDAYS = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
private fun MealCalendarSheet(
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
    val cells = mutableListOf<String?>()
    repeat(lead) { cells.add(null) }
    for (day in 1..days) cells.add(shiftDay("$cursor-01", day - 1))
    while (cells.size % 7 != 0) cells.add(null)

    MessSheet(name, onClose, subtitle = if (canEdit) "Tap a day to add or change its meals." else "Meals recorded each day.") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIconButton(Lucide.ChevronLeft, "Previous month", { cursor = shiftMonth(cursor, -1) }, tint = C.secondary)
            Text(monthLabel(cursor), style = ts(16f, 700), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            AppIconButton(Lucide.ChevronRight, "Next month", { cursor = shiftMonth(cursor, 1) }, tint = C.secondary)
        }
        Text(
            buildAnnotatedString {
                append("Total ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$total ${if (total == 1) "meal" else "meals"}") }
            },
            style = ts(14f, 400, C.brandDark),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 4.dp, bottom = 12.dp)
                .clip(Pill)
                .background(C.brandSoft)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            WEEKDAYS.forEach { Text(it, style = ts(12f, 600, C.secondary), textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            cells.chunked(7).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { key ->
                        if (key == null) {
                            Box(Modifier.weight(1f).aspectRatio(1f))
                            return@forEach
                        }
                        val count = counts[key]
                        val tone = when {
                            count == null -> null
                            count <= 3 -> Tone.Red
                            count == 4 -> Tone.Amber
                            else -> Tone.Green
                        }
                        val shape = RoundedCornerShape(10.dp)
                        val day = key.takeLast(2).trimStart('0')
                        Column(
                            Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(shape)
                                .background(tone?.bg ?: C.soft)
                                .border(2.dp, if (key == today) C.brand else Color.Transparent, shape)
                                .clickable(enabled = canEdit) { onPickDay(key) }
                                .semantics { contentDescription = "${dateLabel(key)}: ${count ?: "no"} meals" },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(day, style = ts(13f, 600, C.ink, lineHeight = 1.1f))
                            Text(count?.toString() ?: "", style = ts(13f, 700, tone?.fg ?: C.muted, lineHeight = 1.1f))
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        ) {
            listOf(Tone.Red to "≤ 3", Tone.Amber to "4", Tone.Green to "≥ 5").forEach { (tone, label) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(14.dp).clip(CircleShape).background(tone.bg).border(1.dp, tone.fg.copy(alpha = 0.4f), CircleShape))
                    Text("$label meals", style = ts(13f, 400, C.secondary))
                }
            }
        }
    }
}

@Composable
private fun MealFormSheet(
    app: AppState,
    messId: String,
    state: MealForm,
    members: List<Member>,
    records: List<MealRecord>,
    currentUserId: Int?,
    onClose: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val today = todayKey()

    var bulk by remember { mutableStateOf(false) }
    var memberId by remember { mutableStateOf(state.userId ?: members.firstOrNull()?.user?.userId ?: currentUserId) }
    var date by remember { mutableStateOf(state.date ?: today) }
    var endDate by remember { mutableStateOf(state.date ?: today) }
    val initial = records.firstOrNull { it.userId == memberId && it.dayKey == date }
    var count by remember { mutableStateOf(initial?.mealCount?.toString() ?: "") }
    var countError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val existing = if (bulk) null else records.firstOrNull { it.userId == memberId && it.dayKey == date }
    LaunchedEffect(memberId, date) {
        records.firstOrNull { it.userId == memberId && it.dayKey == date }?.let { count = it.mealCount.toString() }
    }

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
            countError = "Enter a whole number, 0 or more."
            return
        }
        countError = null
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
        focus.clearFocus()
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

    MessSheet(
        if (existing != null) "Update meals" else "Add meals",
        onClose,
        subtitle = if (bulk) "Set the same meal count for every day in a range. Existing days are updated."
        else "Record the meals a member had on a day.",
        dismissible = !saving,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Segmented(listOf(false to "Single day", true to "Date range"), bulk, { bulk = it; error = "" })
            MessSelect(
                "Member",
                memberId,
                members.map { (it.user.userId as Int?) to personName(it.user) + if (it.user.userId == currentUserId) " (you)" else "" },
                { memberId = it },
                leadingIcon = Lucide.User,
            )
            if (bulk) {
                TileRow {
                    DateField("From", date, { date = it; if (endDate < it) endDate = it }, Modifier.weight(1f))
                    DateField("To", endDate, { endDate = it }, Modifier.weight(1f), minKey = date)
                }
            } else {
                DateField("Date", date, { date = it })
            }
            MessTextField(
                count, { value -> if (value.length <= 2 && value.all(Char::isDigit)) count = value; countError = null },
                if (bulk) "Meals per day" else "Meal count",
                placeholder = "0",
                leadingIcon = Lucide.Utensils,
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                onImeAction = ::submit,
                error = countError,
                supportingText = existing?.let {
                    "Currently ${it.mealCount} ${if (it.mealCount == 1) "meal" else "meals"} on this day. Saving replaces it."
                },
            )
            if (error.isNotEmpty()) Alert(error)
        }
        SheetActions {
            if (existing != null) {
                MessButton("Delete", { confirmDelete = true }, Modifier.weight(1f), kind = ButtonKind.Secondary, icon = Lucide.Trash2, enabled = !saving)
            } else {
                MessButton("Cancel", onClose, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = !saving)
            }
            MessButton(
                if (saving) "Saving…" else "Save", ::submit, Modifier.weight(1f),
                kind = ButtonKind.BrandDark, icon = Lucide.Save, loading = saving,
            )
        }
    }

    if (confirmDelete && existing != null) {
        var deleting by remember { mutableStateOf(false) }
        var deleteError by remember { mutableStateOf("") }
        val who = members.firstOrNull { it.user.userId == existing.userId }?.user?.let(::personName) ?: "this member"
        ConfirmDialog(
            "Delete meal record?",
            "Delete ${existing.mealCount} ${if (existing.mealCount == 1) "meal" else "meals"} for $who on ${dateLabel(existing.dayKey)}?",
            "Delete",
            onConfirm = {
                deleting = true
                deleteError = ""
                scope.launch {
                    try {
                        app.api.deleteMeal(messId, existing.mealId)
                        confirmDelete = false
                        onSaved("Meal record deleted.")
                    } catch (err: Exception) {
                        deleteError = err.messageOr("Unable to delete the meal record.")
                        deleting = false
                    }
                }
            },
            onDismiss = { confirmDelete = false },
            busy = deleting,
            error = deleteError,
        )
    }
}

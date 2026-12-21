package com.srtech.messwise.ui.mess

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.MonthlySummary
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.Alert
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.CardTitle
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.components.FormSelect
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessDialog
import com.srtech.messwise.ui.components.MutedText
import com.srtech.messwise.ui.components.Pill
import com.srtech.messwise.ui.components.StatCard
import com.srtech.messwise.ui.components.tap
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.fixed
import com.srtech.messwise.util.inr
import com.srtech.messwise.util.monthLabel
import com.srtech.messwise.util.percentChange
import com.srtech.messwise.util.shiftMonth
import com.srtech.messwise.util.thisMonthKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private class SummaryState(val key: String, val data: MonthlySummary?, val error: String)

private fun money0(value: Double) = inr(value, 0)

private fun changeText(value: Double) = "${if (value >= 0) "+" else "−"}${fixed(abs(value), 1)}%"

private fun gradient(color: Long) = Brush.linearGradient(listOf(Color(color), C.surface))

@Composable
private fun Trend(value: Double?, goodWhenUp: Boolean) {
    if (value == null) return
    val up = value >= 0
    val color = if (up == goodWhenUp) C.brandDark else C.danger
    Row(
        Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        LIcon(if (up) Lucide.ArrowUp else Lucide.ArrowDown, 12.dp, color)
        Text("${changeText(value)} vs last month", style = ts(11f, 600, color))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryPage(app: AppState, mess: Mess) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentMonth = thisMonthKey()
    var month by remember { mutableStateOf(currentMonth) }
    var summary by remember { mutableStateOf<SummaryState?>(null) }

    var reportMonth by remember { mutableStateOf(currentMonth) }
    var reportFormat by remember { mutableStateOf("text") }
    var working by remember { mutableStateOf(false) }
    var reportError by remember { mutableStateOf("") }
    var textReport by remember { mutableStateOf<MonthlySummary?>(null) }

    LaunchedEffect(mess.messId, month) {
        val key = "${mess.messId}:$month"
        summary = try {
            SummaryState(key, app.api.monthlySummary(mess.messId, month), "")
        } catch (e: Exception) {
            SummaryState(key, null, e.messageOr("Unable to load the monthly summary."))
        }
    }

    val ready = summary?.key == "${mess.messId}:$month"
    val data = if (ready) summary?.data else null
    val monthOptions = (0 until 12).map { shiftMonth(currentMonth, -it) }

    fun generateReport(forMonth: String, format: String) {
        reportError = ""
        working = true
        scope.launch {
            try {
                val report = if (forMonth == month && data != null) data else app.api.monthlySummary(mess.messId, forMonth)
                when (format) {
                    "pdf" -> printReport(context, report)
                    "csv" -> downloadReport(context, "messwise-report-$forMonth.csv", buildReportCsv(report), "text/csv")
                        ?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                    else -> textReport = report
                }
            } catch (e: Exception) {
                reportError = e.messageOr("Unable to generate the report.")
            } finally {
                working = false
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(ControlShape)
                    .background(C.surface)
                    .border(1.dp, C.line, ControlShape),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(Lucide.ChevronLeft, enabled = true) { month = shiftMonth(month, -1) }
                Box(Modifier.width(1.dp).fillMaxHeight().background(C.line))
                Row(
                    Modifier.weight(1f).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LIcon(Lucide.CalendarDays, 16.dp, C.ink)
                    Text(monthLabel(month), style = ts(14f, 600))
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(C.line))
                StepButton(Lucide.ChevronRight, enabled = month < currentMonth) { month = shiftMonth(month, 1) }
            }
            MessButton(
                "Download PDF",
                { data?.let { generateReport(month, "pdf") } },
                modifier = Modifier.fillMaxWidth(),
                icon = Lucide.Download,
                enabled = data != null && !working,
            )
        }

        if (ready && summary?.error?.isNotEmpty() == true) Alert(summary!!.error)
        if (reportError.isNotEmpty()) Alert(reportError)

        val totals = data?.totals
        val previous = data?.previous

        StatCard(
            Lucide.ArrowDown, Tone.Green, "Total Cash In", totals?.let { money0(it.cashIn) } ?: "—",
            background = gradient(0xFFF3FBF6),
            footer = if (totals != null && previous != null) ({ Trend(percentChange(totals.cashIn, previous.cashIn), true) }) else null,
        )
        StatCard(
            Lucide.ArrowUp, Tone.Red, "Total Expenses", totals?.let { money0(it.expenses) } ?: "—",
            background = gradient(0xFFFFF3F3),
            footer = if (totals != null && previous != null) ({ Trend(percentChange(totals.expenses, previous.expenses), false) }) else null,
        )
        StatCard(
            Lucide.Wallet, Tone.Blue, "Total Balance", totals?.let { money0(it.balance) } ?: "—",
            background = gradient(0xFFF1F7FD),
            footer = if (data != null) ({
                Text(
                    "Closing Balance",
                    style = ts(11f, 600, Tone.Blue.fg),
                    modifier = Modifier.padding(top = 8.dp).clip(Pill).background(Tone.Blue.bg).padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }) else null,
        )
        StatCard(
            Lucide.ChartColumn, Tone.Purple, "Avg Expense / Day", totals?.let { money0(it.avgExpensePerDay) } ?: "—",
            background = gradient(0xFFF6F3FD),
            footer = if (data != null) ({
                Text("(${data.elapsed} ${if (data.elapsed == 1) "day" else "days"})", style = ts(13f, 400, C.muted), modifier = Modifier.padding(top = 8.dp))
            }) else null,
        )

        MessCard {
            CardTitle(Lucide.TrendingUp, "Cash Flow (Daily)", bottom = 12.dp)
            FlowRow(
                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LegendDot(Color(0xFF58B768), "Cash In")
                LegendDot(Color(0xFFF27D7D), "Cash Out")
                LegendDot(C.brandDark, "Balance")
            }
            if (data != null) CashFlowChart(data) else Loading("Loading…")
        }

        MessCard {
            CardTitle(Lucide.PieChart, "Expense Breakdown")
            when {
                data == null -> Loading("Loading…")
                data.totals.expenses <= 0 -> MutedText("No expenses recorded this month.", Modifier.fillMaxWidth().padding(vertical = 24.dp), TextAlign.Center)
                else -> {
                    val slices = data.breakdown.mapIndexed { index, item ->
                        DonutSlice(item.name, item.amount, item.percent, PALETTE[index % PALETTE.size])
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        ExpenseDonut(slices, data.totals.expenses, money0(data.totals.expenses))
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            slices.forEach { item ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(item.color))
                                    Text(
                                        item.name, style = ts(13f, 600), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text("${fixed(item.percent, 1)}%", style = ts(13f, 400, C.muted), textAlign = TextAlign.End, modifier = Modifier.width(56.dp))
                                    Text(money0(item.amount), style = ts(13f, 700), textAlign = TextAlign.End, modifier = Modifier.width(72.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        MessCard {
            CardTitle(Lucide.Lightbulb, "Monthly Insights")
            val balanceDelta = if (totals != null && previous != null) totals.balance - previous.balance else 0.0
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Insight(
                    if (balanceDelta >= 0) Lucide.TrendingUp else Lucide.TrendingDown,
                    if (balanceDelta >= 0) Tone.Green else Tone.Red,
                    if (data != null) "${if (balanceDelta > 0) "+" else if (balanceDelta < 0) "−" else ""}${money0(abs(balanceDelta))}" else "—",
                    when {
                        balanceDelta == 0.0 -> "Same balance as last month"
                        balanceDelta > 0 -> "Higher balance than last month"
                        else -> "Lower balance than last month"
                    },
                )
                Insight(Lucide.Users, Tone.Blue, totals?.let { money0(it.avgContribution) } ?: "—", "Avg. contribution per member")
                Insight(
                    Lucide.UtensilsCrossed, Tone.Amber, totals?.totalMeals?.toString() ?: "—",
                    "Total meals ${if (data?.isCurrent == true) "so far" else "this month"}",
                )
            }
        }

        MessCard {
            CardTitle(Lucide.FileText, "Generate Report", bottom = 8.dp)
            MutedText(
                "Meal count, meal rate, each member's meal cost and payment, and who has to give or will get back. " +
                    "Send it as text, or save a PDF with charts.",
                Modifier.padding(bottom = 16.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportField("Month") {
                    FormSelect(
                        reportMonth, monthOptions.map { it to monthLabel(it) }, { reportMonth = it },
                        modifier = Modifier.fillMaxWidth(), leadingIcon = Lucide.CalendarDays, background = C.surface,
                    )
                }
                ReportField("Format") {
                    FormSelect(
                        reportFormat,
                        listOf("text" to "Text", "pdf" to "PDF (with charts)", "csv" to "CSV"),
                        { reportFormat = it },
                        modifier = Modifier.fillMaxWidth(), background = C.surface,
                    )
                }
                MessButton(
                    if (working) "Generating…" else "Generate Report",
                    { generateReport(reportMonth, reportFormat) },
                    icon = Lucide.Download,
                    enabled = !working,
                )
            }
        }
    }

    textReport?.let { report -> ReportTextDialog(report) { textReport = null } }
}

@Composable
private fun StepButton(icon: Lucide, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .width(40.dp)
            .fillMaxHeight()
            .alpha(if (enabled) 1f else 0.45f)
            .tap(enabled, onClick),
        contentAlignment = Alignment.Center,
    ) {
        LIcon(icon, 18.dp, if (enabled) C.secondary else C.muted)
    }
}

@Composable
private fun Insight(icon: Lucide, tone: Tone, value: String, label: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .background(tone.bg)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(C.surface), contentAlignment = Alignment.Center) {
            LIcon(icon, 20.dp, tone.fg)
        }
        Text(value, style = ts(20f, 700, lineHeight = 1.2f), textAlign = TextAlign.Center)
        Text(label, style = ts(12f, 400, C.secondary), textAlign = TextAlign.Center)
    }
}

@Composable
private fun ReportField(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = ts(12f, 600, C.secondary))
        content()
    }
}

/** Text report: preview it, then copy, send on WhatsApp, share or download it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReportTextDialog(summary: MonthlySummary, onClose: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val text = remember(summary) { buildReportText(summary) }
    var copied by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val maxPreview = (LocalConfiguration.current.screenHeightDp * 0.55f).dp

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }

    MessDialog("Text report – ${monthLabel(summary.month)}", onClose, maxWidth = 576.dp) {
        Text(
            text,
            style = ts(13f, 400, lineHeight = 1.55f).copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxPreview)
                .clip(ControlShape)
                .background(C.soft)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        )
        if (error.isNotEmpty()) Alert(error, modifier = Modifier.padding(top = 16.dp))
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MessButton(
                if (copied) "Copied" else "Copy text",
                {
                    error = ""
                    runCatching { clipboard.setText(AnnotatedString(text)) }
                        .onSuccess { copied = true }
                        .onFailure { error = "Copy failed. Select the text and copy it manually." }
                },
                kind = ButtonKind.Secondary,
                icon = if (copied) Lucide.Check else Lucide.Copy,
                horizontalPadding = 16.dp,
            )
            MessButton(
                "Send on WhatsApp",
                { runCatching { openWhatsApp(context, text) } },
                kind = ButtonKind.Secondary,
                icon = Lucide.Send,
                horizontalPadding = 16.dp,
            )
            MessButton(
                "Share",
                { runCatching { shareText(context, "Meal report ${monthLabel(summary.month)}", text) } },
                kind = ButtonKind.Secondary,
                icon = Lucide.Share2,
                horizontalPadding = 16.dp,
            )
            MessButton(
                "Download .txt",
                {
                    downloadReport(context, "messwise-report-${summary.month}.txt", text, "text/plain")
                        ?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                },
                icon = Lucide.Download,
                horizontalPadding = 16.dp,
            )
        }
    }
}

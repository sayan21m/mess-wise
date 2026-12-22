package com.srtech.messwise.ui.mess

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.clip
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
import com.srtech.messwise.ui.components.ListRow
import com.srtech.messwise.ui.components.LocalScreenHost
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.MessSelect
import com.srtech.messwise.ui.components.MessSheet
import com.srtech.messwise.ui.components.MonthSwitcher
import com.srtech.messwise.ui.components.RowDivider
import com.srtech.messwise.ui.components.StatTile
import com.srtech.messwise.ui.components.TileRow
import com.srtech.messwise.ui.components.ToneIcon
import com.srtech.messwise.ui.components.rememberNotify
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
import kotlinx.coroutines.launch
import kotlin.math.abs

private class SummaryState(val key: String, val data: MonthlySummary?, val error: String)

private fun money0(value: Double) = inr(value, 0)

private fun trendText(value: Double?): String? =
    value?.let { "${if (it >= 0) "+" else "−"}${fixed(abs(it), 1)}% vs last month" }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryPage(app: AppState, mess: Mess) {
    val host = LocalScreenHost.current
    val context = LocalContext.current
    val notify = rememberNotify()
    val scope = rememberCoroutineScope()
    val currentMonth = thisMonthKey()
    var month by remember { mutableStateOf(currentMonth) }
    var summary by remember { mutableStateOf<SummaryState?>(null) }

    var reportMonth by remember { mutableStateOf(currentMonth) }
    var reportFormat by remember { mutableStateOf("text") }
    var working by remember { mutableStateOf(false) }
    var reportError by remember { mutableStateOf("") }
    var textReport by remember { mutableStateOf<MonthlySummary?>(null) }

    LaunchedEffect(mess.messId, month, host?.refreshTick) {
        val key = "${mess.messId}:$month"
        summary = try {
            SummaryState(key, app.api.monthlySummary(mess.messId, month), "")
        } catch (e: Exception) {
            SummaryState(key, null, e.messageOr("Unable to load the monthly summary."))
        }
        host?.refreshed()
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
                    "csv" -> downloadReport(context, "messwise-report-$forMonth.csv", buildReportCsv(report), "text/csv")?.let(notify)
                    else -> textReport = report
                }
            } catch (e: Exception) {
                reportError = e.messageOr("Unable to generate the report.")
            } finally {
                working = false
            }
        }
    }

    val totals = data?.totals
    val previous = data?.previous

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MonthSwitcher(month, { month = it; reportMonth = it }, maxMonth = currentMonth)

        if (ready && summary?.error?.isNotEmpty() == true) Alert(summary!!.error)

        TileRow {
            StatTile(
                Lucide.ArrowDown, Tone.Green, "Cash in", totals?.let { money0(it.cashIn) } ?: "—", Modifier.weight(1f),
                hint = if (totals != null && previous != null) trendText(percentChange(totals.cashIn, previous.cashIn)) else null,
            )
            StatTile(
                Lucide.ArrowUp, Tone.Red, "Expenses", totals?.let { money0(it.expenses) } ?: "—", Modifier.weight(1f),
                hint = if (totals != null && previous != null) trendText(percentChange(totals.expenses, previous.expenses)) else null,
            )
        }
        TileRow {
            StatTile(
                Lucide.Wallet, Tone.Blue, "Closing balance", totals?.let { money0(it.balance) } ?: "—", Modifier.weight(1f),
                hint = totals?.let { "Opened at ${money0(it.openingBalance)}" },
            )
            StatTile(
                Lucide.ChartColumn, Tone.Purple, "Avg expense / day", totals?.let { money0(it.avgExpensePerDay) } ?: "—", Modifier.weight(1f),
                hint = data?.let { "Over ${it.elapsed} ${if (it.elapsed == 1) "day" else "days"}" },
            )
        }

        MessCard {
            CardTitle(Lucide.TrendingUp, "Daily cash flow", subtitle = "Tap a day for details")
            FlowRow(
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LegendDot(Color(0xFF58B768), "Cash in")
                LegendDot(Color(0xFFF27D7D), "Cash out")
                LegendDot(C.brandDark, "Balance")
            }
            if (data != null) CashFlowChart(data) else Loading("Loading…")
        }

        MessCard {
            CardTitle(Lucide.PieChart, "Expense breakdown")
            when {
                data == null -> Loading("Loading…")
                data.totals.expenses <= 0 -> Text(
                    "No expenses recorded this month.",
                    style = ts(14f, 400, C.muted),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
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
                                        item.name, style = ts(14f, 500), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text("${fixed(item.percent, 1)}%", style = ts(13f, 400, C.muted), textAlign = TextAlign.End, modifier = Modifier.width(52.dp))
                                    Text(money0(item.amount), style = ts(14f, 700), textAlign = TextAlign.End, modifier = Modifier.width(76.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        MessCard(padding = PaddingValues(top = 16.dp, bottom = 4.dp)) {
            CardTitle(Lucide.Lightbulb, "Insights", Modifier.padding(horizontal = 16.dp), bottom = 4.dp)
            val balanceDelta = if (totals != null && previous != null) totals.balance - previous.balance else 0.0
            ListRow(
                if (data != null) "${if (balanceDelta > 0) "+" else if (balanceDelta < 0) "−" else ""}${money0(abs(balanceDelta))}" else "—",
                subtitle = when {
                    balanceDelta == 0.0 -> "Same balance as last month"
                    balanceDelta > 0 -> "Higher balance than last month"
                    else -> "Lower balance than last month"
                },
                leading = {
                    ToneIcon(
                        if (balanceDelta >= 0) Lucide.TrendingUp else Lucide.TrendingDown,
                        if (balanceDelta >= 0) Tone.Green else Tone.Red,
                    )
                },
            )
            RowDivider(70.dp)
            ListRow(
                totals?.let { money0(it.avgContribution) } ?: "—",
                subtitle = "Average contribution per member",
                leading = { ToneIcon(Lucide.Users, Tone.Blue) },
            )
            RowDivider(70.dp)
            ListRow(
                totals?.totalMeals?.toString() ?: "—",
                subtitle = "Total meals ${if (data?.isCurrent == true) "so far" else "this month"}" +
                    (totals?.takeIf { it.totalMeals > 0 }?.let { " · ${inr(it.mealRate)} a meal" } ?: ""),
                leading = { ToneIcon(Lucide.UtensilsCrossed, Tone.Amber) },
            )
        }

        MessCard {
            CardTitle(Lucide.FileText, "Monthly report", bottom = 4.dp)
            Text(
                "Meal count, meal rate, each member's meal cost and payment, and who has to give or will get back.",
                style = ts(13f, 400, C.secondary, lineHeight = 1.5f),
                modifier = Modifier.padding(bottom = 16.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MessSelect("Month", reportMonth, monthOptions.map { it to monthLabel(it) }, { reportMonth = it }, leadingIcon = Lucide.CalendarDays)
                MessSelect(
                    "Format",
                    reportFormat,
                    listOf("text" to "Text (share or copy)", "pdf" to "PDF with charts", "csv" to "CSV spreadsheet"),
                    { reportFormat = it },
                    leadingIcon = Lucide.FileText,
                )
                if (reportError.isNotEmpty()) Alert(reportError)
                MessButton(
                    if (working) "Generating…" else "Generate report",
                    { generateReport(reportMonth, reportFormat) },
                    Modifier.fillMaxWidth(),
                    kind = ButtonKind.BrandDark,
                    icon = Lucide.Download,
                    loading = working,
                )
            }
        }
    }

    textReport?.let { report -> ReportTextSheet(report) { textReport = null } }
}

/** Text report: preview it, then copy, send on WhatsApp, share or save it. */
@Composable
private fun ReportTextSheet(summary: MonthlySummary, onClose: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val text = remember(summary) { buildReportText(summary) }
    var error by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    val maxPreview = (LocalConfiguration.current.screenHeightDp * 0.45f).dp

    MessSheet("Text report", onClose, subtitle = monthLabel(summary.month)) {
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
        if (error.isNotEmpty()) Alert(error, modifier = Modifier.padding(top = 12.dp))
        if (info.isNotEmpty()) Alert(info, success = true, modifier = Modifier.padding(top = 12.dp))
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TileRow {
                MessButton(
                    "Copy",
                    {
                        error = ""
                        runCatching { clipboard.setText(AnnotatedString(text)) }
                            .onSuccess { info = "Report copied." }
                            .onFailure { error = "Copy failed. Select the text and copy it manually." }
                    },
                    Modifier.weight(1f), kind = ButtonKind.Secondary, icon = Lucide.Copy, horizontalPadding = 12.dp,
                )
                MessButton(
                    "Save .txt",
                    { downloadReport(context, "messwise-report-${summary.month}.txt", text, "text/plain")?.let { info = it } },
                    Modifier.weight(1f), kind = ButtonKind.Secondary, icon = Lucide.Download, horizontalPadding = 12.dp,
                )
            }
            TileRow {
                MessButton(
                    "WhatsApp",
                    { runCatching { openWhatsApp(context, text) }.onFailure { error = "WhatsApp couldn't be opened." } },
                    Modifier.weight(1f), kind = ButtonKind.Secondary, icon = Lucide.Send, horizontalPadding = 12.dp,
                )
                MessButton(
                    "Share",
                    { runCatching { shareText(context, "Meal report ${monthLabel(summary.month)}", text) } },
                    Modifier.weight(1f), kind = ButtonKind.BrandDark, icon = Lucide.Share2, horizontalPadding = 12.dp,
                )
            }
        }
    }
}

package com.srtech.messwise.ui.mess

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import com.srtech.messwise.data.MonthlySummary
import com.srtech.messwise.data.SummaryMember
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.util.dateTimeLabel
import com.srtech.messwise.util.fixed
import com.srtech.messwise.util.jsNumber
import com.srtech.messwise.util.money
import com.srtech.messwise.util.monthLabel
import com.srtech.messwise.util.plainAmount
import com.srtech.messwise.util.rupee
import java.io.File
import java.util.Date
import kotlin.math.abs

fun owing(summary: MonthlySummary) = summary.members.filter { it.due < 0 }

fun gettingBack(summary: MonthlySummary) = summary.members.filter { it.due > 0 }

private fun givenNote(member: SummaryMember): String {
    val parts = mutableListOf("Given ${plainAmount(member.given)}")
    if (member.cleared > 0) parts += "Cleared ${plainAmount(member.cleared)}"
    if (member.cleared < 0) parts += "Credit cleared ${plainAmount(abs(member.cleared))}"
    return parts.joinToString(", ")
}

fun buildReportText(summary: MonthlySummary): String {
    val totals = summary.totals
    val members = summary.members
    val lines = mutableListOf("MEAL ${monthLabel(summary.month).uppercase()}")

    if (summary.messName.isNotEmpty()) lines += summary.messName
    if (!summary.canViewAll) lines += "(Only your own figures are included.)"

    lines += listOf("", "Meal count", "")
    if (members.isEmpty()) lines += "No meals recorded."
    members.forEach { lines += "${it.name}- ${it.mealCount}" }

    lines += listOf(
        "",
        "Total Meal== ${totals.totalMeals}",
        "Total Cash Out== ${plainAmount(totals.expenses)}",
        "Meal rate== ${plainAmount(totals.mealRate)}",
    )

    lines += listOf("", "Meal cost and amount given", "")
    if (members.isEmpty()) lines += "Nothing to show."
    members.forEach { lines += "${it.name}- ${plainAmount(it.mealCost)} (${givenNote(it)})" }

    val toGive = owing(summary)
    lines += listOf("", "", "Have to give-", "")
    if (toGive.isEmpty()) lines += "Nobody"
    toGive.forEach { lines += "${it.name}- ${plainAmount(abs(it.due))}" }

    val toGet = gettingBack(summary)
    lines += listOf("", "Will get back--", "")
    if (toGet.isEmpty()) lines += "Nobody"
    toGet.forEach { lines += "${it.name}- ${plainAmount(it.due)}" }

    lines += listOf(
        "",
        "Cash summary",
        "",
        "Opening Balance== ${plainAmount(totals.openingBalance)}",
        "Total Cash In== ${plainAmount(totals.cashIn)}",
        "Total Cash Out== ${plainAmount(totals.expenses)}",
        "Closing Balance== ${plainAmount(totals.balance)}",
    )

    if (summary.breakdown.isNotEmpty()) {
        lines += listOf("", "Expenses by category", "")
        summary.breakdown.forEach { lines += "${it.name}- ${plainAmount(it.amount)} (${fixed(it.percent, 1)}%)" }
    }

    return lines.joinToString("\n")
}

private fun csvCell(value: Any?): String {
    val text = when (value) {
        null -> ""
        is Double -> jsNumber(value)
        else -> value.toString()
    }
    return if (text.any { it == '"' || it == ',' || it == '\n' }) "\"${text.replace("\"", "\"\"")}\"" else text
}

fun buildReportCsv(summary: MonthlySummary): String {
    val totals = summary.totals
    val rows = mutableListOf<List<Any?>>(
        listOf("Mess", summary.messName),
        listOf("Month", monthLabel(summary.month)),
        listOf(),
        listOf("Total meals", totals.totalMeals),
        listOf("Total cash out", totals.expenses),
        listOf("Meal rate", totals.mealRate),
        listOf("Opening balance", totals.openingBalance),
        listOf("Total cash in", totals.cashIn),
        listOf("Closing balance", totals.balance),
        listOf(),
        listOf("Member", "Meals", "Meal cost", "Given", "Cleared", "Due", "Status"),
    )
    summary.members.forEach {
        rows.add(
            listOf(
                it.name, it.mealCount, it.mealCost, it.given, it.cleared, it.due,
                if (it.due < 0) "Has to give" else if (it.due > 0) "Will get back" else "Settled",
            ),
        )
    }
    rows.add(listOf())
    rows.add(listOf("Expense category", "Amount", "Share (%)"))
    summary.breakdown.forEach { rows.add(listOf(it.name, it.amount, it.percent)) }
    rows.add(listOf())
    rows.add(listOf("Day", "Cash in", "Cash out", "Balance"))
    summary.daily.forEach { rows.add(listOf(it.day, it.cashIn, it.cashOut, it.balance)) }

    return rows.joinToString("\n") { row -> row.joinToString(",") { csvCell(it) } }
}

// ---- Printable (PDF) report, the same markup as the web SummaryPrintReport ----

private fun icon(icon: Lucide, size: Int): String =
    """<svg xmlns="http://www.w3.org/2000/svg" width="$size" height="$size" viewBox="0 0 24 24" fill="none" """ +
        """stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">""" +
        icon.paths.joinToString("") { """<path d="$it"/>""" } + "</svg>"

private fun h(text: String) = escapeHtml(text)

private fun metric(icon: Lucide, tone: String, label: String, value: String, note: String? = null) =
    """<div class="pr-metric is-$tone"><span class="pr-metric-icon">${icon(icon, 22)}</span><div>""" +
        "<span>${h(label)}</span><strong>${h(value)}</strong>" + (note?.let { "<em>${h(it)}</em>" } ?: "") + "</div></div>"

private fun panelTitle(icon: Lucide, title: String, note: String? = null) =
    """<h2 class="pr-title">${icon(icon, 20)}<span>${h(title)}</span>""" + (note?.let { "<small>${h(it)}</small>" } ?: "") + "</h2>"

private fun insight(icon: Lucide, tone: String, label: String, name: String, detail: String) =
    """<div class="pr-insight is-$tone">${icon(icon, 20)}<span>${h(label)}</span><strong>${h(name)}</strong><em>${h(detail)}</em></div>"""

fun buildPrintHtml(context: Context, summary: MonthlySummary): String {
    val css = context.assets.open("report.css").bufferedReader().use { it.readText() }
    val totals = summary.totals
    val members = summary.members
    val label = monthLabel(summary.month)

    val byMeals = members.sortedWith(compareByDescending<SummaryMember> { it.mealCount }.thenBy { it.name })
    val withMeals = byMeals.filter { it.mealCount > 0 }
    val maxMeals = maxOf(1, byMeals.maxOfOrNull { it.mealCount } ?: 0)

    fun paid(member: SummaryMember) = member.given + member.cleared
    val toGive = owing(summary).sortedBy { it.due }
    val toGet = gettingBack(summary).sortedByDescending { it.due }
    val giveTotal = toGive.sumOf { abs(it.due) }
    val getTotal = toGet.sumOf { it.due }
    val top = withMeals.firstOrNull()
    val lowest = withMeals.lastOrNull()
    val topGiver = members.sortedByDescending { paid(it) }.firstOrNull()?.takeIf { paid(it) > 0 }
    val topDue = toGive.firstOrNull()
    val hasCleared = members.any { it.cleared != 0.0 }

    val sb = StringBuilder()
    sb.append("<!doctype html><html><head><meta charset=\"utf-8\">")
    sb.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
    sb.append("<title>MessWise report ${h(label)}</title><style>").append(css).append("</style></head><body>")
    sb.append("""<article class="sum-print">""")

    sb.append("""<header class="pr-head"><div class="pr-brand"><span class="pr-logo">${icon(Lucide.UtensilsCrossed, 26)}</span><strong>MessWise</strong></div>""")
    sb.append("""<div class="pr-head-title"><h1>Monthly Summary Report</h1><p>${h(summary.messName)}</p></div>""")
    sb.append("""<div class="pr-head-meta"><span class="pr-month">${h(label)}</span><small>Generated on: ${h(dateTimeLabel(Date()))}</small></div></header>""")

    sb.append("""<h2 class="pr-overview">Monthly Overview</h2><p class="pr-sub">Meal and financial summary for ${h(label)}.</p>""")
    if (!summary.canViewAll) sb.append("""<p class="pr-sub">Only your own member figures are included.</p>""")

    sb.append("""<section class="pr-metrics">""")
    sb.append(metric(Lucide.UtensilsCrossed, "green", "Total Meals", totals.totalMeals.toString()))
    sb.append(metric(Lucide.Wallet, "red", "Total Cash Out", rupee(totals.expenses).replaceFirst(".00", "")))
    sb.append(metric(Lucide.Coins, "blue", "Meal Rate", rupee(totals.mealRate), "(per meal)"))
    sb.append(metric(Lucide.Users, "purple", "Active Members", totals.activeMembers.toString()))
    sb.append("</section>")

    sb.append("""<section class="pr-row pr-row-2"><div class="pr-panel">""")
    sb.append(panelTitle(Lucide.ChartNoAxesColumn, "Meal Distribution", "(Member-wise)"))
    if (byMeals.isEmpty()) {
        sb.append("""<p class="pr-muted">No meals recorded.</p>""")
    } else {
        sb.append("""<ul class="pr-bars">""")
        byMeals.forEach {
            val width = jsNumber(it.mealCount.toDouble() / maxMeals * 100)
            sb.append("""<li><span>${h(it.name)}</span><span class="pr-bar"><span style="width: $width%"></span></span><strong>${it.mealCount}</strong></li>""")
        }
        sb.append("</ul>")
    }
    sb.append("""</div><div class="pr-panel">""")
    sb.append(panelTitle(Lucide.PieChart, "Meal Share", "(This Month)"))
    if (withMeals.isEmpty()) {
        sb.append("""<p class="pr-muted">No meals recorded.</p>""")
    } else {
        val slices = withMeals.mapIndexed { index, member -> member.mealCount.toDouble() to PALETTE_HEX[index % PALETTE_HEX.size] }
        sb.append("""<div class="pr-share">""")
        sb.append(donutSvg(slices, totals.totalMeals.toDouble(), totals.totalMeals.toString(), "Total Meals"))
        sb.append("""<ul class="pr-legend">""")
        withMeals.forEachIndexed { index, member ->
            val percent = if (totals.totalMeals > 0) member.mealCount.toDouble() / totals.totalMeals * 100 else 0.0
            sb.append(
                """<li><i style="background: ${PALETTE_HEX[index % PALETTE_HEX.size]}"></i><span>${h(member.name)}</span>""" +
                    "<b>${fixed(percent, 2)}%</b><em>(${member.mealCount})</em></li>",
            )
        }
        sb.append("</ul></div>")
    }
    sb.append("</div></section>")

    sb.append("""<section class="pr-row pr-row-3"><div class="pr-panel">""")
    sb.append(panelTitle(Lucide.Coins, "Member-wise Meal Cost and Payment"))
    sb.append("""<table class="pr-table"><thead><tr><th>#</th><th>Member</th><th>Meal Count</th><th>Meal Cost (₹)</th><th>Amount Given (₹)</th><th>Net (₹)</th></tr></thead><tbody>""")
    members.forEachIndexed { index, member ->
        val tone = if (member.due < 0) "is-owes" else if (member.due > 0) "is-credit" else ""
        sb.append(
            "<tr><td>${index + 1}</td><td>${h(member.name)}</td><td>${member.mealCount}</td>" +
                "<td>${money(member.mealCost)}</td><td>${money(paid(member))}</td>" +
                """<td class="$tone">${if (member.due > 0) "+" else ""}${money(member.due)}</td></tr>""",
        )
    }
    sb.append(
        "</tbody><tfoot><tr><td></td><td>Total</td><td>${members.sumOf { it.mealCount }}</td>" +
            "<td>${money(members.sumOf { it.mealCost })}</td><td>${money(members.sumOf { paid(it) })}</td>" +
            "<td>${money(members.sumOf { it.due })}</td></tr></tfoot></table>",
    )
    sb.append("""</div><div class="pr-panel">""")
    sb.append(panelTitle(Lucide.Scale, "Settlement Summary"))
    fun settle(kind: String, arrow: Lucide, title: String, total: Double, list: List<SummaryMember>, amount: (SummaryMember) -> Double) {
        sb.append("""<div class="pr-settle $kind"><h3>${icon(arrow, 16)}${h(title)}<strong>${rupee(total)}</strong></h3>""")
        if (list.isEmpty()) {
            sb.append("""<p class="pr-muted">Nobody</p>""")
        } else {
            sb.append("<ul>")
            list.forEach { sb.append("<li><span>${h(it.name)}</span><span>${rupee(amount(it))}</span></li>") }
            sb.append("</ul>")
        }
        sb.append("</div>")
    }
    settle("is-give", Lucide.ArrowRight, "Have to Give (Due)", giveTotal, toGive) { abs(it.due) }
    settle("is-get", Lucide.ArrowLeft, "Will Get Back (Receivable)", getTotal, toGet) { it.due }
    sb.append("</div></section>")

    sb.append("""<section class="pr-row pr-row-4"><div class="pr-panel">""")
    sb.append(panelTitle(Lucide.Lightbulb, "Key Insights"))
    sb.append("""<div class="pr-insights">""")
    sb.append(insight(Lucide.Trophy, "green", "Highest Meals", top?.name ?: "—", top?.let { "(${it.mealCount})" } ?: ""))
    sb.append(insight(Lucide.ArrowDown, "red", "Lowest Meals", lowest?.name ?: "—", lowest?.let { "(${it.mealCount})" } ?: ""))
    sb.append(insight(Lucide.Coins, "blue", "Highest Given", topGiver?.name ?: "—", topGiver?.let { "(${rupee(paid(it))})" } ?: ""))
    sb.append(insight(Lucide.HandCoins, "purple", "Highest Due", topDue?.name ?: "—", topDue?.let { "(${rupee(abs(it.due))})" } ?: ""))
    sb.append("</div></div>")
    sb.append("""<div class="pr-panel">""")
    sb.append(panelTitle(Lucide.FileText, "Report Information"))
    sb.append("""<dl class="pr-info">""")
    listOf(
        "Month" to label,
        "Total Members" to totals.memberCount.toString(),
        "Total Meals" to totals.totalMeals.toString(),
        "Total Cash In" to rupee(totals.cashIn),
        "Total Cash Out" to rupee(totals.expenses),
        "Meal Rate" to "${rupee(totals.mealRate)} per meal",
        "Closing Balance" to rupee(totals.balance),
    ).forEach { (term, value) -> sb.append("<dt>${h(term)}</dt><dd>${h(value)}</dd>") }
    sb.append("</dl></div></section>")

    sb.append("""<footer class="pr-foot"><div class="pr-notes"><strong>Notes:</strong><ul>""")
    sb.append(
        "<li>Meal rate is calculated as: Total Cash Out ÷ Total Meals = ₹ ${plainAmount(totals.expenses)} ÷ " +
            "${totals.totalMeals} = ₹ ${plainAmount(totals.mealRate)}.</li>",
    )
    sb.append("<li>Net amount = Amount Given – Meal Cost (positive = will get back, negative = have to give).</li>")
    if (hasCleared) sb.append("<li>Amount Given includes dues an admin or fund manager has cleared for the month.</li>")
    sb.append(
        "<li>Total “Have to Give” is ${rupee(giveTotal)} and total “Will Get Back” is ${rupee(getTotal)}" +
            (if (abs(giveTotal - getTotal) < 0.01) " (reconciled)." else "; the difference is the mess's cash balance for the month.") +
            "</li>",
    )
    sb.append("""</ul></div><div class="pr-generated"><span>Generated by</span><strong>MessWise</strong><small>Mess Management System</small></div></footer>""")
    sb.append("</article></body></html>")
    return sb.toString()
}

// The WebView has to outlive the print dialog, so the last one is kept here.
@SuppressLint("StaticFieldLeak")
private var printView: WebView? = null

/** Opens the system print dialog with the report; "Save as PDF" produces the PDF. */
fun printReport(context: Context, summary: MonthlySummary) {
    val jobName = "MessWise report ${monthLabel(summary.month)}"
    val view = WebView(context)
    printView = view
    view.webViewClient = object : WebViewClient() {
        override fun onPageFinished(webView: WebView, url: String?) {
            val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()
            manager.print(jobName, webView.createPrintDocumentAdapter(jobName), attributes)
        }
    }
    view.loadDataWithBaseURL("file:///android_asset/", buildPrintHtml(context, summary), "text/html", "utf-8", null)
}

/**
 * Saves a text file to Downloads. Before Android 10 that needs a storage permission,
 * so it returns false there (and on failure) and the caller shares the file instead.
 */
fun saveToDownloads(context: Context, filename: String, text: String, mime: String): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    return runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, filename)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: error("No download location")
        resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } ?: error("Unable to write")
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        true
    }.getOrDefault(false)
}

/** Saves to Downloads, or opens the share sheet when that is not possible. Returns a notice to show. */
fun downloadReport(context: Context, filename: String, text: String, mime: String): String? {
    if (saveToDownloads(context, filename, text, mime)) return "Saved $filename to Downloads."
    shareFile(context, filename, text, mime)
    return null
}

/** Shares a report as a file through the system share sheet. */
fun shareFile(context: Context, filename: String, text: String, mime: String) {
    val dir = File(context.cacheDir, "reports").apply { mkdirs() }
    val file = File(dir, filename).apply { writeText(text) }
    val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND)
        .setType(mime)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(intent, filename))
}

fun shareText(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, title)
        .putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(intent, title))
}

fun openWhatsApp(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=" + Uri.encode(text)))
    context.startActivity(intent)
}

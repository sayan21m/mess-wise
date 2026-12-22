package com.srtech.messwise.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

val IN: Locale = Locale("en", "IN")

/** Indian digit grouping: 12,34,567. */
private fun groupIndian(whole: String): String {
    if (whole.length <= 3) return whole
    val last = whole.takeLast(3)
    val rest = whole.dropLast(3)
    val chunks = rest.reversed().chunked(2).joinToString(",").reversed()
    return "$chunks,$last"
}

private fun grouped(value: Double, decimals: Int): String {
    val rounded = BigDecimal(abs(value)).setScale(decimals, RoundingMode.HALF_UP).toPlainString()
    val whole = rounded.substringBefore('.')
    val fraction = if (decimals > 0) "." + rounded.substringAfter('.') else ""
    return groupIndian(whole) + fraction
}

/** Same output as Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", minimumFractionDigits: 0, maximumFractionDigits }). */
fun inr(value: Double, decimals: Int = 2): String {
    var text = grouped(value, decimals)
    if (text.contains('.')) text = text.trimEnd('0').trimEnd('.')
    val negative = value < 0 && text.any { it in '1'..'9' }
    return (if (negative) "-₹" else "₹") + text
}

/** Intl.NumberFormat("en-IN", { minimumFractionDigits: 2, maximumFractionDigits: 2 }). */
fun money(value: Double): String {
    val text = grouped(value, 2)
    return if (value < 0 && text.any { it in '1'..'9' }) "-$text" else text
}

/** money() with a "₹ " prefix, like the PDF report. */
fun rupee(value: Double): String = "₹ " + money(value)

/** Whole rupees stay whole (784), anything else keeps two decimals (934.87). */
fun plainAmount(value: Double): String {
    val rounded = (value * 100).roundToLong() / 100.0
    return if (rounded == Math.floor(rounded)) rounded.toLong().toString() else String.format(Locale.US, "%.2f", rounded)
}

/** Mirrors JavaScript's String(number) for the values the API returns. */
fun jsNumber(value: Double): String =
    if (value == Math.floor(value) && abs(value) < 1e15) value.toLong().toString()
    else BigDecimal(value.toString()).stripTrailingZeros().toPlainString()

fun groupedInt(value: Int): String = (if (value < 0) "-" else "") + groupIndian(abs(value).toString())

fun fixed(value: Double, decimals: Int): String = String.format(Locale.US, "%.${decimals}f", value)

// --- Dates ---

private fun fmt(pattern: String, utc: Boolean = false) = SimpleDateFormat(pattern, IN).apply {
    if (utc) timeZone = TimeZone.getTimeZone("UTC")
}

/** Parses the API's ISO timestamps ("2026-12-21T06:30:00.000Z") or plain dates. */
fun parseIso(value: String?): Date? {
    if (value.isNullOrBlank()) return null
    return runCatching {
        if (value.length >= 19 && value[10] == 'T') fmt("yyyy-MM-dd'T'HH:mm:ss", utc = true).parse(value.take(19))
        else fmt("yyyy-MM-dd").parse(value.take(10))
    }.getOrNull()
}

fun dayKeyOf(date: Date): String = fmt("yyyy-MM-dd").format(date)
fun monthKeyOf(date: Date): String = fmt("yyyy-MM").format(date)
fun todayKey(): String = dayKeyOf(Date())
fun thisMonthKey(): String = monthKeyOf(Date())

fun dateOfKey(key: String): Date {
    val parts = key.split("-").map { it.toIntOrNull() ?: 1 }
    return Calendar.getInstance().apply {
        clear()
        set(parts[0], (parts.getOrElse(1) { 1 }) - 1, parts.getOrElse(2) { 1 }, 0, 0, 0)
    }.time
}

fun shiftMonth(key: String, delta: Int): String {
    val cal = Calendar.getInstance().apply { time = dateOfKey(key); add(Calendar.MONTH, delta) }
    return monthKeyOf(cal.time)
}

fun shiftDay(key: String, delta: Int): String {
    val cal = Calendar.getInstance().apply { time = dateOfKey(key); add(Calendar.DAY_OF_MONTH, delta) }
    return dayKeyOf(cal.time)
}

fun daysInMonth(key: String): Int =
    Calendar.getInstance().apply { time = dateOfKey(key) }.getActualMaximum(Calendar.DAY_OF_MONTH)

/** "December 2026" */
fun monthLabel(key: String): String = fmt("MMMM yyyy").format(dateOfKey(key))

/** "Dec 2026" */
fun monthShortLabel(key: String): String = fmt("MMM yyyy").format(dateOfKey(key))

/** "Dec" */
fun shortMonthName(key: String): String = fmt("MMM").format(dateOfKey(key))

/** "21 Dec 2026" for an API timestamp. */
fun dateLabel(value: String?): String = parseIso(value)?.let { fmt("dd MMM yyyy").format(it) } ?: "—"

fun dateLabel(date: Date): String = fmt("dd MMM yyyy").format(date)

/** Local calendar day of an API timestamp. */
fun localDayKey(value: String?): String? = parseIso(value)?.let(::dayKeyOf)

/** The noon of a local day as an ISO timestamp, so time zones never move it to another date. */
fun noonIso(dayKey: String): String {
    val cal = Calendar.getInstance().apply { time = dateOfKey(dayKey); set(Calendar.HOUR_OF_DAY, 12) }
    return fmt("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", utc = true).format(cal.time)
}

/** "Mon, 21 Dec" */
fun todayLongLabel(): String = fmt("EEE, d MMM").format(Date())

/** "21 Dec 2026, 5:20 pm" */
fun dateTimeLabel(date: Date): String =
    fmt("d MMM yyyy, h:mm a").format(date).replace("AM", "am").replace("PM", "pm")

fun dayOfMonth(value: String?): Int =
    parseIso(value)?.let { Calendar.getInstance().apply { time = it }.get(Calendar.DAY_OF_MONTH) } ?: 0

fun percentChange(now: Double, before: Double): Double? =
    if (before == 0.0) null else (now - before) / abs(before) * 100

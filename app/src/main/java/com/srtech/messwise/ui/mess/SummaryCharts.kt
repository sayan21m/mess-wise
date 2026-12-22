package com.srtech.messwise.ui.mess

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.srtech.messwise.data.MonthlySummary
import com.srtech.messwise.ui.components.ControlShape
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.inr
import com.srtech.messwise.util.jsNumber
import com.srtech.messwise.util.shortMonthName
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

val PALETTE = listOf(
    0xFF58B768, 0xFFF2C94C, 0xFFF4929F, 0xFF8FCF9A, 0xFF4AA3F0, 0xFF7FC4EA,
    0xFFF6C58A, 0xFFB9B9B9, 0xFFF7B6C0, 0xFFA99BE0, 0xFF2BB3A3, 0xFFF29B4C,
).map { Color(it) }

val PALETTE_HEX = listOf(
    "#58b768", "#f2c94c", "#f4929f", "#8fcf9a", "#4aa3f0", "#7fc4ea",
    "#f6c58a", "#b9b9b9", "#f7b6c0", "#a99be0", "#2bb3a3", "#f29b4c",
)

private val IN_COLOR = Color(0xFF58B768)
private val OUT_COLOR = Color(0xFFF27D7D)

private const val WIDTH = 640f
private const val HEIGHT = 270f
private const val PAD_TOP = 18f
private const val PAD_RIGHT = 16f
private const val PAD_BOTTOM = 30f
private const val PAD_LEFT = 46f

private fun niceStep(raw: Double): Double {
    val magnitude = 10.0.pow(floor(log10(raw)))
    val fraction = raw / magnitude
    val factor = listOf(1.0, 2.0, 2.5, 5.0, 10.0).firstOrNull { fraction <= it } ?: 10.0
    return factor * magnitude
}

private fun axisLabel(value: Double): String = when {
    value == 0.0 -> "0"
    abs(value) >= 1000 -> "${jsNumber(value / 1000)}K"
    else -> jsNumber(value)
}

/** Daily bars (cash in / cash out) with the running balance drawn as a line on top. */
@Composable
fun CashFlowChart(summary: MonthlySummary) {
    val measurer = rememberTextMeasurer()
    var hover by remember(summary) { mutableStateOf<Int?>(null) }
    val daily = summary.daily
    val days = maxOf(1, summary.days)

    val top = maxOf(100.0, daily.maxOfOrNull { maxOf(it.balance, it.cashIn, it.cashOut) } ?: 0.0)
    val bottom = minOf(0.0, daily.minOfOrNull { it.balance } ?: 0.0)
    val step = niceStep((top - bottom) / 5)
    val maxV = ceil(top / step) * step
    val minV = floor(bottom / step) * step
    val plotWidth = WIDTH - PAD_LEFT - PAD_RIGHT
    val plotHeight = HEIGHT - PAD_TOP - PAD_BOTTOM
    val slot = plotWidth / days
    fun x(day: Int) = PAD_LEFT + slot * (day - 0.5f)
    fun y(value: Double) = (PAD_TOP + plotHeight - ((value - minV) / (maxV - minV)) * plotHeight).toFloat()
    val barWidth = max(2f, min(9f, slot * 0.34f))
    val ticks = generateSequence(minV) { it + step }.takeWhile { it <= maxV + step / 2 }.toList()
    val labelDays = listOf(1, 5, 10, 15, 20, 25, days)
    val monthName = shortMonthName(summary.month)
    val last = daily.lastOrNull()
    val active = hover?.let { day -> daily.firstOrNull { it.day == day } }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widthDp = maxWidth
        Canvas(
            Modifier
                .fillMaxWidth()
                .aspectRatio(WIDTH / HEIGHT)
                .pointerInput(summary) {
                    detectTapGestures { offset ->
                        val vx = offset.x / size.width * WIDTH
                        val day = ((vx - PAD_LEFT) / slot + 0.5f).toInt().coerceIn(1, days)
                        hover = if (hover == day || daily.none { it.day == day }) null else day
                    }
                },
        ) {
            val s = size.width / WIDTH
            fun p(vx: Float, vy: Float) = Offset(vx * s, vy * s)
            fun label(text: String, vx: Float, vy: Float, anchor: Float, style: TextStyle) {
                val layout = measurer.measure(text, style)
                drawText(layout, topLeft = Offset(vx * s - layout.size.width * anchor, vy * s - layout.size.height * 0.78f))
            }
            val axisStyle = TextStyle(color = C.muted, fontSize = max(10.5f * s, 8.5.dp.toPx()).toSp())

            ticks.forEach { value ->
                drawLine(
                    C.line, p(PAD_LEFT, y(value)), p(WIDTH - PAD_RIGHT, y(value)), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * s, 4 * s)),
                )
                label(axisLabel(value), PAD_LEFT - 8, y(value) + 4, 1f, axisStyle)
            }

            if (daily.isNotEmpty()) {
                val area = Path().apply {
                    moveTo(x(1) * s, y(0.0) * s)
                    daily.forEach { lineTo(x(it.day) * s, y(it.balance) * s) }
                    lineTo(x(daily.size) * s, y(0.0) * s)
                    close()
                }
                drawPath(
                    area,
                    Brush.verticalGradient(
                        listOf(C.brand.copy(alpha = 0.18f), C.brand.copy(alpha = 0f)),
                        startY = PAD_TOP * s,
                        endY = (HEIGHT - PAD_BOTTOM) * s,
                    ),
                )
            }

            daily.forEach { item ->
                if (item.cashIn > 0) {
                    drawRoundRect(
                        IN_COLOR.copy(alpha = 0.85f),
                        p(x(item.day) - barWidth - 0.5f, y(item.cashIn)),
                        Size(barWidth * s, max(0f, y(0.0) - y(item.cashIn)) * s),
                        CornerRadius(1.5f * s),
                    )
                }
                if (item.cashOut > 0) {
                    drawRoundRect(
                        OUT_COLOR.copy(alpha = 0.8f),
                        p(x(item.day) + 0.5f, y(item.cashOut)),
                        Size(barWidth * s, max(0f, y(0.0) - y(item.cashOut)) * s),
                        CornerRadius(1.5f * s),
                    )
                }
            }

            if (daily.size > 1) {
                val line = Path().apply {
                    daily.forEachIndexed { index, item ->
                        if (index == 0) moveTo(x(item.day) * s, y(item.balance) * s) else lineTo(x(item.day) * s, y(item.balance) * s)
                    }
                }
                drawPath(line, C.brandDark, style = Stroke(2 * s.coerceAtLeast(0.7f), join = StrokeJoin.Round))
            }
            daily.forEach { item ->
                drawCircle(C.surface, 2.4f * s, p(x(item.day), y(item.balance)))
                drawCircle(C.brandDark, 2.4f * s, p(x(item.day), y(item.balance)), style = Stroke(1.5f * s))
            }

            if (active != null) {
                drawLine(
                    C.muted.copy(alpha = 0.6f), p(x(active.day), PAD_TOP), p(x(active.day), y(minV)), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * s, 3 * s)),
                )
            }

            if (last != null && active == null) {
                val badge = measurer.measure(
                    inr(last.balance, 0),
                    TextStyle(color = C.onFill, fontSize = max(11.5f * s, 9.dp.toPx()).toSp(), fontWeight = FontWeight.Bold),
                )
                val badgeWidth = badge.size.width / s + 18
                val badgeHeight = max(22f, badge.size.height / s + 6)
                val badgeX = min(max(x(last.day) - badgeWidth / 2, PAD_LEFT), WIDTH - badgeWidth - 4)
                val badgeY = y(last.balance) - 8 - badgeHeight
                drawRoundRect(C.fill, p(badgeX, badgeY), Size(badgeWidth * s, badgeHeight * s), CornerRadius(6 * s))
                drawText(
                    badge,
                    topLeft = Offset(
                        (badgeX + badgeWidth / 2) * s - badge.size.width / 2f,
                        (badgeY + badgeHeight / 2) * s - badge.size.height / 2f,
                    ),
                )
                drawCircle(C.brandDark, 4.5f * s, p(x(last.day), y(last.balance)))
                drawCircle(C.surface, 4.5f * s, p(x(last.day), y(last.balance)), style = Stroke(2 * s))
            }

            labelDays.forEach { day -> label("$day $monthName", x(day), HEIGHT - 8, 0.5f, axisStyle) }
        }

        if (active != null) {
            val fraction = x(active.day) / WIDTH
            val tooltipWidth = 168.dp
            val left = if (active.day > days / 2f) widthDp * fraction - tooltipWidth * 1.05f else widthDp * fraction + tooltipWidth * 0.05f
            Column(
                Modifier
                    .offset(x = left.coerceIn(0.dp, (widthDp - tooltipWidth).coerceAtLeast(0.dp)), y = 8.dp)
                    .width(IntrinsicSize.Max)
                    .widthIn(min = tooltipWidth)
                    .then(if (C.isDark) Modifier else Modifier.shadow(6.dp, ControlShape, ambientColor = Color(0x331B432E), spotColor = Color(0x331B432E)))
                    .clip(ControlShape)
                    .background(C.raised)
                    .border(1.dp, C.line, ControlShape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("${active.day} $monthName", style = ts(13f, 700))
                TooltipRow(IN_COLOR, "Cash in", inr(active.cashIn, 0))
                TooltipRow(OUT_COLOR, "Cash out", inr(active.cashOut, 0))
                TooltipRow(C.brandDark, "Balance", inr(active.balance, 0))
            }
        }
    }
}

@Composable
private fun TooltipRow(color: Color, label: String, value: String) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = ts(12f, 400, C.secondary))
        Box(Modifier.weight(1f))
        Text(value, style = ts(12f, 700), modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = ts(12f, 500, C.secondary))
    }
}

data class DonutSlice(val name: String, val amount: Double, val percent: Double, val color: Color)

private const val RADIUS = 72f
private const val CIRCUMFERENCE = (2 * PI * RADIUS).toFloat()

@Composable
fun ExpenseDonut(slices: List<DonutSlice>, total: Double, centerValue: String, centerLabel: String = "Expenses", modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.size(200.dp)) {
        val s = size.width / 200f
        val center = Offset(100 * s, 100 * s)
        val stroke = 30 * s
        drawCircle(C.soft, RADIUS * s, center, style = Stroke(stroke))
        if (total > 0) {
            var offset = 0f
            slices.forEach { item ->
                val length = (item.amount / total).toFloat() * CIRCUMFERENCE
                val gap = if (slices.size > 1) min(2f, length) else 0f
                val sweep = max(0f, length - gap) / CIRCUMFERENCE * 360f
                val start = offset / CIRCUMFERENCE * 360f - 90f
                drawArc(
                    item.color, start, sweep, false,
                    topLeft = Offset(center.x - RADIUS * s, center.y - RADIUS * s),
                    size = Size(2 * RADIUS * s, 2 * RADIUS * s),
                    style = Stroke(stroke, cap = StrokeCap.Butt),
                )
                offset += length
            }
        }
        centerText(measurer, centerValue, center.x, 98 * s, TextStyle(color = C.ink, fontSize = (17 * s).toSp(), fontWeight = FontWeight.Bold))
        centerText(measurer, centerLabel, center.x, 118 * s, TextStyle(color = C.muted, fontSize = (11 * s).toSp()))
    }
}

private fun DrawScope.centerText(measurer: androidx.compose.ui.text.TextMeasurer, text: String, cx: Float, baseline: Float, style: TextStyle) {
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = Offset(cx - layout.size.width / 2f, baseline - layout.firstBaseline))
}

/** The same donut as SVG markup, for the printable report. */
fun donutSvg(slices: List<Pair<Double, String>>, total: Double, centerValue: String, centerLabel: String): String {
    val sb = StringBuilder("""<svg viewBox="0 0 200 200" class="sum-donut" role="img" aria-label="Expense breakdown">""")
    sb.append("""<circle cx="100" cy="100" r="$RADIUS" class="sum-donut-track"/>""")
    if (total > 0) {
        var offset = 0.0
        slices.forEach { (amount, color) ->
            val length = amount / total * CIRCUMFERENCE
            val gap = if (slices.size > 1) min(2.0, length) else 0.0
            sb.append(
                """<circle cx="100" cy="100" r="$RADIUS" fill="none" stroke="$color" stroke-width="30" """ +
                    """stroke-dasharray="${max(0.0, length - gap)} $CIRCUMFERENCE" stroke-dashoffset="${-offset}" transform="rotate(-90 100 100)"/>""",
            )
            offset += length
        }
    }
    sb.append("""<text x="100" y="98" text-anchor="middle" class="sum-donut-value">${escapeHtml(centerValue)}</text>""")
    sb.append("""<text x="100" y="118" text-anchor="middle" class="sum-donut-label">${escapeHtml(centerLabel)}</text>""")
    sb.append("</svg>")
    return sb.toString()
}

fun escapeHtml(text: String): String =
    text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

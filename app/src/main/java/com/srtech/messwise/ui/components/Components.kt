package com.srtech.messwise.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Dim
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts

val ControlShape = RoundedCornerShape(Dim.radiusControl)
val PanelShape = RoundedCornerShape(Dim.radiusPanel)
val Pill = RoundedCornerShape(999.dp)

/** Clickable without the Material ripple, like a plain web button. */
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier = composedTap(enabled, onClick)

@Suppress("ModifierFactoryUnreferencedReceiver")
private fun Modifier.composedTap(enabled: Boolean, onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(enabled = enabled, interactionSource = null, indication = null, onClick = onClick))

fun Modifier.panelShadow(shape: Shape = PanelShape): Modifier =
    shadow(3.dp, shape, ambientColor = Color(0x331B432E), spotColor = Color(0x331B432E))

/** .mess-card */
@Composable
fun MessCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(24.dp),
    background: Brush? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .panelShadow()
            .clip(PanelShape)
            .then(if (background != null) Modifier.background(background) else Modifier.background(C.surface))
            .border(1.dp, C.line, PanelShape)
            .padding(padding),
        content = content,
    )
}

/** .mess-card-title: icon + h2, optional trailing chip. */
@Composable
fun CardTitle(
    icon: Lucide?,
    title: String,
    modifier: Modifier = Modifier,
    iconTint: Color = C.ink,
    bottom: Dp = 16.dp,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(bottom = bottom),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) LIcon(icon, 22.dp, iconTint)
        Text(title, style = ts(18f, 700), modifier = Modifier.weight(1f, fill = trailing == null))
        if (trailing != null) {
            Spacer(Modifier.weight(0.001f))
            trailing()
        }
    }
}

/** .mess-chip */
@Composable
fun Chip(text: String, color: Color = C.secondary, background: Color = C.soft) {
    Text(
        text,
        style = ts(12f, 600, color),
        maxLines = 1,
        modifier = Modifier.clip(Pill).background(background).padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

/** .tx-pill */
@Composable
fun TxPill(text: String, up: Boolean? = null, icon: Lucide? = null, modifier: Modifier = Modifier) {
    val (fg, bg) = when (up) {
        true -> C.brandDark to C.brandSoft
        false -> C.danger to C.dangerSoft
        null -> C.secondary to C.soft
    }
    Row(
        modifier.clip(Pill).background(bg).padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) LIcon(icon, 12.dp, fg)
        Text(text, style = ts(11f, 600, fg))
    }
}

/** .mess-alert */
@Composable
fun Alert(text: String, success: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        text,
        style = ts(13f, 400, if (success) C.brandDark else C.danger, lineHeight = 1.45f),
        modifier = modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .background(if (success) C.brandSoft else C.dangerSoft)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
fun Spinner(size: Dp = 20.dp, track: Color = C.brandSoft, color: Color = C.brand, stroke: Dp = 3.dp) {
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart), label = "angle",
    )
    Canvas(Modifier.size(size).rotate(angle)) {
        val width = stroke.toPx()
        val inset = width / 2
        val arcSize = Size(this.size.width - width, this.size.height - width)
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(width))
        drawArc(color, -90f, 90f, false, Offset(inset, inset), arcSize, style = Stroke(width))
    }
}

@Composable
fun SpinningIcon(icon: Lucide = Lucide.LoaderCircle, size: Dp = 18.dp, tint: Color = Color.Unspecified) {
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(
        0f, 360f, infiniteRepeatable(tween(850, easing = LinearEasing), RepeatMode.Restart), label = "angle",
    )
    LIcon(icon, size, tint, Modifier.rotate(angle))
}

/** .mess-loading */
@Composable
fun Loading(text: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Spinner()
        Text(text, style = ts(15f, 400, C.secondary))
    }
}

/** .mess-progress / .tx-bar */
@Composable
fun ProgressBar(fraction: Float, height: Dp = 10.dp, track: Color = C.line, fill: Color = C.brand, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(height).clip(Pill).background(track)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(Pill)
                .background(fill),
        )
    }
}

/** .mess-empty */
@Composable
fun EmptyState(icon: Lucide, title: String, text: String, note: String? = null, action: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(80.dp).clip(CircleShape).background(C.brandSoft), contentAlignment = Alignment.Center) {
            LIcon(icon, 36.dp, C.brand)
        }
        Text(title, style = ts(20f, 700), textAlign = TextAlign.Center)
        Text(text, style = ts(15f, 400, C.secondary, lineHeight = 1.6f), textAlign = TextAlign.Center)
        if (note != null) Text(note, style = ts(15f, 600, C.brandDark, lineHeight = 1.6f), textAlign = TextAlign.Center)
        action?.invoke()
    }
}

// --- Buttons ---

enum class ButtonKind { Primary, Secondary, Danger, BrandDark, SoftBrand }

@Composable
fun MessButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    icon: Lucide? = null,
    trailingIcon: Lucide? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = Dim.control,
    horizontalPadding: Dp = 24.dp,
    fontSize: Float = 14f,
) {
    val (baseFg, baseBg, baseBorder) = when (kind) {
        ButtonKind.Primary -> Triple(Color.White, C.brand, null)
        ButtonKind.Secondary -> Triple(C.ink, C.surface, C.line)
        ButtonKind.Danger -> Triple(Color.White, C.danger, null)
        ButtonKind.BrandDark -> Triple(Color.White, C.brandDark, C.brandDark)
        ButtonKind.SoftBrand -> Triple(C.brandDark, C.brandSoft, Color(0xFFB9DEC9))
    }
    // opacity: 0.6 when disabled, applied to the colours rather than through a layer.
    fun faded(color: Color) = if (enabled) color else color.copy(alpha = 0.6f).compositeOver(C.canvas)
    val bg = faded(baseBg)
    val fg = if (enabled) baseFg else baseFg.copy(alpha = 0.6f).compositeOver(bg)
    val border = baseBorder?.let(::faded)
    val active = enabled && !loading
    Row(
        modifier
            .heightIn(min = height)
            .clip(ControlShape)
            .background(bg)
            .then(if (border != null) Modifier.border(1.dp, border, ControlShape) else Modifier)
            .clickable(enabled = active, onClick = onClick)
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (loading) SpinningIcon(size = 16.dp, tint = fg)
        else if (icon != null) LIcon(icon, 18.dp, fg)
        Text(text, style = ts(fontSize, 600, fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) LIcon(trailingIcon, 18.dp, fg)
    }
}

/** .mess-icon-button */
@Composable
fun IconCircleButton(icon: Lucide, onClick: () -> Unit, size: Dp = Dim.control, iconSize: Dp = 18.dp, bordered: Boolean = true, dot: Boolean = false) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (bordered) C.surface else Color.Transparent)
            .then(if (bordered) Modifier.border(1.dp, C.line, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        LIcon(icon, iconSize, C.ink)
        if (dot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 10.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(C.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(C.brand),
            )
        }
    }
}

// --- Avatars ---

val AvatarGreen = C.brandDark
val AvatarBlue = Color(0xFF3B82D6)
val AvatarPurple = Color(0xFF7C5CC4)
val AvatarAmber = Color(0xFFE08A3C)
val AvatarTeal = Color(0xFF2AA39A)

@Composable
fun Avatar(initials: String, color: Color, size: Dp = 36.dp, fontSize: Float = 12f) {
    Box(Modifier.size(size).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(initials, style = ts(fontSize, 700, Color.White))
    }
}

fun initialsOf(first: String?, last: String?, mail: String?): String {
    val letters = listOfNotNull(first, last).filter { it.isNotBlank() }.joinToString("") { it.first().uppercase() }
    return letters.ifEmpty { (mail?.firstOrNull() ?: 'M').uppercase() }
}

// --- Forms ---

@Composable
fun FormLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = ts(13f, 600), modifier = modifier.padding(top = 8.dp))
}

/** .mess-form input */
@Composable
fun FormInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    leadingIcon: Lucide? = null,
    background: Color = C.field,
    trailing: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = ControlShape
    Box(
        modifier
            .fillMaxWidth()
            .height(Dim.control)
            .clip(shape)
            .background(background)
            .border(1.dp, if (focused) C.brand else C.line, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.padding(start = if (leadingIcon != null) 14.dp else 16.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (leadingIcon != null) LIcon(leadingIcon, 18.dp, C.muted)
            Box(Modifier.weight(1f)) {
                if (onClick != null) {
                    Text(value.ifEmpty { placeholder }, style = ts(15f, 400, if (value.isEmpty()) C.muted else C.ink), maxLines = 1)
                } else {
                    if (value.isEmpty()) Text(placeholder, style = ts(15f, 400, C.muted), maxLines = 1)
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        textStyle = ts(15f, 400, C.ink),
                        cursorBrush = SolidColor(C.brandDark),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

/** .mess-form select / .mb-filter, rendered as a dropdown menu. */
@Composable
fun <T> FormSelect(
    value: T,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: Lucide? = null,
    background: Color = C.field,
    fontWeight: Int = 400,
    fontSize: Float = 15f,
    height: Dp = Dim.control,
    enabled: Boolean = true,
    placeholder: String = "",
) {
    var open by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == value }?.second ?: placeholder
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .clip(ControlShape)
                .background(background)
                .border(1.dp, if (open) C.brand else C.line, ControlShape)
                .clickable(enabled = enabled) { open = true }
                .padding(start = if (leadingIcon != null) 14.dp else 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val dim = if (enabled) 1f else 0.6f
            if (leadingIcon != null) LIcon(leadingIcon, 18.dp, C.secondary.copy(alpha = dim))
            Text(
                label,
                style = ts(fontSize, fontWeight, (if (options.any { it.first == value }) C.ink else C.muted).copy(alpha = dim)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            LIcon(Lucide.ChevronDown, 16.dp, C.secondary.copy(alpha = dim))
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = C.surface,
            shape = ControlShape,
            border = BorderStroke(1.dp, C.line),
            offset = DpOffset(0.dp, 4.dp),
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            options.forEach { (key, text) ->
                val selected = key == value
                DropdownMenuItem(
                    text = { Text(text, style = ts(14f, if (selected) 600 else 400, if (selected) C.brandDark else C.ink)) },
                    onClick = {
                        open = false
                        onSelect(key)
                    },
                    trailingIcon = if (selected) ({ LIcon(Lucide.Check, 16.dp, C.brandDark) }) else null,
                    modifier = Modifier.background(if (selected) C.brandSoft else Color.Transparent),
                )
            }
        }
    }
}

/** A date input (yyyy-MM-dd value) that opens a calendar; days after [maxKey] cannot be picked. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DateField(value: String, onChange: (String) -> Unit, maxKey: String? = null, minKey: String? = null) {
    var open by remember { mutableStateOf(false) }
    val utc = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
    }
    fun millis(key: String?): Long? = key?.let { runCatching { utc.parse(it)?.time }.getOrNull() }
    val shown = value.split("-").takeIf { it.size == 3 }?.let { "${it[2]}/${it[1]}/${it[0]}" } ?: ""

    FormInput(
        value = shown,
        onValueChange = {},
        placeholder = "dd/mm/yyyy",
        onClick = { open = true },
        trailing = { LIcon(Lucide.CalendarDays, 18.dp, C.secondary) },
    )
    if (open) {
        val maxMillis = millis(maxKey)
        val minMillis = millis(minKey)
        val state = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = millis(value),
            selectableDates = object : androidx.compose.material3.SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    (maxMillis == null || utcTimeMillis <= maxMillis) && (minMillis == null || utcTimeMillis >= minMillis)
            },
        )
        val colors = androidx.compose.material3.DatePickerDefaults.colors(
            containerColor = C.surface,
            selectedDayContainerColor = C.brandDark,
            todayDateBorderColor = C.brandDark,
            todayContentColor = C.brandDark,
            selectedYearContainerColor = C.brandDark,
        )
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(utc.format(java.util.Date(it))) }
                    open = false
                }) { Text("OK", style = ts(14f, 600, C.brandDark)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { open = false }) { Text("Cancel", style = ts(14f, 600, C.secondary)) }
            },
            colors = colors,
        ) {
            androidx.compose.material3.DatePicker(state = state, colors = colors)
        }
    }
}

// --- Dialog ---

/** .mess-dialog with the X close button. */
@Composable
fun MessDialog(
    title: String,
    onClose: () -> Unit,
    maxWidth: Dp = 416.dp,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .shadow(24.dp, PanelShape, ambientColor = Color(0x551B432E), spotColor = Color(0x551B432E))
                    .clip(PanelShape)
                    .background(C.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = ts(20f, 700), modifier = Modifier.weight(1f))
                    if (dismissible) IconCircleButton(Lucide.X, onClose)
                }
                content()
            }
        }
    }
}

@Composable
fun DialogLead(text: String) {
    Text(text, style = ts(13f, 400, C.secondary, lineHeight = 1.5f), modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
fun DialogActions(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// --- Popover ---

/** .mess-popover: a white panel that drops below its trigger, aligned to its right edge. */
@Composable
fun PopoverMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    width: Dp = 288.dp,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = C.surface,
        shape = PanelShape,
        border = BorderStroke(1.dp, C.line),
        shadowElevation = 12.dp,
        offset = DpOffset(0.dp, 8.dp),
        modifier = Modifier.width(width),
    ) {
        Column(Modifier.padding(horizontal = padding, vertical = padding - 8.dp), content = content)
    }
}

@Composable
fun MenuAction(icon: Lucide, text: String, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LIcon(icon, 16.dp, if (danger) C.danger else C.ink)
        Text(text, style = ts(13f, 400, if (danger) C.danger else C.ink))
    }
}

// --- Stat card ---

/** .mess-card.mess-stat */
@Composable
fun StatCard(
    icon: Lucide,
    tone: Tone,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = C.ink,
    hint: String? = null,
    background: Brush? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    MessCard(modifier, padding = PaddingValues(16.dp), background = background) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ToneIcon(icon, tone, 52.dp, 24.dp)
            Column(Modifier.weight(1f)) {
                Text(label, style = ts(13f, 500, C.secondary), modifier = Modifier.padding(bottom = 4.dp))
                Text(value, style = ts(24f, 700, valueColor, lineHeight = 1.2f))
                if (hint != null) Text(hint, style = ts(12f, 400, C.muted), modifier = Modifier.padding(top = 4.dp))
                footer?.invoke()
            }
        }
    }
}

@Composable
fun ToneIcon(icon: Lucide, tone: Tone, size: Dp = 52.dp, iconSize: Dp = 24.dp, shape: Shape = ControlShape) {
    Box(Modifier.size(size).clip(shape).background(tone.bg), contentAlignment = Alignment.Center) {
        LIcon(icon, iconSize, tone.fg)
    }
}

@Composable
fun BoxScope.Centered(content: @Composable () -> Unit) {
    Box(Modifier.align(Alignment.Center)) { content() }
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(text, style = ts(13f, 400, C.muted, lineHeight = 1.5f), modifier = modifier, textAlign = textAlign)
}

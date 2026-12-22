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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.Dim
import com.srtech.messwise.ui.theme.Tone
import com.srtech.messwise.ui.theme.ts
import com.srtech.messwise.util.monthLabel
import com.srtech.messwise.util.shiftMonth

val ControlShape = RoundedCornerShape(Dim.radiusControl)
val PanelShape = RoundedCornerShape(Dim.radiusPanel)
val Pill = RoundedCornerShape(999.dp)

/** Clickable without the ripple, for decorative tap targets. */
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(enabled = enabled, interactionSource = null, indication = null, onClick = onClick))

/** A soft card shadow in light mode; dark surfaces rely on their border instead. */
fun Modifier.panelShadow(shape: Shape = PanelShape): Modifier =
    if (C.isDark) this else shadow(2.dp, shape, ambientColor = Color(0x2E1B432E), spotColor = Color(0x2E1B432E))

// --- Cards and sections ---

@Composable
fun MessCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    background: Brush? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .panelShadow()
            .clip(PanelShape)
            .then(if (background != null) Modifier.background(background) else Modifier.background(C.surface))
            .border(1.dp, C.line, PanelShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** Icon + title row at the top of a card, with an optional trailing element. */
@Composable
fun CardTitle(
    icon: Lucide?,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    bottom: Dp = 12.dp,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(bottom = bottom),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) LIcon(icon, 20.dp, C.brand)
        Column(Modifier.weight(1f)) {
            Text(title, style = ts(16f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = ts(12f, 400, C.muted))
        }
        trailing?.invoke(this)
    }
}

/** A section heading between cards, with an optional text action such as "See all". */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = ts(16f, 700), modifier = Modifier.weight(1f))
        if (action != null && onAction != null) TextAction(action, onAction)
    }
}

@Composable
fun TextAction(text: String, onClick: () -> Unit, color: Color = C.brandDark, icon: Lucide? = null) {
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .clip(Pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) LIcon(icon, 16.dp, color)
        Text(text, style = ts(14f, 600, color))
    }
}

/** A row inside a list card: leading visual, two lines of text, and trailing content. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleMaxLines: Int = 1,
    subtitleMaxLines: Int = 1,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (titleContent != null) titleContent()
            else Text(title, style = ts(15f, 600), maxLines = titleMaxLines, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrEmpty()) {
                Text(subtitle, style = ts(13f, 400, C.secondary), maxLines = subtitleMaxLines, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun RowDivider(start: Dp = 16.dp) {
    Box(Modifier.padding(start = start).fillMaxWidth().height(1.dp).background(C.line))
}

/** A rounded square icon tinted with a tone, used as a list or tile leading visual. */
@Composable
fun ToneIcon(icon: Lucide, tone: Tone, size: Dp = 40.dp, iconSize: Dp = 20.dp, shape: Shape = ControlShape) {
    Box(Modifier.size(size).clip(shape).background(tone.bg), contentAlignment = Alignment.Center) {
        LIcon(icon, iconSize, tone.fg)
    }
}

/** A compact metric tile; lay two side by side with [TileRow]. */
@Composable
fun StatTile(
    icon: Lucide,
    tone: Tone,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = C.ink,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
) {
    MessCard(modifier, padding = PaddingValues(14.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToneIcon(icon, tone, 32.dp, 17.dp, RoundedCornerShape(10.dp))
            Text(label, style = ts(12f, 600, C.secondary), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        Text(
            value,
            style = ts(20f, 700, valueColor, lineHeight = 1.2f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 10.dp),
        )
        if (hint != null) Text(hint, style = ts(12f, 400, C.muted), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun TileRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dim.gap), content = content)
}

/** A small rounded label. */
@Composable
fun Chip(text: String, color: Color = C.secondary, background: Color = C.soft, icon: Lucide? = null) {
    Row(
        Modifier.clip(Pill).background(background).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) LIcon(icon, 13.dp, color)
        Text(text, style = ts(12f, 600, color), maxLines = 1)
    }
}

/** A trend pill: green when [up] is true, red when false, neutral when null. */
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
        Text(text, style = ts(11f, 600, fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Inline error (or success) message. */
@Composable
fun Alert(text: String, success: Boolean = false, modifier: Modifier = Modifier) {
    val fg = if (success) C.brandDark else C.danger
    Row(
        modifier
            .fillMaxWidth()
            .clip(ControlShape)
            .background(if (success) C.brandSoft else C.dangerSoft)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LIcon(if (success) Lucide.CircleCheck else Lucide.CircleAlert, 18.dp, fg, Modifier.padding(top = 1.dp))
        Text(text, style = ts(13f, 400, fg, lineHeight = 1.45f))
    }
}

// --- Progress ---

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

@Composable
fun Loading(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        Spinner()
        Text(text, style = ts(14f, 400, C.secondary))
    }
}

@Composable
fun ProgressBar(fraction: Float, height: Dp = 8.dp, track: Color = C.line, fill: Color = C.brand, modifier: Modifier = Modifier) {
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

@Composable
fun EmptyState(icon: Lucide, title: String, text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(C.brandSoft), contentAlignment = Alignment.Center) {
            LIcon(icon, 28.dp, C.brand)
        }
        Text(title, style = ts(17f, 700), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        Text(text, style = ts(14f, 400, C.secondary, lineHeight = 1.5f), textAlign = TextAlign.Center)
        if (action != null) Box(Modifier.padding(top = 8.dp)) { action() }
    }
}

// --- Buttons ---

enum class ButtonKind { Primary, Secondary, Danger, BrandDark, SoftBrand, Text }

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
    horizontalPadding: Dp = 20.dp,
    fontSize: Float = 15f,
) {
    val dangerFill = if (C.isDark) Color(0xFFB54545) else C.danger
    val (baseFg, baseBg, baseBorder) = when (kind) {
        ButtonKind.Primary -> Triple(C.onFill, C.fillAccent, null)
        ButtonKind.BrandDark -> Triple(C.onFill, C.fill, null)
        ButtonKind.Secondary -> Triple(C.ink, C.surface, C.outline.copy(alpha = 0.6f))
        ButtonKind.Danger -> Triple(Color.White, dangerFill, null)
        ButtonKind.SoftBrand -> Triple(C.brandDark, C.brandSoft, null)
        ButtonKind.Text -> Triple(C.brandDark, Color.Transparent, null)
    }
    val active = enabled && !loading
    fun faded(color: Color) = if (enabled || color.alpha == 0f) color else color.copy(alpha = 0.5f).compositeOver(C.canvas)
    val bg = faded(baseBg)
    val fg = if (enabled) baseFg else baseFg.copy(alpha = 0.55f)
    val border = baseBorder?.let(::faded)
    Row(
        modifier
            .heightIn(min = height)
            .clip(ControlShape)
            .background(bg)
            .then(if (border != null) Modifier.border(1.dp, border, ControlShape) else Modifier)
            .clickable(enabled = active, onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (loading) SpinningIcon(size = 18.dp, tint = fg)
        else if (icon != null) LIcon(icon, 18.dp, fg)
        Text(text, style = ts(fontSize, 600, fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (trailingIcon != null) LIcon(trailingIcon, 18.dp, fg)
    }
}

/** A 48dp circular icon button with a ripple and an optional notification dot. */
@Composable
fun AppIconButton(
    icon: Lucide,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = C.ink,
    iconSize: Dp = 22.dp,
    badge: Boolean = false,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        LIcon(icon, iconSize, if (enabled) tint else C.muted, contentDescription = contentDescription)
        if (badge) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 11.dp, end = 11.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(C.surface)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(C.danger),
            )
        }
    }
}

// --- Avatars ---

val AvatarGreen = Color(0xFF0F7A51)
val AvatarBlue = Color(0xFF3B78C8)
val AvatarPurple = Color(0xFF7259C0)
val AvatarAmber = Color(0xFFC9772C)
val AvatarTeal = Color(0xFF238F87)

@Composable
fun Avatar(initials: String, color: Color, size: Dp = 40.dp, fontSize: Float = 14f) {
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
fun fieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = C.ink,
    unfocusedTextColor = C.ink,
    disabledTextColor = C.muted,
    focusedContainerColor = C.field,
    unfocusedContainerColor = C.field,
    disabledContainerColor = C.soft,
    errorContainerColor = C.field,
    cursorColor = C.brand,
    errorCursorColor = C.danger,
    focusedBorderColor = C.brand,
    unfocusedBorderColor = C.outline.copy(alpha = 0.7f),
    disabledBorderColor = C.line,
    errorBorderColor = C.danger,
    focusedLeadingIconColor = C.brandDark,
    unfocusedLeadingIconColor = C.secondary,
    disabledLeadingIconColor = C.muted,
    errorLeadingIconColor = C.danger,
    focusedTrailingIconColor = C.secondary,
    unfocusedTrailingIconColor = C.secondary,
    errorTrailingIconColor = C.danger,
    focusedLabelColor = C.brandDark,
    unfocusedLabelColor = C.secondary,
    disabledLabelColor = C.muted,
    errorLabelColor = C.danger,
    focusedPlaceholderColor = C.muted,
    unfocusedPlaceholderColor = C.muted,
    focusedSupportingTextColor = C.muted,
    unfocusedSupportingTextColor = C.muted,
    errorSupportingTextColor = C.danger,
    focusedPrefixColor = C.secondary,
    unfocusedPrefixColor = C.secondary,
)

/** A Material outlined text field in MessWise colours, with keyboard type and IME action. */
@Composable
fun MessTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: Lucide? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    error: String? = null,
    supportingText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    password: Boolean = false,
    enabled: Boolean = true,
    prefix: String? = null,
) {
    var visible by remember { mutableStateOf(false) }
    val actions = if (onImeAction != null) {
        KeyboardActions(
            onDone = { onImeAction() },
            onGo = { onImeAction() },
            onSearch = { onImeAction() },
            onSend = { onImeAction() },
        )
    } else KeyboardActions.Default
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = if (singleLine) 1 else 6,
        textStyle = ts(16f, 400, C.ink),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { LIcon(it, 20.dp) } },
        trailingIcon = when {
            password -> ({
                AppIconButton(
                    if (visible) Lucide.EyeOff else Lucide.Eye,
                    if (visible) "Hide password" else "Show password",
                    { visible = !visible },
                    tint = C.secondary,
                    iconSize = 20.dp,
                )
            })
            trailing != null -> trailing
            else -> null
        },
        prefix = prefix?.let { { Text(it) } },
        isError = error != null,
        supportingText = (error ?: supportingText)?.let { { Text(it) } },
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            autoCorrectEnabled = !password && keyboardType == KeyboardType.Text,
            keyboardType = if (password) KeyboardType.Password else keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = actions,
        shape = ControlShape,
        colors = fieldColors(),
    )
}

/** A read-only field that opens a picker when tapped (dates, months, etc.). */
@Composable
fun PickerField(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: Lucide? = null,
    trailingIcon: Lucide = Lucide.ChevronDown,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val click by rememberUpdatedState(onClick)
    LaunchedEffect(interaction, enabled) {
        interaction.interactions.collect { if (it is PressInteraction.Release && enabled) click() }
    }
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        enabled = enabled,
        singleLine = true,
        textStyle = ts(16f, 400, C.ink),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { LIcon(it, 20.dp) } },
        trailingIcon = { LIcon(trailingIcon, 20.dp) },
        interactionSource = interaction,
        shape = ControlShape,
        colors = fieldColors(),
        modifier = modifier.fillMaxWidth().semantics { role = Role.Button },
    )
}

/** A Material exposed dropdown with the options listed in a menu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> MessSelect(
    label: String,
    value: T,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: Lucide? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    val text = options.firstOrNull { it.first == value }?.second.orEmpty()
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { if (enabled) open = it }, modifier = modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            textStyle = ts(16f, 400, C.ink),
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            leadingIcon = leadingIcon?.let { { LIcon(it, 20.dp) } },
            trailingIcon = { LIcon(Lucide.ChevronDown, 20.dp, modifier = Modifier.rotate(if (open) 180f else 0f)) },
            shape = ControlShape,
            colors = fieldColors(),
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled).fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = C.raised,
            shape = ControlShape,
            border = BorderStroke(1.dp, C.line),
        ) {
            options.forEach { (key, name) ->
                val selected = key == value
                DropdownMenuItem(
                    text = { Text(name, style = ts(15f, if (selected) 600 else 400, if (selected) C.brandDark else C.ink)) },
                    onClick = {
                        open = false
                        onSelect(key)
                    },
                    trailingIcon = if (selected) ({ LIcon(Lucide.Check, 18.dp, C.brandDark) }) else null,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** A date field (yyyy-MM-dd value) that opens the Material date picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxKey: String? = null,
    minKey: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    val utc = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
    }
    fun millis(key: String?): Long? = key?.let { runCatching { utc.parse(it)?.time }.getOrNull() }
    val shown = millis(value)?.let {
        java.text.SimpleDateFormat("EEE, d MMM yyyy", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .format(java.util.Date(it))
    }.orEmpty()

    PickerField(shown, label, { open = true }, modifier, placeholder = "Select a date", trailingIcon = Lucide.CalendarDays)
    if (open) {
        val maxMillis = millis(maxKey)
        val minMillis = millis(minKey)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = millis(value),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    (maxMillis == null || utcTimeMillis <= maxMillis) && (minMillis == null || utcTimeMillis >= minMillis)
            },
        )
        val colors = DatePickerDefaults.colors(
            containerColor = C.raised,
            titleContentColor = C.secondary,
            headlineContentColor = C.ink,
            weekdayContentColor = C.secondary,
            subheadContentColor = C.secondary,
            navigationContentColor = C.ink,
            yearContentColor = C.ink,
            currentYearContentColor = C.brandDark,
            selectedYearContentColor = C.onFill,
            selectedYearContainerColor = C.fill,
            dayContentColor = C.ink,
            disabledDayContentColor = C.muted.copy(alpha = 0.5f),
            selectedDayContentColor = C.onFill,
            selectedDayContainerColor = C.fill,
            todayContentColor = C.brandDark,
            todayDateBorderColor = C.brand,
            dividerColor = C.line,
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(utc.format(java.util.Date(it))) }
                    open = false
                }) { Text("OK", style = ts(14f, 600, C.brandDark)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text("Cancel", style = ts(14f, 600, C.secondary)) }
            },
            colors = colors,
        ) {
            DatePicker(state = state, colors = colors)
        }
    }
}

/** Material segmented buttons for a small set of mutually exclusive options. */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (key, label) ->
            SegmentedButton(
                selected = key == selected,
                onClick = { onSelect(key) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = C.brandSoft,
                    activeContentColor = C.brandDark,
                    activeBorderColor = C.outline.copy(alpha = 0.7f),
                    inactiveContainerColor = C.surface,
                    inactiveContentColor = C.secondary,
                    inactiveBorderColor = C.outline.copy(alpha = 0.7f),
                ),
                label = { Text(label, style = ts(14f, 600), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

/** A horizontally scrolling row of Material filter chips. */
@Composable
fun <T> FilterChips(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (key, label) ->
            val active = key == selected
            FilterChip(
                selected = active,
                onClick = { onSelect(key) },
                label = { Text(label, style = ts(13f, 600)) },
                leadingIcon = if (active) ({ LIcon(Lucide.Check, 16.dp) }) else null,
                shape = Pill,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = C.surface,
                    labelColor = C.secondary,
                    selectedContainerColor = C.brandSoft,
                    selectedLabelColor = C.brandDark,
                    selectedLeadingIconColor = C.brandDark,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = active,
                    borderColor = C.outline.copy(alpha = 0.6f),
                    selectedBorderColor = C.brand.copy(alpha = 0.5f),
                ),
            )
        }
    }
}

/** Previous / next month stepper with the month name in the middle. */
@Composable
fun MonthSwitcher(month: String, onChange: (String) -> Unit, maxMonth: String? = null, modifier: Modifier = Modifier) {
    val canGoNext = maxMonth == null || month < maxMonth
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(PanelShape)
            .background(C.surface)
            .border(1.dp, C.line, PanelShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(Lucide.ChevronLeft, "Previous month", { onChange(shiftMonth(month, -1)) }, tint = C.secondary)
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LIcon(Lucide.CalendarDays, 18.dp, C.brand)
            Text(monthLabel(month), style = ts(15f, 600))
        }
        AppIconButton(Lucide.ChevronRight, "Next month", { onChange(shiftMonth(month, 1)) }, tint = C.secondary, enabled = canGoNext)
    }
}

// --- Sheets and dialogs ---

/** A modal bottom sheet with a title, used for forms and details. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessSheet(
    title: String,
    onClose: () -> Unit,
    subtitle: String? = null,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { dismissible || it != SheetValue.Hidden },
    )
    ModalBottomSheet(
        onDismissRequest = { if (dismissible) onClose() },
        sheetState = state,
        containerColor = C.raised,
        contentColor = C.ink,
        scrimColor = Color.Black.copy(alpha = if (C.isDark) 0.6f else 0.4f),
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissible),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Text(title, style = ts(20f, 700, lineHeight = 1.25f))
            if (subtitle != null) {
                Text(subtitle, style = ts(14f, 400, C.secondary, lineHeight = 1.45f), modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

/** Full-width action buttons at the bottom of a sheet: the primary action last. */
@Composable
fun SheetActions(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** A Material confirmation dialog; destructive actions use the danger colour. */
@Composable
fun ConfirmDialog(
    title: String,
    message: AnnotatedString,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: Lucide = Lucide.Trash2,
    destructive: Boolean = true,
    busy: Boolean = false,
    error: String = "",
) {
    val accent = if (destructive) C.danger else C.brandDark
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        icon = { LIcon(icon, 24.dp, accent) },
        title = { Text(title, style = ts(20f, 700), textAlign = TextAlign.Center) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(message, style = ts(14f, 400, C.secondary, lineHeight = 1.5f))
                if (error.isNotEmpty()) Alert(error)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy) {
                if (busy) SpinningIcon(size = 16.dp, tint = accent)
                Text(confirmLabel, style = ts(14f, 700, if (busy) C.muted else accent), modifier = Modifier.padding(start = if (busy) 6.dp else 0.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel", style = ts(14f, 600, C.secondary)) }
        },
        containerColor = C.raised,
        shape = RoundedCornerShape(28.dp),
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: Lucide = Lucide.Trash2,
    destructive: Boolean = true,
    busy: Boolean = false,
    error: String = "",
) = ConfirmDialog(title, AnnotatedString(message), confirmLabel, onConfirm, onDismiss, icon, destructive, busy, error)

/** A centred Material dialog with custom content; [dismissible] false blocks back and outside taps. */
@Composable
fun MessDialog(
    title: String,
    onClose: () -> Unit,
    maxWidth: Dp = 420.dp,
    dismissible: Boolean = true,
    icon: Lucide? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(C.raised)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                if (icon != null) LIcon(icon, 26.dp, C.brand, Modifier.padding(bottom = 12.dp))
                Text(title, style = ts(22f, 700), modifier = Modifier.padding(bottom = 8.dp))
                content()
            }
        }
    }
}

@Composable
fun DialogLead(text: String) {
    Text(text, style = ts(14f, 400, C.secondary, lineHeight = 1.5f), modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(text, style = ts(13f, 400, C.muted, lineHeight = 1.5f), modifier = modifier, textAlign = textAlign)
}

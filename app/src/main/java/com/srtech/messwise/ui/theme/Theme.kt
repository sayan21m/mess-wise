package com.srtech.messwise.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class Palette(
    val dark: Boolean,
    val ink: Color,
    val secondary: Color,
    val muted: Color,
    val canvas: Color,
    val surface: Color,
    val raised: Color,
    val field: Color,
    val soft: Color,
    val line: Color,
    val outline: Color,
    val brand: Color,
    val brandDark: Color,
    val brandSoft: Color,
    val fill: Color,
    val fillAccent: Color,
    val onFill: Color,
    val danger: Color,
    val dangerSoft: Color,
    val blue: Color,
    val blueSoft: Color,
    val red: Color,
    val redSoft: Color,
    val purple: Color,
    val purpleSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val tipBorder: Color,
)

/** The MessWise web palette. */
val LightPalette = Palette(
    dark = false,
    ink = Color(0xFF17231D),
    secondary = Color(0xFF36453B),
    muted = Color(0xFF7B8780),
    canvas = Color(0xFFEEF3EF),
    surface = Color.White,
    raised = Color.White,
    field = Color(0xFFFCFDFC),
    soft = Color(0xFFF1F5F2),
    line = Color(0xFFE2E9E4),
    outline = Color(0xFFA2ACA5),
    brand = Color(0xFF16845B),
    brandDark = Color(0xFF096343),
    brandSoft = Color(0xFFE8F6EE),
    fill = Color(0xFF096343),
    fillAccent = Color(0xFF16845B),
    onFill = Color.White,
    danger = Color(0xFF9B1C1C),
    dangerSoft = Color(0xFFFDECEC),
    blue = Color(0xFF2F6FB5),
    blueSoft = Color(0xFFEAF2FB),
    red = Color(0xFFB23B3B),
    redSoft = Color(0xFFFDEEEE),
    purple = Color(0xFF5B46B8),
    purpleSoft = Color(0xFFF1EEFB),
    amber = Color(0xFFB7791F),
    amberSoft = Color(0xFFFFF6E5),
    tipBorder = Color(0xFFCFE8D9),
)

/** The same greens on a deep green-black, with lighter accents so text keeps its contrast. */
val DarkPalette = Palette(
    dark = true,
    ink = Color(0xFFE4EDE7),
    secondary = Color(0xFFB4C3B9),
    muted = Color(0xFF87968C),
    canvas = Color(0xFF0D1511),
    surface = Color(0xFF151F1A),
    raised = Color(0xFF1B2721),
    field = Color(0xFF18231D),
    soft = Color(0xFF1F2B25),
    line = Color(0xFF2A3830),
    outline = Color(0xFF4D5D53),
    brand = Color(0xFF3FB884),
    brandDark = Color(0xFF63CF9E),
    brandSoft = Color(0xFF173528),
    fill = Color(0xFF15855A),
    fillAccent = Color(0xFF1C9466),
    onFill = Color.White,
    danger = Color(0xFFF19191),
    dangerSoft = Color(0xFF3A1D1F),
    blue = Color(0xFF86B6EC),
    blueSoft = Color(0xFF1A2A3B),
    red = Color(0xFFF09292),
    redSoft = Color(0xFF3A1F21),
    purple = Color(0xFFB8A9F2),
    purpleSoft = Color(0xFF262140),
    amber = Color(0xFFE5B566),
    amberSoft = Color(0xFF3A2E18),
    tipBorder = Color(0xFF24503C),
)

/**
 * Theme colors. Reads go through snapshot state, so composables and draw blocks that use them
 * update when the system switches between light and dark.
 */
object C {
    var palette by mutableStateOf(LightPalette)

    val isDark: Boolean get() = palette.dark
    val ink: Color get() = palette.ink
    val secondary: Color get() = palette.secondary
    val muted: Color get() = palette.muted
    val canvas: Color get() = palette.canvas
    val surface: Color get() = palette.surface
    val raised: Color get() = palette.raised
    val field: Color get() = palette.field
    val soft: Color get() = palette.soft
    val line: Color get() = palette.line
    val outline: Color get() = palette.outline
    val brand: Color get() = palette.brand
    val brandDark: Color get() = palette.brandDark
    val brandSoft: Color get() = palette.brandSoft
    val fill: Color get() = palette.fill
    val fillAccent: Color get() = palette.fillAccent
    val onFill: Color get() = palette.onFill
    val danger: Color get() = palette.danger
    val dangerSoft: Color get() = palette.dangerSoft
    val blue: Color get() = palette.blue
    val blueSoft: Color get() = palette.blueSoft
    val red: Color get() = palette.red
    val redSoft: Color get() = palette.redSoft
    val purple: Color get() = palette.purple
    val purpleSoft: Color get() = palette.purpleSoft
    val amber: Color get() = palette.amber
    val amberSoft: Color get() = palette.amberSoft
    val tipBorder: Color get() = palette.tipBorder
}

object Dim {
    val control = 48.dp
    val radiusControl = 12.dp
    val radiusPanel = 16.dp
    val screenPadding = 16.dp
    val gap = 12.dp
}

enum class Tone {
    Green, Blue, Red, Purple, Amber;

    val fg: Color
        get() = when (this) {
            Green -> C.brand
            Blue -> C.blue
            Red -> C.red
            Purple -> C.purple
            Amber -> C.amber
        }

    val bg: Color
        get() = when (this) {
            Green -> C.brandSoft
            Blue -> C.blueSoft
            Red -> C.redSoft
            Purple -> C.purpleSoft
            Amber -> C.amberSoft
        }
}

val Sans = FontFamily.SansSerif

fun ts(size: Float, weight: Int = 400, color: Color = C.ink, lineHeight: Float? = null, letter: Float? = null) = TextStyle(
    fontFamily = Sans,
    fontSize = size.sp,
    fontWeight = FontWeight(weight),
    color = color,
    lineHeight = lineHeight?.let { (size * it).sp } ?: TextStyle.Default.lineHeight,
    letterSpacing = letter?.let { (size * it).sp } ?: TextStyle.Default.letterSpacing,
)

private fun style(size: Int, weight: Int, line: Int, letter: Float = 0f) = TextStyle(
    fontFamily = Sans,
    fontSize = size.sp,
    fontWeight = FontWeight(weight),
    lineHeight = line.sp,
    letterSpacing = letter.sp,
)

private val MessTypography = Typography(
    displaySmall = style(32, 700, 40, -0.5f),
    headlineMedium = style(26, 700, 32, -0.4f),
    headlineSmall = style(22, 700, 28, -0.2f),
    titleLarge = style(20, 700, 26),
    titleMedium = style(16, 600, 22),
    titleSmall = style(14, 600, 20),
    bodyLarge = style(16, 400, 24),
    bodyMedium = style(14, 400, 20),
    bodySmall = style(12, 400, 16),
    labelLarge = style(14, 600, 20),
    labelMedium = style(12, 600, 16),
    labelSmall = style(11, 600, 16),
)

private val MessShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(Dim.radiusControl),
    large = RoundedCornerShape(Dim.radiusPanel),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MessWiseTheme(content: @Composable () -> Unit) {
    val p = C.palette
    val scheme = if (p.dark) {
        darkColorScheme(
            primary = p.fill,
            onPrimary = p.onFill,
            primaryContainer = p.brandSoft,
            onPrimaryContainer = p.brandDark,
            secondary = p.brand,
            onSecondary = p.onFill,
            secondaryContainer = p.brandSoft,
            onSecondaryContainer = p.brandDark,
            background = p.canvas,
            onBackground = p.ink,
            surface = p.surface,
            onSurface = p.ink,
            surfaceVariant = p.soft,
            onSurfaceVariant = p.secondary,
            surfaceTint = p.surface,
            surfaceContainerLowest = p.canvas,
            surfaceContainerLow = p.surface,
            surfaceContainer = p.surface,
            surfaceContainerHigh = p.raised,
            surfaceContainerHighest = p.soft,
            outline = p.outline,
            outlineVariant = p.line,
            error = p.danger,
            onError = Color(0xFF3A0B0B),
            errorContainer = p.dangerSoft,
            onErrorContainer = p.danger,
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = p.fill,
            onPrimary = p.onFill,
            primaryContainer = p.brandSoft,
            onPrimaryContainer = p.brandDark,
            secondary = p.brand,
            onSecondary = p.onFill,
            secondaryContainer = p.brandSoft,
            onSecondaryContainer = p.brandDark,
            background = p.canvas,
            onBackground = p.ink,
            surface = p.surface,
            onSurface = p.ink,
            surfaceVariant = p.soft,
            onSurfaceVariant = p.secondary,
            surfaceTint = p.surface,
            surfaceContainerLowest = p.surface,
            surfaceContainerLow = p.surface,
            surfaceContainer = p.surface,
            surfaceContainerHigh = p.raised,
            surfaceContainerHighest = p.soft,
            outline = p.outline,
            outlineVariant = p.line,
            error = p.danger,
            onError = Color.White,
            errorContainer = p.dangerSoft,
            onErrorContainer = p.danger,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = MessTypography, shapes = MessShapes) {
        CompositionLocalProvider(
            LocalTextSelectionColors provides TextSelectionColors(p.brand, p.brand.copy(alpha = 0.3f)),
        ) {
            content()
        }
    }
}

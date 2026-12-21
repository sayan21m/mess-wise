package com.srtech.messwise.ui.theme

import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colors and sizes copied from the web app's CSS variables. */
object C {
    val ink = Color(0xFF17231D)
    val muted = Color(0xFF7B8780)
    val canvas = Color(0xFFEEF3EF)
    val line = Color(0xFFE2E9E4)
    val brand = Color(0xFF16845B)
    val brandDark = Color(0xFF096343)
    val brandSoft = Color(0xFFE8F6EE)
    val danger = Color(0xFF9B1C1C)
    val dangerSoft = Color(0xFFFDECEC)
    val secondary = Color(0xFF36453B)
    val surface = Color.White
    val field = Color(0xFFFCFDFC)
    val soft = Color(0xFFF1F5F2)

    val blue = Color(0xFF2F6FB5)
    val blueSoft = Color(0xFFEAF2FB)
    val red = Color(0xFFB23B3B)
    val redSoft = Color(0xFFFDEEEE)
    val purple = Color(0xFF5B46B8)
    val purpleSoft = Color(0xFFF1EEFB)
    val amber = Color(0xFFB7791F)
    val amberSoft = Color(0xFFFFF6E5)

    /** color-mix(secondary 40%, line) used for auth input borders. */
    val authBorder = Color(0xFFA2ACA5)
    val authPlaceholder = Color(0xFF4E5C53)
    val tipBorder = Color(0xFFCFE8D9)
}

object Dim {
    val control = 46.dp
    val radiusControl = 12.dp
    val radiusPanel = 16.dp
}

enum class Tone(val fg: Color, val bg: Color) {
    Green(C.brand, C.brandSoft),
    Blue(C.blue, C.blueSoft),
    Red(C.red, C.redSoft),
    Purple(C.purple, C.purpleSoft),
    Amber(C.amber, C.amberSoft),
}

val Sans = FontFamily.SansSerif

fun ts(size: Float, weight: Int = 400, color: Color = C.ink, lineHeight: Float? = null, letter: Float? = null) = TextStyle(
    fontFamily = Sans,
    fontSize = size.sp,
    fontWeight = androidx.compose.ui.text.font.FontWeight(weight),
    color = color,
    lineHeight = lineHeight?.let { (size * it).sp } ?: TextStyle.Default.lineHeight,
    letterSpacing = letter?.let { (size * it).sp } ?: TextStyle.Default.letterSpacing,
)

@Composable
fun MessWiseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = C.brandDark,
            onPrimary = Color.White,
            secondary = C.brand,
            background = C.canvas,
            surface = C.surface,
            onSurface = C.ink,
            error = C.danger,
        ),
    ) {
        CompositionLocalProvider(
            LocalTextSelectionColors provides TextSelectionColors(C.brandDark, C.brandDark.copy(alpha = 0.25f)),
        ) {
            content()
        }
    }
}

package com.srtech.messwise.ui.icons

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val cache = HashMap<Pair<Lucide, Float>, ImageVector>()

fun Lucide.vector(strokeWidth: Float = 2f): ImageVector = cache.getOrPut(this to strokeWidth) {
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )
    paths.forEach { data ->
        builder.addPath(
            pathData = addPathNodes(data),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    builder.build()
}

@Composable
fun LIcon(
    icon: Lucide,
    size: Dp = 18.dp,
    tint: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2f,
    contentDescription: String? = null,
) {
    Icon(
        imageVector = icon.vector(strokeWidth),
        contentDescription = contentDescription,
        tint = if (tint == Color.Unspecified) androidx.compose.material3.LocalContentColor.current else tint,
        modifier = modifier.size(size),
    )
}

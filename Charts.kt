package uz.dinova.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

// ---------------------------------------------------------------------
//  Ustunli diagramma
// ---------------------------------------------------------------------

@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 140.dp,
    highlightIndex: Int = values.lastIndex,
    valueLabels: List<String>? = null,
    description: String = "",
) {
    val c = Dn.c
    val maxV = max(values.maxOrNull() ?: 0f, 1f)
    Column(modifier.fillMaxWidth().semantics { contentDescription = description }) {
        if (valueLabels != null) {
            Row(Modifier.fillMaxWidth()) {
                valueLabels.forEachIndexed { i, v ->
                    Text(
                        v,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (i == highlightIndex) c.text else c.textSecondary,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val barW = (slot * 0.52f).coerceAtMost(28.dp.toPx())
            val radius = CornerRadius(barW / 2.4f, barW / 2.4f)
            values.forEachIndexed { i, v ->
                val x = slot * i + (slot - barW) / 2
                drawRoundRect(
                    color = c.textMuted.copy(alpha = if (c.isDark) 0.10f else 0.14f),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = radius
                )
                val h = (v / maxV) * size.height
                if (h > 0f) {
                    val brush = if (i == highlightIndex) Brush.verticalGradient(listOf(c.accent, c.primary))
                    else Brush.verticalGradient(listOf(c.primary.copy(alpha = 0.55f), c.primary.copy(alpha = 0.25f)))
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = radius
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, l ->
                Text(
                    l,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (i == highlightIndex) c.text else c.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------------------
//  Chiziqli grafik (gradient to'ldirish bilan)
// ---------------------------------------------------------------------

@Composable
fun LineChart(
    values: List<Double>,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    lineColor: Color = Dn.c.accent,
    description: String = "",
) {
    val c = Dn.c
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description }
    ) {
        if (values.size < 2) return@Canvas
        val minV = values.min()
        val maxV = values.max()
        val range = (maxV - minV).takeIf { it > 0 } ?: 1.0
        val padTop = 10.dp.toPx()
        val padBottom = 6.dp.toPx()
        val h = size.height - padTop - padBottom
        val stepX = size.width / (values.size - 1)
        fun pt(i: Int): Offset {
            val y = padTop + h - ((values[i] - minV) / range * h).toFloat()
            return Offset(stepX * i, y)
        }
        // Yordamchi chiziqlar
        repeat(4) { k ->
            val y = padTop + h * k / 3f
            drawLine(c.textMuted.copy(alpha = 0.15f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        val line = Path()
        values.indices.forEach { i ->
            val p = pt(i)
            if (i == 0) line.moveTo(p.x, p.y) else {
                val prev = pt(i - 1)
                val midX = (prev.x + p.x) / 2
                line.cubicTo(midX, prev.y, midX, p.y, p.x, p.y)
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(
            line,
            Brush.horizontalGradient(listOf(c.primary, lineColor)),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        val last = pt(values.lastIndex)
        drawCircle(lineColor.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = last)
        drawCircle(Color.White, radius = 4.dp.toPx(), center = last)
    }
}

// ---------------------------------------------------------------------
//  Faollik xaritasi (heatmap): ustunlar — haftalar, qatorlar — kunlar
// ---------------------------------------------------------------------

@Composable
fun ActivityHeatmap(
    counts: List<Int>,
    modifier: Modifier = Modifier,
    rows: Int = 7,
    description: String = "",
) {
    val c = Dn.c
    val maxV = max(counts.maxOrNull() ?: 0, 1)
    val cols = (counts.size + rows - 1) / rows
    Canvas(
        modifier
            .fillMaxWidth()
            .height(((rows * 16) - 2).dp)
            .semantics { contentDescription = description }
    ) {
        val gap = 3.dp.toPx()
        val cell = minOf((size.width - gap * (cols - 1)) / cols, (size.height - gap * (rows - 1)) / rows)
        counts.forEachIndexed { i, v ->
            val col = i / rows
            val row = i % rows
            val alpha = if (v == 0) 0.10f else 0.30f + 0.70f * (v.toFloat() / maxV)
            val color = if (v == 0) c.textMuted else c.accent
            drawRoundRect(
                color = color.copy(alpha = alpha),
                topLeft = Offset(col * (cell + gap), row * (cell + gap)),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell / 4, cell / 4)
            )
        }
    }
}

// ---------------------------------------------------------------------
//  DINOVA logotipi (Canvas): geometrik D + orbita + yulduz
// ---------------------------------------------------------------------

private fun DrawScope.drawLogo(c: DinovaColors, starAlpha: Float) {
    val s = size.minDimension / 108f
    fun o(x: Float, y: Float) = Offset(x * s, y * s)

    val orbitBack = Path().apply { addArc(androidx.compose.ui.geometry.Rect(23f * s, 43f * s, 85f * s, 65f * s), 180f, 180f) }
    val orbitFront = Path().apply { addArc(androidx.compose.ui.geometry.Rect(23f * s, 43f * s, 85f * s, 65f * s), 0f, 180f) }

    rotate(-28f, pivot = o(54f, 54f)) {
        drawPath(orbitBack, Brush.linearGradient(listOf(c.accent.copy(alpha = 0.4f), c.primary.copy(alpha = 0.4f)), o(23f, 54f), o(85f, 54f)), style = Stroke(2.4f * s, cap = StrokeCap.Round))
    }
    val d = Path().apply {
        fillType = PathFillType.EvenOdd
        moveTo(36f * s, 33f * s); lineTo(51f * s, 33f * s)
        arcTo(androidx.compose.ui.geometry.Rect(30f * s, 33f * s, 72f * s, 75f * s), -90f, 180f, false)
        lineTo(36f * s, 75f * s); close()
        moveTo(43f * s, 40f * s); lineTo(50f * s, 40f * s)
        arcTo(androidx.compose.ui.geometry.Rect(36f * s, 40f * s, 64f * s, 68f * s), -90f, 180f, false)
        lineTo(43f * s, 68f * s); close()
    }
    drawPath(d, Brush.linearGradient(listOf(c.primary, c.accent), o(36f, 33f), o(72f, 75f)))
    rotate(-28f, pivot = o(54f, 54f)) {
        drawPath(orbitFront, Brush.linearGradient(listOf(c.accent, c.primary), o(85f, 54f), o(23f, 54f)), style = Stroke(2.6f * s, cap = StrokeCap.Round))
    }
    // Yulduz
    drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.6f * starAlpha), Color.Transparent), o(76f, 32f), 8f * s), 8f * s, o(76f, 32f))
    val star = Path().apply {
        moveTo(76f * s, 27f * s)
        quadraticBezierTo(76.7f * s, 31.3f * s, 81f * s, 32f * s)
        quadraticBezierTo(76.7f * s, 32.7f * s, 76f * s, 37f * s)
        quadraticBezierTo(75.3f * s, 32.7f * s, 71f * s, 32f * s)
        quadraticBezierTo(75.3f * s, 31.3f * s, 76f * s, 27f * s)
        close()
    }
    drawPath(star, Color.White.copy(alpha = 0.6f + 0.4f * starAlpha))
}

@Composable
fun DinovaLogo(modifier: Modifier = Modifier, size: Dp = 40.dp, animated: Boolean = true) {
    val c = Dn.c
    val twinkle by if (animated) {
        rememberInfiniteTransition(label = "star").animateFloat(
            initialValue = 0.35f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
            label = "twinkle"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) { drawLogo(c, twinkle) }
    }
}

@Composable
fun DinovaWordmark(modifier: Modifier = Modifier, logoSize: Dp = 34.dp) {
    val c = Dn.c
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DinovaLogo(size = logoSize)
        Text(
            "DINOVA",
            style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 3.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
            color = c.text,
            modifier = Modifier.padding(end = 2.dp)
        )
    }
}

// ---------------------------------------------------------------------
//  Ob-havo ikonkalari (WMO kodlari bo'yicha)
// ---------------------------------------------------------------------

fun weatherIcon(code: Int, isDay: Boolean): androidx.compose.ui.graphics.vector.ImageVector {
    val i = androidx.compose.material.icons.Icons.Rounded
    return when (code) {
        0 -> if (isDay) i.WbSunny else i.NightsStay
        1, 2 -> if (isDay) i.FilterDrama else i.NightsStay
        3 -> i.Cloud
        45, 48 -> i.Dehaze
        51, 53, 55, 56, 57 -> i.Grain
        61, 63, 65, 66, 67, 80, 81, 82 -> i.BeachAccess
        71, 73, 75, 77, 85, 86 -> i.AcUnit
        95, 96, 99 -> i.FlashOn
        else -> i.Cloud
    }
}

@Composable
fun weatherTint(code: Int, isDay: Boolean): Color {
    val c = Dn.c
    return when (code) {
        0, 1 -> if (isDay) c.warning else c.accent
        2, 3, 45, 48 -> c.textSecondary
        in 51..67, in 80..82 -> c.accent
        in 71..77, 85, 86 -> Color(0xFF9AD8FF)
        in 95..99 -> c.warning
        else -> c.accent
    }
}

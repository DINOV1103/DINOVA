package uz.dinova.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.dinova.app.core.WeatherKind
import uz.dinova.app.core.weatherKind
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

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
            val barW = (slot * 0.5f).coerceAtMost(26.dp.toPx())
            val radius = CornerRadius(barW / 2.4f, barW / 2.4f)
            values.forEachIndexed { i, v ->
                val x = slot * i + (slot - barW) / 2
                drawRoundRect(
                    color = (if (c.isDark) c.borderBlue else c.primary).copy(alpha = if (c.isDark) 0.12f else 0.08f),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = radius
                )
                val h = (v / maxV) * size.height
                if (h > 0f) {
                    val brush = if (i == highlightIndex) Brush.verticalGradient(listOf(c.accent, c.primary), startY = size.height - h, endY = size.height)
                    else Brush.verticalGradient(listOf(c.primary.copy(alpha = 0.75f), c.primary.copy(alpha = 0.35f)), startY = size.height - h, endY = size.height)
                    drawRoundRect(brush = brush, topLeft = Offset(x, size.height - h), size = Size(barW, h), cornerRadius = radius)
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

private fun smoothPath(points: List<Offset>): Path = Path().apply {
    points.forEachIndexed { i, p ->
        if (i == 0) moveTo(p.x, p.y) else {
            val prev = points[i - 1]
            val midX = (prev.x + p.x) / 2
            cubicTo(midX, prev.y, midX, p.y, p.x, p.y)
        }
    }
}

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
        val pts = values.indices.map { i -> Offset(stepX * i, padTop + h - ((values[i] - minV) / range * h).toFloat()) }
        repeat(4) { k ->
            val y = padTop + h * k / 3f
            drawLine(c.borderBlue.copy(alpha = 0.15f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        val line = smoothPath(pts)
        val fill = Path().apply {
            addPath(line)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.24f), Color.Transparent)))
        drawPath(line, Brush.horizontalGradient(listOf(c.primary, lineColor)), style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
        val last = pts.last()
        drawCircle(lineColor.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = last)
        drawCircle(Color.White, radius = 4.dp.toPx(), center = last)
    }
}

/** Kichik trend chizig'i (bosh sahifadagi valyuta kartasi). Kamida 2 ta haqiqiy nuqta kerak. */
@Composable
fun Sparkline(values: List<Double>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val minV = values.min()
        val maxV = values.max()
        val range = (maxV - minV).takeIf { it > 0 } ?: 1.0
        val pad = 3.dp.toPx()
        val h = size.height - pad * 2
        val stepX = (size.width - pad) / (values.size - 1)
        val pts = values.indices.map { i -> Offset(stepX * i, pad + h - ((values[i] - minV) / range * h).toFloat()) }
        val line = smoothPath(pts)
        val fill = Path().apply { addPath(line); lineTo(pts.last().x, size.height); lineTo(0f, size.height); close() }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(color.copy(alpha = 0.3f), 5.dp.toPx(), pts.last())
        drawCircle(color, 2.5.dp.toPx(), pts.last())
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
            val alpha = if (v == 0) 0.12f else 0.30f + 0.70f * (v.toFloat() / maxV)
            val color = if (v == 0) c.borderBlue else c.accent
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
//  DINOVA belgisi: flip-soat plitkasi kabi o'rtasidan bo'lingan geometrik "D".
//  Proporsiyalar (balandlik H ga nisbatan): qalinlik 0.20, tirqish 0.075, yuqori chiziq 0.30.
//  SVG va launcher ikonkasi ham aynan shu geometriyadan yasalgan.
// ---------------------------------------------------------------------

object DinovaMarkGeometry {
    const val STROKE = 0.20f
    const val GAP = 0.075f
    const val EXT = 0.30f
    const val ASPECT = 0.80f // kenglik / balandlik

    /** (yuqori yarim, pastki yarim) yo'llari; x0, y0 — chap-yuqori burchak. */
    fun halves(x0: Float, y0: Float, h: Float): Pair<Path, Path> {
        val r = h / 2
        val t = h * STROKE
        val g = h * GAP
        val ri = r - t
        val cx = x0 + h * EXT
        val cy = y0 + r
        fun ox(y: Float) = cx + sqrt(r * r - (y - cy) * (y - cy))
        fun ix(y: Float) = cx + sqrt(ri * ri - (y - cy) * (y - cy))
        val outer = Rect(cx - r, cy - r, cx + r, cy + r)
        val inner = Rect(cx - ri, cy - ri, cx + ri, cy + ri)
        val yc = cy - g / 2
        val yb = cy + g / 2
        // burchaklar (gradusda, 0 = o'ng, soat mili bo'yicha)
        val aOuterTop = Math.toDegrees(kotlin.math.asin(((yc - cy) / r).toDouble())).toFloat()
        val aInnerTop = Math.toDegrees(kotlin.math.asin(((yc - cy) / ri).toDouble())).toFloat()
        val top = Path().apply {
            moveTo(x0, y0)
            lineTo(cx, y0)
            arcTo(outer, -90f, aOuterTop + 90f, false)
            lineTo(ix(yc), yc)
            arcTo(inner, aInnerTop, -90f - aInnerTop, false)
            lineTo(x0 + t, y0 + t)
            lineTo(x0 + t, yc)
            lineTo(x0, yc)
            close()
        }
        val aOuterBot = -aOuterTop
        val aInnerBot = -aInnerTop
        val bottom = Path().apply {
            moveTo(x0, yb)
            lineTo(x0 + t, yb)
            lineTo(x0 + t, y0 + h - t)
            lineTo(cx, y0 + h - t)
            arcTo(inner, 90f, aInnerBot - 90f, false)
            lineTo(ox(yb), yb)
            arcTo(outer, aOuterBot, 90f - aOuterBot, false)
            lineTo(x0, y0 + h)
            close()
        }
        return top to bottom
    }
}

/** Belgini chizish: yuqori yarmi havorang, pastki yarmi ko'k (yoki monoxrom). */
fun DrawScope.drawDinovaMark(top: Color, bottom: Color) {
    val h = minOf(size.height, size.width / DinovaMarkGeometry.ASPECT)
    val w = h * DinovaMarkGeometry.ASPECT
    val (a, b) = DinovaMarkGeometry.halves((size.width - w) / 2, (size.height - h) / 2, h)
    drawPath(a, top)
    drawPath(b, bottom)
}

@Composable
fun DinovaLogo(modifier: Modifier = Modifier, size: Dp = 40.dp, monochrome: Color? = null) {
    val c = Dn.c
    Canvas(modifier.size(size).semantics { contentDescription = "DINOVA" }) {
        drawDinovaMark(monochrome ?: c.accent, monochrome ?: c.primary)
    }
}

/** Belgi + so'z belgisi (sarlavha uchun). */
@Composable
fun DinovaWordmark(modifier: Modifier = Modifier, logoSize: Dp = 30.dp) {
    val c = Dn.c
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DinovaLogo(size = logoSize)
        Text(
            "DINOVA",
            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.6.sp, fontWeight = FontWeight.Bold, fontSize = 19.sp),
            color = c.text,
        )
    }
}

// ---------------------------------------------------------------------
//  Ob-havo: kichik ikonkalar (ro'yxatlar) va minimal illyustratsiya (kartalar)
// ---------------------------------------------------------------------

fun weatherIcon(code: Int, isDay: Boolean): ImageVector {
    val i = Icons.Rounded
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

/** Ob-havo ikonkalari faqat brend ko'k oilasida (sariq/qizil holat ranglari ishlatilmaydi). */
@Composable
fun weatherTint(code: Int, isDay: Boolean): Color {
    val c = Dn.c
    return when (code) {
        0, 1 -> if (isDay) c.accent else c.textSecondary
        2, 3, 45, 48 -> c.textSecondary
        else -> c.accent
    }
}

private fun DrawScope.cloud(x: Float, y: Float, w: Float, h: Float, top: Color, bottom: Color) {
    val brush = Brush.verticalGradient(listOf(top, bottom), startY = y, endY = y + h)
    drawCircle(brush, w * 0.27f, Offset(x + w * 0.56f, y + h * 0.42f))
    drawCircle(brush, w * 0.19f, Offset(x + w * 0.30f, y + h * 0.60f))
    drawCircle(brush, w * 0.16f, Offset(x + w * 0.80f, y + h * 0.64f))
    drawRoundRect(brush, Offset(x + w * 0.12f, y + h * 0.58f), Size(w * 0.80f, h * 0.36f), CornerRadius(h * 0.18f))
}

private fun DrawScope.sun(center: Offset, r: Float, core: Color, ray: Color) {
    drawCircle(Brush.radialGradient(listOf(core.copy(alpha = 0.35f), Color.Transparent), center, r * 2.2f), r * 2.2f, center)
    for (k in 0 until 8) {
        val a = Math.toRadians(k * 45.0)
        val p1 = Offset(center.x + (r * 1.35f) * cos(a).toFloat(), center.y + (r * 1.35f) * sin(a).toFloat())
        val p2 = Offset(center.x + (r * 1.75f) * cos(a).toFloat(), center.y + (r * 1.75f) * sin(a).toFloat())
        drawLine(ray, p1, p2, r * 0.18f, StrokeCap.Round)
    }
    drawCircle(Brush.radialGradient(listOf(Color.White, core), center, r), r, center)
}

private fun DrawScope.moon(center: Offset, r: Float, color: Color, bg: Color) {
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.25f), Color.Transparent), center, r * 2f), r * 2f, center)
    drawCircle(color, r, center)
    drawCircle(bg, r * 0.86f, Offset(center.x + r * 0.45f, center.y - r * 0.35f))
}

/**
 * Minimal ob-havo illyustratsiyasi (Canvas, rasm faylisiz). Ranglar — faqat ko'k/havorang oilasi.
 * bg — orqa fon rangi (oy o'roqchasini kesish uchun).
 */
@Composable
fun WeatherGlyph(code: Int, isDay: Boolean, modifier: Modifier = Modifier, bg: Color = Dn.c.card) {
    val c = Dn.c
    val kind = weatherKind(code)
    val cloudTop = if (c.isDark) Color(0xFFD6ECFF) else Color(0xFFBFDDF7)
    val cloudBottom = if (c.isDark) Color(0xFF4D9BE0) else Color(0xFF5AA5E6)
    val darkCloudTop = if (c.isDark) Color(0xFF9DB8D2) else Color(0xFF9FB6CC)
    val darkCloudBottom = if (c.isDark) Color(0xFF3A5A7A) else Color(0xFF5E7A96)
    val sunCore = c.accent
    androidx.compose.foundation.layout.Box(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            onDrawBehind {
                fun drops(color: Color, n: Int, slant: Boolean = true) {
                    for (k in 0 until n) {
                        val x = w * (0.32f + k * 0.18f)
                        val y = h * 0.84f
                        drawLine(color, Offset(x, y), Offset(x - if (slant) w * 0.05f else 0f, y + h * 0.12f), w * 0.045f, StrokeCap.Round)
                    }
                }
                fun flakes(n: Int) {
                    for (k in 0 until n) drawCircle(Color.White, w * 0.035f, Offset(w * (0.30f + k * 0.17f), h * (0.88f + (k % 2) * 0.06f)))
                }
                when (kind) {
                    WeatherKind.CLEAR -> if (isDay) sun(Offset(w / 2, h / 2), w * 0.2f, sunCore, sunCore.copy(alpha = 0.8f))
                    else moon(Offset(w / 2, h / 2), w * 0.24f, Color(0xFFCFE6FF), bg)
                    WeatherKind.MAINLY_CLEAR, WeatherKind.PARTLY_CLOUDY -> {
                        if (isDay) sun(Offset(w * 0.36f, h * 0.36f), w * 0.15f, sunCore, sunCore.copy(alpha = 0.8f))
                        else moon(Offset(w * 0.36f, h * 0.34f), w * 0.16f, Color(0xFFCFE6FF), bg)
                        cloud(w * 0.18f, h * 0.30f, w * 0.78f, h * 0.56f, cloudTop, cloudBottom)
                    }
                    WeatherKind.OVERCAST, WeatherKind.UNKNOWN -> {
                        cloud(0f, h * 0.14f, w * 0.7f, h * 0.48f, darkCloudTop, darkCloudBottom)
                        cloud(w * 0.18f, h * 0.30f, w * 0.82f, h * 0.58f, cloudTop, cloudBottom)
                    }
                    WeatherKind.FOG -> {
                        cloud(w * 0.08f, h * 0.12f, w * 0.84f, h * 0.56f, cloudTop, cloudBottom)
                        for (k in 0 until 3) {
                            val y = h * (0.74f + k * 0.09f)
                            drawLine(c.textSecondary.copy(alpha = 0.8f), Offset(w * (0.14f + k * 0.06f), y), Offset(w * (0.86f - k * 0.04f), y), h * 0.04f, StrokeCap.Round)
                        }
                    }
                    WeatherKind.DRIZZLE, WeatherKind.FREEZING_DRIZZLE, WeatherKind.RAIN_LIGHT -> {
                        cloud(w * 0.08f, h * 0.08f, w * 0.84f, h * 0.62f, cloudTop, cloudBottom); drops(c.accent, 3)
                    }
                    WeatherKind.RAIN, WeatherKind.RAIN_HEAVY, WeatherKind.FREEZING_RAIN, WeatherKind.SHOWERS, WeatherKind.SHOWERS_HEAVY -> {
                        cloud(w * 0.08f, h * 0.08f, w * 0.84f, h * 0.62f, darkCloudTop, darkCloudBottom); drops(c.accent, 4)
                    }
                    WeatherKind.SNOW_LIGHT, WeatherKind.SNOW, WeatherKind.SNOW_HEAVY, WeatherKind.SNOW_GRAINS, WeatherKind.SNOW_SHOWERS -> {
                        cloud(w * 0.08f, h * 0.08f, w * 0.84f, h * 0.62f, cloudTop, cloudBottom); flakes(4)
                    }
                    WeatherKind.THUNDER, WeatherKind.THUNDER_HAIL -> {
                        cloud(w * 0.08f, h * 0.06f, w * 0.84f, h * 0.62f, darkCloudTop, darkCloudBottom)
                        val bolt = Path().apply {
                            moveTo(w * 0.54f, h * 0.62f); lineTo(w * 0.40f, h * 0.82f); lineTo(w * 0.52f, h * 0.82f)
                            lineTo(w * 0.44f, h * 0.98f); lineTo(w * 0.64f, h * 0.74f); lineTo(w * 0.52f, h * 0.74f); close()
                        }
                        drawPath(bolt, c.accent)
                    }
                }
            }
        }
    )
}

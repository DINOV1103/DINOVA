package uz.dinova.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Haqiqiy tizim vaqti, har soniya boshida yangilanadi. Faqat ekran ko'rinib turganda (STARTED)
 * ishlaydi — ilova fonda bo'lsa taymer to'xtaydi.
 */
@Composable
fun rememberClockTime(zone: ZoneId): State<ZonedDateTime> {
    val state = remember(zone) { mutableStateOf(ZonedDateTime.now(zone)) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, zone) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                state.value = ZonedDateTime.now(zone)
                // Kutish real vaqt bo'yicha (kadr soatiga bog'liq emas) — testlarda virtual vaqt cheksiz
                // oldinga surilib ketmaydi, ilovada esa xatti-harakat bir xil.
                withContext(Dispatchers.Default) { delay(1000L - System.currentTimeMillis() % 1000L + 4L) }
            }
        }
    }
    return state
}

/** "GMT+5 · Tashkent" */
fun zoneLabel(zone: ZoneId, now: ZonedDateTime): String {
    val secs = now.offset.totalSeconds
    val h = secs / 3600
    val m = abs(secs % 3600) / 60
    val off = "GMT" + (if (secs >= 0) "+" else "-") + abs(h) + (if (m != 0) ":%02d".format(m) else "")
    val city = zone.id.substringAfterLast('/').replace('_', ' ')
    return "$off · $city"
}

// =====================================================================
//  DinovaSignatureClock — yagona, doimiy imzo soati
//  To'rtta metall flip plitka (HH:MM), havorang ikki nuqta, alohida soniya chizig'i,
//  mahalliy sana, vaqt zonasi va pastda tog' ufqi. Bosilganda ko'rinish o'zgarmaydi.
// =====================================================================

private const val FLIP_MS = 640

@Composable
fun DinovaSignatureClock(
    nowState: State<ZonedDateTime>,
    is24: Boolean,
    dateText: (LocalDate) -> String,
    modifier: Modifier = Modifier,
    description: String = "",
    maxTileWidth: Dp = 78.dp,
) {
    val c = Dn.c
    val reduced = Dn.reducedMotion
    val shape = RoundedCornerShape(28.dp)

    // Raqamlar faqat o'zgarganda qayta kompozitsiya qilinadi (daqiqada bir marta)
    val hourText by remember(is24) {
        derivedStateOf {
            val h = nowState.value.hour
            val shown = if (is24) h else (if (h % 12 == 0) 12 else h % 12)
            "%02d".format(shown)
        }
    }
    val minuteText by remember { derivedStateOf { "%02d".format(nowState.value.minute) } }
    val date by remember { derivedStateOf { nowState.value.toLocalDate() } }
    val zoneText by remember { derivedStateOf { zoneLabel(nowState.value.zone, nowState.value) } }
    val amPm by remember(is24) { derivedStateOf { if (is24) null else if (nowState.value.hour < 12) "AM" else "PM" } }
    val dateLabel = dateText(date)

    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                if (c.isDark) {
                    val r = 28.dp.toPx()
                    listOf(2f to 0.22f, 5f to 0.11f, 9f to 0.05f, 14f to 0.02f).forEach { (d0, a) ->
                        val d = d0 * density
                        drawRoundRect(
                            c.accent.copy(alpha = a), Offset(-d, -d), Size(size.width + 2 * d, size.height + 2 * d),
                            CornerRadius(r + d), style = Stroke(2.4f * density)
                        )
                    }
                }
            }
            .clip(shape)
            .background(
                if (c.isDark) Brush.verticalGradient(listOf(Color(0xFF0A2238), Color(0xFF071A2E), Color(0xFF051425)))
                else Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEAF3FB)))
            )
            .border(1.4.dp, c.glowBorder, shape)
            .clearAndSetSemantics { contentDescription = "$description ${hourText}:${minuteText}${amPm?.let { " $it" } ?: ""}, $dateLabel" }
    ) {
        MountainHorizon(Modifier.matchParentSize())
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 58.dp)) {
            val colonW = 26.dp
            val pairGap = 8.dp
            val tileW = min((maxWidth - colonW - pairGap * 2) / 4, maxTileWidth)
            val tileH = tileW * 1.36f
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                val measurer = rememberTextMeasurer(cacheSize = 16)
                val digitStyle = TextStyle(
                    fontFamily = Montserrat,
                    fontWeight = FontWeight.Bold,
                    fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { (tileH * 0.66f).toSp() },
                    fontFeatureSettings = TABULAR,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlipTile(hourText[0], tileW, tileH, measurer, digitStyle, reduced)
                    Spacer(Modifier.width(pairGap))
                    FlipTile(hourText[1], tileW, tileH, measurer, digitStyle, reduced)
                    ClockColon(Modifier.width(colonW).height(tileH))
                    FlipTile(minuteText[0], tileW, tileH, measurer, digitStyle, reduced)
                    Spacer(Modifier.width(pairGap))
                    FlipTile(minuteText[1], tileW, tileH, measurer, digitStyle, reduced)
                }
                Spacer(Modifier.height(16.dp))
                SecondsIndicator(nowState, amPm, Modifier.width(tileW * 4 + colonW + pairGap * 2), reduced)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(dateLabel, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), color = c.text, maxLines = 1)
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(zoneText.uppercase(), style = HudLabel.copy(letterSpacing = 1.sp), color = c.accent, maxLines = 1)
                }
            }
        }
    }
}

/** Ikki nuqta: kichik havorang, yumshoq nur bilan (doimiy animatsiyasiz). */
@Composable
private fun ClockColon(modifier: Modifier) {
    val c = Dn.c
    Box(
        modifier.drawBehind {
            val r = 3.6.dp.toPx()
            val dy = 12.dp.toPx()
            listOf(-dy, dy).forEach { o ->
                val p = Offset(size.width / 2, size.height / 2 + o)
                drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.45f), Color.Transparent), p, r * 3.2f), r * 3.2f, p)
                drawCircle(c.accent, r, p)
            }
        }
    )
}

/** Soniya chizig'i va raqami. Chiziq faqat chizish bosqichida o'qiladi (qayta kompozitsiyasiz). */
@Composable
private fun SecondsIndicator(nowState: State<ZonedDateTime>, amPm: String?, modifier: Modifier, reduced: Boolean) {
    val c = Dn.c
    val second by remember { derivedStateOf { nowState.value.second } }
    val anim = remember { Animatable(second.toFloat()) }
    LaunchedEffect(second) {
        val target = second.toFloat()
        if (reduced || target < anim.value) anim.snapTo(target)
        else anim.animateTo(target, tween(350))
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(10.dp)
                .drawBehind {
                    val y = size.height / 2
                    val sw = 3.dp.toPx()
                    drawLine(
                        (if (c.isDark) Color.White else c.primary).copy(alpha = if (c.isDark) 0.10f else 0.12f),
                        Offset(sw, y), Offset(size.width - sw, y), sw, StrokeCap.Round
                    )
                    val frac = ((anim.value + 1f) / 60f).coerceIn(0f, 1f)
                    val end = sw + (size.width - 2 * sw) * frac
                    drawLine(c.accent.copy(alpha = 0.25f), Offset(sw, y), Offset(end, y), sw * 3f, StrokeCap.Round)
                    drawLine(Brush.horizontalGradient(listOf(c.primary, c.accent), startX = 0f, endX = end), Offset(sw, y), Offset(end, y), sw, StrokeCap.Round)
                }
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "%02d".format(second),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR),
            color = c.accent,
        )
        if (amPm != null) {
            Spacer(Modifier.width(6.dp))
            Text(amPm, style = HudLabel, color = c.textSecondary)
        }
    }
}

/** Bitta mexanik flip plitka. Aylanish faqat graphicsLayer'da — kompozitsiya qayta ishlamaydi. */
@Composable
private fun FlipTile(
    value: Char,
    w: Dp,
    h: Dp,
    measurer: TextMeasurer,
    style: TextStyle,
    reduced: Boolean,
) {
    val c = Dn.c
    var current by remember { mutableStateOf(value) }
    var previous by remember { mutableStateOf(value) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(value) {
        if (value != current) {
            previous = current
            current = value
            if (reduced) progress.snapTo(1f)
            else {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(FLIP_MS, easing = FastOutSlowInEasing))
            }
        }
    }
    val shape = RoundedCornerShape(w * 0.16f)
    Box(
        Modifier
            .size(w, h)
            .drawBehind {
                // Plitka ostidagi soya
                drawRoundRect(
                    Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.18f),
                    topLeft = Offset(0f, 3.dp.toPx()), size = size,
                    cornerRadius = CornerRadius((w * 0.16f).toPx())
                )
            }
            .clip(shape)
            .drawWithContent {
                drawContent()
                // Mexanik bo'linish chizig'i va yon "ilmoqlar"
                val y = size.height / 2
                drawLine(Color(0xFF01060C), Offset(0f, y), Offset(size.width, y), 2.2.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.07f), Offset(0f, y + 1.6.dp.toPx()), Offset(size.width, y + 1.6.dp.toPx()), 0.8.dp.toPx())
                val nw = 2.6.dp.toPx()
                val nh = 7.dp.toPx()
                drawRoundRect(Color(0xFF01060C), Offset(0f, y - nh / 2), Size(nw, nh), CornerRadius(nw / 2))
                drawRoundRect(Color(0xFF01060C), Offset(size.width - nw, y - nh / 2), Size(nw, nh), CornerRadius(nw / 2))
            }
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), c.borderBlue.copy(alpha = 0.45f))), shape)
    ) {
        // 1) Yuqori statik yarim — yangi raqam
        TileHalf(current, top = true, w, h, measurer, style, Modifier)
        // 2) Pastki statik yarim — eski raqam (yangisi ustidan aylanib tushadi)
        TileHalf(previous, top = false, w, h, measurer, style, Modifier.padding(top = h / 2))
        // 3) Yuqori qanot: eski raqamning yuqori yarmi pastga buriladi (0° → -90°)
        TileHalf(
            previous, top = true, w, h, measurer, style,
            Modifier.graphicsLayer {
                val p = progress.value
                alpha = if (p < 0.5f) 1f else 0f
                transformOrigin = TransformOrigin(0.5f, 1f)
                rotationX = -180f * p.coerceAtMost(0.5f)
                cameraDistance = 14f * density
            },
            shade = { (progress.value * 2f).coerceIn(0f, 1f) }
        )
        // 4) Pastki qanot: yangi raqamning pastki yarmi yuqoridan tushadi (90° → 0°)
        TileHalf(
            current, top = false, w, h, measurer, style,
            Modifier
                .padding(top = h / 2)
                .graphicsLayer {
                    val p = progress.value
                    alpha = if (p >= 0.5f) 1f else 0f
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    rotationX = 180f * (1f - p).coerceAtMost(0.5f)
                    cameraDistance = 14f * density
                },
            shade = { ((1f - progress.value) * 2f).coerceIn(0f, 1f) }
        )
    }
}

/** Plitkaning yarmi: metall sirt, shisha aksi va raqamning tegishli yarmi. */
@Composable
private fun TileHalf(
    ch: Char,
    top: Boolean,
    w: Dp,
    h: Dp,
    measurer: TextMeasurer,
    style: TextStyle,
    modifier: Modifier,
    shade: (() -> Float)? = null,
) {
    val c = Dn.c
    Box(
        modifier
            .size(w, h / 2)
            .clipToBounds()
            .drawWithCache {
                val layout: TextLayoutResult = measurer.measure(ch.toString(), style)
                val fullH = size.height * 2
                val fontPx = style.fontSize.toPx()
                // Raqamni vizual markazlash: Montserrat raqam balandligi ≈ 0.70 em
                val baseline = fullH / 2 + fontPx * 0.35f
                val tl = Offset((size.width - layout.size.width) / 2f, baseline - layout.firstBaseline - if (top) 0f else size.height)
                val metal = if (top) Brush.verticalGradient(listOf(c.metalTop, Color(0xFF13243A)))
                else Brush.verticalGradient(listOf(Color(0xFF0E1C2F), c.metalBottom))
                val glare = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.02f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(size.width, size.height * 1.4f)
                )
                val digitBrush = Brush.verticalGradient(
                    listOf(Color.White, Color(0xFFD5E2F0)),
                    startY = tl.y + layout.firstBaseline - fontPx * 0.7f, endY = tl.y + layout.firstBaseline
                )
                onDrawBehind {
                    drawRect(metal)
                    if (top) drawRect(glare)
                    drawText(layout, brush = digitBrush, topLeft = tl)
                    val s = shade?.invoke() ?: 0f
                    if (s > 0f) drawRect(Color.Black.copy(alpha = 0.45f * s))
                }
            }
    )
}

/** Tog' ufqi: uch qatlamli silueta, o'rtada ko'tarilayotgan havorang nur. Bir marta chiziladi. */
@Composable
private fun MountainHorizon(modifier: Modifier) {
    val c = Dn.c
    Box(
        modifier
            .graphicsLayer()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val base = h
                val band = minOf(h * 0.30f, 92.dp.toPx())
                fun ridge(points: List<Pair<Float, Float>>): Path = Path().apply {
                    moveTo(0f, base)
                    points.forEach { (fx, fy) -> lineTo(w * fx, base - band * fy) }
                    lineTo(w, base); close()
                }
                val far = ridge(
                    listOf(0f to 0.42f, 0.06f to 0.55f, 0.12f to 0.48f, 0.19f to 0.72f, 0.25f to 0.60f, 0.31f to 0.66f, 0.38f to 0.46f,
                        0.45f to 0.38f, 0.52f to 0.34f, 0.60f to 0.44f, 0.67f to 0.62f, 0.73f to 0.80f, 0.78f to 0.64f, 0.85f to 0.70f,
                        0.91f to 0.52f, 1f to 0.58f)
                )
                val farEdge = Path().apply {
                    val pts = listOf(0f to 0.42f, 0.06f to 0.55f, 0.12f to 0.48f, 0.19f to 0.72f, 0.25f to 0.60f, 0.31f to 0.66f, 0.38f to 0.46f,
                        0.45f to 0.38f, 0.52f to 0.34f, 0.60f to 0.44f, 0.67f to 0.62f, 0.73f to 0.80f, 0.78f to 0.64f, 0.85f to 0.70f,
                        0.91f to 0.52f, 1f to 0.58f)
                    pts.forEachIndexed { i, (fx, fy) -> if (i == 0) moveTo(w * fx, base - band * fy) else lineTo(w * fx, base - band * fy) }
                }
                val mid = ridge(
                    listOf(0f to 0.30f, 0.08f to 0.44f, 0.15f to 0.36f, 0.22f to 0.50f, 0.30f to 0.34f, 0.38f to 0.22f, 0.45f to 0.12f,
                        0.55f to 0.12f, 0.62f to 0.24f, 0.70f to 0.40f, 0.78f to 0.32f, 0.86f to 0.48f, 0.93f to 0.36f, 1f to 0.42f)
                )
                val near = ridge(
                    listOf(0f to 0.20f, 0.10f to 0.26f, 0.20f to 0.16f, 0.32f to 0.10f, 0.42f to 0.04f, 0.58f to 0.04f, 0.68f to 0.12f,
                        0.80f to 0.20f, 0.90f to 0.14f, 1f to 0.24f)
                )
                val sunC = Offset(w * 0.5f, base - band * 0.06f)
                val sunR = band * 0.30f
                val dark = c.isDark
                onDrawBehind {
                    // Ufq nuri
                    drawCircle(
                        Brush.radialGradient(listOf(c.accent.copy(alpha = if (dark) 0.42f else 0.25f), Color.Transparent), sunC, w * 0.34f),
                        w * 0.34f, sunC
                    )
                    drawPath(far, if (dark) Color(0xFF123A62).copy(alpha = 0.75f) else Color(0xFFC7DDF1))
                    drawPath(farEdge, (if (dark) Color(0xFF6FB6F0) else Color.White).copy(alpha = if (dark) 0.30f else 0.9f), style = Stroke(1.dp.toPx()))
                    // Ko'tarilayotgan "quyosh"
                    drawCircle(Brush.radialGradient(listOf(Color.White, c.accent, c.accent.copy(alpha = 0f)), sunC, sunR * 1.6f), sunR * 1.6f, sunC)
                    drawPath(mid, if (dark) Color(0xFF0B2846) else Color(0xFFAFCDE8))
                    drawPath(near, if (dark) Color(0xFF06182B) else Color(0xFF94BCE0))
                    // Tuman
                    drawRect(
                        Brush.verticalGradient(listOf(Color.Transparent, (if (dark) c.accent else Color.White).copy(alpha = if (dark) 0.06f else 0.3f), Color.Transparent), startY = base - band * 0.5f, endY = base),
                        topLeft = Offset(0f, base - band * 0.5f), size = Size(w, band * 0.5f)
                    )
                    // Ufq chizig'idagi nozik nur
                    drawLine(
                        Brush.horizontalGradient(listOf(Color.Transparent, c.accent.copy(alpha = 0.8f), Color.Transparent), startX = w * 0.25f, endX = w * 0.75f),
                        Offset(w * 0.25f, base - 1.dp.toPx()), Offset(w * 0.75f, base - 1.dp.toPx()), 1.5.dp.toPx()
                    )
                }
            }
    )
}

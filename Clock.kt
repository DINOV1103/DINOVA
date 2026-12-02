package uz.dinova.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import uz.dinova.app.data.ClockMode
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.sin

// =====================================================================
//  DinovaClock — brendning imzo komponenti
// =====================================================================

/**
 * Soniyalik taymer. Ekran ko'rinmasa (STOPPED) to'xtaydi — fon rejimida quvvat sarflanmaydi.
 */
@Composable
fun rememberClockTime(zone: ZoneId): State<ZonedDateTime> {
    val state = remember(zone) { mutableStateOf(ZonedDateTime.now(zone)) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, zone) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                state.value = ZonedDateTime.now(zone)
                delay(1000L - System.currentTimeMillis() % 1000L + 4L)
            }
        }
    }
    return state
}

/**
 * Soniyalarni silliq (har soniyada ~0.4 s) animatsiya qiluvchi holat: kun boshidan soniyalar.
 * Qiymat faqat chizish bosqichida o'qiladi — qayta kompozitsiya bo'lmaydi (quvvat tejash).
 */
@Composable
private fun animatedSeconds(now: ZonedDateTime): State<Float> {
    val target = now.toLocalTime().toSecondOfDay().toFloat()
    val anim = remember { Animatable(target) }
    LaunchedEffect(target) {
        if (target < anim.value - 2f || target - anim.value > 5f) anim.snapTo(target)
        else anim.animateTo(target, tween(420, easing = FastOutSlowInEasing))
    }
    return anim.asState()
}

/** Ingichka soniya chizig'i (faqat chizish bosqichida yangilanadi). */
@Composable
private fun SecondsLine(sec: State<Float>, modifier: Modifier, height: Dp, brush: Brush) {
    val c = Dn.c
    Canvas(modifier.height(height)) {
        val h = size.height
        drawLine(c.textMuted.copy(alpha = 0.18f), Offset(h / 2, h / 2), Offset(size.width - h / 2, h / 2), h, StrokeCap.Round)
        val f = ((sec.value % 60f) / 60f).coerceIn(0f, 1f)
        if (f > 0.005f) {
            drawLine(brush, Offset(h / 2, h / 2), Offset(h / 2 + (size.width - h) * f, h / 2), h, StrokeCap.Round)
        }
    }
}

private fun hourText(now: ZonedDateTime, is24: Boolean): String {
    val h = now.hour
    return if (is24) "%02d".format(h) else "%d".format(if (h % 12 == 0) 12 else h % 12)
}

private fun ampm(now: ZonedDateTime, is24: Boolean): String = if (is24) "" else if (now.hour < 12) "AM" else "PM"

/** "GMT+5 · Tashkent" */
fun zoneLabel(zone: ZoneId, now: ZonedDateTime): String {
    val secs = now.offset.totalSeconds
    val h = secs / 3600
    val m = kotlin.math.abs(secs % 3600) / 60
    val off = "GMT" + (if (secs >= 0) "+" else "-") + kotlin.math.abs(h) + (if (m != 0) ":%02d".format(m) else "")
    val city = zone.id.substringAfterLast('/').replace('_', ' ')
    return "$off · $city"
}

@Composable
fun DinovaClock(
    now: ZonedDateTime,
    mode: ClockMode,
    is24: Boolean,
    dateText: String,
    zoneText: String,
    modifier: Modifier = Modifier,
    description: String = "",
    maxDial: Dp = 250.dp,
    onCycleMode: (() -> Unit)? = null,
) {
    val c = Dn.c
    val timeText = hourText(now, is24) + ":" + "%02d".format(now.minute) + ampm(now, is24).let { if (it.isEmpty()) "" else " $it" }
    Column(
        modifier
            .fillMaxWidth()
            .then(if (onCycleMode != null) Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = description, onClick = onCycleMode) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = "$description: $timeText, $dateText" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = { (fadeIn(tween(380)) + scaleIn(tween(380), initialScale = 0.94f)) togetherWith fadeOut(tween(200)) },
            label = "clockMode"
        ) { m ->
            when (m) {
                ClockMode.HUD -> HudClock(now, is24, maxDial)
                ClockMode.FLIP -> FlipClock(now, is24)
                ClockMode.MINIMAL -> MinimalClock(now, is24)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(dateText, style = MaterialTheme.typography.titleSmall, color = c.text)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(c.accent))
            Spacer(Modifier.width(6.dp))
            Text(zoneText.uppercase(), style = HudLabel, color = c.textSecondary)
        }
        if (onCycleMode != null) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                ClockMode.values().forEach { m ->
                    val w by animateDpAsState(if (m == mode) 16.dp else 5.dp, label = "dot")
                    Box(
                        Modifier
                            .size(width = w, height = 5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (m == mode) c.accent else c.textMuted.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
//  1) HUD: aylana interfeys, 60 ta belgi, animatsiyali soniya yoyi
// ---------------------------------------------------------------------

@Composable
private fun HudClock(now: ZonedDateTime, is24: Boolean, maxDial: Dp) {
    val c = Dn.c
    val secState = animatedSeconds(now)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val d = if (maxWidth < maxDial) maxWidth else maxDial
        Box(Modifier.size(d), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val center = this.center
                val r = size.minDimension / 2f
                val secInMin = (secState.value % 60f)
                val frac = secInMin / 60f

                // Ichki yorug'lik
                drawCircle(
                    Brush.radialGradient(listOf(c.primary.copy(alpha = if (c.isDark) 0.22f else 0.10f), Color.Transparent), center, r * 0.85f),
                    r * 0.85f, center
                )
                // Tashqi halqa
                drawCircle(c.accent.copy(alpha = 0.16f), r - 1.dp.toPx(), center, style = Stroke(1.dp.toPx()))

                // 60 ta belgi
                val outer = r - 7.dp.toPx()
                val current = secInMin.toInt()
                for (i in 0 until 60) {
                    val major = i % 5 == 0
                    val len = when {
                        i == current -> 13.dp.toPx()
                        major -> 10.dp.toPx()
                        else -> 5.dp.toPx()
                    }
                    val a = Math.toRadians((i * 6 - 90).toDouble())
                    val ca = cos(a).toFloat()
                    val sa = sin(a).toFloat()
                    val color = when {
                        i == current -> c.accent
                        i < current -> c.accent.copy(alpha = if (major) 0.75f else 0.45f)
                        else -> c.textMuted.copy(alpha = if (major) 0.45f else 0.22f)
                    }
                    drawLine(
                        color,
                        Offset(center.x + ca * outer, center.y + sa * outer),
                        Offset(center.x + ca * (outer - len), center.y + sa * (outer - len)),
                        strokeWidth = (if (major || i == current) 2.dp else 1.2.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Soniya yoyi (dumi xiralashib boradi)
                val arcR = r - 25.dp.toPx()
                val arcTopLeft = Offset(center.x - arcR, center.y - arcR)
                val arcSize = Size(arcR * 2, arcR * 2)
                drawCircle(c.textMuted.copy(alpha = 0.10f), arcR, center, style = Stroke(2.dp.toPx()))
                if (frac > 0.001f) {
                    rotate(-90f, center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0f to c.accent.copy(alpha = 0.0f),
                                (frac * 0.999f) to c.accent,
                                1f to c.accent.copy(alpha = 0.0f),
                                center = center
                            ),
                            startAngle = 0f, sweepAngle = frac * 360f, useCenter = false,
                            topLeft = arcTopLeft, size = arcSize,
                            style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                // Yoy boshi — yorqin nuqta
                val ha = Math.toRadians((frac * 360f - 90f).toDouble())
                val head = Offset(center.x + cos(ha).toFloat() * arcR, center.y + sin(ha).toFloat() * arcR)
                drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = 0.55f), Color.Transparent), head, 10.dp.toPx()), 10.dp.toPx(), head)
                drawCircle(Color.White, 2.6.dp.toPx(), head)

                // Daqiqa progressi (ichki kobalt halqa)
                val minR = r - 38.dp.toPx()
                val minFrac = (now.minute + secInMin / 60f) / 60f
                drawCircle(c.elevated.copy(alpha = if (c.isDark) 0.9f else 1f), minR, center, style = Stroke(4.dp.toPx()))
                drawArc(
                    color = c.primary,
                    startAngle = -90f, sweepAngle = 360f * minFrac, useCenter = false,
                    topLeft = Offset(center.x - minR, center.y - minR), size = Size(minR * 2, minR * 2),
                    style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
                )
                // 12 ta soat nuqtasi
                val hr = minR - 9.dp.toPx()
                for (i in 0 until 12) {
                    val a = Math.toRadians((i * 30 - 90).toDouble())
                    val p = Offset(center.x + cos(a).toFloat() * hr, center.y + sin(a).toFloat() * hr)
                    val active = i == now.hour % 12
                    drawCircle(if (active) c.accent else c.textMuted.copy(alpha = 0.35f), if (active) 2.4.dp.toPx() else 1.4.dp.toPx(), p)
                }
            }
            // Markaz: katta raqamli vaqt
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    hourText(now, is24) + ":" + "%02d".format(now.minute),
                    style = TextStyle(
                        fontSize = (d.value * 0.19f).sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp,
                        fontFeatureSettings = TABULAR,
                        color = c.text
                    )
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "%02d".format(now.second),
                        style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, fontFeatureSettings = TABULAR, color = c.accent)
                    )
                    val ap = ampm(now, is24)
                    if (ap.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Text(ap, style = HudLabel, color = c.textSecondary)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
//  2) FLIP: varaqlanuvchi raqamlar
// ---------------------------------------------------------------------

@Composable
private fun FlipClock(now: ZonedDateTime, is24: Boolean) {
    val c = Dn.c
    val sec = animatedSeconds(now)
    val h = hourText(now, is24).padStart(2, '0')
    val m = "%02d".format(now.minute)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        val colon = 18.dp
        val gap = 6.dp
        val cardW = ((maxWidth - colon - gap * 4) / 4).coerceAtMost(70.dp)
        val cardH = cardW * 1.42f
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
                FlipDigit(h[0], cardW, cardH)
                FlipDigit(h[1], cardW, cardH)
                Column(Modifier.width(colon), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val on = now.second % 2 == 0
                    repeat(2) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (on) c.accent else c.accent.copy(alpha = 0.35f)))
                    }
                }
                FlipDigit(m[0], cardW, cardH)
                FlipDigit(m[1], cardW, cardH)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SecondsLine(sec, Modifier.width(cardW * 3), 3.dp, c.gradient)
                Spacer(Modifier.width(10.dp))
                Text(
                    "%02d".format(now.second) + ampm(now, is24).let { if (it.isEmpty()) "" else " $it" },
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp, fontFeatureSettings = TABULAR, color = c.accent)
                )
            }
        }
    }
}

@Composable
private fun FlipDigit(digit: Char, width: Dp, height: Dp) {
    val c = Dn.c
    var current by remember { mutableStateOf(digit) }
    var previous by remember { mutableStateOf(digit) }
    val rot = remember { Animatable(180f) }
    LaunchedEffect(digit) {
        if (digit != current) {
            previous = current
            current = digit
            rot.snapTo(0f)
            rot.animateTo(180f, tween(560, easing = FastOutSlowInEasing))
        }
    }
    val r = rot.value
    val fontSize = (height.value * 0.62f).sp
    Box(Modifier.size(width, height)) {
        FlipHalf(current, top = true, width, height, fontSize)
        FlipHalf(if (r < 90f) previous else current, top = false, width, height, fontSize)
        if (r < 180f) {
            if (r <= 90f) {
                FlipHalf(previous, top = true, width, height, fontSize, Modifier.graphicsLayer {
                    rotationX = -r
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    cameraDistance = 14f * density
                })
            } else {
                FlipHalf(current, top = false, width, height, fontSize, Modifier.graphicsLayer {
                    rotationX = 180f - r
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    cameraDistance = 14f * density
                })
            }
        }
        // Markaziy kesik chizig'i
        Box(
            Modifier
                .offset(y = height / 2 - 0.75.dp)
                .size(width, 1.5.dp)
                .background(c.bg.copy(alpha = 0.9f))
        )
    }
}

@Composable
private fun FlipHalf(digit: Char, top: Boolean, width: Dp, height: Dp, fontSize: androidx.compose.ui.unit.TextUnit, modifier: Modifier = Modifier) {
    val c = Dn.c
    val radius = 10.dp
    val shape = if (top) RoundedCornerShape(topStart = radius, topEnd = radius) else RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
    Box(
        modifier
            .offset(y = if (top) 0.dp else height / 2)
            .size(width, height / 2)
            .clip(shape)
            .background(if (top) c.elevated else c.card)
            .then(if (c.isDark) Modifier.background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (top) 0.05f else 0.0f), Color.Transparent))) else Modifier)
            .clipToBounds()
    ) {
        Box(
            Modifier
                .requiredSize(width, height)
                .offset(y = if (top) height / 4 else -height / 4),
            contentAlignment = Alignment.Center
        ) {
            Text(
                digit.toString(),
                style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.Medium, fontFeatureSettings = TABULAR, color = c.text)
            )
        }
    }
}

// ---------------------------------------------------------------------
//  3) MINIMAL: katta ingichka raqamlar va soniya chizig'i
// ---------------------------------------------------------------------

@Composable
private fun MinimalClock(now: ZonedDateTime, is24: Boolean) {
    val c = Dn.c
    val sec = animatedSeconds(now)
    Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                hourText(now, is24) + ":" + "%02d".format(now.minute),
                style = TextStyle(fontSize = 76.sp, fontWeight = FontWeight.Thin, letterSpacing = (-2).sp, fontFeatureSettings = TABULAR, color = c.text)
            )
            Column(Modifier.padding(top = 14.dp, start = 6.dp)) {
                Text(
                    "%02d".format(now.second),
                    style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = TABULAR, color = c.accent)
                )
                val ap = ampm(now, is24)
                if (ap.isNotEmpty()) Text(ap, style = HudLabel, color = c.textSecondary)
            }
        }
        Spacer(Modifier.height(6.dp))
        SecondsLine(sec, Modifier.width(180.dp), 2.dp, androidx.compose.ui.graphics.SolidColor(c.accent))
    }
}

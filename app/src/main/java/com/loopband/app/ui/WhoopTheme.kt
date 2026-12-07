package com.loopband.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.analytics.RecoveryZone
import java.util.Locale

// Exact WHOOP Obsidian Visual Tokens
val WhoopCanvas = Color(0xFF000000)
val WhoopSurface = Color(0xFF12161E)
val WhoopSurfaceElevated = Color(0xFF191F2B)
val WhoopHairline = Color(0xFF222936)
val WhoopTextPrimary = Color(0xFFFFFFFF)
val WhoopTextSecondary = Color(0xFF8F99AB)

val RecoveryGreen = Color(0xFF16E06E)
val RecoveryYellow = Color(0xFFFFBE0B)
val RecoveryRed = Color(0xFFFF2E54)
val StrainBlue = Color(0xFF0095FF)
val SleepPeriwinkle = Color(0xFF7B93FF)
val CoachAccent = Color(0xFF4A53FF)
val WhoopPurple = Color(0xFFA855F7)

// Compatibility aliases
val WhoopBg = WhoopCanvas
val WhoopCard = WhoopSurface
val WhoopCardAlt = WhoopSurfaceElevated
val WhoopBorder = WhoopHairline
val WhoopGreen = RecoveryGreen
val WhoopYellow = RecoveryYellow
val WhoopRed = RecoveryRed
val WhoopCyan = StrainBlue
val WhoopSleepBlue = SleepPeriwinkle
val WhoopTextMuted = WhoopTextSecondary

val WhoopNumStyle = TextStyle(fontFeatureSettings = "tnum")

fun RecoveryZone.color(): Color = when (this) {
    RecoveryZone.GREEN -> RecoveryGreen
    RecoveryZone.YELLOW -> RecoveryYellow
    RecoveryZone.RED -> RecoveryRed
}

@Composable
fun WhoopSplashLoadingScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "splash")
    val sweep by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweep"
    )
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WhoopCanvas),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(132.dp)) {
                Canvas(modifier = Modifier.size(132.dp)) {
                    val strokePx = 7.dp.toPx()
                    val pad = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = WhoopSurfaceElevated,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )
                    drawArc(
                        color = RecoveryGreen,
                        startAngle = rotation,
                        sweepAngle = 210f * sweep,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = StrainBlue,
                        startAngle = rotation + 180f,
                        sweepAngle = 110f * (1f - sweep * 0.4f),
                        useCenter = false,
                        topLeft = Offset(pad + 14.dp.toPx(), pad + 14.dp.toPx()),
                        size = Size(arcSize.width - 28.dp.toPx(), arcSize.height - 28.dp.toPx()),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "FT",
                    color = WhoopTextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "FIT TRACKER",
                color = WhoopTextPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "BY ZAWAD",
                color = RecoveryGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Restoring cloud biometrics...",
                color = WhoopTextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun WhoopSectionTitle(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            color = WhoopTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun WhoopSectionCard(
    title: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(WhoopSurface)
            .border(0.75.dp, WhoopHairline, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        if (title != null || trailing != null) {
            WhoopSectionTitle(title = title.orEmpty(), trailing = trailing)
            Spacer(modifier = Modifier.height(10.dp))
        }
        content()
    }
}

@Composable
fun WhoopTriadRing(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    ringColor: Color,
    isHero: Boolean = false,
    onClick: () -> Unit
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "triad"
    )
    val dialSize = if (isHero) 114.dp else 94.dp
    val strokeWidth = if (isHero) 9.dp else 7.5.dp

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(dialSize)) {
            Canvas(modifier = Modifier.size(dialSize)) {
                val strokePx = strokeWidth.toPx()
                val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                drawArc(
                    color = WhoopSurfaceElevated,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                if (animProgress > 0.005f) {
                    drawArc(
                        color = ringColor,
                        startAngle = 135f,
                        sweepAngle = 270f * animProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    color = WhoopTextPrimary,
                    fontSize = if (isHero) 26.sp else 20.sp,
                    fontWeight = FontWeight.Black,
                    style = WhoopNumStyle
                )
                Text(
                    text = title,
                    color = ringColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = WhoopTextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = WhoopTextSecondary,
            fontSize = 10.sp,
            style = WhoopNumStyle,
            maxLines = 1
        )
    }
}

@Composable
fun WhoopHeroDial(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    ringColor: Color,
    targetMinProgress: Float? = null,
    targetMaxProgress: Float? = null,
    dialSize: Dp = 176.dp
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700),
        label = "heroDial"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(dialSize)) {
            Canvas(modifier = Modifier.size(dialSize)) {
                val strokePx = 12.dp.toPx()
                val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                drawArc(
                    color = WhoopSurfaceElevated,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                if (targetMinProgress != null && targetMaxProgress != null && targetMaxProgress > targetMinProgress) {
                    val startAngle = 135f + 270f * targetMinProgress.coerceIn(0f, 1f)
                    val sweep = 270f * (targetMaxProgress.coerceIn(0f, 1f) - targetMinProgress.coerceIn(0f, 1f))
                    drawArc(
                        color = ringColor.copy(alpha = 0.25f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }

                if (animProgress > 0.005f) {
                    drawArc(
                        color = ringColor,
                        startAngle = 135f,
                        sweepAngle = 270f * animProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    color = WhoopTextPrimary,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    style = WhoopNumStyle
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title.uppercase(),
                    color = ringColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = WhoopTextSecondary,
                        fontSize = 11.sp,
                        style = WhoopNumStyle
                    )
                }
            }
        }
    }
}

@Composable
fun CircularMetricRing(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    ringColor: Color,
    size: Dp = 96.dp,
    strokeWidth: Dp = 8.dp
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "ring"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
            Canvas(modifier = Modifier.size(size)) {
                val strokePx = strokeWidth.toPx()
                val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                drawArc(
                    color = WhoopSurfaceElevated,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                if (animProgress > 0.005f) {
                    drawArc(
                        color = ringColor,
                        startAngle = 135f,
                        sweepAngle = 270f * animProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    color = WhoopTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    style = WhoopNumStyle
                )
                Text(
                    text = title,
                    color = ringColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = subtitle, color = WhoopTextSecondary, fontSize = 11.sp, style = WhoopNumStyle)
    }
}

@Composable
fun StressTimelineChart(
    hourlyStress: List<Pair<String, Double>>,
    modifier: Modifier = Modifier
) {
    if (hourlyStress.isEmpty() || hourlyStress.all { it.second <= 0.0 }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0D12)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "24h stress timeline populates after HR/HRV sync",
                color = WhoopTextSecondary,
                fontSize = 11.sp
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0D12))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            hourlyStress.forEach { (_, value) ->
                val ratio = if (value > 0.0) (value / 3.0).toFloat().coerceIn(0.14f, 1f) else 0.12f
                val barColor = when {
                    value <= 0.0 -> WhoopSurfaceElevated
                    value < 1.0 -> RecoveryGreen
                    value < 2.0 -> RecoveryYellow
                    else -> RecoveryRed
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((46 * ratio).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(barColor)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("00:00", color = WhoopTextSecondary, fontSize = 9.sp, style = WhoopNumStyle)
            Text("06:00", color = WhoopTextSecondary, fontSize = 9.sp, style = WhoopNumStyle)
            Text("12:00", color = WhoopTextSecondary, fontSize = 9.sp, style = WhoopNumStyle)
            Text("18:00", color = WhoopTextSecondary, fontSize = 9.sp, style = WhoopNumStyle)
            Text("23:00", color = WhoopTextSecondary, fontSize = 9.sp, style = WhoopNumStyle)
        }
    }
}

@Composable
fun HrTimelineChart(
    points: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0D12)),
            contentAlignment = Alignment.Center
        ) {
            Text("Need 5-minute HR samples to render 24h heart rate line", color = WhoopTextSecondary, fontSize = 11.sp)
        }
        return
    }

    val minHr = (points.minOf { it.second } - 8).coerceAtLeast(35)
    val maxHr = (points.maxOf { it.second } + 8).coerceAtLeast(minHr + 25)
    val range = (maxHr - minHr).toFloat().coerceAtLeast(1f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0D12))
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val linePath = Path()
                val fillPath = Path()
                val stepX = size.width / (points.size - 1).coerceAtLeast(1)

                points.forEachIndexed { idx, (_, bpm) ->
                    val x = idx * stepX
                    val yRatio = ((bpm - minHr) / range).coerceIn(0f, 1f)
                    val y = size.height - (yRatio * size.height)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == points.lastIndex) {
                        fillPath.lineTo(x, size.height)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(StrainBlue.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = StrainBlue,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = "Max ${points.maxOf { it.second }} bpm",
                color = WhoopTextSecondary,
                fontSize = 9.sp,
                style = WhoopNumStyle,
                modifier = Modifier.align(Alignment.TopEnd)
            )
            Text(
                text = "Min ${points.minOf { it.second }} bpm",
                color = WhoopTextSecondary,
                fontSize = 9.sp,
                style = WhoopNumStyle,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(points.first().first, color = WhoopTextSecondary, fontSize = 9.sp, style = WhoopNumStyle)
            Text(points[points.size / 2].first, color = WhoopTextSecondary, fontSize = 9.sp, style = WhoopNumStyle)
            Text(points.last().first, color = WhoopTextSecondary, fontSize = 9.sp, style = WhoopNumStyle)
        }
    }
}

@Composable
fun StressMonitorGauge(stressScore: Double, stressLabel: String) {
    val ratio = (stressScore / 3.0).toFloat().coerceIn(0f, 1f)
    val gaugeColor = when {
        stressScore < 1.0 -> RecoveryGreen
        stressScore < 2.0 -> RecoveryYellow
        else -> RecoveryRed
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = if (stressScore > 0) String.format(Locale.US, "%.1f / 3.0", stressScore) else "--",
                color = gaugeColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                style = WhoopNumStyle
            )
            Text(
                text = stressLabel.uppercase(),
                color = gaugeColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(WhoopSurfaceElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(gaugeColor)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0.0 Low", color = WhoopTextSecondary, fontSize = 10.sp)
            Text("1.5 Moderate", color = WhoopTextSecondary, fontSize = 10.sp)
            Text("3.0 High", color = WhoopTextSecondary, fontSize = 10.sp)
        }
    }
}

@Composable
fun PaceOfAgingScale(paceOfAging: Double) {
    val clamped = paceOfAging.coerceIn(0.6, 1.3)
    val ratio = ((clamped - 0.6) / 0.7).toFloat().coerceIn(0.02f, 0.98f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.CenterStart) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(RecoveryGreen, RecoveryYellow, RecoveryRed)
                        )
                    )
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                if (ratio > 0.01f) Spacer(modifier = Modifier.weight(ratio))
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(WhoopTextPrimary)
                        .border(2.dp, WhoopCanvas, CircleShape)
                )
                if (1f - ratio > 0.01f) Spacer(modifier = Modifier.weight((1f - ratio).coerceAtLeast(0.01f)))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0.6x Slower", color = RecoveryGreen, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text("1.0x Normal", color = WhoopTextSecondary, fontSize = 10.sp)
            Text("1.3x Faster", color = RecoveryRed, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ZoneDistributionBar(zoneMinutes: List<Int>) {
    val total = zoneMinutes.sum().coerceAtLeast(1)
    val zoneColors = listOf(Color(0xFF64748B), StrainBlue, RecoveryGreen, RecoveryYellow, RecoveryRed)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(WhoopSurfaceElevated)
        ) {
            if (zoneMinutes.sum() > 0) {
                zoneMinutes.forEachIndexed { idx, min ->
                    if (min > 0) {
                        Box(
                            modifier = Modifier
                                .weight(min.toFloat() / total.toFloat())
                                .height(10.dp)
                                .background(zoneColors[idx])
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            zoneMinutes.forEachIndexed { idx, min ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(zoneColors[idx])
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Z${idx + 1} ${min}m",
                        color = WhoopTextSecondary,
                        fontSize = 10.sp,
                        style = WhoopNumStyle
                    )
                }
            }
        }
    }
}

/**
 * Veepoo Precision Sleep Hypnogram (`VeepooSDK Android Api - English.md` line 1116):
 * '0' = Deep Sleep, '1' = Light Sleep, '2' = REM, '3' = Insomnia, '4' = Awake
 */
@Composable
fun SleepHypnogramChart(sleepLine: String, modifier: Modifier = Modifier) {
    if (sleepLine.isBlank()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0D12)),
            contentAlignment = Alignment.Center
        ) {
            Text("No 1-min hypnogram stored for this session", color = WhoopTextSecondary, fontSize = 11.sp)
        }
        return
    }

    val deepColor = Color(0xFF4F46E5)
    val lightColor = SleepPeriwinkle
    val remColor = Color(0xFF93C5FD)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(94.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0D12))
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            val len = sleepLine.length
            val step = (len / 140).coerceAtLeast(1)
            val buckets = (0 until len step step).map { idx -> sleepLine[idx] }
            val barWidth = size.width / buckets.size.coerceAtLeast(1)

            buckets.forEachIndexed { index, ch ->
                val (levelRatio, color) = when (ch) {
                    '0' -> 0.92f to deepColor       // Deep Sleep
                    '1' -> 0.56f to lightColor      // Light Sleep
                    '2' -> 0.74f to remColor        // REM
                    '3' -> 0.36f to RecoveryYellow  // Insomnia / Disturbed
                    '4' -> 0.20f to RecoveryRed     // Awake
                    else -> 0.45f to lightColor
                }
                val barH = size.height * levelRatio
                drawRoundRect(
                    color = color,
                    topLeft = Offset(index * barWidth, size.height - barH),
                    size = Size((barWidth * 0.92f).coerceAtLeast(1.5f), barH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LegendDot("Deep", deepColor)
            LegendDot("Light", lightColor)
            LegendDot("REM", remColor)
            LegendDot("Insomnia", RecoveryYellow)
            LegendDot("Awake", RecoveryRed)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = WhoopTextSecondary, fontSize = 10.sp)
    }
}

@Composable
fun MiniBarTrendChart(
    items: List<Pair<String, Float>>,
    maxValue: Float,
    barColor: (Float) -> Color,
    valueFormatter: (Float) -> String
) {
    if (items.isEmpty()) {
        Text("No trend data yet", color = WhoopTextSecondary, fontSize = 12.sp)
        return
    }
    val ordered = items.reversed()
    val safeMax = maxValue.coerceAtLeast(1f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            ordered.forEach { (date, v) ->
                val ratio = (v / safeMax).coerceIn(0.06f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (ordered.size <= 14) {
                        Text(
                            text = if (v > 0f) valueFormatter(v) else "-",
                            color = Color(0xFFCBD5E1),
                            fontSize = 8.sp,
                            style = WhoopNumStyle,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height((54 * ratio).dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (v > 0f) barColor(v) else WhoopSurfaceElevated)
                    )
                    if (ordered.size <= 14) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = date.takeLast(5),
                            color = WhoopTextSecondary,
                            fontSize = 8.sp,
                            style = WhoopNumStyle,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

fun formatMinutes(minutes: Int): String {
    if (minutes <= 0) return "--"
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

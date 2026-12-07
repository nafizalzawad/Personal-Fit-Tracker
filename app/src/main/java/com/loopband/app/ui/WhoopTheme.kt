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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.analytics.RecoveryZone

val WhoopBg = Color(0xFF000000)
val WhoopSurface = Color(0xFF0B0E14)
val WhoopCard = Color(0xFF10151E)
val WhoopCardAlt = Color(0xFF171E2B)
val WhoopBorder = Color(0xFF202938)
val WhoopGreen = Color(0xFF16E06E)
val WhoopYellow = Color(0xFFFFBE0B)
val WhoopRed = Color(0xFFFF2E54)
val WhoopCyan = Color(0xFF00A3FF)
val WhoopSleepBlue = Color(0xFF7B93FF)
val WhoopPurple = Color(0xFFA855F7)
val WhoopTextMuted = Color(0xFF8B96A9)

fun RecoveryZone.color(): Color = when (this) {
    RecoveryZone.GREEN -> WhoopGreen
    RecoveryZone.YELLOW -> WhoopYellow
    RecoveryZone.RED -> WhoopRed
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
            .background(WhoopBg),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(132.dp)) {
                Canvas(modifier = Modifier.size(132.dp)) {
                    val strokePx = 7.dp.toPx()
                    val pad = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = Color(0xFF171E2B),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )
                    drawArc(
                        color = WhoopGreen,
                        startAngle = rotation,
                        sweepAngle = 210f * sweep,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = WhoopCyan,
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
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "FIT TRACKER",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "BY ZAWAD",
                color = WhoopGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Syncing cloud biometrics & E500 readiness...",
                color = WhoopTextMuted,
                fontSize = 12.sp
            )
        }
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
            .clip(RoundedCornerShape(16.dp))
            .background(WhoopCard)
            .border(1.dp, WhoopBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        if (title != null || trailing != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        color = WhoopTextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                }
                if (trailing != null) trailing()
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        content()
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
                    color = Color(0xFF1D2432),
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
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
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
        Text(text = subtitle, color = WhoopTextMuted, fontSize = 11.sp)
    }
}

@Composable
fun StressMonitorGauge(stressScore: Double, stressLabel: String) {
    val ratio = (stressScore / 3.0).toFloat().coerceIn(0f, 1f)
    val gaugeColor = when {
        stressScore < 1.0 -> WhoopGreen
        stressScore < 2.0 -> WhoopYellow
        else -> WhoopRed
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = if (stressScore > 0) String.format("%.1f / 3.0", stressScore) else "--",
                color = gaugeColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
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
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF1D2432))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(gaugeColor)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0.0 Restorative", color = WhoopTextMuted, fontSize = 10.sp)
            Text("1.5 Moderate", color = WhoopTextMuted, fontSize = 10.sp)
            Text("3.0 High", color = WhoopTextMuted, fontSize = 10.sp)
        }
    }
}

@Composable
fun ZoneDistributionBar(zoneMinutes: List<Int>) {
    val total = zoneMinutes.sum().coerceAtLeast(1)
    val zoneColors = listOf(Color(0xFF64748B), WhoopCyan, WhoopGreen, WhoopYellow, WhoopRed)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF1D2432))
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
                    Text(text = "Z${idx + 1} ${min}m", color = WhoopTextMuted, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun SleepHypnogramChart(sleepLine: String, modifier: Modifier = Modifier) {
    if (sleepLine.isBlank()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF070A0F)),
            contentAlignment = Alignment.Center
        ) {
            Text("No hypnogram timeline stored for this session", color = WhoopTextMuted, fontSize = 11.sp)
        }
        return
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF070A0F))
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        val len = sleepLine.length
        val step = (len / 120).coerceAtLeast(1)
        val buckets = (0 until len step step).map { idx -> sleepLine[idx] }
        val barWidth = size.width / buckets.size.coerceAtLeast(1)

        buckets.forEachIndexed { index, ch ->
            val (levelRatio, color) = when (ch) {
                '0', '4' -> 0.25f to WhoopYellow
                '1' -> 0.55f to WhoopSleepBlue
                '2' -> 0.92f to Color(0xFF3B82F6)
                '3' -> 0.72f to WhoopPurple
                else -> 0.45f to WhoopSleepBlue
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
}

@Composable
fun MiniBarTrendChart(
    items: List<Pair<String, Float>>,
    maxValue: Float,
    barColor: (Float) -> Color,
    valueFormatter: (Float) -> String
) {
    if (items.isEmpty()) {
        Text("No trend data yet", color = WhoopTextMuted, fontSize = 12.sp)
        return
    }
    val ordered = items.reversed()
    val safeMax = maxValue.coerceAtLeast(1f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            ordered.forEach { (date, v) ->
                val ratio = (v / safeMax).coerceIn(0.06f, 1f)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (v > 0f) valueFormatter(v) else "-",
                        color = Color(0xFFCBD5E1),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height((54 * ratio).dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (v > 0f) barColor(v) else Color(0xFF1D2432))
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(text = date.takeLast(5), color = WhoopTextMuted, fontSize = 9.sp, maxLines = 1)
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

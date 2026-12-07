package com.loopband.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.analytics.AnalyticsSnapshot
import com.loopband.app.analytics.DailyAnalytics
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendsTab(
    snapshot: AnalyticsSnapshot,
    day: DailyAnalytics,
    liveHrBpm: Int?,
    isRefreshing: Boolean,
    onPullRefresh: () -> Unit,
    onOpenBreathwork: () -> Unit,
    onBuildExportJson: () -> String
) {
    val context = LocalContext.current
    val refreshState = rememberPullToRefreshState()
    var windowDays by remember { mutableIntStateOf(7) }
    val slice = remember(snapshot.history, windowDays) {
        snapshot.history.take(windowDays)
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onPullRefresh,
        state = refreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = refreshState,
                isRefreshing = isRefreshing,
                containerColor = WhoopSurfaceElevated,
                color = RecoveryGreen,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .background(WhoopCanvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(WhoopCanvas),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. WHOOP Health Monitor Vitals Checklist
            item {
                WhoopSectionCard(
                    title = "HEALTH MONITOR",
                    trailing = {
                        Text(
                            text = "VS BASELINE",
                            color = WhoopTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                ) {
                    HealthCheckRow(
                        label = "Live Heart Rate",
                        valueText = liveHrBpm?.let { "$it bpm" } ?: if (day.avgHrBpm > 0) "Avg ${day.avgHrBpm} bpm" else "--",
                        rangeText = "Resting base ${snapshot.baselineRhr.roundToInt()} bpm",
                        inRange = (liveHrBpm ?: day.avgHrBpm) in 45..110,
                        hasData = (liveHrBpm ?: day.avgHrBpm) > 0
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))

                    HealthCheckRow(
                        label = "Resting Heart Rate",
                        valueText = if (day.rhrBpm > 0) "${day.rhrBpm} bpm" else "--",
                        rangeText = "Typical ${snapshot.baselineRhr.roundToInt() - 4}–${snapshot.baselineRhr.roundToInt() + 4} bpm",
                        inRange = abs(day.rhrBpm - snapshot.baselineRhr) <= 5.0,
                        hasData = day.rhrBpm > 0
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))

                    HealthCheckRow(
                        label = "HRV",
                        valueText = if (day.hrvMs > 0) "${day.hrvMs} ms" else "--",
                        rangeText = "Baseline ${snapshot.baselineHrv.roundToInt()} ms",
                        inRange = day.hrvMs >= snapshot.baselineHrv * 0.88,
                        hasData = day.hrvMs > 0
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))

                    HealthCheckRow(
                        label = "Respiratory Rate",
                        valueText = if (day.respRate > 0) String.format(Locale.US, "%.1f rpm", day.respRate) else "--",
                        rangeText = String.format(Locale.US, "Baseline %.1f rpm", snapshot.baselineRespRate),
                        inRange = abs(day.respRate - snapshot.baselineRespRate) <= 2.2,
                        hasData = day.respRate > 0
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))

                    HealthCheckRow(
                        label = "Blood Oxygen (SpO2)",
                        valueText = if (day.spo2Avg > 0) String.format(Locale.US, "%.1f%%", day.spo2Avg) else "--",
                        rangeText = "Healthy >= 95%",
                        inRange = day.spo2Avg >= 95.0,
                        hasData = day.spo2Avg > 0
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))

                    val validTemp = day.skinTempC in 25.0..43.0
                    HealthCheckRow(
                        label = "Skin Temperature",
                        valueText = if (validTemp) String.format(Locale.US, "%.1f°C", day.skinTempC) else "--",
                        rangeText = String.format(Locale.US, "Baseline %.1f°C", snapshot.baselineTempC),
                        inRange = abs(day.skinTempC - snapshot.baselineTempC) <= 0.8,
                        hasData = validTemp
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))

                    HealthCheckRow(
                        label = "Blood Pressure (Trend)",
                        valueText = if (day.bpHighAvg > 0) "${day.bpHighAvg}/${day.bpLowAvg} mmHg" else "--",
                        rangeText = "Optimal < 130/85 mmHg",
                        inRange = day.bpHighAvg in 85..135,
                        hasData = day.bpHighAvg > 0
                    )
                }
            }

            // 2. Healthspan & Pace of Aging
            item {
                val hs = snapshot.healthspan
                val isYounger = hs.biologicalAge <= hs.chronologicalAge
                WhoopSectionCard(
                    title = "HEALTHSPAN & PACE OF AGING",
                    trailing = {
                        Text(
                            text = if (hs.paceOfAging <= 1.0) "SLOWER AGING" else "ELEVATED PACE",
                            color = if (hs.paceOfAging <= 1.0) RecoveryGreen else RecoveryYellow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("WHOOP AGE", color = WhoopTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(
                                text = String.format(Locale.US, "%.1f yrs", hs.biologicalAge),
                                color = if (isYounger) RecoveryGreen else RecoveryYellow,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                style = WhoopNumStyle
                            )
                            Text(
                                text = "Chronological: ${hs.chronologicalAge} yrs",
                                color = WhoopTextSecondary,
                                fontSize = 11.sp,
                                style = WhoopNumStyle
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PACE OF AGING", color = WhoopTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(
                                text = String.format(Locale.US, "%.2fx", hs.paceOfAging),
                                color = if (hs.paceOfAging <= 1.0) RecoveryGreen else RecoveryYellow,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                style = WhoopNumStyle
                            )
                            Text("Target <= 1.0x", color = WhoopTextSecondary, fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    PaceOfAgingScale(paceOfAging = hs.paceOfAging)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(hs.summaryNote, color = WhoopTextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }

            // 3. Stress Monitor + Breathwork
            item {
                WhoopSectionCard(title = "DAILY STRESS MONITOR") {
                    StressMonitorGauge(stressScore = day.stressScore, stressLabel = day.stressLabel)
                    Spacer(modifier = Modifier.height(10.dp))
                    StressTimelineChart(hourlyStress = day.hourlyStressTimeline)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenBreathwork,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = RecoveryGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lower Stress with 2-Min Breathwork", color = RecoveryGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 4. Multi-Window Trend Graphs (7D / 14D / 30D)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BIOMETRIC TRENDS",
                        color = WhoopTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(WhoopSurface)
                            .border(0.75.dp, WhoopHairline, RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(7, 14, 30).forEach { w ->
                            val selected = windowDays == w
                            Text(
                                text = "${w}D",
                                color = if (selected) Color.Black else WhoopTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                style = WhoopNumStyle,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (selected) RecoveryGreen else Color.Transparent)
                                    .clickable { windowDays = w }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            item {
                WhoopSectionCard(title = "RECOVERY TREND (%) • ${windowDays}D") {
                    MiniBarTrendChart(
                        items = slice.map { it.date to it.recoveryPct.toFloat() },
                        maxValue = 100f,
                        barColor = { v ->
                            when {
                                v >= 67f -> RecoveryGreen
                                v >= 34f -> RecoveryYellow
                                else -> RecoveryRed
                            }
                        },
                        valueFormatter = { "${it.toInt()}%" }
                    )
                }
            }

            item {
                WhoopSectionCard(title = "STRAIN TREND (0–21) • ${windowDays}D") {
                    MiniBarTrendChart(
                        items = slice.map { it.date to it.strainScore.toFloat() },
                        maxValue = 21f,
                        barColor = { StrainBlue },
                        valueFormatter = { String.format(Locale.US, "%.1f", it) }
                    )
                }
            }

            item {
                WhoopSectionCard(title = "SLEEP HOURS • ${windowDays}D") {
                    MiniBarTrendChart(
                        items = slice.map { it.date to (it.sleepTotalMin / 60f) },
                        maxValue = 10f,
                        barColor = { SleepPeriwinkle },
                        valueFormatter = { String.format(Locale.US, "%.1fh", it) }
                    )
                }
            }

            item {
                WhoopSectionCard(title = "HRV TREND (MS) • ${windowDays}D") {
                    val maxHrv = (slice.maxOfOrNull { it.hrvMs } ?: 80).coerceAtLeast(60).toFloat()
                    MiniBarTrendChart(
                        items = slice.map { it.date to it.hrvMs.toFloat() },
                        maxValue = maxHrv,
                        barColor = { RecoveryGreen },
                        valueFormatter = { "${it.toInt()}" }
                    )
                }
            }

            item {
                WhoopSectionCard(title = "RESTING HEART RATE (BPM) • ${windowDays}D") {
                    val maxRhr = (slice.maxOfOrNull { it.rhrBpm } ?: 80).coerceAtLeast(70).toFloat()
                    MiniBarTrendChart(
                        items = slice.map { it.date to it.rhrBpm.toFloat() },
                        maxValue = maxRhr,
                        barColor = { RecoveryYellow },
                        valueFormatter = { "${it.toInt()}" }
                    )
                }
            }

            // 5. Free Cloud Report Export
            item {
                Button(
                    onClick = {
                        val json = onBuildExportJson()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Fit Tracker by Zawad Health Report")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export Health Report (JSON)"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhoopSurfaceElevated,
                        contentColor = WhoopTextPrimary
                    ),
                    border = androidx.compose.foundation.BorderStroke(0.75.dp, WhoopHairline)
                ) {
                    Icon(Icons.Default.IosShare, contentDescription = null, tint = StrainBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Health Report (JSON)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun HealthCheckRow(
    label: String,
    valueText: String,
    rangeText: String,
    inRange: Boolean,
    hasData: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = WhoopTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(rangeText, color = WhoopTextSecondary, fontSize = 11.sp, style = WhoopNumStyle)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.End) {
                Text(valueText, color = WhoopTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, style = WhoopNumStyle)
                Text(
                    text = when {
                        !hasData -> "Waiting sync"
                        inRange -> "Within range"
                        else -> "Out of range"
                    },
                    color = when {
                        !hasData -> WhoopTextSecondary
                        inRange -> RecoveryGreen
                        else -> RecoveryYellow
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (!hasData || inRange) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = when {
                    !hasData -> WhoopTextSecondary
                    inRange -> RecoveryGreen
                    else -> RecoveryYellow
                },
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

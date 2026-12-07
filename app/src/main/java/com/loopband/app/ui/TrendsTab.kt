package com.loopband.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.analytics.AnalyticsSnapshot
import com.loopband.app.analytics.DailyAnalytics
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendsTab(
    snapshot: AnalyticsSnapshot,
    day: DailyAnalytics,
    isRefreshing: Boolean,
    onPullRefresh: () -> Unit
) {
    val recent = snapshot.history.take(7)

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onPullRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(2.dp)) }

            // Healthspan / Pace of Aging (Whoop 5.0 flagship)
            item {
                val hs = snapshot.healthspan
                val isYounger = hs.biologicalAge <= hs.chronologicalAge
                WhoopSectionCard(title = "HEALTHSPAN & PACE OF AGING") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("BIOMETRIC AGE", color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${hs.biologicalAge} yrs",
                                color = if (isYounger) WhoopGreen else WhoopYellow,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text("Actual: ${hs.chronologicalAge} yrs", color = WhoopTextMuted, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PACE OF AGING", color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${hs.paceOfAging}x",
                                color = if (hs.paceOfAging <= 1.0) WhoopGreen else WhoopYellow,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(if (hs.paceOfAging <= 1.0) "Slower aging" else "Elevated strain", color = WhoopTextMuted, fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(hs.summaryNote, color = Color(0xFFD5DCE8), fontSize = 12.sp)
                }
            }

            // Health Monitor
            item {
                WhoopSectionCard(title = "HEALTH MONITOR • ${day.date} VS BASELINE") {
                    HealthMonitorRow(
                        label = "Resting Heart Rate",
                        todayValue = if (day.rhrBpm > 0) "${day.rhrBpm} bpm" else "--",
                        baselineValue = "Base ${snapshot.baselineRhr.toInt()} bpm",
                        inRange = day.rhrBpm == 0 || abs(day.rhrBpm - snapshot.baselineRhr) <= 6.0
                    )
                    HealthMonitorRow(
                        label = "Heart Rate Variability",
                        todayValue = if (day.hrvMs > 0) "${day.hrvMs} ms" else "--",
                        baselineValue = "Base ${snapshot.baselineHrv.toInt()} ms",
                        inRange = day.hrvMs == 0 || day.hrvMs >= snapshot.baselineHrv * 0.82
                    )
                    HealthMonitorRow(
                        label = "Blood Oxygen (SpO2)",
                        todayValue = if (day.spo2Avg > 0) "${day.spo2Avg}%" else "--",
                        baselineValue = "Normal ≥ 95%",
                        inRange = day.spo2Avg == 0.0 || day.spo2Avg >= 95.0
                    )
                    HealthMonitorRow(
                        label = "Respiratory Rate",
                        todayValue = if (day.respRate > 0) "${day.respRate} rpm" else "--",
                        baselineValue = "Normal 12–20 rpm",
                        inRange = day.respRate == 0.0 || day.respRate in 10.0..22.0
                    )
                    HealthMonitorRow(
                        label = "Skin Temperature",
                        todayValue = if (day.skinTempC > 0) "${day.skinTempC}°C" else "--",
                        baselineValue = "Base ${String.format("%.1f", snapshot.baselineTempC)}°C",
                        inRange = day.skinTempC == 0.0 || abs(day.skinTempC - snapshot.baselineTempC) <= 0.8
                    )
                    HealthMonitorRow(
                        label = "Blood Pressure (Trend)",
                        todayValue = if (day.bpHighAvg > 0) "${day.bpHighAvg}/${day.bpLowAvg} mmHg" else "--",
                        baselineValue = "Optical PPG estimate",
                        inRange = day.bpHighAvg == 0 || day.bpHighAvg in 90..135
                    )
                }
            }

            // Journal Habit Impact Correlations (Reddit Wishlist!)
            item {
                WhoopSectionCard(title = "JOURNAL IMPACT CORRELATIONS") {
                    if (snapshot.habitImpacts.isEmpty()) {
                        Text(
                            text = "Log journal tags over 2+ days to calculate exact Recovery % and HRV impacts per habit.",
                            color = WhoopTextMuted,
                            fontSize = 12.sp
                        )
                    } else {
                        snapshot.habitImpacts.take(8).forEach { imp ->
                            val sign = if (imp.recoveryDeltaPct >= 0) "+" else ""
                            val color = if (imp.recoveryDeltaPct >= 0) WhoopGreen else WhoopRed
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${imp.tag} (${imp.sampleCount}d)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "$sign${imp.recoveryDeltaPct}% Rec • ${if (imp.hrvDeltaMs >= 0) "+" else ""}${imp.hrvDeltaMs}ms HRV",
                                    color = color,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Strength PRs & Overload Suggestions (Reddit Wishlist!)
            if (snapshot.strengthPrs.isNotEmpty()) {
                item {
                    WhoopSectionCard(title = "STRENGTH PRs & OVERLOAD COACH") {
                        snapshot.strengthPrs.take(6).forEach { pr ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(pr.exerciseName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("${pr.bestWeightKg} kg × ${pr.bestReps}", color = WhoopCyan, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text(pr.suggestion, color = WhoopGreen, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            item {
                WhoopSectionCard(title = "RECOVERY TREND (7 DAYS)") {
                    MiniBarTrendChart(
                        items = recent.map { it.date to it.recoveryPct.toFloat() },
                        maxValue = 100f,
                        barColor = { v ->
                            when {
                                v >= 67f -> WhoopGreen
                                v >= 34f -> WhoopYellow
                                else -> WhoopRed
                            }
                        },
                        valueFormatter = { "${it.toInt()}%" }
                    )
                }
            }

            item {
                WhoopSectionCard(title = "DAY STRAIN TREND (0–21)") {
                    MiniBarTrendChart(
                        items = recent.map { it.date to it.strainScore.toFloat() },
                        maxValue = 21f,
                        barColor = { WhoopCyan },
                        valueFormatter = { String.format("%.1f", it) }
                    )
                }
            }

            item {
                WhoopSectionCard(title = "SLEEP DURATION TREND (HOURS)") {
                    MiniBarTrendChart(
                        items = recent.map { it.date to (it.sleepTotalMin / 60f) },
                        maxValue = 10f,
                        barColor = { WhoopSleepBlue },
                        valueFormatter = { String.format("%.1fh", it) }
                    )
                }
            }

            item {
                WhoopSectionCard(title = "RESTING HEART RATE TREND (BPM)") {
                    val maxRhr = (recent.maxOfOrNull { it.rhrBpm } ?: 80).coerceAtLeast(75).toFloat()
                    MiniBarTrendChart(
                        items = recent.map { it.date to it.rhrBpm.toFloat() },
                        maxValue = maxRhr,
                        barColor = { WhoopGreen },
                        valueFormatter = { "${it.toInt()}" }
                    )
                }
            }

            item {
                WhoopSectionCard(title = "DAILY STEPS TREND") {
                    val maxSteps = (recent.maxOfOrNull { it.stepsTotal } ?: 8000).coerceAtLeast(4000).toFloat()
                    MiniBarTrendChart(
                        items = recent.map { it.date to it.stepsTotal.toFloat() },
                        maxValue = maxSteps,
                        barColor = { WhoopYellow },
                        valueFormatter = { if (it >= 1000f) String.format("%.1fk", it / 1000f) else "${it.toInt()}" }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(22.dp)) }
        }
    }
}

@Composable
private fun HealthMonitorRow(
    label: String,
    todayValue: String,
    baselineValue: String,
    inRange: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(text = label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(text = baselineValue, color = WhoopTextMuted, fontSize = 11.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = todayValue,
                color = if (todayValue == "--") WhoopTextMuted else if (inRange) WhoopGreen else WhoopYellow,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (todayValue == "--") "Waiting" else if (inRange) "In Range" else "Out of Range",
                color = WhoopTextMuted,
                fontSize = 10.sp
            )
        }
    }
}

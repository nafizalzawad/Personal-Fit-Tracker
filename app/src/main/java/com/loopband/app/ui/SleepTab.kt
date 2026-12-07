package com.loopband.app.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.analytics.DailyAnalytics
import com.loopband.app.analytics.SleepPlannerRecommendation
import com.loopband.app.ble.BandAlarmUi
import com.loopband.app.ble.ConnectionState
import com.loopband.app.ble.ProbeUiState
import com.loopband.app.cloud.SleepSessionDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTab(
    state: ProbeUiState,
    day: DailyAnalytics,
    planner: SleepPlannerRecommendation,
    onPullRefresh: () -> Unit,
    onDeleteSleepSession: (SleepSessionDto) -> Unit,
    onAddAlarm: (Int, Int) -> Unit,
    onToggleAlarm: (BandAlarmUi) -> Unit,
    onDeleteAlarm: (BandAlarmUi) -> Unit
) {
    val totalSafe = day.sleepTotalMin.coerceAtLeast(1)
    val deepPct = (day.deepMin * 100f / totalSafe).toInt()
    val lightPct = (day.lightMin * 100f / totalSafe).toInt()
    val otherPct = (day.otherMin * 100f / totalSafe).toInt()
    var showAddAlarmDialog by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = state.isPullRefreshing || state.isSyncing,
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

            item {
                WhoopSectionCard(title = "SLEEP PERFORMANCE • ${day.date}") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CircularMetricRing(
                            title = "PERFORMANCE",
                            valueText = if (day.sleepPerfPct > 0) "${day.sleepPerfPct}%" else "--",
                            subtitle = "Need ${formatMinutes(day.sleepNeedMin)}",
                            progress = day.sleepPerfPct / 100f,
                            ringColor = WhoopSleepBlue,
                            size = 110.dp,
                            strokeWidth = 9.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SleepStatLine("Hours vs Need", "${formatMinutes(day.sleepTotalMin)} / ${formatMinutes(day.sleepNeedMin)}", Color.White)
                            SleepStatLine("Sleep Window", "${day.sleepDownTime} → ${day.sleepUpTime}", WhoopSleepBlue)
                            SleepStatLine("Restorative (Deep+REM)", "${deepPct + otherPct}%", WhoopGreen)
                            SleepStatLine("Wake Interruptions", "${day.wakeCount}", if (day.wakeCount <= 2) WhoopGreen else WhoopYellow)
                        }
                    }
                }
            }

            // Sleep Planner (Whoop signature bedtime recommender, adapts to night shift!)
            item {
                WhoopSectionCard(title = "SLEEP PLANNER") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("TARGET BEDTIME", color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(planner.targetBedtime, color = WhoopSleepBlue, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SLEEP DEBT", color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (planner.sleepDebtMin > 0) "${planner.sleepDebtMin}m" else "0m",
                                color = if (planner.sleepDebtMin > 30) WhoopYellow else WhoopGreen,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("TARGET WAKE", color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(planner.targetWakeTime, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(planner.coachNote, color = Color(0xFFD5DCE8), fontSize = 12.sp)
                }
            }

            item {
                WhoopSectionCard(title = "PRECISION SLEEP HYPNOGRAM") {
                    SleepHypnogramChart(sleepLine = day.sleepLine)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        LegendDot("Deep", Color(0xFF3B82F6))
                        LegendDot("REM / Other", WhoopPurple)
                        LegendDot("Light", WhoopSleepBlue)
                        LegendDot("Awake", WhoopYellow)
                    }
                }
            }

            item {
                WhoopSectionCard(title = "SLEEP STAGES BREAKDOWN") {
                    StageRow("Deep Sleep", day.deepMin, deepPct, Color(0xFF3B82F6))
                    Spacer(modifier = Modifier.height(10.dp))
                    StageRow("Light Sleep", day.lightMin, lightPct, WhoopSleepBlue)
                    Spacer(modifier = Modifier.height(10.dp))
                    StageRow("REM / Other", day.otherMin, otherPct, WhoopPurple)
                }
            }

            // E500 Haptic Wake Alarms (Reddit Request!)
            item {
                WhoopSectionCard(
                    title = "E500 HAPTIC WAKE ALARMS",
                    trailing = {
                        if (state.connectionState == ConnectionState.CONNECTED) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { showAddAlarmDialog = true }
                            ) {
                                Icon(Icons.Default.AddAlarm, contentDescription = "Add Alarm", tint = WhoopGreen)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Alarm", color = WhoopGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                ) {
                    if (state.connectionState != ConnectionState.CONNECTED) {
                        Text("Connect your E500 to manage wrist vibration alarms.", color = WhoopTextMuted, fontSize = 12.sp)
                    } else if (state.alarms.isEmpty()) {
                        Text("No alarms on E500 yet. Tap Add Alarm to set a silent wrist wake.", color = WhoopTextMuted, fontSize = 12.sp)
                    } else {
                        state.alarms.forEach { alarm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(alarm.formattedTime(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("Wrist Vibrate • Daily", color = WhoopTextMuted, fontSize = 10.sp)
                                }
                                Switch(
                                    checked = alarm.isOpen,
                                    onCheckedChange = { onToggleAlarm(alarm) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = WhoopGreen)
                                )
                                IconButton(onClick = { onDeleteAlarm(alarm) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Alarm", tint = WhoopTextMuted)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "SESSIONS RECORDED (${day.sleepSessions.size})",
                    color = WhoopTextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }

            if (day.sleepSessions.isEmpty()) {
                item {
                    WhoopSectionCard {
                        Text("No sleep sessions recorded for ${day.date}.", color = WhoopTextMuted, fontSize = 12.sp)
                    }
                }
            } else {
                items(day.sleepSessions) { session ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(WhoopCard)
                            .border(1.dp, WhoopBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val isNap = session.totalMin < 150
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isNap) "DAYTIME NAP" else "PRIMARY SLEEP",
                                    color = if (isNap) WhoopCyan else WhoopSleepBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = formatMinutes(session.totalMin),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${session.sleepDown.takeLast(8).take(5)} → ${session.sleepUp.takeLast(8).take(5)} • Deep ${session.deepMin}m | Light ${session.lightMin}m | Wakes ${session.wakeCount}",
                                color = WhoopTextMuted,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = { onDeleteSleepSession(session) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Session", tint = WhoopTextMuted)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(22.dp)) }
        }
    }

    if (showAddAlarmDialog) {
        var hour by remember { mutableIntStateOf(11) }
        var minute by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showAddAlarmDialog = false },
            containerColor = WhoopCard,
            title = { Text("Add E500 Haptic Alarm", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = String.format("%02d:%02d", hour, minute),
                        color = WhoopGreen,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { hour = (hour + 23) % 24 }) { Text("-1h", color = Color.White) }
                        OutlinedButton(onClick = { hour = (hour + 1) % 24 }) { Text("+1h", color = Color.White) }
                        OutlinedButton(onClick = { minute = (minute + 15) % 60 }) { Text("+15m", color = WhoopCyan) }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddAlarm(hour, minute)
                        showAddAlarmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhoopGreen, contentColor = Color.Black)
                ) {
                    Text("Push to E500", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAlarmDialog = false }) { Text("Cancel", color = WhoopTextMuted) }
            }
        )
    }
}

@Composable
private fun SleepStatLine(label: String, value: String, valueColor: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = WhoopTextMuted, fontSize = 11.sp)
        Text(value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(8.dp).height(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, color = WhoopTextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun StageRow(label: String, minutes: Int, pct: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("${formatMinutes(minutes)} ($pct%)", color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF1D2432))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

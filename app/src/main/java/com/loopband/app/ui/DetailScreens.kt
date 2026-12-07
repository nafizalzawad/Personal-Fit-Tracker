package com.loopband.app.ui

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.loopband.app.analytics.AnalyticsSnapshot
import com.loopband.app.analytics.DailyAnalytics
import com.loopband.app.ble.BandAlarmUi
import com.loopband.app.ble.ConnectionState
import com.loopband.app.ble.ProbeUiState
import com.loopband.app.cloud.SleepSessionDto
import com.loopband.app.cloud.WorkoutDto
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
private fun DetailTopBar(title: String, date: String, accent: Color, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WhoopCanvas)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = WhoopTextPrimary)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp
            )
            Text(
                text = date,
                color = WhoopTextSecondary,
                fontSize = 11.sp,
                style = WhoopNumStyle
            )
        }
    }
}

@Composable
fun RecoveryDetailScreen(
    day: DailyAnalytics,
    snapshot: AnalyticsSnapshot,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WhoopCanvas)
    ) {
        DetailTopBar("Recovery", day.date, day.recoveryZone.color(), onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WhoopHeroDial(
                        title = "${day.recoveryZone.name} ZONE",
                        valueText = if (day.recoveryPct > 0) "${day.recoveryPct}%" else "--",
                        subtitle = day.recoverySignalsNote,
                        progress = day.recoveryPct / 100f,
                        ringColor = day.recoveryZone.color()
                    )
                }
            }

            item {
                WhoopSectionCard(
                    title = "READINESS OUTLOOK",
                    trailing = {
                        Text(
                            text = "TARGET ${day.targetStrainRange}",
                            color = StrainBlue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            style = WhoopNumStyle
                        )
                    }
                ) {
                    Text(day.coachHeadline, color = WhoopTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(day.coachAdvice, color = WhoopTextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }

            item {
                WhoopSectionCard(title = "RECOVERY FACTORS VS 30-DAY BASELINE") {
                    RecoveryFactorRow(
                        label = "Heart Rate Variability (HRV)",
                        current = if (day.hrvMs > 0) "${day.hrvMs} ms" else "--",
                        baseline = "Baseline ${snapshot.baselineHrv.roundToInt()} ms",
                        inOptimal = day.hrvMs >= snapshot.baselineHrv * 0.90
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))
                    RecoveryFactorRow(
                        label = "Resting Heart Rate (RHR)",
                        current = if (day.rhrBpm > 0) "${day.rhrBpm} bpm" else "--",
                        baseline = "Baseline ${snapshot.baselineRhr.roundToInt()} bpm",
                        inOptimal = day.rhrBpm <= snapshot.baselineRhr + 4.0
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))
                    RecoveryFactorRow(
                        label = "Respiratory Rate",
                        current = if (day.respRate > 0) String.format(Locale.US, "%.1f rpm", day.respRate) else "--",
                        baseline = String.format(Locale.US, "Baseline %.1f rpm", snapshot.baselineRespRate),
                        inOptimal = day.respRate in 10.0..21.0
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))
                    RecoveryFactorRow(
                        label = "Skin Temperature",
                        current = if (day.skinTempC in 25.0..43.0) String.format(Locale.US, "%.1f°C", day.skinTempC) else "--",
                        baseline = String.format(Locale.US, "Baseline %.1f°C", snapshot.baselineTempC),
                        inOptimal = day.skinTempC in 25.0..43.0 && abs(day.skinTempC - snapshot.baselineTempC) < 0.8
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))
                    RecoveryFactorRow(
                        label = "Blood Oxygen (SpO2)",
                        current = if (day.spo2Avg > 0) String.format(Locale.US, "%.1f%%", day.spo2Avg) else "--",
                        baseline = "Healthy >= 95%",
                        inOptimal = day.spo2Avg >= 95.0
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline, modifier = Modifier.padding(vertical = 8.dp))
                    RecoveryFactorRow(
                        label = "Sleep Performance",
                        current = if (day.sleepPerfPct > 0) "${day.sleepPerfPct}%" else "--",
                        baseline = "Duration ${formatMinutes(day.sleepTotalMin)}",
                        inOptimal = day.sleepPerfPct >= 80
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun RecoveryFactorRow(label: String, current: String, baseline: String, inOptimal: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = WhoopTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(baseline, color = WhoopTextSecondary, fontSize = 11.sp, style = WhoopNumStyle)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(current, color = WhoopTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, style = WhoopNumStyle)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = if (inOptimal || current == "--") Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = when {
                    current == "--" -> WhoopTextSecondary
                    inOptimal -> RecoveryGreen
                    else -> RecoveryYellow
                },
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun StrainDetailScreen(
    day: DailyAnalytics,
    onBack: () -> Unit,
    onStartWorkout: (String) -> Unit,
    onOpenAddPastActivity: () -> Unit,
    onDeleteWorkout: (WorkoutDto) -> Unit
) {
    val targetBounds = parseTargetBounds(day.targetStrainRange)
    var deleteTarget by remember { mutableStateOf<WorkoutDto?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WhoopCanvas)
    ) {
        DetailTopBar("Strain", day.date, StrainBlue, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WhoopHeroDial(
                        title = "DAY STRAIN",
                        valueText = String.format(Locale.US, "%.1f", day.strainScore),
                        subtitle = "Optimal ${day.targetStrainRange}",
                        progress = (day.strainScore / 21.0).toFloat(),
                        ringColor = StrainBlue,
                        targetMinProgress = (targetBounds.first / 21.0).toFloat(),
                        targetMaxProgress = (targetBounds.second / 21.0).toFloat()
                    )
                }
            }

            item {
                WhoopSectionCard(title = "DAILY OUTPUT") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatChip("Calories", "${day.caloriesTotal.roundToInt()} kcal", StrainBlue)
                        StatChip("Steps", "${day.stepsTotal}", WhoopTextPrimary)
                        StatChip("Avg HR", if (day.avgHrBpm > 0) "${day.avgHrBpm} bpm" else "--", RecoveryGreen)
                        StatChip("Max HR", if (day.maxHrBpm > 0) "${day.maxHrBpm} bpm" else "--", RecoveryRed)
                    }
                }
            }

            item {
                WhoopSectionCard(
                    title = "HEART RATE TIMELINE",
                    trailing = {
                        Text(
                            text = "${day.hourlyHrTimeline.size} pts",
                            color = WhoopTextSecondary,
                            fontSize = 10.sp,
                            style = WhoopNumStyle
                        )
                    }
                ) {
                    HrTimelineChart(points = day.hourlyHrTimeline)
                }
            }

            item {
                WhoopSectionCard(title = "HEART RATE ZONES (Z1 – Z5)") {
                    ZoneDistributionBar(zoneMinutes = day.strainZoneMinutes)
                }
            }

            item {
                WhoopSectionCard(
                    title = "ACTIVITIES (${day.workouts.size})",
                    trailing = {
                        Text(
                            text = "LOGGED TODAY",
                            color = WhoopTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                ) {
                    if (day.workouts.isEmpty()) {
                        Text("No activities recorded for ${day.date} yet.", color = WhoopTextSecondary, fontSize = 12.sp)
                    } else {
                        day.workouts.forEach { w ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.activityType, color = WhoopTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${w.durationMin}m • Avg ${w.avgHr} / Max ${w.maxHr} bpm • ${w.calories.roundToInt()} kcal",
                                        color = WhoopTextSecondary,
                                        fontSize = 11.sp,
                                        style = WhoopNumStyle
                                    )
                                }
                                Text(
                                    text = "+${String.format(Locale.US, "%.1f", w.strainAdded)}",
                                    color = StrainBlue,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = WhoopNumStyle
                                )
                                IconButton(onClick = { deleteTarget = w }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete workout", tint = WhoopTextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onStartWorkout("Strength Training") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = StrainBlue, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Start Live", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenAddPastActivity,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Past", color = WhoopTextPrimary)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = WhoopSurface,
            title = { Text("Delete Workout?", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${target.activityType} from Supabase history?", color = WhoopTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteWorkout(target)
                    deleteTarget = null
                }) { Text("DELETE", color = RecoveryRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = WhoopTextSecondary) }
            }
        )
    }
}

@Composable
fun SleepDetailScreen(
    uiState: ProbeUiState,
    day: DailyAnalytics,
    snapshot: AnalyticsSnapshot,
    onBack: () -> Unit,
    onAddAlarm: (Int, Int) -> Unit,
    onToggleAlarm: (BandAlarmUi) -> Unit,
    onDeleteAlarm: (BandAlarmUi) -> Unit,
    onDeleteSleep: (SleepSessionDto) -> Unit
) {
    var showAddAlarmDialog by remember { mutableStateOf(false) }
    var hourText by remember { mutableStateOf("10") }
    var minText by remember { mutableStateOf("30") }
    var deleteSessionTarget by remember { mutableStateOf<SleepSessionDto?>(null) }

    val restorativePct = if (day.sleepTotalMin > 0) {
        (((day.deepMin + day.otherMin).toDouble() / day.sleepTotalMin) * 100.0).roundToInt().coerceIn(0, 100)
    } else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WhoopCanvas)
    ) {
        DetailTopBar("Sleep", day.date, SleepPeriwinkle, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WhoopHeroDial(
                        title = "SLEEP PERFORMANCE",
                        valueText = if (day.sleepPerfPct > 0) "${day.sleepPerfPct}%" else "--",
                        subtitle = "${formatMinutes(day.sleepTotalMin)} / ${formatMinutes(day.sleepNeedMin)}",
                        progress = day.sleepPerfPct / 100f,
                        ringColor = SleepPeriwinkle
                    )
                }
            }

            // 4 WHOOP Sleep Pillars
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WhoopSectionTitle(title = "FOUR SLEEP PILLARS")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillarCard(
                            label = "HOURS VS NEED",
                            value = formatMinutes(day.sleepTotalMin),
                            sub = "Need ${formatMinutes(day.sleepNeedMin)}",
                            accent = SleepPeriwinkle,
                            modifier = Modifier.weight(1f)
                        )
                        PillarCard(
                            label = "CONSISTENCY",
                            value = if (day.sleepConsistencyPct > 0) "${day.sleepConsistencyPct}%" else "--",
                            sub = "Schedule alignment",
                            accent = RecoveryGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillarCard(
                            label = "EFFICIENCY",
                            value = if (day.sleepEfficiencyPct > 0) "${day.sleepEfficiencyPct}%" else "--",
                            sub = "${day.wakeCount} awakenings",
                            accent = StrainBlue,
                            modifier = Modifier.weight(1f)
                        )
                        PillarCard(
                            label = "RESTORATIVE SLEEP",
                            value = if (restorativePct > 0) "$restorativePct%" else "--",
                            sub = "Deep ${formatMinutes(day.deepMin)} • Light ${formatMinutes(day.lightMin)}",
                            accent = WhoopPurple,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                WhoopSectionCard(
                    title = "1-MINUTE HYPNOPGRAM STAGES",
                    trailing = {
                        Text(
                            text = if (day.sleepDownTime != "--") "${day.sleepDownTime} → ${day.sleepUpTime}" else "",
                            color = WhoopTextSecondary,
                            fontSize = 10.sp,
                            style = WhoopNumStyle
                        )
                    }
                ) {
                    SleepHypnogramChart(sleepLine = day.sleepLine)
                }
            }

            item {
                val planner = snapshot.sleepPlanner
                WhoopSectionCard(title = "NIGHT-SHIFT SLEEP PLANNER") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatChip("Sleep Need", formatMinutes(planner.sleepNeedMin), SleepPeriwinkle)
                        StatChip("Sleep Debt", formatMinutes(planner.sleepDebtMin), RecoveryYellow)
                        StatChip("Target Bed", planner.targetBedtime, RecoveryGreen)
                        StatChip("Wake Time", planner.targetWakeTime, StrainBlue)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(planner.coachNote, color = WhoopTextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }

            item {
                WhoopSectionCard(
                    title = "E500 HAPTIC WAKE ALARMS",
                    trailing = {
                        if (uiState.connectionState == ConnectionState.CONNECTED) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAddAlarmDialog = true }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = RecoveryGreen, modifier = Modifier.size(14.dp))
                                Text("Add", color = RecoveryGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                ) {
                    if (uiState.alarms.isEmpty()) {
                        Text(
                            text = if (uiState.connectionState == ConnectionState.CONNECTED) {
                                "No wrist alarms configured. Tap Add to wake silently with E500 vibration."
                            } else {
                                "Connect E500 to manage wrist haptic wake alarms."
                            },
                            color = WhoopTextSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        uiState.alarms.forEach { alarm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(alarm.formattedTime(), color = WhoopTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, style = WhoopNumStyle)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = alarm.isOpen,
                                        onCheckedChange = { onToggleAlarm(alarm) },
                                        colors = SwitchDefaults.colors(checkedTrackColor = RecoveryGreen)
                                    )
                                    IconButton(onClick = { onDeleteAlarm(alarm) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete alarm", tint = WhoopTextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                        }
                    }
                }
            }

            if (day.sleepSessions.isNotEmpty()) {
                item {
                    WhoopSectionCard(title = "RECORDED SLEEP SESSIONS (${day.sleepSessions.size})") {
                        day.sleepSessions.forEach { s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${s.sleepDown.takeLast(8).take(5)} → ${s.sleepUp.takeLast(8).take(5)}",
                                        color = WhoopTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = WhoopNumStyle
                                    )
                                    Text(
                                        text = "Total ${formatMinutes(s.totalMin)} • Deep ${s.deepMin}m • Light ${s.lightMin}m • Other ${s.otherMin}m",
                                        color = WhoopTextSecondary,
                                        fontSize = 11.sp,
                                        style = WhoopNumStyle
                                    )
                                }
                                IconButton(onClick = { deleteSessionTarget = s }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete sleep", tint = WhoopTextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }

    if (showAddAlarmDialog) {
        AlertDialog(
            onDismissRequest = { showAddAlarmDialog = false },
            containerColor = WhoopSurface,
            title = { Text("Add E500 Haptic Alarm", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                        label = { Text("Hour (0-23)") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { if (it.length <= 2) minText = it.filter(Char::isDigit) },
                        label = { Text("Min (0-59)") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddAlarm((hourText.toIntOrNull() ?: 10).coerceIn(0, 23), (minText.toIntOrNull() ?: 30).coerceIn(0, 59))
                        showAddAlarmDialog = false
                    }
                ) { Text("SAVE ALARM", color = RecoveryGreen, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddAlarmDialog = false }) { Text("Cancel", color = WhoopTextSecondary) }
            }
        )
    }

    deleteSessionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteSessionTarget = null },
            containerColor = WhoopSurface,
            title = { Text("Delete Sleep Session?", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${formatMinutes(target.totalMin)} sleep record from cloud?", color = WhoopTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSleep(target)
                    deleteSessionTarget = null
                }) { Text("DELETE", color = RecoveryRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteSessionTarget = null }) { Text("Cancel", color = WhoopTextSecondary) }
            }
        )
    }
}

@Composable
private fun PillarCard(label: String, value: String, sub: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(WhoopSurface)
            .border(0.75.dp, WhoopHairline, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(label, color = WhoopTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, color = accent, fontSize = 20.sp, fontWeight = FontWeight.Black, style = WhoopNumStyle)
        Spacer(modifier = Modifier.height(2.dp))
        Text(sub, color = WhoopTextSecondary, fontSize = 11.sp, style = WhoopNumStyle, maxLines = 1)
    }
}

@Composable
private fun StatChip(label: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, style = WhoopNumStyle)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = WhoopTextSecondary, fontSize = 10.sp)
    }
}

private fun parseTargetBounds(range: String): Pair<Double, Double> {
    val parts = range.split("-", "–").mapNotNull { it.trim().toDoubleOrNull() }
    return if (parts.size >= 2) parts[0] to parts[1] else 10.0 to 14.0
}

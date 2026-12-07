package com.loopband.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.loopband.app.analytics.DailyAnalytics
import com.loopband.app.ble.ConnectionState
import com.loopband.app.ble.ProbeUiState
import com.loopband.app.cloud.DailyJournalDto
import com.loopband.app.cloud.SleepSessionDto
import com.loopband.app.cloud.WorkoutDto
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OverviewTab(
    uiState: ProbeUiState,
    day: DailyAnalytics,
    journal: DailyJournalDto,
    onSelectSleep: () -> Unit,
    onSelectRecovery: () -> Unit,
    onSelectStrain: () -> Unit,
    onPullRefresh: () -> Unit,
    onStartWorkout: (String) -> Unit,
    onOpenAddPastActivity: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenBreathwork: () -> Unit,
    onSaveJournal: (DailyJournalDto) -> Unit,
    onAddCustomTag: (String) -> Unit,
    onDeleteSleep: (SleepSessionDto) -> Unit,
    onDeleteWorkout: (WorkoutDto) -> Unit,
    onOpenCustomize: () -> Unit
) {
    val snap = uiState.analytics
    val widgetPrefs = uiState.widgetPrefs
    val refreshState = rememberPullToRefreshState()

    var journalNotes by remember(journal.date) { mutableStateOf(journal.notes) }
    var showAddTagDialog by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var deleteSleepTarget by remember { mutableStateOf<SleepSessionDto?>(null) }
    var deleteWorkoutTarget by remember { mutableStateOf<WorkoutDto?>(null) }

    LaunchedEffect(journal.notes) {
        journalNotes = journal.notes
    }

    PullToRefreshBox(
        isRefreshing = uiState.isPullRefreshing || uiState.isSyncing,
        onRefresh = onPullRefresh,
        state = refreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = refreshState,
                isRefreshing = uiState.isPullRefreshing || uiState.isSyncing,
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
            if (snap.missingNewTables) {
                item {
                    WhoopSectionCard {
                        Text(
                            text = "Run updated supabase/schema.sql to enable Workouts & Fuel sync",
                            color = RecoveryYellow,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (uiState.isSyncing || uiState.isLoadingCloud) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(WhoopSurface)
                            .border(0.75.dp, WhoopHairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (uiState.isSyncing) uiState.syncStatus else "Refreshing Supabase cloud analytics...",
                            color = StrainBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 1. Borderless WHOOP Triad Dials Row (Tap any dial for Deep-Dive)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WhoopTriadRing(
                            title = "SLEEP",
                            valueText = if (day.sleepPerfPct > 0) "${day.sleepPerfPct}%" else "--",
                            subtitle = if (day.sleepTotalMin > 0) formatMinutes(day.sleepTotalMin) else "No sleep",
                            progress = day.sleepPerfPct / 100f,
                            ringColor = SleepPeriwinkle,
                            isHero = false,
                            onClick = onSelectSleep
                        )
                        WhoopTriadRing(
                            title = "RECOVERY",
                            valueText = if (day.recoveryPct > 0) "${day.recoveryPct}%" else "--",
                            subtitle = if (day.hrvMs > 0) "HRV ${day.hrvMs}ms" else "Tap detail",
                            progress = day.recoveryPct / 100f,
                            ringColor = day.recoveryZone.color(),
                            isHero = true,
                            onClick = onSelectRecovery
                        )
                        WhoopTriadRing(
                            title = "STRAIN",
                            valueText = String.format(Locale.US, "%.1f", day.strainScore),
                            subtitle = "Target ${day.targetStrainRange}",
                            progress = (day.strainScore / 21.0).toFloat(),
                            ringColor = StrainBlue,
                            isHero = false,
                            onClick = onSelectStrain
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (uiState.connectionState == ConnectionState.CONNECTED) {
                            "Tap any ring for deep-dive  •  Pull down to sync E500"
                        } else {
                            "Tap any ring for deep-dive  •  ${day.recoverySignalsNote}"
                        },
                        color = WhoopTextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            // Coach Readiness Banner
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WhoopSurface)
                        .border(0.75.dp, WhoopHairline, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = day.coachHeadline.uppercase(),
                            color = day.recoveryZone.color(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(StrainBlue.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "GOAL ${day.targetStrainRange}",
                                color = StrainBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                style = WhoopNumStyle
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = day.coachAdvice,
                        color = WhoopTextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            // 2. MY DAY Section (Timeline + START ACTIVITY / ADD ACTIVITY)
            if (widgetPrefs.showMyDay) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhoopSectionTitle(
                            title = "MY DAY",
                            trailing = {
                                Text(
                                    text = "${day.sleepSessions.size + day.workouts.size} logged",
                                    color = WhoopTextSecondary,
                                    fontSize = 11.sp,
                                    style = WhoopNumStyle
                                )
                            }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WhoopSurface)
                                .border(0.75.dp, WhoopHairline, RoundedCornerShape(14.dp))
                        ) {
                            day.sleepSessions.forEachIndexed { idx, s ->
                                val isNap = s.totalMin < 180 && day.sleepSessions.size > 1
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onSelectSleep)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(SleepPeriwinkle.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.NightsStay,
                                            contentDescription = null,
                                            tint = SleepPeriwinkle,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isNap) "Restorative Nap" else "Primary Sleep",
                                            color = WhoopTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${s.sleepDown.takeLast(8).take(5)} – ${s.sleepUp.takeLast(8).take(5)} • Deep ${s.deepMin}m",
                                            color = WhoopTextSecondary,
                                            fontSize = 11.sp,
                                            style = WhoopNumStyle
                                        )
                                    }
                                    Text(
                                        text = formatMinutes(s.totalMin),
                                        color = SleepPeriwinkle,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = WhoopNumStyle
                                    )
                                    IconButton(
                                        onClick = { deleteSleepTarget = s },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete sleep",
                                            tint = WhoopTextSecondary.copy(alpha = 0.6f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = WhoopTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                            }

                            day.workouts.forEach { w ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onSelectStrain)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(StrainBlue.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.FitnessCenter,
                                            contentDescription = null,
                                            tint = StrainBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = w.activityType,
                                            color = WhoopTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${w.durationMin}m • Avg ${w.avgHr} bpm • ${w.calories.roundToInt()} kcal",
                                            color = WhoopTextSecondary,
                                            fontSize = 11.sp,
                                            style = WhoopNumStyle
                                        )
                                    }
                                    Text(
                                        text = "+${String.format(Locale.US, "%.1f", w.strainAdded)}",
                                        color = StrainBlue,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = WhoopNumStyle
                                    )
                                    IconButton(
                                        onClick = { deleteWorkoutTarget = w },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete activity",
                                            tint = WhoopTextSecondary.copy(alpha = 0.6f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = WhoopTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                            }

                            if (widgetPrefs.showNutrition) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenNutrition)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(RecoveryGreen.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.WaterDrop,
                                            contentDescription = null,
                                            tint = RecoveryGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Fuel & Hydration",
                                            color = WhoopTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${day.nutrition.waterMl} ml water • ${day.nutrition.calories} kcal • ${day.nutrition.proteinG}g protein",
                                            color = WhoopTextSecondary,
                                            fontSize = 11.sp,
                                            style = WhoopNumStyle
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = WhoopTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onStartWorkout("Strength Training") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhoopSurfaceElevated,
                                    contentColor = WhoopTextPrimary
                                ),
                                border = androidx.compose.foundation.BorderStroke(0.75.dp, StrainBlue.copy(alpha = 0.55f))
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = StrainBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("START ACTIVITY", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenAddPastActivity,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(0.75.dp, WhoopHairline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WhoopTextPrimary)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = WhoopTextSecondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("ADD ACTIVITY", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            }
                        }
                    }
                }
            }

            // 3. MY PLAN Weekly Goals
            item {
                val wp = snap.weeklyPlan
                WhoopSectionCard(
                    title = "MY PLAN",
                    trailing = {
                        Text(
                            text = "THIS WEEK",
                            color = WhoopTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                ) {
                    PlanGoalRow("Green Recoveries", wp.greenRecoveryDays, wp.greenGoal, RecoveryGreen)
                    Spacer(modifier = Modifier.height(10.dp))
                    PlanGoalRow("Strain Target Met", wp.strainTargetDays, wp.strainGoal, StrainBlue)
                    Spacer(modifier = Modifier.height(10.dp))
                    PlanGoalRow("Sleep Goal Hit", wp.sleepGoalDays, wp.sleepGoal, SleepPeriwinkle)
                }
            }

            // 4. MY DASHBOARD 2x2 Key Metrics Grid
            if (widgetPrefs.showBiometrics) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhoopSectionTitle(
                            title = "MY DASHBOARD",
                            trailing = {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onOpenCustomize)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = WhoopTextSecondary, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Customize", color = WhoopTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val hrvDiff = if (day.hrvMs > 0) (day.hrvMs - snap.baselineHrv).roundToInt() else 0
                            DashboardMetricTile(
                                label = "HRV",
                                value = if (day.hrvMs > 0) "${day.hrvMs} ms" else "--",
                                deltaText = if (day.hrvMs > 0) "${if (hrvDiff >= 0) "+" else ""}$hrvDiff ms vs base" else "Baseline ${snap.baselineHrv.roundToInt()} ms",
                                deltaColor = if (hrvDiff >= 0) RecoveryGreen else RecoveryYellow,
                                modifier = Modifier.weight(1f),
                                onClick = onSelectRecovery
                            )
                            val rhrDiff = if (day.rhrBpm > 0) (day.rhrBpm - snap.baselineRhr).roundToInt() else 0
                            DashboardMetricTile(
                                label = "RESTING HR",
                                value = if (day.rhrBpm > 0) "${day.rhrBpm} bpm" else "--",
                                deltaText = if (day.rhrBpm > 0) "${if (rhrDiff > 0) "+" else ""}$rhrDiff bpm vs base" else "Baseline ${snap.baselineRhr.roundToInt()} bpm",
                                deltaColor = if (rhrDiff <= 0) RecoveryGreen else RecoveryYellow,
                                modifier = Modifier.weight(1f),
                                onClick = onSelectRecovery
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val tempDiff = if (day.skinTempC in 25.0..43.0) day.skinTempC - snap.baselineTempC else 0.0
                            val inRangeTemp = day.skinTempC in 25.0..43.0 && kotlin.math.abs(tempDiff) < 0.8
                            DashboardMetricTile(
                                label = "SKIN TEMP",
                                value = if (day.skinTempC in 25.0..43.0) String.format(Locale.US, "%.1f°C", day.skinTempC) else "--",
                                deltaText = when {
                                    day.skinTempC !in 25.0..43.0 -> "Sync or spot check"
                                    inRangeTemp -> "✓ Within baseline"
                                    else -> String.format(Locale.US, "%+.1f°C vs base", tempDiff)
                                },
                                deltaColor = if (inRangeTemp) RecoveryGreen else WhoopTextSecondary,
                                modifier = Modifier.weight(1f),
                                onClick = onSelectRecovery
                            )
                            DashboardMetricTile(
                                label = "BLOOD OXYGEN",
                                value = if (day.spo2Avg > 0) String.format(Locale.US, "%.1f%%", day.spo2Avg) else "--",
                                deltaText = "${uiState.spo2Window.formattedRange()} window",
                                deltaColor = if (day.spo2Avg >= 95.0) RecoveryGreen else WhoopTextSecondary,
                                modifier = Modifier.weight(1f),
                                onClick = onSelectRecovery
                            )
                        }
                    }
                }
            }

            // 5. STRESS MONITOR + Guided Breathwork
            if (widgetPrefs.showStressMonitor) {
                item {
                    WhoopSectionCard(
                        title = "STRESS MONITOR",
                        trailing = {
                            Text(
                                text = "MOTION FILTERED",
                                color = WhoopTextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    ) {
                        StressMonitorGauge(stressScore = day.stressScore, stressLabel = day.stressLabel)
                        Spacer(modifier = Modifier.height(10.dp))
                        StressTimelineChart(hourlyStress = day.hourlyStressTimeline)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenBreathwork,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(0.75.dp, RecoveryGreen.copy(alpha = 0.45f))
                        ) {
                            Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = RecoveryGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Start 2-Min Guided Breathwork",
                                color = RecoveryGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 6. MY JOURNAL
            if (widgetPrefs.showJournal) {
                item {
                    WhoopSectionCard(
                        title = "MY JOURNAL",
                        trailing = {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAddTagDialog = true }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = RecoveryGreen, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Custom", color = RecoveryGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            JournalChip("Hydrated", journal.hydration) { onSaveJournal(journal.copy(hydration = !journal.hydration)) }
                            JournalChip("Caffeine", journal.caffeine) { onSaveJournal(journal.copy(caffeine = !journal.caffeine)) }
                            JournalChip("Late Meal", journal.lateMeal) { onSaveJournal(journal.copy(lateMeal = !journal.lateMeal)) }
                            JournalChip("Creatine", journal.creatine) { onSaveJournal(journal.copy(creatine = !journal.creatine)) }
                            JournalChip("Alcohol", journal.alcohol) { onSaveJournal(journal.copy(alcohol = !journal.alcohol)) }
                            JournalChip("High Stress", journal.highStress) { onSaveJournal(journal.copy(highStress = !journal.highStress)) }

                            uiState.customTagDefs.forEach { tag ->
                                val active = journal.customTags.contains(tag)
                                JournalChip(tag, active) {
                                    val updated = if (active) journal.customTags - tag else journal.customTags + tag
                                    onSaveJournal(journal.copy(customTags = updated))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = journalNotes,
                            onValueChange = { journalNotes = it },
                            placeholder = { Text("Shift sleep notes, supplements, workouts...", color = WhoopTextSecondary, fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = WhoopTextPrimary,
                                unfocusedTextColor = WhoopTextPrimary,
                                focusedBorderColor = StrainBlue,
                                unfocusedBorderColor = WhoopHairline
                            )
                        )
                        if (journalNotes != journal.notes) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onSaveJournal(journal.copy(notes = journalNotes)) },
                                colors = ButtonDefaults.buttonColors(containerColor = RecoveryGreen, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Auto-Save Journal Note", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }

    if (showAddTagDialog) {
        AlertDialog(
            onDismissRequest = { showAddTagDialog = false },
            containerColor = WhoopSurface,
            title = { Text("Custom Journal Habit", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    label = { Text("Habit name (e.g. Magnesium)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = WhoopTextPrimary,
                        unfocusedTextColor = WhoopTextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newTagName.isNotBlank()) {
                            onAddCustomTag(newTagName.trim())
                            newTagName = ""
                            showAddTagDialog = false
                        }
                    }
                ) { Text("ADD", color = RecoveryGreen, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddTagDialog = false }) { Text("Cancel", color = WhoopTextSecondary) }
            }
        )
    }

    deleteSleepTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteSleepTarget = null },
            containerColor = WhoopSurface,
            title = { Text("Delete Sleep Record?", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${formatMinutes(target.totalMin)} sleep session from cloud?", color = WhoopTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSleep(target)
                    deleteSleepTarget = null
                }) { Text("DELETE", color = RecoveryRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteSleepTarget = null }) { Text("Cancel", color = WhoopTextSecondary) }
            }
        )
    }

    deleteWorkoutTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteWorkoutTarget = null },
            containerColor = WhoopSurface,
            title = { Text("Delete Workout?", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${target.activityType} from Supabase history?", color = WhoopTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteWorkout(target)
                    deleteWorkoutTarget = null
                }) { Text("DELETE", color = RecoveryRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteWorkoutTarget = null }) { Text("Cancel", color = WhoopTextSecondary) }
            }
        )
    }
}

@Composable
private fun PlanGoalRow(label: String, current: Int, goal: Int, accent: Color) {
    val ratio = (current.toFloat() / goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, color = WhoopTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                text = "$current / $goal days",
                color = if (current >= goal) accent else WhoopTextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                style = WhoopNumStyle
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(WhoopSurfaceElevated)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent)
            )
        }
    }
}

@Composable
private fun DashboardMetricTile(
    label: String,
    value: String,
    deltaText: String,
    deltaColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(WhoopSurface)
            .border(0.75.dp, WhoopHairline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(
            text = label,
            color = WhoopTextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = WhoopTextPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.Black,
            style = WhoopNumStyle
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = deltaText,
            color = deltaColor,
            fontSize = 11.sp,
            style = WhoopNumStyle,
            maxLines = 1
        )
    }
}

@Composable
private fun JournalChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = if (selected) {
            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
        } else null,
        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = WhoopSurfaceElevated,
            labelColor = WhoopTextSecondary,
            selectedContainerColor = RecoveryGreen.copy(alpha = 0.18f),
            selectedLabelColor = RecoveryGreen,
            selectedLeadingIconColor = RecoveryGreen
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = WhoopHairline,
            selectedBorderColor = RecoveryGreen.copy(alpha = 0.5f)
        )
    )
}

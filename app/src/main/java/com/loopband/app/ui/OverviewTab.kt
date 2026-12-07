package com.loopband.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.loopband.app.analytics.DailyAnalytics
import com.loopband.app.ble.ConnectionState
import com.loopband.app.ble.ProbeUiState
import com.loopband.app.cloud.DailyJournalDto
import com.loopband.app.cloud.NutritionLogDto
import com.loopband.app.cloud.WorkoutDto

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OverviewTab(
    state: ProbeUiState,
    day: DailyAnalytics,
    onPullRefresh: () -> Unit,
    onSelectDate: (String) -> Unit,
    onToggleLiveHr: () -> Unit,
    onSaveJournal: (DailyJournalDto) -> Unit,
    onAddCustomTag: (String) -> Unit,
    onSaveNutrition: (NutritionLogDto) -> Unit,
    onDeleteWorkout: (WorkoutDto) -> Unit,
    onOpenCustomizeWidgets: () -> Unit,
    onOpenQuickWorkout: () -> Unit,
    onNavigateTab: (Int) -> Unit
) {
    val journal = state.analytics.journalByDate[day.date]
        ?: DailyJournalDto(deviceMac = state.analytics.activeMac, date = day.date)
    var showNewTagDialog by remember { mutableStateOf(false) }
    var showNutritionDialog by remember { mutableStateOf(false) }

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

            // Date selector strip + Customize button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.analytics.history.take(14).forEach { item ->
                            val selected = item.date == day.date
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) WhoopCardAlt else WhoopCard)
                                    .border(
                                        1.dp,
                                        if (selected) WhoopCyan else WhoopBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectDate(item.date) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = item.date.takeLast(5),
                                    color = if (selected) Color.White else WhoopTextMuted,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = onOpenCustomizeWidgets) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Customize Home",
                            tint = WhoopTextMuted
                        )
                    }
                }
            }

            if (state.analytics.missingNewTables) {
                item {
                    WhoopSectionCard(title = "CLOUD SCHEMA UPDATE NEEDED") {
                        Text(
                            text = "Re-run the updated supabase/schema.sql in Supabase SQL Editor to enable Workouts, Nutrition, Temperature, and Custom Journal Tags.",
                            color = WhoopYellow,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Hero Three Dials: Sleep / Recovery / Strain (Whoop Signature)
            item {
                WhoopSectionCard(
                    title = "TODAY • ${day.date}",
                    trailing = {
                        Text(
                            text = if (state.connectionState == ConnectionState.CONNECTED) "Pull down to sync" else "Offline • Cloud",
                            color = WhoopTextMuted,
                            fontSize = 10.sp
                        )
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Box(modifier = Modifier.clickable { onNavigateTab(1) }) {
                            CircularMetricRing(
                                title = "SLEEP",
                                valueText = if (day.sleepPerfPct > 0) "${day.sleepPerfPct}%" else "--",
                                subtitle = formatMinutes(day.sleepTotalMin),
                                progress = day.sleepPerfPct / 100f,
                                ringColor = WhoopSleepBlue,
                                size = 96.dp
                            )
                        }
                        Box(modifier = Modifier.clickable { onNavigateTab(2) }) {
                            CircularMetricRing(
                                title = "RECOVERY",
                                valueText = if (day.recoveryPct > 0) "${day.recoveryPct}%" else "--",
                                subtitle = if (day.hrvMs > 0) "HRV ${day.hrvMs}ms" else "RHR ${if (day.rhrBpm > 0) "${day.rhrBpm}" else "--"}",
                                progress = day.recoveryPct / 100f,
                                ringColor = day.recoveryZone.color(),
                                size = 106.dp,
                                strokeWidth = 9.dp
                            )
                        }
                        Box(modifier = Modifier.clickable { onOpenQuickWorkout() }) {
                            CircularMetricRing(
                                title = "STRAIN",
                                valueText = if (day.strainScore > 0) "${day.strainScore}" else "0.0",
                                subtitle = "${day.stepsTotal} steps",
                                progress = (day.strainScore / 21.0).toFloat(),
                                ringColor = WhoopCyan,
                                size = 96.dp
                            )
                        }
                    }
                }
            }

            // Recovery Coach Card
            item {
                val zoneColor = day.recoveryZone.color()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(WhoopCard)
                        .border(1.dp, zoneColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = day.coachHeadline.uppercase(),
                            color = zoneColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = day.targetStrainRange,
                            color = WhoopCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = day.coachAdvice, color = Color(0xFFD5DCE8), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Signals: ${day.recoverySignalsNote}", color = WhoopTextMuted, fontSize = 10.sp)
                }
            }

            // MY DAY (Activities & Sleep Summary)
            if (state.widgetPrefs.showMyDay) {
                item {
                    WhoopSectionCard(
                        title = "MY DAY",
                        trailing = {
                            Text(
                                text = "+ Log Activity",
                                color = WhoopCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onOpenQuickWorkout() }
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(WhoopCardAlt)
                                .clickable { onNavigateTab(1) }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("LAST NIGHT SLEEP", color = WhoopSleepBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (day.sleepTotalMin > 0) "${formatMinutes(day.sleepTotalMin)} (${day.sleepDownTime} → ${day.sleepUpTime})" else "No sleep synced",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (day.sleepPerfPct > 0) "${day.sleepPerfPct}%" else "--",
                                color = WhoopSleepBlue,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (day.workouts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            day.workouts.forEach { w ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(WhoopCardAlt)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(w.activityType.uppercase(), color = WhoopCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${w.durationMin}m • Avg ${w.avgHr} bpm • +${w.strainAdded} Strain",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (w.exercises.isNotEmpty()) {
                                            Text(
                                                text = w.exercises.joinToString { "${it.name} ${it.sets}×${it.reps}@${it.weightKg}kg" },
                                                color = WhoopTextMuted,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteWorkout(w) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Workout", tint = WhoopTextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // STRESS MONITOR (0.0 - 3.0)
            if (state.widgetPrefs.showStressMonitor) {
                item {
                    WhoopSectionCard(title = "STRESS MONITOR") {
                        StressMonitorGauge(stressScore = day.stressScore, stressLabel = day.stressLabel)
                    }
                }
            }

            // KEY BIOMETRICS
            if (state.widgetPrefs.showBiometrics) {
                item {
                    WhoopSectionCard(title = "KEY STATISTICS") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BiometricTile("HRV", if (day.hrvMs > 0) "${day.hrvMs} ms" else "--", "Base ${state.analytics.baselineHrv.toInt()} ms", WhoopGreen, Modifier.weight(1f))
                                BiometricTile("RESTING HR", if (day.rhrBpm > 0) "${day.rhrBpm} bpm" else "--", "Base ${state.analytics.baselineRhr.toInt()} bpm", WhoopCyan, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BiometricTile("BLOOD OXYGEN", if (day.spo2Avg > 0) "${day.spo2Avg}%" else "--", "Window ${state.spo2Window.formattedRange()}", WhoopSleepBlue, Modifier.weight(1f))
                                BiometricTile("RESP RATE", if (day.respRate > 0) "${day.respRate} rpm" else "--", "Overnight avg", WhoopPurple, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BiometricTile("SKIN TEMP", if (day.skinTempC > 0) "${day.skinTempC}°C" else "--", "Base ${String.format("%.1f", state.analytics.baselineTempC)}°C", WhoopYellow, Modifier.weight(1f))
                                BiometricTile("STEPS & CALS", "${day.stepsTotal}", "${day.caloriesTotal.toInt()} kcal • ${day.distanceKmTotal} km", WhoopGreen, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // HEART RATE ZONES
            if (state.widgetPrefs.showHrZones) {
                item {
                    WhoopSectionCard(
                        title = "HEART RATE ZONES & LIVE HR",
                        trailing = {
                            if (state.connectionState == ConnectionState.CONNECTED) {
                                Text(
                                    text = if (state.isLiveHrActive) "LIVE: ${state.liveHrBpm ?: "--"} BPM" else "Start Live HR",
                                    color = if (state.isLiveHrActive) WhoopGreen else WhoopCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onToggleLiveHr() }
                                )
                            }
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Avg ${if (day.avgHrBpm > 0) "${day.avgHrBpm} bpm" else "--"}", color = Color.White, fontSize = 12.sp)
                            Text("Peak ${if (day.maxHrBpm > 0) "${day.maxHrBpm} bpm" else "--"}", color = WhoopCyan, fontSize = 12.sp)
                            Text("Max ${state.profile.maxHr} bpm", color = WhoopTextMuted, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ZoneDistributionBar(zoneMinutes = day.strainZoneMinutes)
                    }
                }
            }

            // NUTRITION & HYDRATION (Reddit #2 Request - Auto-saves to Supabase!)
            if (state.widgetPrefs.showNutrition) {
                item {
                    val nut = day.nutrition
                    WhoopSectionCard(
                        title = "FUEL & HYDRATION (AUTO-SAVED)",
                        trailing = {
                            Text(
                                text = "Edit Macros",
                                color = WhoopCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { showNutritionDialog = true }
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Water: ${nut.waterMl} ml", color = WhoopCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Cal: ${nut.calories}", color = Color.White, fontSize = 12.sp)
                            Text("P ${nut.proteinG}g • C ${nut.carbsG}g • F ${nut.fatG}g", color = WhoopTextMuted, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onSaveNutrition(nut.copy(waterMl = nut.waterMl + 250)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+250 ml", color = WhoopCyan, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onSaveNutrition(nut.copy(waterMl = nut.waterMl + 500)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+500 ml", color = WhoopGreen, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onSaveNutrition(nut.copy(proteinG = nut.proteinG + 30, calories = nut.calories + 160)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("+30g Protein", color = WhoopYellow, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // MY JOURNAL (Built-in + Custom Tags, auto-saves to Supabase)
            if (state.widgetPrefs.showJournal) {
                item {
                    WhoopSectionCard(
                        title = "MY JOURNAL (AUTO-SAVED)",
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { showNewTagDialog = true }
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "New Tag", tint = WhoopCyan)
                                Text("Custom Tag", color = WhoopCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            JournalChip("Caffeine", journal.caffeine) { onSaveJournal(journal.copy(caffeine = !journal.caffeine)) }
                            JournalChip("Alcohol", journal.alcohol) { onSaveJournal(journal.copy(alcohol = !journal.alcohol)) }
                            JournalChip("Late Meal", journal.lateMeal) { onSaveJournal(journal.copy(lateMeal = !journal.lateMeal)) }
                            JournalChip("Hydrated", journal.hydration) { onSaveJournal(journal.copy(hydration = !journal.hydration)) }
                            JournalChip("Creatine", journal.creatine) { onSaveJournal(journal.copy(creatine = !journal.creatine)) }
                            JournalChip("High Stress", journal.highStress) { onSaveJournal(journal.copy(highStress = !journal.highStress)) }

                            state.customTagDefs.forEach { tag ->
                                val active = journal.customTags.contains(tag)
                                JournalChip(tag, active) {
                                    val next = if (active) journal.customTags - tag else journal.customTags + tag
                                    onSaveJournal(journal.copy(customTags = next))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(22.dp)) }
        }
    }

    if (showNewTagDialog) {
        var newTag by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewTagDialog = false },
            containerColor = WhoopCard,
            title = { Text("Add Custom Journal Tag", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newTag,
                    onValueChange = { newTag = it },
                    label = { Text("e.g. Ashwagandha, Sauna, Night Shift") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WhoopCyan,
                        unfocusedBorderColor = WhoopBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTag.isNotBlank()) {
                            onAddCustomTag(newTag)
                            val next = (journal.customTags + newTag.trim()).distinct()
                            onSaveJournal(journal.copy(customTags = next))
                        }
                        showNewTagDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhoopGreen, contentColor = Color.Black)
                ) {
                    Text("Add & Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewTagDialog = false }) { Text("Cancel", color = WhoopTextMuted) }
            }
        )
    }

    if (showNutritionDialog) {
        val nut = day.nutrition
        var calText by remember(nut) { mutableStateOf(nut.calories.toString()) }
        var pText by remember(nut) { mutableStateOf(nut.proteinG.toString()) }
        var cText by remember(nut) { mutableStateOf(nut.carbsG.toString()) }
        var fText by remember(nut) { mutableStateOf(nut.fatG.toString()) }
        AlertDialog(
            onDismissRequest = { showNutritionDialog = false },
            containerColor = WhoopCard,
            title = { Text("Edit Today's Fuel", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = calText, onValueChange = { calText = it }, label = { Text("Calories (kcal)") }, singleLine = true)
                    OutlinedTextField(value = pText, onValueChange = { pText = it }, label = { Text("Protein (g)") }, singleLine = true)
                    OutlinedTextField(value = cText, onValueChange = { cText = it }, label = { Text("Carbs (g)") }, singleLine = true)
                    OutlinedTextField(value = fText, onValueChange = { fText = it }, label = { Text("Fat (g)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNutrition(
                            nut.copy(
                                calories = calText.toIntOrNull() ?: nut.calories,
                                proteinG = pText.toIntOrNull() ?: nut.proteinG,
                                carbsG = cText.toIntOrNull() ?: nut.carbsG,
                                fatG = fText.toIntOrNull() ?: nut.fatG
                            )
                        )
                        showNutritionDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhoopGreen, contentColor = Color.Black)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNutritionDialog = false }) { Text("Cancel", color = WhoopTextMuted) }
            }
        )
    }
}

@Composable
private fun BiometricTile(
    label: String,
    value: String,
    baseline: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(WhoopCardAlt)
            .border(1.dp, WhoopBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(text = label, color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, color = accent, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = baseline, color = WhoopTextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun JournalChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = WhoopGreen.copy(alpha = 0.2f),
            selectedLabelColor = WhoopGreen,
            containerColor = WhoopCardAlt,
            labelColor = WhoopTextMuted
        )
    )
}

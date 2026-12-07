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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.analytics.AnalyticsSnapshot
import com.loopband.app.analytics.DailyAnalytics
import com.loopband.app.analytics.WhoopAnalyticsEngine
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CoachTab(
    snapshot: AnalyticsSnapshot,
    day: DailyAnalytics,
    isRefreshing: Boolean,
    onPullRefresh: () -> Unit
) {
    val refreshState = rememberPullToRefreshState()
    var questionInput by remember { mutableStateOf("") }
    var lastQuestion by remember { mutableStateOf("Why is my recovery ${day.recoveryPct}% today?") }
    var lastAnswer by remember(snapshot, day) {
        mutableStateOf(WhoopAnalyticsEngine.answerCoachQuestion("Why is my recovery today?", snapshot))
    }

    val quickPrompts = listOf(
        "Why is my recovery ${day.recoveryPct}% today?",
        "Which habit improves my HRV?",
        "What time should I sleep?",
        "Should I train heavy today?",
        "How is my pace of aging?"
    )

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onPullRefresh,
        state = refreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = refreshState,
                isRefreshing = isRefreshing,
                containerColor = WhoopSurfaceElevated,
                color = CoachAccent,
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
            // 1. Daily Coach Readiness Brief
            item {
                WhoopSectionCard(
                    title = "DAILY WHOOP COACH BRIEF",
                    trailing = {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(day.recoveryZone.color().copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${day.recoveryPct}% ${day.recoveryZone.name}",
                                color = day.recoveryZone.color(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                style = WhoopNumStyle
                            )
                        }
                    }
                ) {
                    Text(day.coachHeadline, color = WhoopTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(day.coachAdvice, color = WhoopTextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(WhoopSurfaceElevated)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("OPTIMAL STRAIN", color = WhoopTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(day.targetStrainRange, color = StrainBlue, fontSize = 16.sp, fontWeight = FontWeight.Black, style = WhoopNumStyle)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("CURRENT STRAIN", color = WhoopTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(String.format(Locale.US, "%.1f", day.strainScore), color = WhoopTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black, style = WhoopNumStyle)
                        }
                    }
                }
            }

            // 2. Interactive Deterministic Coach Q&A
            item {
                WhoopSectionCard(
                    title = "ASK YOUR BIOMETRIC COACH",
                    trailing = {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CoachAccent, modifier = Modifier.size(16.dp))
                    }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPrompts.forEach { prompt ->
                            FilterChip(
                                selected = lastQuestion == prompt,
                                onClick = {
                                    lastQuestion = prompt
                                    lastAnswer = WhoopAnalyticsEngine.answerCoachQuestion(prompt, snapshot)
                                },
                                label = { Text(prompt, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = WhoopSurfaceElevated,
                                    labelColor = WhoopTextSecondary,
                                    selectedContainerColor = CoachAccent.copy(alpha = 0.22f),
                                    selectedLabelColor = WhoopTextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = lastQuestion == prompt,
                                    borderColor = WhoopHairline,
                                    selectedBorderColor = CoachAccent
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WhoopSurfaceElevated)
                            .border(0.75.dp, CoachAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(lastQuestion, color = CoachAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(lastAnswer, color = WhoopTextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = questionInput,
                            onValueChange = { questionInput = it },
                            placeholder = { Text("Ask about sleep, strain, HRV, habits...", color = WhoopTextSecondary, fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = WhoopTextPrimary,
                                unfocusedTextColor = WhoopTextPrimary,
                                focusedBorderColor = CoachAccent,
                                unfocusedBorderColor = WhoopHairline
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                if (questionInput.isNotBlank()) {
                                    lastQuestion = questionInput.trim()
                                    lastAnswer = WhoopAnalyticsEngine.answerCoachQuestion(lastQuestion, snapshot)
                                    questionInput = ""
                                }
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CoachAccent)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask", tint = WhoopTextPrimary)
                        }
                    }
                }
            }

            // 3. Sleep Planner
            item {
                val sp = snapshot.sleepPlanner
                WhoopSectionCard(title = "NIGHT-SHIFT SLEEP PLANNER") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        CoachMiniStat("Bedtime", sp.targetBedtime, SleepPeriwinkle)
                        CoachMiniStat("Wake", sp.targetWakeTime, RecoveryGreen)
                        CoachMiniStat("Need", formatMinutes(sp.sleepNeedMin), WhoopTextPrimary)
                        CoachMiniStat("Debt", formatMinutes(sp.sleepDebtMin), RecoveryYellow)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(sp.coachNote, color = WhoopTextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }

            // 4. Journal Habit Impact Correlations
            item {
                WhoopSectionCard(title = "JOURNAL HABIT IMPACT CORRELATIONS") {
                    if (snapshot.habitImpacts.isEmpty()) {
                        Text(
                            text = "Toggle habits inside MY JOURNAL on Home across at least 2–3 days to see personal Recovery & HRV impact percentages.",
                            color = WhoopTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    } else {
                        snapshot.habitImpacts.forEachIndexed { idx, imp ->
                            val pos = imp.recoveryDeltaPct >= 0
                            val accent = if (pos) RecoveryGreen else RecoveryRed
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(imp.tag, color = WhoopTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Logged ${imp.sampleCount} nights", color = WhoopTextSecondary, fontSize = 11.sp)
                                }
                                Text(
                                    text = "${if (pos) "+" else ""}${imp.recoveryDeltaPct}% Rec • ${if (imp.hrvDeltaMs >= 0) "+" else ""}${imp.hrvDeltaMs}ms",
                                    color = accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = WhoopNumStyle
                                )
                            }
                            if (idx < snapshot.habitImpacts.lastIndex) {
                                HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                            }
                        }
                    }
                }
            }

            // 5. Strength Trainer Progressive Overload Coach
            item {
                WhoopSectionCard(title = "STRENGTH PRs & OVERLOAD COACH") {
                    if (snapshot.strengthPrs.isEmpty()) {
                        Text(
                            text = "Start a Strength Training session from the + menu or Home to track sets, PRs, and recovery-adjusted progressive overload targets.",
                            color = WhoopTextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    } else {
                        snapshot.strengthPrs.forEachIndexed { idx, pr ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(pr.exerciseName, color = WhoopTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${pr.bestWeightKg} kg × ${pr.bestReps}",
                                        color = StrainBlue,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = WhoopNumStyle
                                    )
                                }
                                Text(pr.suggestion, color = RecoveryGreen, fontSize = 11.sp)
                            }
                            if (idx < snapshot.strengthPrs.lastIndex) {
                                HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun CoachMiniStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, style = WhoopNumStyle)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = WhoopTextSecondary, fontSize = 10.sp)
    }
}

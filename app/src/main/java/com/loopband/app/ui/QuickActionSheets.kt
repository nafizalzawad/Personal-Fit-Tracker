package com.loopband.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.ble.ActiveWorkoutState
import com.loopband.app.ble.ConnectionState
import com.loopband.app.ble.ProbeUiState
import com.loopband.app.ble.SpotCheckType
import com.loopband.app.cloud.HomeWidgetPrefs
import com.loopband.app.cloud.StrengthExerciseEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPlusBottomSheet(
    isConnected: Boolean,
    onDismiss: () -> Unit,
    onStartWorkoutPicker: () -> Unit,
    onOpenSpotChecks: () -> Unit,
    onVibrateBand: () -> Unit,
    onCustomizeHome: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WhoopCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "QUICK ACTIONS",
                color = WhoopTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
            ActionTile(
                icon = Icons.Default.FitnessCenter,
                title = "Start Workout / Strength Trainer",
                subtitle = "Runs in background bar — browse tabs freely mid-workout",
                accent = WhoopCyan
            ) {
                onDismiss()
                onStartWorkoutPicker()
            }
            ActionTile(
                icon = Icons.Default.MonitorHeart,
                title = "On-Demand Vitals Checkup",
                subtitle = "Spot-check Live HR, HRV, SpO2, Skin Temp, BP, Stress & Glucose",
                accent = WhoopGreen
            ) {
                onDismiss()
                onOpenSpotChecks()
            }
            ActionTile(
                icon = Icons.Default.Vibration,
                title = "Ping / Vibrate E500 Band",
                subtitle = if (isConnected) "Send haptic pulse to your Mecorly E500" else "Connect E500 first",
                accent = WhoopYellow
            ) {
                onVibrateBand()
                onDismiss()
            }
            ActionTile(
                icon = Icons.Default.Tune,
                title = "Customize Home Cards",
                subtitle = "Choose which dashboard sections appear on Home",
                accent = WhoopSleepBlue
            ) {
                onDismiss()
                onCustomizeHome()
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(WhoopCardAlt)
            .border(1.dp, WhoopBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = accent)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = WhoopTextMuted, fontSize = 11.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkoutLauncherDialog(
    onDismiss: () -> Unit,
    onStart: (String) -> Unit
) {
    val types = listOf("Strength Training", "Running", "Cycling", "HIIT", "Walking", "Mobility")
    var chosen by remember { mutableStateOf("Strength Training") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WhoopCard,
        title = { Text("Start Activity", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                types.forEach { t ->
                    FilterChip(
                        selected = chosen == t,
                        onClick = { chosen = t },
                        label = { Text(t, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WhoopCyan.copy(alpha = 0.25f),
                            selectedLabelColor = WhoopCyan,
                            containerColor = WhoopCardAlt,
                            labelColor = WhoopTextMuted
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(chosen) },
                colors = ButtonDefaults.buttonColors(containerColor = WhoopGreen, contentColor = Color.Black)
            ) {
                Text("Start Live Session", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WhoopTextMuted) }
        }
    )
}

@Composable
fun MinimizedWorkoutBanner(
    workout: ActiveWorkoutState,
    onExpand: () -> Unit
) {
    val mins = workout.elapsedSec / 60
    val secs = workout.elapsedSec % 60
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0E293B))
            .border(1.dp, WhoopCyan, RoundedCornerShape(12.dp))
            .clickable { onExpand() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "${workout.activityType.uppercase()} • LIVE",
                color = WhoopCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = String.format("%02d:%02d • HR %s bpm • %d sets", mins, secs, workout.currentHr?.toString() ?: "--", workout.exercises.size),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text("Open", color = WhoopGreen, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun ActiveWorkoutDialog(
    workout: ActiveWorkoutState,
    onMinimize: () -> Unit,
    onAddExercise: (StrengthExerciseEntry) -> Unit,
    onRemoveExercise: (Int) -> Unit,
    onFinishAndSave: () -> Unit,
    onDiscard: () -> Unit
) {
    var exName by remember { mutableStateOf("") }
    var setsText by remember { mutableStateOf("3") }
    var repsText by remember { mutableStateOf("10") }
    var weightText by remember { mutableStateOf("40") }

    val mins = workout.elapsedSec / 60
    val secs = workout.elapsedSec % 60

    AlertDialog(
        onDismissRequest = onMinimize,
        containerColor = WhoopCard,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(workout.activityType, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text(
                        text = String.format("%02d:%02d  •  Live HR %s bpm (Avg %d)", mins, secs, workout.currentHr?.toString() ?: "--", workout.avgHr),
                        color = WhoopCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onMinimize) {
                    Text("Minimize", color = WhoopYellow, fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STRENGTH SETS / EXERCISES", color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = exName,
                    onValueChange = { exName = it },
                    label = { Text("Exercise (e.g. Bench Press)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = setsText, onValueChange = { setsText = it }, label = { Text("Sets") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = repsText, onValueChange = { repsText = it }, label = { Text("Reps") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weightText, onValueChange = { weightText = it }, label = { Text("kg") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedButton(
                    onClick = {
                        if (exName.isNotBlank()) {
                            onAddExercise(
                                StrengthExerciseEntry(
                                    name = exName.trim(),
                                    sets = setsText.toIntOrNull() ?: 3,
                                    reps = repsText.toIntOrNull() ?: 10,
                                    weightKg = weightText.toDoubleOrNull() ?: 0.0
                                )
                            )
                            exName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ Add Exercise Set", color = WhoopCyan, fontWeight = FontWeight.Bold)
                }

                workout.exercises.forEachIndexed { idx, ex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(WhoopCardAlt)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${ex.name}: ${ex.sets}×${ex.reps} @ ${ex.weightKg}kg", color = Color.White, fontSize = 12.sp)
                        IconButton(onClick = { onRemoveExercise(idx) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = WhoopTextMuted)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onFinishAndSave,
                colors = ButtonDefaults.buttonColors(containerColor = WhoopGreen, contentColor = Color.Black)
            ) {
                Text("Finish & Auto-Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDiscard) { Text("Discard", color = WhoopRed) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OnDemandVitalsSheet(
    state: ProbeUiState,
    onDismiss: () -> Unit,
    onStartCheck: (SpotCheckType) -> Unit,
    onStopCheck: () -> Unit
) {
    val sc = state.spotCheck
    ModalBottomSheet(
        onDismissRequest = {
            onStopCheck()
            onDismiss()
        },
        containerColor = WhoopCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ON-DEMAND E500 VITALS CHECKUP", color = WhoopCyan, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = { onStopCheck(); onDismiss() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = WhoopTextMuted)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WhoopCardAlt)
                    .padding(12.dp)
            ) {
                Text(sc.activeType?.title ?: "READY", color = WhoopGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(sc.statusText, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "HR=${sc.heartRate ?: "--"} | HRV=${sc.hrv ?: "--"} | SpO2=${sc.spo2 ?: "--"}% | Temp=${sc.tempC ?: "--"}°C | BP=${sc.bpHigh ?: "--"}/${sc.bpLow ?: "--"} | Glucose=${sc.bloodGlucose ?: "--"}",
                    color = WhoopTextMuted,
                    fontSize = 11.sp
                )
            }

            if (state.connectionState != ConnectionState.CONNECTED) {
                Text("Connect your E500 on the Band tab to run live spot checks.", color = WhoopYellow, fontSize = 12.sp)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpotCheckType.entries.forEach { t ->
                        val active = sc.activeType == t
                        Button(
                            onClick = { if (active) onStopCheck() else onStartCheck(t) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) WhoopRed else WhoopCardAlt,
                                contentColor = Color.White
                            )
                        ) {
                            Text(if (active) "Stop ${t.title}" else t.title, fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun CustomizeHomeDialog(
    prefs: HomeWidgetPrefs,
    onSave: (HomeWidgetPrefs) -> Unit,
    onDismiss: () -> Unit
) {
    var cur by remember(prefs) { mutableStateOf(prefs) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WhoopCard,
        title = { Text("Customize Home Cards", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ToggleRow("My Day (Sleep & Workouts)", cur.showMyDay) { cur = cur.copy(showMyDay = it) }
                ToggleRow("Stress Monitor (0–3)", cur.showStressMonitor) { cur = cur.copy(showStressMonitor = it) }
                ToggleRow("Key Biometrics Grid", cur.showBiometrics) { cur = cur.copy(showBiometrics = it) }
                ToggleRow("Heart Rate Zones", cur.showHrZones) { cur = cur.copy(showHrZones = it) }
                ToggleRow("Fuel & Hydration", cur.showNutrition) { cur = cur.copy(showNutrition = it) }
                ToggleRow("My Journal Tags", cur.showJournal) { cur = cur.copy(showJournal = it) }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(cur); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = WhoopGreen, contentColor = Color.Black)
            ) {
                Text("Save Layout", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WhoopTextMuted) }
        }
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = WhoopGreen)
        )
    }
}

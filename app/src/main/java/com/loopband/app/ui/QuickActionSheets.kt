package com.loopband.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.ble.ActiveWorkoutState
import com.loopband.app.ble.ConnectionState
import com.loopband.app.ble.ProbeUiState
import com.loopband.app.ble.SpotCheckType
import com.loopband.app.cloud.HomeWidgetPrefs
import com.loopband.app.cloud.NutritionLogDto
import com.loopband.app.cloud.StrengthExerciseEntry
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickPlusBottomSheet(
    isConnected: Boolean,
    onDismiss: () -> Unit,
    onStartWorkoutPicker: () -> Unit,
    onOpenAddPastActivity: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenBreathwork: () -> Unit,
    onOpenSpotChecks: () -> Unit,
    onVibrateBand: () -> Unit,
    onCustomizeHome: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WhoopSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = "QUICK ACTIONS",
                color = WhoopTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
            ActionTile(
                icon = Icons.Default.FitnessCenter,
                title = "Start Live Activity / Strength Trainer",
                subtitle = "Non-locking timer & HR tracker — browse tabs freely",
                accent = StrainBlue
            ) {
                onDismiss()
                onStartWorkoutPicker()
            }
            ActionTile(
                icon = Icons.Default.Add,
                title = "Add Past Activity",
                subtitle = "Log a finished workout or cardio session manually",
                accent = SleepPeriwinkle
            ) {
                onDismiss()
                onOpenAddPastActivity()
            }
            ActionTile(
                icon = Icons.Default.WaterDrop,
                title = "Log Fuel & Hydration",
                subtitle = "Quick-add water, protein, carbs, and calories",
                accent = RecoveryGreen
            ) {
                onDismiss()
                onOpenNutrition()
            }
            ActionTile(
                icon = Icons.Default.SelfImprovement,
                title = "Start 2-Min Guided Breathwork",
                subtitle = "Down-regulate sympathetic stress (4-4-6 cadence)",
                accent = RecoveryGreen
            ) {
                onDismiss()
                onOpenBreathwork()
            }
            ActionTile(
                icon = Icons.Default.MonitorHeart,
                title = "On-Demand E500 Vitals Checkup",
                subtitle = "Spot-check Live HR, HRV, SpO2, Skin Temp, BP & Glucose",
                accent = RecoveryYellow
            ) {
                onDismiss()
                onOpenSpotChecks()
            }
            ActionTile(
                icon = Icons.Default.Vibration,
                title = "Ping / Vibrate E500 Band",
                subtitle = if (isConnected) "Send haptic pulse to Mecorly E500" else "Connect E500 first",
                accent = RecoveryYellow
            ) {
                onVibrateBand()
                onDismiss()
            }
            ActionTile(
                icon = Icons.Default.Tune,
                title = "Customize Home Cards",
                subtitle = "Toggle sections shown on your Home screen",
                accent = WhoopTextSecondary
            ) {
                onDismiss()
                onCustomizeHome()
            }
            Spacer(modifier = Modifier.height(14.dp))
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
            .clip(RoundedCornerShape(12.dp))
            .background(WhoopSurfaceElevated)
            .border(0.75.dp, WhoopHairline, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = accent)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, color = WhoopTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = WhoopTextSecondary, fontSize = 11.sp)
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
        containerColor = WhoopSurface,
        title = { Text("Start Live Activity", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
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
                            selectedContainerColor = StrainBlue.copy(alpha = 0.25f),
                            selectedLabelColor = StrainBlue,
                            containerColor = WhoopSurfaceElevated,
                            labelColor = WhoopTextSecondary
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(chosen) },
                colors = ButtonDefaults.buttonColors(containerColor = RecoveryGreen, contentColor = Color.Black)
            ) {
                Text("Start Live Session", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WhoopTextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPastActivityDialog(
    onDismiss: () -> Unit,
    onSave: (activityType: String, durationMin: Int, avgHr: Int, notes: String) -> Unit
) {
    val types = listOf("Strength Training", "Running", "Cycling", "Walking", "HIIT", "Mobility")
    var chosen by remember { mutableStateOf("Strength Training") }
    var durationText by remember { mutableStateOf("45") }
    var avgHrText by remember { mutableStateOf("135") }
    var notesText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WhoopSurface,
        title = { Text("Add Past Activity", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    types.forEach { t ->
                        FilterChip(
                            selected = chosen == t,
                            onClick = { chosen = t },
                            label = { Text(t, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StrainBlue.copy(alpha = 0.25f),
                                selectedLabelColor = StrainBlue,
                                containerColor = WhoopSurfaceElevated,
                                labelColor = WhoopTextSecondary
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Duration (min)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                    OutlinedTextField(
                        value = avgHrText,
                        onValueChange = { avgHrText = it.filter(Char::isDigit) },
                        label = { Text("Avg HR (bpm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                }
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dur = (durationText.toIntOrNull() ?: 45).coerceIn(1, 600)
                    val hr = (avgHrText.toIntOrNull() ?: 130).coerceIn(50, 210)
                    onSave(chosen, dur, hr, notesText.trim())
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RecoveryGreen, contentColor = Color.Black)
            ) {
                Text("Save Activity", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WhoopTextSecondary) }
        }
    )
}

@Composable
fun FuelNutritionDialog(
    current: NutritionLogDto,
    onSave: (NutritionLogDto) -> Unit,
    onDismiss: () -> Unit
) {
    var waterText by remember(current) { mutableStateOf(current.waterMl.toString()) }
    var kcalText by remember(current) { mutableStateOf(current.calories.toString()) }
    var proteinText by remember(current) { mutableStateOf(current.proteinG.toString()) }
    var carbsText by remember(current) { mutableStateOf(current.carbsG.toString()) }
    var fatText by remember(current) { mutableStateOf(current.fatG.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WhoopSurface,
        title = { Text("Fuel & Hydration", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val next = (waterText.toIntOrNull() ?: 0) + 250
                            waterText = next.toString()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("+250 ml", color = StrainBlue, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = {
                            val next = (waterText.toIntOrNull() ?: 0) + 500
                            waterText = next.toString()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("+500 ml", color = RecoveryGreen, fontWeight = FontWeight.Bold) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = waterText,
                        onValueChange = { waterText = it.filter(Char::isDigit) },
                        label = { Text("Water (ml)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                    OutlinedTextField(
                        value = kcalText,
                        onValueChange = { kcalText = it.filter(Char::isDigit) },
                        label = { Text("Calories") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it.filter(Char::isDigit) },
                        label = { Text("Prot (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it.filter(Char::isDigit) },
                        label = { Text("Carb (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter(Char::isDigit) },
                        label = { Text("Fat (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        current.copy(
                            waterMl = waterText.toIntOrNull() ?: current.waterMl,
                            calories = kcalText.toIntOrNull() ?: current.calories,
                            proteinG = proteinText.toIntOrNull() ?: current.proteinG,
                            carbsG = carbsText.toIntOrNull() ?: current.carbsG,
                            fatG = fatText.toIntOrNull() ?: current.fatG
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RecoveryGreen, contentColor = Color.Black)
            ) {
                Text("Auto-Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WhoopTextSecondary) }
        }
    )
}

@Composable
fun GuidedBreathworkDialog(onDismiss: () -> Unit) {
    var secondsLeft by remember { mutableIntStateOf(120) }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        if (secondsLeft == 0) running = false
    }

    val cycleSec = (120 - secondsLeft) % 14
    val (phaseLabel, targetScale, accent) = when {
        secondsLeft == 0 -> Triple("Session Complete", 0.7f, RecoveryGreen)
        cycleSec < 4 -> Triple("INHALE SLOWLY (${4 - cycleSec}s)", 0.95f, StrainBlue)
        cycleSec < 8 -> Triple("HOLD (${8 - cycleSec}s)", 0.95f, SleepPeriwinkle)
        else -> Triple("EXHALE GENTLY (${14 - cycleSec}s)", 0.42f, RecoveryGreen)
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 850, easing = LinearEasing),
        label = "breath"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WhoopSurface,
        title = { Text("2-Min Stress Breathwork", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(148.dp)) {
                    Canvas(modifier = Modifier.size(148.dp)) {
                        val strokePx = 10.dp.toPx()
                        drawArc(
                            color = WhoopSurfaceElevated,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx)
                        )
                        val r = (size.minDimension / 2f) * animatedScale
                        drawCircle(
                            color = accent.copy(alpha = 0.24f),
                            radius = r,
                            center = Offset(size.width / 2f, size.height / 2f)
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = 360f * (secondsLeft / 120f),
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            size = Size(size.width, size.height)
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%d:%02d", secondsLeft / 60, secondsLeft % 60),
                        color = WhoopTextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        style = WhoopNumStyle
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(phaseLabel, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("4s inhale • 4s hold • 6s exhale lowers HR & sympathetic stress.", color = WhoopTextSecondary, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (secondsLeft == 0) onDismiss() else running = !running },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                Text(if (secondsLeft == 0) "Done" else if (running) "Pause" else "Resume", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = WhoopTextSecondary) }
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
            .background(WhoopSurfaceElevated)
            .border(0.75.dp, StrainBlue, RoundedCornerShape(12.dp))
            .clickable { onExpand() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "${workout.activityType.uppercase()} • LIVE",
                color = StrainBlue,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = String.format(Locale.US, "%02d:%02d • HR %s bpm • %d sets", mins, secs, workout.currentHr?.toString() ?: "--", workout.exercises.size),
                color = WhoopTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                style = WhoopNumStyle
            )
        }
        Text("Open", color = RecoveryGreen, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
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
        containerColor = WhoopSurface,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(workout.activityType, color = WhoopTextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text(
                        text = String.format(Locale.US, "%02d:%02d  •  Live HR %s bpm (Avg %d)", mins, secs, workout.currentHr?.toString() ?: "--", workout.avgHr),
                        color = StrainBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        style = WhoopNumStyle
                    )
                }
                TextButton(onClick = onMinimize) {
                    Text("Minimize", color = RecoveryYellow, fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("STRENGTH SETS / EXERCISES", color = WhoopTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = exName,
                    onValueChange = { exName = it },
                    label = { Text("Exercise (e.g. Bench Press)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = setsText, onValueChange = { setsText = it }, label = { Text("Sets") }, singleLine = true, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary))
                    OutlinedTextField(value = repsText, onValueChange = { repsText = it }, label = { Text("Reps") }, singleLine = true, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary))
                    OutlinedTextField(value = weightText, onValueChange = { weightText = it }, label = { Text("kg") }, singleLine = true, modifier = Modifier.weight(1f), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = WhoopTextPrimary, unfocusedTextColor = WhoopTextPrimary))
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
                    Text("+ Add Exercise Set", color = StrainBlue, fontWeight = FontWeight.Bold)
                }

                workout.exercises.forEachIndexed { idx, ex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(WhoopSurfaceElevated)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${ex.name}: ${ex.sets}×${ex.reps} @ ${ex.weightKg}kg", color = WhoopTextPrimary, fontSize = 12.sp, style = WhoopNumStyle)
                        IconButton(onClick = { onRemoveExercise(idx) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = WhoopTextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onFinishAndSave,
                colors = ButtonDefaults.buttonColors(containerColor = RecoveryGreen, contentColor = Color.Black)
            ) {
                Text("Finish & Auto-Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDiscard) { Text("Discard", color = RecoveryRed) }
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
        containerColor = WhoopSurface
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
                Text("ON-DEMAND E500 VITALS CHECKUP", color = StrainBlue, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = { onStopCheck(); onDismiss() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = WhoopTextSecondary)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WhoopSurfaceElevated)
                    .padding(12.dp)
            ) {
                Text(sc.activeType?.title ?: "READY", color = RecoveryGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(sc.statusText, color = WhoopTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "HR=${sc.heartRate ?: "--"} | HRV=${sc.hrv ?: "--"} | SpO2=${sc.spo2 ?: "--"}% | Temp=${sc.tempC ?: "--"}°C | BP=${sc.bpHigh ?: "--"}/${sc.bpLow ?: "--"} | Glucose=${sc.bloodGlucose ?: "--"}",
                    color = WhoopTextSecondary,
                    fontSize = 11.sp,
                    style = WhoopNumStyle
                )
            }

            if (state.connectionState != ConnectionState.CONNECTED) {
                Text("Connect your E500 on the Band tab to run live spot checks.", color = RecoveryYellow, fontSize = 12.sp)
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
                                containerColor = if (active) RecoveryRed else WhoopSurfaceElevated,
                                contentColor = WhoopTextPrimary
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
        containerColor = WhoopSurface,
        title = { Text("Customize Home Cards", color = WhoopTextPrimary, fontWeight = FontWeight.Bold) },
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
                colors = ButtonDefaults.buttonColors(containerColor = RecoveryGreen, contentColor = Color.Black)
            ) {
                Text("Save Layout", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WhoopTextSecondary) }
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
        Text(label, color = WhoopTextPrimary, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = RecoveryGreen)
        )
    }
}

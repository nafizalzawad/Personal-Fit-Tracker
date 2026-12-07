package com.loopband.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.ble.ConnectionState
import com.loopband.app.ble.ProbeUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceTab(
    state: ProbeUiState,
    hasPermissions: Boolean,
    onRequestScan: () -> Unit,
    onConnectDevice: (String, String) -> Unit,
    onDisconnect: () -> Unit,
    onEnableAllSensors: () -> Unit,
    onToggleSensor: (String) -> Unit,
    onApplySpo2Window: (Int, Int, Int, Int) -> Unit,
    onSaveBgConfig: (Boolean, Int) -> Unit,
    onSyncAllToCloud: () -> Unit,
    onRefreshCloud: () -> Unit,
    onSaveCloudConfig: (String, String) -> Unit,
    onSaveProfile: (Int, Int, Double) -> Unit,
    onBuildExportJson: () -> String,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(2.dp)) }

        // Band Connection
        item {
            WhoopSectionCard(title = "MECORLY E500 CONNECTION") {
                if (state.connectionState == ConnectionState.DISCONNECTED) {
                    Text(
                        text = "Tip: Force-stop G Band if your E500 does not appear during scan.",
                        color = WhoopTextMuted,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onRequestScan,
                        colors = ButtonDefaults.buttonColors(containerColor = WhoopGreen, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                !hasPermissions -> "Grant Bluetooth Permissions & Scan"
                                state.isScanning -> "Stop Scanning"
                                else -> "Scan for E500"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    InfoRow("Device", "${state.connectedName} (${state.connectedMac})", WhoopTextPrimary)
                    InfoRow("Device # / FW", "${state.deviceNumber} • ${state.firmwareVersion}", StrainBlue)
                    val batteryText = when {
                        state.isCharging && state.batteryPowerModel == 3 -> "⚡ ${state.batteryPercent ?: 100}% • Charged on Dock"
                        state.isCharging -> "⚡ ${state.batteryPercent ?: 0}% • Charging"
                        state.batteryPercent != null -> "${state.batteryPercent}% • On Wrist"
                        else -> "Reading battery..."
                    }
                    val batteryColor = when {
                        state.isCharging -> RecoveryGreen
                        (state.batteryPercent ?: 100) <= 20 -> RecoveryYellow
                        else -> WhoopTextPrimary
                    }
                    InfoRow("Battery & Power", batteryText, batteryColor)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onSyncAllToCloud,
                        enabled = !state.isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = WhoopGreen, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (state.isSyncing) "Syncing..." else "Sync All to Supabase Cloud",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    InfoRow("Sync Status", state.syncStatus, WhoopCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) {
                        Text("Disconnect Band", color = WhoopRed)
                    }
                }
            }
        }

        if (state.connectionState == ConnectionState.DISCONNECTED && state.scannedDevices.isNotEmpty()) {
            item {
                Text(
                    text = "NEARBY BLE DEVICES (${state.scannedDevices.size})",
                    color = WhoopTextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }
            items(state.scannedDevices, key = { it.mac }) { device ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(WhoopCard)
                        .border(1.dp, WhoopBorder, RoundedCornerShape(12.dp))
                        .clickable { onConnectDevice(device.mac, device.name) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(device.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(device.mac, color = WhoopTextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    Text("${device.rssi} dBm", color = WhoopCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Low-Battery Background BLE Service (Like G Band)
        item {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val isIgnoringBatteryOpt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pm.isIgnoringBatteryOptimizations(context.packageName)
            } else true

            WhoopSectionCard(title = "BACKGROUND SYNC (LOW-BATTERY G-BAND MODE)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Always-On Background Sync", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Passive BLE GATT link (no scanning or wakelocks) + periodic cloud auto-save.",
                            color = WhoopTextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.bgConfig.enabled,
                        onCheckedChange = { onSaveBgConfig(it, state.bgConfig.intervalMinutes) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = WhoopGreen)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("SYNC INTERVAL", color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = state.bgConfig.intervalMinutes == mins,
                            onClick = { onSaveBgConfig(state.bgConfig.enabled, mins) },
                            label = { Text("${mins}m", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = WhoopCyan.copy(alpha = 0.25f),
                                selectedLabelColor = WhoopCyan,
                                containerColor = WhoopCardAlt,
                                labelColor = WhoopTextMuted
                            )
                        )
                    }
                }
                if (!isIgnoringBatteryOpt && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Unrestricted Background Battery", color = WhoopYellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Battery Optimization: Unrestricted (ready)", color = WhoopGreen, fontSize = 11.sp)
                }
            }
        }

        // 24/7 Sensor Controls
        if (state.connectionState == ConnectionState.CONNECTED) {
            item {
                WhoopSectionCard(title = "24/7 CONTINUOUS SENSORS (E500)") {
                    Button(
                        onClick = onEnableAllSensors,
                        colors = ButtonDefaults.buttonColors(containerColor = WhoopCyan, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enable All 24/7 Sensors", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.sensorSwitches.isEmpty()) {
                        Text("Reading E500 sensor switches...", color = WhoopTextMuted, fontSize = 12.sp)
                    } else {
                        state.sensorSwitches.forEach { sw ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sw.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(sw.statusText, color = WhoopTextMuted, fontSize = 10.sp)
                                }
                                Switch(
                                    checked = sw.isEnabled,
                                    enabled = sw.isSupported,
                                    onCheckedChange = { onToggleSensor(sw.key) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = WhoopGreen)
                                )
                            }
                        }
                    }
                }
            }
        }

        // SpO2 Monitoring Schedule (Defaults to 3 AM - 11 AM for night shift)
        item {
            Spo2ScheduleCard(
                currentStartH = state.spo2Window.startHour,
                currentStartM = state.spo2Window.startMinute,
                currentEndH = state.spo2Window.endHour,
                currentEndM = state.spo2Window.endMinute,
                isConnected = state.connectionState == ConnectionState.CONNECTED,
                onApply = onApplySpo2Window
            )
        }

        // Athlete Profile
        item {
            AthleteProfileCard(
                currentAge = state.profile.age,
                currentSleepGoalMin = state.profile.sleepGoalMinutes,
                currentWeightKg = state.profile.weightKg,
                onSave = onSaveProfile
            )
        }

        // Supabase Cloud & Free Data Export
        item {
            SupabaseSettingsCard(
                state = state,
                onSaveAndTest = onSaveCloudConfig,
                onRefresh = onRefreshCloud,
                onExportJson = {
                    val json = onBuildExportJson()
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Fit Tracker Export JSON", json))
                    Toast.makeText(context, "Full 30-day JSON exported to clipboard!", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Logs
        item {
            WhoopSectionCard(title = "DIAGNOSTIC LOGS") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val report = buildString {
                                appendLine("Device: ${state.connectedName} (${state.connectedMac})")
                                appendLine("Cloud: ${state.cloudTestStatus} | Sync: ${state.syncStatus}")
                                appendLine("--- LOGS ---")
                                state.logs.asReversed().forEach { appendLine(it) }
                            }
                            clipboard.setPrimaryClip(ClipData.newPlainText("Fit Tracker Logs", report))
                            Toast.makeText(context, "Logs copied!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy Logs", color = WhoopCyan, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onClearLogs, modifier = Modifier.weight(1f)) {
                        Text("Clear", color = WhoopTextMuted, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF07090D))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (state.logs.isEmpty()) {
                        Text("No logs yet.", color = WhoopTextMuted, fontSize = 11.sp)
                    } else {
                        state.logs.take(40).forEach { line ->
                            Text(line, color = Color(0xFFCBD5E1), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(22.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Spo2ScheduleCard(
    currentStartH: Int,
    currentStartM: Int,
    currentEndH: Int,
    currentEndM: Int,
    isConnected: Boolean,
    onApply: (Int, Int, Int, Int) -> Unit
) {
    var startH by remember(currentStartH) { mutableStateOf(currentStartH) }
    var startM by remember(currentStartM) { mutableStateOf(currentStartM) }
    var endH by remember(currentEndH) { mutableStateOf(currentEndH) }
    var endM by remember(currentEndM) { mutableStateOf(currentEndM) }

    fun format12h(h: Int, m: Int): String {
        val amPm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    WhoopSectionCard(title = "AUTO SPO2 SCHEDULE (NIGHT SHIFT READY)") {
        Text(
            text = "Active window: ${format12h(startH, startM)} → ${format12h(endH, endM)}",
            color = WhoopCyan,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeStepperBox("START TIME", format12h(startH, startM), { startH = (startH + 23) % 24 }, { startH = (startH + 1) % 24 }, { startM = (startM + 15) % 60 }, Modifier.weight(1f))
            TimeStepperBox("END TIME", format12h(endH, endM), { endH = (endH + 23) % 24 }, { endH = (endH + 1) % 24 }, { endM = (endM + 15) % 60 }, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { startH = 3; startM = 0; endH = 11; endM = 0 }) { Text("3 AM – 11 AM", color = WhoopGreen, fontSize = 11.sp) }
            OutlinedButton(onClick = { startH = 22; startM = 0; endH = 8; endM = 0 }) { Text("10 PM – 8 AM", color = WhoopTextMuted, fontSize = 11.sp) }
            OutlinedButton(onClick = { startH = 0; startM = 0; endH = 23; endM = 59 }) { Text("24 Hours", color = WhoopTextMuted, fontSize = 11.sp) }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { onApply(startH, startM, endH, endM) },
            colors = ButtonDefaults.buttonColors(containerColor = WhoopCyan, contentColor = Color.Black),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isConnected) "Save & Apply SpO2 Window to E500" else "Save SpO2 Window", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TimeStepperBox(
    label: String,
    display: String,
    onMinusHour: () -> Unit,
    onPlusHour: () -> Unit,
    onCycleMin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(WhoopCardAlt)
            .border(1.dp, WhoopBorder, RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = WhoopTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(display, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onMinusHour) { Text("-1h", color = Color.White, fontSize = 11.sp) }
            OutlinedButton(onClick = onPlusHour) { Text("+1h", color = Color.White, fontSize = 11.sp) }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text("+15m", color = WhoopCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onCycleMin() }.padding(4.dp))
    }
}

@Composable
private fun AthleteProfileCard(
    currentAge: Int,
    currentSleepGoalMin: Int,
    currentWeightKg: Double,
    onSave: (Int, Int, Double) -> Unit
) {
    var ageText by remember(currentAge) { mutableStateOf(currentAge.toString()) }
    var sleepHoursText by remember(currentSleepGoalMin) { mutableStateOf(String.format(Locale.US, "%.1f", currentSleepGoalMin / 60.0)) }
    var weightText by remember(currentWeightKg) { mutableStateOf(String.format(Locale.US, "%.0f", currentWeightKg)) }

    WhoopSectionCard(title = "ATHLETE CALIBRATION") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = ageText,
                onValueChange = { ageText = it },
                label = { Text("Age", fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WhoopCyan, unfocusedBorderColor = WhoopBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = sleepHoursText,
                onValueChange = { sleepHoursText = it },
                label = { Text("Sleep (h)", fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WhoopCyan, unfocusedBorderColor = WhoopBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it },
                label = { Text("Wt (kg)", fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WhoopCyan, unfocusedBorderColor = WhoopBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val age = ageText.toIntOrNull() ?: currentAge
                val sleepMin = ((sleepHoursText.toDoubleOrNull() ?: 8.0) * 60.0).toInt()
                val wt = weightText.toDoubleOrNull() ?: currentWeightKg
                onSave(age, sleepMin, wt)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Calibration", color = WhoopGreen, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SupabaseSettingsCard(
    state: ProbeUiState,
    onSaveAndTest: (String, String) -> Unit,
    onRefresh: () -> Unit,
    onExportJson: () -> Unit
) {
    var showKeys by remember { mutableStateOf(false) }
    var urlText by remember(state.cloudConfig.url) { mutableStateOf(state.cloudConfig.url) }
    var keyText by remember(state.cloudConfig.anonKey) { mutableStateOf(state.cloudConfig.anonKey) }

    WhoopSectionCard(title = "SUPABASE CLOUD & DATA OWNERSHIP") {
        InfoRow("Cloud Status", state.cloudTestStatus, WhoopGreen)
        InfoRow(
            "Cloud Rows",
            "HR=${state.cloudSummary.healthRows} | Sleep=${state.cloudSummary.sleepRows} | HRV=${state.cloudSummary.hrvRows} | SpO2=${state.cloudSummary.spo2Rows} | Wkt=${state.cloudSummary.workoutRows}",
            Color.White
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f)) { Text("Refresh Cloud", color = WhoopCyan, fontSize = 12.sp) }
            OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) { Text("Export JSON", color = WhoopGreen, fontSize = 12.sp) }
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(onClick = { showKeys = !showKeys }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showKeys) "Hide Supabase Credentials" else "Configure Supabase URL / Key", color = Color.White, fontSize = 12.sp)
        }
        if (showKeys) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                label = { Text("Supabase Project URL", fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WhoopCyan, unfocusedBorderColor = WhoopBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = keyText,
                onValueChange = { keyText = it },
                label = { Text("Publishable / Anon Key", fontSize = 11.sp) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = WhoopCyan, unfocusedBorderColor = WhoopBorder, focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onSaveAndTest(urlText, keyText) },
                colors = ButtonDefaults.buttonColors(containerColor = WhoopCyan, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save & Test Connection", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, color = WhoopTextMuted, fontSize = 12.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

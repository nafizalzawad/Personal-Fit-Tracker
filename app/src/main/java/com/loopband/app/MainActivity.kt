package com.loopband.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loopband.app.ble.BandBackgroundService
import com.loopband.app.ble.ConnectionState
import com.loopband.app.ble.ProbeUiState
import com.loopband.app.ble.VeepooProbeManager
import com.loopband.app.cloud.DailyJournalDto
import com.loopband.app.ui.ActiveWorkoutDialog
import com.loopband.app.ui.AddPastActivityDialog
import com.loopband.app.ui.CoachAccent
import com.loopband.app.ui.CoachTab
import com.loopband.app.ui.CustomizeHomeDialog
import com.loopband.app.ui.DeviceTab
import com.loopband.app.ui.FuelNutritionDialog
import com.loopband.app.ui.GuidedBreathworkDialog
import com.loopband.app.ui.MinimizedWorkoutBanner
import com.loopband.app.ui.OnDemandVitalsSheet
import com.loopband.app.ui.OverviewTab
import com.loopband.app.ui.QuickPlusBottomSheet
import com.loopband.app.ui.RecoveryDetailScreen
import com.loopband.app.ui.RecoveryGreen
import com.loopband.app.ui.RecoveryRed
import com.loopband.app.ui.RecoveryYellow
import com.loopband.app.ui.SleepDetailScreen
import com.loopband.app.ui.StrainBlue
import com.loopband.app.ui.StrainDetailScreen
import com.loopband.app.ui.TrendsTab
import com.loopband.app.ui.WhoopCanvas
import com.loopband.app.ui.WhoopHairline
import com.loopband.app.ui.WhoopNumStyle
import com.loopband.app.ui.WhoopSplashLoadingScreen
import com.loopband.app.ui.WhoopSurface
import com.loopband.app.ui.WhoopSurfaceElevated
import com.loopband.app.ui.WhoopTextPrimary
import com.loopband.app.ui.WhoopTextSecondary
import com.loopband.app.ui.WorkoutLauncherDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DetailRoute {
    NONE,
    RECOVERY,
    STRAIN,
    SLEEP
}

class MainActivity : ComponentActivity() {
    private val probeManager: VeepooProbeManager
        get() = LoopBandApp.instance.bandManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = WhoopCanvas,
                    surface = WhoopSurface,
                    primary = RecoveryGreen,
                    secondary = StrainBlue
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = WhoopCanvas) {
                    FitTrackerRoot(probeManager = probeManager)
                }
            }
        }
    }
}

@Composable
fun FitTrackerRoot(probeManager: VeepooProbeManager) {
    val state by probeManager.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        FitTrackerShell(probeManager = probeManager, state = state)

        AnimatedVisibility(
            visible = state.isInitialBootLoading,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            WhoopSplashLoadingScreen()
        }
    }
}

@Composable
private fun FitTrackerShell(probeManager: VeepooProbeManager, state: ProbeUiState) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var detailRoute by remember { mutableStateOf(DetailRoute.NONE) }

    var showPlusSheet by remember { mutableStateOf(false) }
    var showWorkoutLauncher by remember { mutableStateOf(false) }
    var showAddPastActivity by remember { mutableStateOf(false) }
    var showNutritionDialog by remember { mutableStateOf(false) }
    var showBreathworkDialog by remember { mutableStateOf(false) }
    var showSpotChecks by remember { mutableStateOf(false) }
    var showCustomizeWidgets by remember { mutableStateOf(false) }

    BackHandler(enabled = detailRoute != DetailRoute.NONE) {
        detailRoute = DetailRoute.NONE
    }

    val requiredPermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    var hasPermissions by remember {
        mutableStateOf(LoopBandApp.hasBleConnectPermission(context))
    }

    var pendingCrashTrace by remember {
        mutableStateOf(LoopBandApp.getLastCrash(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermissions = LoopBandApp.hasBleConnectPermission(context)
        if (hasPermissions) {
            BandBackgroundService.startIfEnabled(context)
            probeManager.startScan()
        } else {
            Toast.makeText(context, "Bluetooth permissions are required to connect.", Toast.LENGTH_LONG).show()
        }
    }

    val history = state.analytics.history
    val activeDay = history.firstOrNull { it.date == state.selectedDate } ?: state.analytics.today
    val currentIdx = history.indexOfFirst { it.date == activeDay.date }.coerceAtLeast(0)
    val canStepOlder = currentIdx < history.lastIndex
    val canStepNewer = currentIdx > 0
    val activeJournal = state.analytics.journalByDate[activeDay.date]
        ?: DailyJournalDto(deviceMac = state.analytics.activeMac, date = activeDay.date)

    Scaffold(
        containerColor = WhoopCanvas,
        topBar = {
            Column {
                WhoopTopHeader(
                    state = state,
                    activeDate = activeDay.date,
                    canStepOlder = canStepOlder,
                    canStepNewer = canStepNewer,
                    onStepOlder = {
                        history.getOrNull(currentIdx + 1)?.let { probeManager.selectDate(it.date) }
                    },
                    onStepNewer = {
                        history.getOrNull(currentIdx - 1)?.let { probeManager.selectDate(it.date) }
                    },
                    onTapStatusPill = {
                        detailRoute = DetailRoute.NONE
                        selectedTab = 3
                    }
                )
                HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                if (state.activeWorkout.isActive && state.activeWorkout.isMinimized) {
                    MinimizedWorkoutBanner(
                        workout = state.activeWorkout,
                        onExpand = { probeManager.minimizeWorkout(false) }
                    )
                }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(thickness = 0.75.dp, color = WhoopHairline)
                NavigationBar(
                    containerColor = WhoopCanvas,
                    contentColor = WhoopTextPrimary
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = WhoopTextPrimary,
                        selectedTextColor = WhoopTextPrimary,
                        unselectedIconColor = WhoopTextSecondary,
                        unselectedTextColor = WhoopTextSecondary,
                        indicatorColor = WhoopSurfaceElevated
                    )
                    NavigationBarItem(
                        selected = selectedTab == 0 && detailRoute == DetailRoute.NONE,
                        onClick = {
                            detailRoute = DetailRoute.NONE
                            selectedTab = 0
                        },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = "Home") },
                        label = { Text("Home", fontSize = 10.sp) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1 && detailRoute == DetailRoute.NONE,
                        onClick = {
                            detailRoute = DetailRoute.NONE
                            selectedTab = 1
                        },
                        icon = { Icon(Icons.Default.FavoriteBorder, contentDescription = "Health") },
                        label = { Text("Health", fontSize = 10.sp) },
                        colors = navColors
                    )
                    Box(
                        modifier = Modifier.padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FloatingActionButton(
                            onClick = { showPlusSheet = true },
                            shape = CircleShape,
                            containerColor = WhoopSurfaceElevated,
                            contentColor = WhoopTextPrimary,
                            elevation = FloatingActionButtonDefaults.elevation(0.dp),
                            modifier = Modifier
                                .size(44.dp)
                                .border(0.75.dp, WhoopHairline, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Quick Actions")
                        }
                    }
                    NavigationBarItem(
                        selected = selectedTab == 2 && detailRoute == DetailRoute.NONE,
                        onClick = {
                            detailRoute = DetailRoute.NONE
                            selectedTab = 2
                        },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Coach") },
                        label = { Text("Coach", fontSize = 10.sp) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3 && detailRoute == DetailRoute.NONE,
                        onClick = {
                            detailRoute = DetailRoute.NONE
                            selectedTab = 3
                        },
                        icon = { Icon(Icons.Default.Bluetooth, contentDescription = "Band") },
                        label = { Text("Band", fontSize = 10.sp) },
                        colors = navColors
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WhoopCanvas)
                .padding(innerPadding)
        ) {
            when (detailRoute) {
                DetailRoute.RECOVERY -> RecoveryDetailScreen(
                    day = activeDay,
                    snapshot = state.analytics,
                    onBack = { detailRoute = DetailRoute.NONE }
                )
                DetailRoute.STRAIN -> StrainDetailScreen(
                    day = activeDay,
                    onBack = { detailRoute = DetailRoute.NONE },
                    onStartWorkout = { probeManager.startWorkout(it) },
                    onOpenAddPastActivity = { showAddPastActivity = true },
                    onDeleteWorkout = { probeManager.deleteWorkout(it) }
                )
                DetailRoute.SLEEP -> SleepDetailScreen(
                    uiState = state,
                    day = activeDay,
                    snapshot = state.analytics,
                    onBack = { detailRoute = DetailRoute.NONE },
                    onAddAlarm = { h, m -> probeManager.addBandAlarm(h, m) },
                    onToggleAlarm = { probeManager.toggleBandAlarm(it) },
                    onDeleteAlarm = { probeManager.deleteBandAlarm(it) },
                    onDeleteSleep = { probeManager.deleteSleepSession(it) }
                )
                DetailRoute.NONE -> when (selectedTab) {
                    0 -> OverviewTab(
                        uiState = state,
                        day = activeDay,
                        journal = activeJournal,
                        onSelectSleep = { detailRoute = DetailRoute.SLEEP },
                        onSelectRecovery = { detailRoute = DetailRoute.RECOVERY },
                        onSelectStrain = { detailRoute = DetailRoute.STRAIN },
                        onPullRefresh = { probeManager.pullToRefresh() },
                        onStartWorkout = { probeManager.startWorkout(it) },
                        onOpenAddPastActivity = { showAddPastActivity = true },
                        onOpenNutrition = { showNutritionDialog = true },
                        onOpenBreathwork = { showBreathworkDialog = true },
                        onSaveJournal = { probeManager.saveJournal(it) },
                        onAddCustomTag = { probeManager.addCustomJournalTag(it) },
                        onDeleteSleep = { probeManager.deleteSleepSession(it) },
                        onDeleteWorkout = { probeManager.deleteWorkout(it) },
                        onOpenCustomize = { showCustomizeWidgets = true }
                    )
                    1 -> TrendsTab(
                        snapshot = state.analytics,
                        day = activeDay,
                        liveHrBpm = state.liveHrBpm,
                        isRefreshing = state.isPullRefreshing || state.isSyncing,
                        onPullRefresh = { probeManager.pullToRefresh() },
                        onOpenBreathwork = { showBreathworkDialog = true },
                        onBuildExportJson = { probeManager.buildExportJson() }
                    )
                    2 -> CoachTab(
                        snapshot = state.analytics,
                        day = activeDay,
                        isRefreshing = state.isPullRefreshing || state.isSyncing,
                        onPullRefresh = { probeManager.pullToRefresh() }
                    )
                    3 -> DeviceTab(
                        state = state,
                        hasPermissions = hasPermissions,
                        onRequestScan = {
                            if (hasPermissions) {
                                if (state.isScanning) probeManager.stopScan() else probeManager.startScan()
                            } else {
                                permissionLauncher.launch(requiredPermissions)
                            }
                        },
                        onConnectDevice = { mac, name -> probeManager.connect(mac, name) },
                        onDisconnect = { probeManager.disconnect() },
                        onEnableAllSensors = { probeManager.enableAllAutoMeasure() },
                        onToggleSensor = { probeManager.toggleSensorSwitch(it) },
                        onApplySpo2Window = { sh, sm, eh, em -> probeManager.applySpo2Window(sh, sm, eh, em) },
                        onSaveBgConfig = { en, mins -> probeManager.saveBackgroundSyncConfig(en, mins) },
                        onSyncAllToCloud = { probeManager.syncAllToCloud() },
                        onRefreshCloud = { probeManager.loadCloudAnalytics() },
                        onSaveCloudConfig = { url, key -> probeManager.saveCloudConfig(url, key) },
                        onSaveProfile = { age, goal, wt -> probeManager.saveProfile(age, goal, wt) },
                        onBuildExportJson = { probeManager.buildExportJson() },
                        onClearLogs = { probeManager.clearLogs() }
                    )
                }
            }
        }
    }

    if (showPlusSheet) {
        QuickPlusBottomSheet(
            isConnected = state.connectionState == ConnectionState.CONNECTED,
            onDismiss = { showPlusSheet = false },
            onStartWorkoutPicker = { showWorkoutLauncher = true },
            onOpenAddPastActivity = { showAddPastActivity = true },
            onOpenNutrition = { showNutritionDialog = true },
            onOpenBreathwork = { showBreathworkDialog = true },
            onOpenSpotChecks = { showSpotChecks = true },
            onVibrateBand = { probeManager.vibrateBand() },
            onCustomizeHome = { showCustomizeWidgets = true }
        )
    }

    if (showWorkoutLauncher) {
        WorkoutLauncherDialog(
            onDismiss = { showWorkoutLauncher = false },
            onStart = { activity ->
                showWorkoutLauncher = false
                probeManager.startWorkout(activity)
            }
        )
    }

    if (showAddPastActivity) {
        AddPastActivityDialog(
            onDismiss = { showAddPastActivity = false },
            onSave = { type, dur, avgHr, notes ->
                probeManager.logPastActivity(type, dur, avgHr, notes)
            }
        )
    }

    if (showNutritionDialog) {
        FuelNutritionDialog(
            current = activeDay.nutrition,
            onSave = { probeManager.saveNutrition(it) },
            onDismiss = { showNutritionDialog = false }
        )
    }

    if (showBreathworkDialog) {
        GuidedBreathworkDialog(onDismiss = { showBreathworkDialog = false })
    }

    if (state.activeWorkout.isActive && !state.activeWorkout.isMinimized) {
        ActiveWorkoutDialog(
            workout = state.activeWorkout,
            onMinimize = { probeManager.minimizeWorkout(true) },
            onAddExercise = { probeManager.addWorkoutExercise(it) },
            onRemoveExercise = { probeManager.removeWorkoutExercise(it) },
            onFinishAndSave = { probeManager.finishAndAutoSaveWorkout() },
            onDiscard = { probeManager.discardWorkout() }
        )
    }

    if (showSpotChecks) {
        OnDemandVitalsSheet(
            state = state,
            onDismiss = { showSpotChecks = false },
            onStartCheck = { probeManager.startSpotCheck(it) },
            onStopCheck = { probeManager.stopSpotCheck() }
        )
    }

    if (showCustomizeWidgets) {
        CustomizeHomeDialog(
            prefs = state.widgetPrefs,
            onSave = { probeManager.saveHomeWidgetPrefs(it) },
            onDismiss = { showCustomizeWidgets = false }
        )
    }

    pendingCrashTrace?.let { trace ->
        AlertDialog(
            onDismissRequest = {
                LoopBandApp.clearLastCrash(context)
                pendingCrashTrace = null
            },
            containerColor = WhoopSurface,
            title = { Text("Previous Crash Log", color = RecoveryRed, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                    Text(trace, color = Color(0xFFCBD5E1), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Crash Log", trace))
                        Toast.makeText(context, "Crash log copied!", Toast.LENGTH_SHORT).show()
                        LoopBandApp.clearLastCrash(context)
                        pendingCrashTrace = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StrainBlue, contentColor = Color.Black)
                ) {
                    Text("Copy & Dismiss", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    LoopBandApp.clearLastCrash(context)
                    pendingCrashTrace = null
                }) {
                    Text("Dismiss", color = WhoopTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun WhoopTopHeader(
    state: ProbeUiState,
    activeDate: String,
    canStepOlder: Boolean,
    canStepNewer: Boolean,
    onStepOlder: () -> Unit,
    onStepNewer: () -> Unit,
    onTapStatusPill: () -> Unit
) {
    val dateLabel = remember(activeDate) { formatHeaderDate(activeDate) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WhoopCanvas)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: [Z] Avatar + Streak Badge
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(WhoopSurfaceElevated)
                    .border(0.75.dp, WhoopHairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("Z", color = WhoopTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(WhoopSurface)
                    .border(0.75.dp, WhoopHairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "🔥 ${state.analytics.streakDays}d",
                    color = RecoveryYellow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    style = WhoopNumStyle
                )
            }
        }

        // Center: < TODAY > Date Switcher
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(WhoopSurface)
                .border(0.75.dp, WhoopHairline, RoundedCornerShape(12.dp))
                .padding(horizontal = 2.dp, vertical = 1.dp)
        ) {
            IconButton(
                onClick = onStepOlder,
                enabled = canStepOlder,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous Day",
                    tint = if (canStepOlder) WhoopTextPrimary else WhoopHairline,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = dateLabel,
                color = WhoopTextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                style = WhoopNumStyle,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            IconButton(
                onClick = onStepNewer,
                enabled = canStepNewer,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next Day",
                    tint = if (canStepNewer) WhoopTextPrimary else WhoopHairline,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Right: Battery & Charging Status Pill
        val isConnected = state.connectionState == ConnectionState.CONNECTED
        val dotColor = when (state.connectionState) {
            ConnectionState.CONNECTED -> if (state.isCharging) RecoveryGreen else if ((state.batteryPercent ?: 100) <= 20) RecoveryYellow else RecoveryGreen
            ConnectionState.CONNECTING, ConnectionState.VERIFYING -> RecoveryYellow
            ConnectionState.DISCONNECTED -> RecoveryRed
        }
        val pillLabel = when (state.connectionState) {
            ConnectionState.CONNECTED -> state.batteryPercent?.let { "$it%" } ?: "ON"
            ConnectionState.CONNECTING -> "SYNC"
            ConnectionState.VERIFYING -> "INIT"
            ConnectionState.DISCONNECTED -> "OFFLINE"
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(WhoopSurface)
                .border(
                    0.75.dp,
                    if (isConnected && state.isCharging) RecoveryGreen else WhoopHairline,
                    RoundedCornerShape(14.dp)
                )
                .clickable { onTapStatusPill() }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            if (isConnected && state.isCharging) {
                Icon(
                    Icons.Default.Bolt,
                    contentDescription = "Charging",
                    tint = RecoveryGreen,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = pillLabel,
                color = if (isConnected && state.isCharging) RecoveryGreen else WhoopTextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                style = WhoopNumStyle
            )
        }
    }
}

private fun formatHeaderDate(dateStr: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = parser.format(Date())
        if (dateStr == todayStr) return "TODAY"
        val parsed = parser.parse(dateStr) ?: return dateStr
        SimpleDateFormat("MMM d", Locale.US).format(parsed).uppercase(Locale.US)
    } catch (_: Exception) {
        dateStr.ifBlank { "TODAY" }
    }
}

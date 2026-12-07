package com.loopband.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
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
import com.loopband.app.ui.ActiveWorkoutDialog
import com.loopband.app.ui.CustomizeHomeDialog
import com.loopband.app.ui.DeviceTab
import com.loopband.app.ui.MinimizedWorkoutBanner
import com.loopband.app.ui.OnDemandVitalsSheet
import com.loopband.app.ui.OverviewTab
import com.loopband.app.ui.QuickPlusBottomSheet
import com.loopband.app.ui.SleepTab
import com.loopband.app.ui.TrendsTab
import com.loopband.app.ui.WhoopBg
import com.loopband.app.ui.WhoopBorder
import com.loopband.app.ui.WhoopCard
import com.loopband.app.ui.WhoopCyan
import com.loopband.app.ui.WhoopGreen
import com.loopband.app.ui.WhoopRed
import com.loopband.app.ui.WhoopSplashLoadingScreen
import com.loopband.app.ui.WhoopSurface
import com.loopband.app.ui.WhoopTextMuted
import com.loopband.app.ui.WhoopYellow
import com.loopband.app.ui.WorkoutLauncherDialog

class MainActivity : ComponentActivity() {
    private val probeManager: VeepooProbeManager
        get() = LoopBandApp.instance.bandManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = WhoopBg,
                    surface = WhoopCard,
                    primary = WhoopGreen,
                    secondary = WhoopCyan
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = WhoopBg) {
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
    var showPlusSheet by remember { mutableStateOf(false) }
    var showWorkoutLauncher by remember { mutableStateOf(false) }
    var showSpotChecks by remember { mutableStateOf(false) }
    var showCustomizeWidgets by remember { mutableStateOf(false) }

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

    val activeDay = state.analytics.history.firstOrNull { it.date == state.selectedDate }
        ?: state.analytics.today

    Scaffold(
        containerColor = WhoopBg,
        topBar = {
            Column {
                WhoopTopHeader(
                    state = state,
                    onTapStatusPill = { selectedTab = 3 }
                )
                if (state.activeWorkout.isActive && state.activeWorkout.isMinimized) {
                    MinimizedWorkoutBanner(
                        workout = state.activeWorkout,
                        onExpand = { probeManager.minimizeWorkout(false) }
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = WhoopSurface,
                contentColor = Color.White
            ) {
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = WhoopGreen,
                    selectedTextColor = WhoopGreen,
                    unselectedIconColor = WhoopTextMuted,
                    unselectedTextColor = WhoopTextMuted,
                    indicatorColor = Color(0xFF161E2B)
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Home") },
                    label = { Text("Home", fontSize = 10.sp) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Bedtime, contentDescription = "Sleep") },
                    label = { Text("Sleep", fontSize = 10.sp) },
                    colors = navColors
                )
                // Signature Whoop center '+' Action Button
                Box(
                    modifier = Modifier.padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FloatingActionButton(
                        onClick = { showPlusSheet = true },
                        shape = CircleShape,
                        containerColor = WhoopGreen,
                        contentColor = Color.Black,
                        elevation = FloatingActionButtonDefaults.elevation(0.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Quick Actions")
                    }
                }
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Analytics, contentDescription = "Health") },
                    label = { Text("Health", fontSize = 10.sp) },
                    colors = navColors
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Bluetooth, contentDescription = "Band") },
                    label = { Text("Band", fontSize = 10.sp) },
                    colors = navColors
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> OverviewTab(
                    state = state,
                    day = activeDay,
                    onPullRefresh = { probeManager.pullToRefresh() },
                    onSelectDate = { probeManager.selectDate(it) },
                    onToggleLiveHr = { probeManager.toggleLiveHeartRate() },
                    onSaveJournal = { probeManager.saveJournal(it) },
                    onAddCustomTag = { probeManager.addCustomJournalTag(it) },
                    onSaveNutrition = { probeManager.saveNutrition(it) },
                    onDeleteWorkout = { probeManager.deleteWorkout(it) },
                    onOpenCustomizeWidgets = { showCustomizeWidgets = true },
                    onOpenQuickWorkout = { showWorkoutLauncher = true },
                    onNavigateTab = { selectedTab = it }
                )
                1 -> SleepTab(
                    state = state,
                    day = activeDay,
                    planner = state.analytics.sleepPlanner,
                    onPullRefresh = { probeManager.pullToRefresh() },
                    onDeleteSleepSession = { probeManager.deleteSleepSession(it) },
                    onAddAlarm = { h, m -> probeManager.addBandAlarm(h, m) },
                    onToggleAlarm = { probeManager.toggleBandAlarm(it) },
                    onDeleteAlarm = { probeManager.deleteBandAlarm(it) }
                )
                2 -> TrendsTab(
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

    if (showPlusSheet) {
        QuickPlusBottomSheet(
            isConnected = state.connectionState == ConnectionState.CONNECTED,
            onDismiss = { showPlusSheet = false },
            onStartWorkoutPicker = { showWorkoutLauncher = true },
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
            containerColor = WhoopCard,
            title = { Text("Previous Crash Log", color = WhoopRed, fontWeight = FontWeight.Bold) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = WhoopCyan, contentColor = Color.Black)
                ) {
                    Text("Copy & Dismiss", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    LoopBandApp.clearLastCrash(context)
                    pendingCrashTrace = null
                }) {
                    Text("Dismiss", color = WhoopTextMuted)
                }
            }
        )
    }
}

@Composable
private fun WhoopTopHeader(
    state: ProbeUiState,
    onTapStatusPill: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "FIT TRACKER",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )
            Text(
                text = "by Zawad • ${if (state.isSyncing) state.syncStatus else "Last sync: ${state.lastSyncedLabel}"}",
                color = WhoopTextMuted,
                fontSize = 10.sp
            )
        }

        val dotColor = when (state.connectionState) {
            ConnectionState.CONNECTED -> WhoopGreen
            ConnectionState.CONNECTING, ConnectionState.VERIFYING -> WhoopYellow
            ConnectionState.DISCONNECTED -> WhoopRed
        }
        val pillLabel = when (state.connectionState) {
            ConnectionState.CONNECTED -> state.batteryPercent?.let { "E500 $it%" } ?: "E500 ON"
            ConnectionState.CONNECTING -> "CONNECTING"
            ConnectionState.VERIFYING -> "VERIFYING"
            ConnectionState.DISCONNECTED -> "OFFLINE"
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(WhoopCard)
                .border(1.dp, WhoopBorder, RoundedCornerShape(20.dp))
                .clickable { onTapStatusPill() }
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = pillLabel,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

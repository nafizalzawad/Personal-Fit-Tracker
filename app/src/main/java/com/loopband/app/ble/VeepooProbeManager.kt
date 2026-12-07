package com.loopband.app.ble

import android.content.Context
import com.inuker.bluetooth.library.Code
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.search.SearchResult
import com.inuker.bluetooth.library.search.response.SearchResponse
import com.loopband.app.analytics.AnalyticsSnapshot
import com.loopband.app.analytics.WhoopAnalyticsEngine
import com.loopband.app.cloud.BackgroundSyncConfig
import com.loopband.app.cloud.CloudDataset
import com.loopband.app.cloud.CloudSummary
import com.loopband.app.cloud.DailyJournalDto
import com.loopband.app.cloud.HealthSampleDto
import com.loopband.app.cloud.HomeWidgetPrefs
import com.loopband.app.cloud.HrvSampleDto
import com.loopband.app.cloud.NutritionLogDto
import com.loopband.app.cloud.SleepSessionDto
import com.loopband.app.cloud.Spo2SampleDto
import com.loopband.app.cloud.Spo2WindowSettings
import com.loopband.app.cloud.StrengthExerciseEntry
import com.loopband.app.cloud.SupabaseClient
import com.loopband.app.cloud.SupabaseConfig
import com.loopband.app.cloud.TemperatureSampleDto
import com.loopband.app.cloud.UserProfileSettings
import com.loopband.app.cloud.WorkoutDto
import com.veepoo.protocol.VPOperateManager
import com.veepoo.protocol.listener.base.IABleConnectStatusListener
import com.veepoo.protocol.listener.base.IBleWriteResponse
import com.veepoo.protocol.listener.data.AbsBloodGlucoseChangeListener
import com.veepoo.protocol.listener.data.IAlarm2DataListListener
import com.veepoo.protocol.listener.data.IAllHealthDataListener
import com.veepoo.protocol.listener.data.IAllSetDataListener
import com.veepoo.protocol.listener.data.IBPDetectDataListener
import com.veepoo.protocol.listener.data.IBatteryDataListener
import com.veepoo.protocol.listener.data.ICustomSettingDataListener
import com.veepoo.protocol.listener.data.IDeviceFuctionDataListener
import com.veepoo.protocol.listener.data.IFatigueDataListener
import com.veepoo.protocol.listener.data.IFindDevicelistener
import com.veepoo.protocol.listener.data.IHRVOriginDataListener
import com.veepoo.protocol.listener.data.IHeartDataListener
import com.veepoo.protocol.listener.data.IHrvDetectListener
import com.veepoo.protocol.listener.data.ILightDataCallBack
import com.veepoo.protocol.listener.data.IPersonInfoDataListener
import com.veepoo.protocol.listener.data.IPwdDataListener
import com.veepoo.protocol.listener.data.ISocialMsgDataListener
import com.veepoo.protocol.listener.data.ISpo2hDataListener
import com.veepoo.protocol.listener.data.ISpo2hOriginDataListener
import com.veepoo.protocol.listener.data.ITemptureDataListener
import com.veepoo.protocol.listener.data.ITemptureDetectDataListener
import com.veepoo.protocol.model.datas.AlarmData2
import com.veepoo.protocol.model.datas.AllSetData
import com.veepoo.protocol.model.datas.BatteryData
import com.veepoo.protocol.model.datas.BpData
import com.veepoo.protocol.model.datas.DeviceFunctionPackage1
import com.veepoo.protocol.model.datas.DeviceFunctionPackage2
import com.veepoo.protocol.model.datas.DeviceFunctionPackage3
import com.veepoo.protocol.model.datas.DeviceFunctionPackage4
import com.veepoo.protocol.model.datas.DeviceFunctionPackage5
import com.veepoo.protocol.model.datas.FatigueData
import com.veepoo.protocol.model.datas.FunctionDeviceSupportData
import com.veepoo.protocol.model.datas.FunctionSocailMsgData
import com.veepoo.protocol.model.datas.HRVOriginData
import com.veepoo.protocol.model.datas.HeartData
import com.veepoo.protocol.model.datas.OriginData
import com.veepoo.protocol.model.datas.OriginHalfHourData
import com.veepoo.protocol.model.datas.PersonInfoData
import com.veepoo.protocol.model.datas.PwdData
import com.veepoo.protocol.model.datas.SleepData
import com.veepoo.protocol.model.datas.SleepPrecisionData
import com.veepoo.protocol.model.datas.Spo2hData
import com.veepoo.protocol.model.datas.Spo2hOriginData
import com.veepoo.protocol.model.datas.TemptureData
import com.veepoo.protocol.model.datas.TemptureDetectData
import com.veepoo.protocol.model.datas.TimeData
import com.veepoo.protocol.model.enums.EAllSetType
import com.veepoo.protocol.model.enums.EBPDetectModel
import com.veepoo.protocol.model.enums.EBloodGlucoseRiskLevel
import com.veepoo.protocol.model.enums.EBloodGlucoseStatus
import com.veepoo.protocol.model.enums.EFunctionStatus
import com.veepoo.protocol.model.enums.EOprateStauts
import com.veepoo.protocol.model.enums.ESex
import com.veepoo.protocol.model.enums.HrvDetectState
import com.veepoo.protocol.model.settings.Alarm2Setting
import com.veepoo.protocol.model.settings.AllSetSetting
import com.veepoo.protocol.model.settings.CustomSetting
import com.veepoo.protocol.model.settings.CustomSettingData
import com.veepoo.protocol.model.settings.ReadOriginSetting
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class ScannedBand(
    val name: String,
    val mac: String,
    val rssi: Int
)

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    VERIFYING,
    CONNECTED
}

data class SensorSwitchUi(
    val key: String,
    val label: String,
    val statusText: String,
    val isSupported: Boolean,
    val isEnabled: Boolean
)

enum class SpotCheckType(val title: String) {
    HEART_RATE("Live Heart Rate"),
    HRV("HRV Spot Check"),
    SPO2("Blood Oxygen (SpO2)"),
    TEMP("Skin Temperature"),
    BP("Blood Pressure"),
    STRESS("Fatigue / Stress"),
    GLUCOSE("Blood Glucose Trend")
}

data class SpotCheckState(
    val activeType: SpotCheckType? = null,
    val statusText: String = "Select a vital below to measure live on your E500",
    val progress: Int = 0,
    val heartRate: Int? = null,
    val hrv: Int? = null,
    val spo2: Int? = null,
    val tempC: Float? = null,
    val bpHigh: Int? = null,
    val bpLow: Int? = null,
    val fatigueLevel: Int? = null,
    val bloodGlucose: Float? = null
)

data class BandAlarmUi(
    val alarmId: Int,
    val hour: Int,
    val minute: Int,
    val repeatStatus: String,
    val isOpen: Boolean,
    val scene: Int
) {
    fun formattedTime(): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
    }
}

data class ActiveWorkoutState(
    val isActive: Boolean = false,
    val isMinimized: Boolean = false,
    val activityType: String = "Strength Training",
    val startedAtMillis: Long = 0L,
    val startedAtIso: String = "",
    val elapsedSec: Int = 0,
    val currentHr: Int? = null,
    val hrSamples: List<Int> = emptyList(),
    val exercises: List<StrengthExerciseEntry> = emptyList()
) {
    val avgHr: Int get() = if (hrSamples.isNotEmpty()) hrSamples.average().roundToInt() else 0
    val maxHr: Int get() = hrSamples.maxOrNull() ?: 0
}

data class ProbeUiState(
    val isInitialBootLoading: Boolean = true,
    val isScanning: Boolean = false,
    val scannedDevices: List<ScannedBand> = emptyList(),
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val connectedName: String = "",
    val connectedMac: String = "",
    val deviceNumber: String = "-",
    val firmwareVersion: String = "-",
    val batteryPercent: Int? = null,
    val isCharging: Boolean = false,
    val batteryPowerModel: Int = 0,
    val watchDataDay: Int = 3,
    val capabilitiesSummary: List<Pair<String, String>> = emptyList(),
    val sensorSwitches: List<SensorSwitchUi> = emptyList(),
    val alarms: List<BandAlarmUi> = emptyList(),
    val spotCheck: SpotCheckState = SpotCheckState(),
    val activeWorkout: ActiveWorkoutState = ActiveWorkoutState(),
    val isSyncing: Boolean = false,
    val isPullRefreshing: Boolean = false,
    val isLoadingCloud: Boolean = false,
    val syncStatus: String = "Idle",
    val lastSyncedLabel: String = "Never",
    val isLiveHrActive: Boolean = false,
    val liveHrBpm: Int? = null,
    val cloudConfig: SupabaseConfig = SupabaseConfig("", ""),
    val profile: UserProfileSettings = UserProfileSettings(),
    val spo2Window: Spo2WindowSettings = Spo2WindowSettings(),
    val bgConfig: BackgroundSyncConfig = BackgroundSyncConfig(),
    val widgetPrefs: HomeWidgetPrefs = HomeWidgetPrefs(),
    val customTagDefs: List<String> = emptyList(),
    val cloudTestStatus: String = "Configured",
    val cloudSummary: CloudSummary = CloudSummary(),
    val analytics: AnalyticsSnapshot = WhoopAnalyticsEngine.compute(CloudDataset(), UserProfileSettings()),
    val selectedDate: String = "",
    val logs: List<String> = emptyList()
)

class VeepooProbeManager(
    private val appContext: Context,
    private val supabase: SupabaseClient
) {
    private val vp: VPOperateManager = VPOperateManager.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val bleMutex = Mutex()

    private var latestCustomSettingData: CustomSettingData? = null
    private var latestSpo2AutoOpen: Boolean? = null
    private var lastDataset: CloudDataset = CloudDataset()
    private var workoutTickerJob: Job? = null
    private var batteryPollJob: Job? = null
    private var lastTempSpotSaveMs: Long = 0L

    private val _state = MutableStateFlow(
        ProbeUiState(
            cloudConfig = supabase.loadConfig(),
            profile = supabase.loadProfile(),
            spo2Window = supabase.loadSpo2Window(),
            bgConfig = supabase.loadBackgroundSyncConfig(),
            widgetPrefs = supabase.loadHomeWidgetPrefs(),
            customTagDefs = supabase.loadCustomTagDefs()
        )
    )
    val state: StateFlow<ProbeUiState> = _state.asStateFlow()

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val isoFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val defaultWriteResponse = IBleWriteResponse { code ->
        if (code != Code.REQUEST_SUCCESS) {
            log("BLE write code=$code")
        }
    }

    init {
        bootstrapOnStart()
    }

    private fun bootstrapOnStart() {
        scope.launch {
            val minSplashWait = launch { delay(950L) }
            runCatching {
                if (supabase.loadConfig().isConfigured) {
                    loadCloudAnalyticsSuspend()
                }
            }.onFailure { err ->
                log("Startup cloud check skipped: ${err.message}")
            }
            minSplashWait.join()
            _state.update { it.copy(isInitialBootLoading = false) }
            BandBackgroundService.startIfEnabled(appContext)
        }
    }

    private fun log(msg: String) {
        val ts = timeFmt.format(Date())
        _state.update { current ->
            val updated = (listOf("[$ts] $msg") + current.logs).take(300)
            current.copy(logs = updated)
        }
    }

    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
    }

    fun selectDate(date: String) {
        _state.update { it.copy(selectedDate = date) }
    }

    fun pullToRefresh() {
        scope.launch {
            _state.update { it.copy(isPullRefreshing = true) }
            if (_state.value.connectionState == ConnectionState.CONNECTED && !_state.value.isSyncing) {
                syncAllToCloudSuspend(quiet = false)
            } else {
                if (_state.value.connectionState == ConnectionState.DISCONNECTED) {
                    reconnectLastDeviceIfPossible()
                }
                loadCloudAnalyticsSuspend()
            }
            _state.update { it.copy(isPullRefreshing = false) }
        }
    }

    fun saveCloudConfig(url: String, anonKey: String) {
        supabase.saveConfig(url, anonKey)
        val cfg = supabase.loadConfig()
        _state.update { it.copy(cloudConfig = cfg) }
        log("Saved Supabase config")
        testCloudConnection()
    }

    fun saveProfile(age: Int, sleepGoalMin: Int, weightKg: Double) {
        supabase.saveProfile(age, sleepGoalMin, weightKg)
        val profile = supabase.loadProfile()
        val snap = WhoopAnalyticsEngine.compute(lastDataset, profile)
        _state.update { it.copy(profile = profile, analytics = snap) }
        log("Saved profile: age=${profile.age} (Max HR=${profile.maxHr}), sleep=${profile.sleepGoalMinutes}m, wt=${profile.weightKg}kg")
    }

    fun saveBackgroundSyncConfig(enabled: Boolean, intervalMin: Int) {
        supabase.saveBackgroundSyncConfig(enabled, intervalMin)
        val cfg = supabase.loadBackgroundSyncConfig()
        _state.update { it.copy(bgConfig = cfg) }
        if (enabled) {
            BandBackgroundService.startIfEnabled(appContext)
            log("Background service ON (every ${cfg.intervalMinutes}m)")
        } else {
            BandBackgroundService.stop(appContext)
            log("Background service paused")
        }
    }

    fun saveHomeWidgetPrefs(prefs: HomeWidgetPrefs) {
        supabase.saveHomeWidgetPrefs(prefs)
        _state.update { it.copy(widgetPrefs = prefs) }
    }

    fun addCustomJournalTag(tagName: String) {
        val clean = tagName.trim()
        if (clean.isBlank()) return
        val updated = (_state.value.customTagDefs + clean).distinct()
        supabase.saveCustomTagDefs(updated)
        _state.update { it.copy(customTagDefs = updated) }
    }

    fun testCloudConnection() {
        scope.launch {
            _state.update { it.copy(cloudTestStatus = "Testing...") }
            supabase.testConnection().onSuccess { msg ->
                _state.update { it.copy(cloudTestStatus = msg) }
                log(msg)
                loadCloudAnalyticsSuspend()
            }.onFailure { err ->
                val msg = "Cloud error: ${err.message}"
                _state.update { it.copy(cloudTestStatus = msg) }
                log(msg)
            }
        }
    }

    fun loadCloudAnalytics() {
        scope.launch { loadCloudAnalyticsSuspend() }
    }

    private suspend fun loadCloudAnalyticsSuspend() {
        _state.update { it.copy(isLoadingCloud = true) }
        val preferredMac = _state.value.connectedMac
        val datasetRes = supabase.fetchCloudDataset(preferredMac)
        datasetRes.onSuccess { ds ->
            val snapRes = runCatching { WhoopAnalyticsEngine.compute(ds, _state.value.profile) }
            snapRes.onSuccess { snap ->
                lastDataset = ds
                val summary = supabase.fetchCloudSummary().getOrElse { _state.value.cloudSummary }
                _state.update { current ->
                    val chosenDate = if (current.selectedDate.isNotBlank() && snap.history.any { it.date == current.selectedDate }) {
                        current.selectedDate
                    } else {
                        snap.today.date
                    }
                    current.copy(
                        isLoadingCloud = false,
                        cloudTestStatus = "Synced",
                        cloudSummary = summary,
                        analytics = snap,
                        selectedDate = chosenDate
                    )
                }
                if (ds.activeMac.isNotBlank() && !ds.missingNewTables) {
                    supabase.upsertDailyScores(WhoopAnalyticsEngine.toDailyScoreDtos(ds.activeMac, snap.history))
                }
            }.onFailure { err ->
                log("Analytics compute error: ${err.message}")
                _state.update { it.copy(isLoadingCloud = false) }
            }
        }.onFailure { err ->
            log("Cloud fetch error: ${err.message}")
            _state.update { it.copy(isLoadingCloud = false, cloudTestStatus = "Offline / Error") }
        }
    }

    private fun resolveActiveMac(): String {
        return _state.value.connectedMac
            .ifBlank { lastDataset.activeMac }
            .ifBlank { supabase.getLastMac() }
    }

    fun saveJournal(journal: DailyJournalDto) {
        scope.launch {
            val mac = resolveActiveMac()
            if (mac.isBlank()) {
                log("Connect E500 once before saving journal entries.")
                return@launch
            }
            val payload = journal.copy(deviceMac = mac)
            // Optimistic UI update + immediate cloud auto-save
            val updatedJournals = lastDataset.journals.filterNot { it.date == payload.date } + payload
            lastDataset = lastDataset.copy(journals = updatedJournals)
            val snap = WhoopAnalyticsEngine.compute(lastDataset, _state.value.profile)
            _state.update { it.copy(analytics = snap) }

            supabase.upsertDailyJournal(payload).onSuccess {
                log("Auto-saved journal (${payload.date})")
            }.onFailure { err ->
                log("Journal auto-save err: ${err.message}")
            }
        }
    }

    fun saveNutrition(nutrition: NutritionLogDto) {
        scope.launch {
            val mac = resolveActiveMac()
            if (mac.isBlank()) return@launch
            val payload = nutrition.copy(deviceMac = mac)
            val updated = lastDataset.nutritionLogs.filterNot { it.date == payload.date } + payload
            lastDataset = lastDataset.copy(nutritionLogs = updated)
            val snap = WhoopAnalyticsEngine.compute(lastDataset, _state.value.profile)
            _state.update { it.copy(analytics = snap) }

            supabase.upsertNutrition(payload).onSuccess {
                log("Auto-saved nutrition (${payload.date})")
            }.onFailure { err ->
                log("Nutrition auto-save err: ${err.message}")
            }
        }
    }

    fun deleteSleepSession(session: SleepSessionDto) {
        scope.launch {
            val updated = lastDataset.sleepSessions.filterNot {
                it.deviceMac == session.deviceMac && it.date == session.date && it.sleepDown == session.sleepDown
            }
            lastDataset = lastDataset.copy(sleepSessions = updated)
            val snap = WhoopAnalyticsEngine.compute(lastDataset, _state.value.profile)
            _state.update { it.copy(analytics = snap) }
            supabase.deleteSleepSession(session.deviceMac, session.date, session.sleepDown)
                .onSuccess { log("Deleted sleep session (${session.sleepDown})") }
                .onFailure { log("Delete sleep err: ${it.message}") }
        }
    }

    fun deleteWorkout(workout: WorkoutDto) {
        scope.launch {
            val updated = lastDataset.workouts.filterNot {
                it.deviceMac == workout.deviceMac && it.startedAt == workout.startedAt
            }
            lastDataset = lastDataset.copy(workouts = updated)
            val snap = WhoopAnalyticsEngine.compute(lastDataset, _state.value.profile)
            _state.update { it.copy(analytics = snap) }
            supabase.deleteWorkout(workout.deviceMac, workout.startedAt)
                .onSuccess { log("Deleted workout (${workout.activityType})") }
                .onFailure { log("Delete workout err: ${it.message}") }
        }
    }

    // ---- Non-Locking Live Workout & Strength Trainer ----

    fun startWorkout(activityType: String) {
        if (_state.value.activeWorkout.isActive) return
        val nowMillis = System.currentTimeMillis()
        val nowIso = isoFmt.format(Date(nowMillis))
        _state.update {
            it.copy(
                activeWorkout = ActiveWorkoutState(
                    isActive = true,
                    isMinimized = false,
                    activityType = activityType,
                    startedAtMillis = nowMillis,
                    startedAtIso = nowIso,
                    elapsedSec = 0
                )
            )
        }
        if (_state.value.connectionState == ConnectionState.CONNECTED) {
            startWorkoutLiveHr()
        }
        workoutTickerJob?.cancel()
        workoutTickerJob = scope.launch {
            while (isActive && _state.value.activeWorkout.isActive) {
                delay(1000L)
                _state.update { st ->
                    val w = st.activeWorkout
                    if (!w.isActive) st else st.copy(activeWorkout = w.copy(elapsedSec = w.elapsedSec + 1))
                }
            }
        }
    }

    private fun startWorkoutLiveHr() {
        vp.startDetectHeart(defaultWriteResponse, object : IHeartDataListener {
            override fun onDataChange(heartData: HeartData) {
                val bpm = heartData.data
                if (bpm in 35..220) {
                    _state.update { st ->
                        val w = st.activeWorkout
                        if (!w.isActive) st else st.copy(
                            activeWorkout = w.copy(
                                currentHr = bpm,
                                hrSamples = (w.hrSamples + bpm).takeLast(600)
                            )
                        )
                    }
                }
            }
        })
    }

    fun minimizeWorkout(minimized: Boolean) {
        _state.update { st ->
            st.copy(activeWorkout = st.activeWorkout.copy(isMinimized = minimized))
        }
    }

    fun addWorkoutExercise(entry: StrengthExerciseEntry) {
        _state.update { st ->
            val w = st.activeWorkout
            st.copy(activeWorkout = w.copy(exercises = w.exercises + entry))
        }
    }

    fun removeWorkoutExercise(index: Int) {
        _state.update { st ->
            val w = st.activeWorkout
            if (index !in w.exercises.indices) st else {
                st.copy(activeWorkout = w.copy(exercises = w.exercises.toMutableList().apply { removeAt(index) }))
            }
        }
    }

    fun discardWorkout() {
        workoutTickerJob?.cancel()
        if (_state.value.connectionState == ConnectionState.CONNECTED) {
            vp.stopDetectHeart(defaultWriteResponse)
        }
        _state.update { it.copy(activeWorkout = ActiveWorkoutState()) }
    }

    fun logPastActivity(
        activityType: String,
        durationMin: Int,
        avgHr: Int,
        notes: String = ""
    ) {
        scope.launch {
            val mac = resolveActiveMac()
            if (mac.isBlank()) {
                log("Connect E500 at least once before logging activities.")
                return@launch
            }
            val nowMillis = System.currentTimeMillis()
            val startedMillis = nowMillis - (durationMin.coerceAtLeast(1) * 60_000L)
            val startedIso = isoFmt.format(Date(startedMillis))
            val endedIso = isoFmt.format(Date(nowMillis))
            val dateStr = _state.value.selectedDate.ifBlank { dateFmt.format(Date(nowMillis)) }
            val safeAvgHr = avgHr.coerceIn(50, 210)
            val strain = WhoopAnalyticsEngine.computeWorkoutStrain(safeAvgHr, durationMin.coerceAtLeast(1), _state.value.profile)
            val kcal = (durationMin.coerceAtLeast(1) * (safeAvgHr * 0.085)).roundToInt().toDouble()
            val dto = WorkoutDto(
                deviceMac = mac,
                date = dateStr,
                startedAt = startedIso,
                endedAt = endedIso,
                activityType = activityType,
                durationMin = durationMin.coerceAtLeast(1),
                avgHr = safeAvgHr,
                maxHr = (safeAvgHr + 18).coerceAtMost(215),
                strainAdded = strain,
                calories = kcal,
                notes = notes
            )
            lastDataset = lastDataset.copy(workouts = listOf(dto) + lastDataset.workouts)
            val snap = WhoopAnalyticsEngine.compute(lastDataset, _state.value.profile)
            _state.update { it.copy(analytics = snap) }
            supabase.upsertWorkout(dto).onSuccess {
                log("Auto-saved past activity: ${dto.activityType} (+${dto.strainAdded} Strain)")
            }.onFailure { err ->
                log("Past activity save err: ${err.message}")
            }
        }
    }

    fun finishAndAutoSaveWorkout(notes: String = "") {
        val w = _state.value.activeWorkout
        if (!w.isActive) return
        workoutTickerJob?.cancel()
        if (_state.value.connectionState == ConnectionState.CONNECTED) {
            vp.stopDetectHeart(defaultWriteResponse)
        }
        _state.update { it.copy(activeWorkout = ActiveWorkoutState()) }

        scope.launch {
            val mac = resolveActiveMac()
            if (mac.isBlank()) {
                log("Connect E500 at least once to save workouts to cloud.")
                return@launch
            }
            val durMin = (w.elapsedSec / 60).coerceAtLeast(1)
            val avgHr = w.avgHr.let { if (it > 0) it else 118 }
            val maxHr = w.maxHr.let { if (it > 0) it else avgHr + 14 }
            val strain = WhoopAnalyticsEngine.computeWorkoutStrain(avgHr, durMin, _state.value.profile)
            val kcal = ((durMin * (avgHr * 0.085))).roundToInt().toDouble()
            val endedIso = isoFmt.format(Date())
            val dto = WorkoutDto(
                deviceMac = mac,
                date = w.startedAtIso.take(10).ifBlank { dateFmt.format(Date()) },
                startedAt = w.startedAtIso,
                endedAt = endedIso,
                activityType = w.activityType,
                durationMin = durMin,
                avgHr = avgHr,
                maxHr = maxHr,
                strainAdded = strain,
                calories = kcal,
                exercises = w.exercises,
                notes = notes
            )
            lastDataset = lastDataset.copy(workouts = listOf(dto) + lastDataset.workouts)
            val snap = WhoopAnalyticsEngine.compute(lastDataset, _state.value.profile)
            _state.update { it.copy(analytics = snap) }

            supabase.upsertWorkout(dto).onSuccess {
                log("Auto-saved workout: ${dto.activityType} (+${dto.strainAdded} Strain)")
            }.onFailure { err ->
                log("Workout auto-save err: ${err.message}")
            }
        }
    }

    // ---- BLE Connection & Background Reconnect ----

    fun startScan() {
        log("Starting BLE scan (10s)...")
        _state.update { it.copy(isScanning = true, scannedDevices = emptyList()) }
        vp.startScanDevice(10, object : SearchResponse {
            override fun onSearchStarted() {}
            override fun onDeviceFounded(device: SearchResult) {
                val mac = device.address ?: return
                val rawName = device.name?.trim().orEmpty()
                val displayName = if (rawName.isEmpty() || rawName == "NULL") "Unknown BLE" else rawName
                val item = ScannedBand(name = displayName, mac = mac, rssi = device.rssi)
                _state.update { current ->
                    val filtered = current.scannedDevices.filterNot { it.mac == mac } + item
                    current.copy(
                        scannedDevices = filtered.sortedWith(
                            compareByDescending<ScannedBand> {
                                it.name.contains("E500", ignoreCase = true) ||
                                    it.name.contains("G Band", ignoreCase = true) ||
                                    it.name.contains("Mecorly", ignoreCase = true)
                            }.thenByDescending { it.rssi }
                        )
                    )
                }
            }

            override fun onSearchStopped() {
                _state.update { it.copy(isScanning = false) }
            }

            override fun onSearchCanceled() {
                _state.update { it.copy(isScanning = false) }
            }
        })
    }

    fun stopScan() {
        vp.stopScanDevice()
        _state.update { it.copy(isScanning = false) }
    }

    fun reconnectLastDeviceIfPossible() {
        if (!com.loopband.app.LoopBandApp.hasBleConnectPermission(appContext)) return
        if (!com.loopband.app.LoopBandApp.isBluetoothEnabled(appContext)) return
        val lastMac = supabase.getLastMac()
        val lastName = supabase.getLastName().ifBlank { "E500" }
        if (lastMac.isNotBlank() && _state.value.connectionState == ConnectionState.DISCONNECTED) {
            log("Passive reconnect to $lastName ($lastMac)...")
            runCatching { connect(lastMac, lastName) }.onFailure { err ->
                log("Reconnect skipped: ${err.message}")
            }
        }
    }

    fun connect(mac: String, name: String) {
        if (!com.loopband.app.LoopBandApp.hasBleConnectPermission(appContext)) {
            log("Bluetooth permission required before connecting.")
            return
        }
        stopScan()
        supabase.saveLastDevice(mac, name)
        log("Connecting to $name ($mac)...")
        _state.update {
            it.copy(
                connectionState = ConnectionState.CONNECTING,
                connectedName = name,
                connectedMac = mac
            )
        }

        vp.registerConnectStatusListener(mac, object : IABleConnectStatusListener() {
            override fun onConnectStatusChanged(macAddr: String?, status: Int) {
                when (status) {
                    Constants.STATUS_CONNECTED -> log("GATT status: CONNECTED")
                    Constants.STATUS_DISCONNECTED -> {
                        log("GATT status: DISCONNECTED")
                        batteryPollJob?.cancel()
                        _state.update {
                            it.copy(
                                connectionState = ConnectionState.DISCONNECTED,
                                isCharging = false,
                                isLiveHrActive = false,
                                isSyncing = false,
                                spotCheck = SpotCheckState()
                            )
                        }
                    }
                }
            }
        })

        vp.connectDevice(
            mac,
            name,
            { code, _, _ ->
                if (code != Code.REQUEST_SUCCESS) {
                    log("connectDevice failed code=$code")
                    _state.update { it.copy(connectionState = ConnectionState.DISCONNECTED) }
                }
            },
            { notifyState ->
                if (notifyState == Code.REQUEST_SUCCESS) {
                    _state.update { it.copy(connectionState = ConnectionState.VERIFYING) }
                    verifyPasswordAndProbe()
                } else {
                    log("Notify setup failed state=$notifyState")
                }
            }
        )
    }

    private fun verifyPasswordAndProbe() {
        vp.confirmDevicePwd(
            defaultWriteResponse,
            object : IPwdDataListener {
                override fun onPwdDataChange(pwdData: PwdData) {
                    log("Connected E500 #${pwdData.deviceNumber} FW ${pwdData.deviceVersion}")
                    _state.update {
                        it.copy(
                            connectionState = ConnectionState.CONNECTED,
                            deviceNumber = pwdData.deviceNumber.toString(),
                            firmwareVersion = "${pwdData.deviceVersion} (${pwdData.deviceTestVersion})"
                        )
                    }
                    syncDefaultPersonInfo()
                    readBattery()
                    startForegroundBatteryPoll()
                    readClassicSensorSettings()
                    readBandAlarms()
                    BandBackgroundService.startIfEnabled(appContext)
                }

                override fun onConnectionConfirmTimeout() {
                    log("ERROR: Password handshake timed out")
                    _state.update { it.copy(connectionState = ConnectionState.DISCONNECTED) }
                }
            },
            object : IDeviceFuctionDataListener {
                override fun onFunctionSupportDataChange(fs: FunctionDeviceSupportData) {
                    val caps = listOf(
                        "Heart Rate (Auto)" to "${fs.heartDetect}",
                        "HRV" to "${fs.hrvFunction}",
                        "SpO2 (Blood O2)" to "${fs.spo2H}",
                        "Temperature" to "${fs.temperatureFunction}",
                        "ECG" to "${fs.ecg}",
                        "Blood Pressure" to "${fs.bp}",
                        "Blood Glucose" to "${fs.bloodGlucose}",
                        "Precision Sleep" to "${fs.precisionSleep}",
                        "History Days" to "${fs.wathcDay}"
                    )
                    _state.update {
                        it.copy(
                            watchDataDay = fs.wathcDay.coerceAtLeast(1),
                            capabilitiesSummary = caps
                        )
                    }
                }

                override fun onDeviceFunctionPackage1Report(p1: DeviceFunctionPackage1) {}
                override fun onDeviceFunctionPackage2Report(p2: DeviceFunctionPackage2) {}
                override fun onDeviceFunctionPackage3Report(p3: DeviceFunctionPackage3) {}
                override fun onDeviceFunctionPackage4Report(p4: DeviceFunctionPackage4) {}
                override fun onDeviceFunctionPackage5Report(p5: DeviceFunctionPackage5) {}
            },
            object : ISocialMsgDataListener {
                override fun onSocialMsgSupportDataChange(social: FunctionSocailMsgData) {}
                override fun onSocialMsgSupportDataChange2(social: FunctionSocailMsgData) {}
            },
            "0000",
            true
        )
    }

    private fun syncDefaultPersonInfo() {
        val prof = _state.value.profile
        vp.syncPersonInfo(
            defaultWriteResponse,
            object : IPersonInfoDataListener {
                override fun OnPersoninfoDataChange(status: EOprateStauts) {}
            },
            PersonInfoData(ESex.MAN, 175, prof.weightKg.roundToInt(), prof.age, 8000)
        )
    }

    fun disconnect() {
        batteryPollJob?.cancel()
        BandBackgroundService.stop(appContext)
        vp.disconnectWatch(IBleWriteResponse { })
        _state.update {
            it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                isCharging = false,
                isLiveHrActive = false,
                isSyncing = false,
                spotCheck = SpotCheckState()
            )
        }
    }

    private fun startForegroundBatteryPoll() {
        batteryPollJob?.cancel()
        batteryPollJob = scope.launch {
            while (isActive && _state.value.connectionState == ConnectionState.CONNECTED) {
                delay(15_000L)
                if (_state.value.connectionState == ConnectionState.CONNECTED &&
                    !_state.value.isSyncing &&
                    _state.value.spotCheck.activeType == null
                ) {
                    readBattery(quiet = true)
                }
            }
        }
    }

    fun readBattery(quiet: Boolean = false) {
        vp.readBattery(defaultWriteResponse, object : IBatteryDataListener {
            override fun onDataChange(batteryData: BatteryData) {
                val pct = if (batteryData.isPercent) {
                    batteryData.batteryPercent
                } else {
                    (batteryData.batteryLevel * 25).coerceIn(0, 100)
                }
                val pm = batteryData.powerModel
                val charging = pm == 1 || pm == 3
                if (!quiet || charging != _state.value.isCharging) {
                    log("Battery: $pct% (powerModel=$pm, charging=$charging, level=${batteryData.batteryLevel})")
                }
                _state.update {
                    it.copy(
                        batteryPercent = pct,
                        isCharging = charging,
                        batteryPowerModel = pm
                    )
                }
            }
        })
    }

    private suspend fun readBatterySuspend() = withTimeoutOrNull(3_000L) {
        suspendCancellableCoroutine<Unit> { cont ->
            vp.readBattery(defaultWriteResponse, object : IBatteryDataListener {
                override fun onDataChange(batteryData: BatteryData) {
                    val pct = if (batteryData.isPercent) {
                        batteryData.batteryPercent
                    } else {
                        (batteryData.batteryLevel * 25).coerceIn(0, 100)
                    }
                    val pm = batteryData.powerModel
                    val charging = pm == 1 || pm == 3
                    if (charging != _state.value.isCharging) {
                        log("Battery: $pct% (powerModel=$pm, charging=$charging)")
                    }
                    _state.update {
                        it.copy(
                            batteryPercent = pct,
                            isCharging = charging,
                            batteryPowerModel = pm
                        )
                    }
                    if (cont.isActive) cont.resume(Unit)
                }
            })
        }
    }

    private fun saveLiveTemperatureToCloud(tempC: Double, baseTempC: Double) {
        scope.launch {
            val mac = resolveActiveMac()
            if (mac.isBlank()) return@launch
            val now = Date()
            val dto = TemperatureSampleDto(
                deviceMac = mac,
                recordedAt = isoFmt.format(now),
                date = dateFmt.format(now),
                temperatureC = tempC,
                baseTemperatureC = if (baseTempC in 25.0..43.0) baseTempC else tempC
            )
            lastDataset = lastDataset.copy(
                temperatureSamples = (listOf(dto) + lastDataset.temperatureSamples).distinctBy { it.recordedAt }
            )
            val snap = WhoopAnalyticsEngine.compute(lastDataset, _state.value.profile)
            _state.update { it.copy(analytics = snap) }
            supabase.upsertTemperatureSamples(listOf(dto)).onSuccess {
                log("Saved live skin temp ${String.format(Locale.US, "%.2f", tempC)}°C")
            }.onFailure { err ->
                log("Live temp save err: ${err.message}")
            }
        }
    }

    // ---- Classic 24/7 Sensors & Custom SpO2 Window ----

    fun readClassicSensorSettings() {
        scope.launch {
            bleMutex.withLock {
                val custom = readCustomSettingSuspend()
                if (custom != null) latestCustomSettingData = custom
                val spo2 = readSpo2AutoSuspend()
                if (spo2 != null) latestSpo2AutoOpen = spo2.isOpen == 1 || spo2.openState == 1
                publishSensorSwitches()
            }
        }
    }

    fun enableAllAutoMeasure() {
        if (_state.value.connectionState != ConnectionState.CONNECTED) {
            log("Connect to E500 first.")
            return
        }
        scope.launch {
            bleMutex.withLock {
                val current = latestCustomSettingData ?: readCustomSettingSuspend()
                if (current != null) {
                    val updated = buildCustomSettingFromData(current, enableAllHealth = true)
                    val applied = changeCustomSettingSuspend(updated)
                    if (applied != null) {
                        latestCustomSettingData = applied
                        log("Enabled all supported 24/7 CustomSetting sensors")
                    }
                }
                val win = _state.value.spo2Window
                val spo2Res = setSpo2AutoSuspend(win.startHour, win.startMinute, win.endHour, win.endMinute, true)
                if (spo2Res != null) {
                    latestSpo2AutoOpen = spo2Res.isOpen == 1 || spo2Res.openState == 1
                    log("Enabled Auto SpO2 (${win.formattedRange()})")
                }
                publishSensorSwitches()
            }
        }
    }

    fun applySpo2Window(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int, enable: Boolean = true) {
        val cleanStartH = startHour.coerceIn(0, 23)
        val cleanStartM = startMinute.coerceIn(0, 59)
        val cleanEndH = endHour.coerceIn(0, 23)
        val cleanEndM = endMinute.coerceIn(0, 59)
        supabase.saveSpo2Window(cleanStartH, cleanStartM, cleanEndH, cleanEndM)
        val updated = supabase.loadSpo2Window()
        _state.update { it.copy(spo2Window = updated) }
        log("Saved SpO2 window: ${updated.formattedRange()}")

        if (_state.value.connectionState != ConnectionState.CONNECTED) return
        scope.launch {
            bleMutex.withLock {
                val res = setSpo2AutoSuspend(cleanStartH, cleanStartM, cleanEndH, cleanEndM, enable)
                if (res != null) {
                    latestSpo2AutoOpen = res.isOpen == 1 || res.openState == 1
                    log("Applied SpO2 window to E500: ${updated.formattedRange()}")
                }
                publishSensorSwitches()
            }
        }
    }

    fun toggleSensorSwitch(key: String) {
        if (_state.value.connectionState != ConnectionState.CONNECTED) return
        scope.launch {
            bleMutex.withLock {
                if (key == "spo2_auto") {
                    val targetOpen = !(latestSpo2AutoOpen ?: false)
                    val win = _state.value.spo2Window
                    val res = setSpo2AutoSuspend(win.startHour, win.startMinute, win.endHour, win.endMinute, targetOpen)
                    if (res != null) latestSpo2AutoOpen = res.isOpen == 1 || res.openState == 1
                    publishSensorSwitches()
                    return@withLock
                }

                val current = latestCustomSettingData ?: readCustomSettingSuspend() ?: return@withLock
                val custom = buildCustomSettingFromData(current, enableAllHealth = false)
                when (key) {
                    "hr_auto" -> custom.setOpenAutoHeartDetect(!current.isOpenAutoHeartDetect)
                    "bp_auto" -> custom.setOpenAutoBpDetect(!current.isOpenAutoBpDetect)
                    "hrv_auto" -> if (current.autoHrv != EFunctionStatus.UNSUPPORT) custom.isOpenAutoHRV = toggleStatus(current.autoHrv)
                    "temp_auto" -> if (current.autoTemperatureDetect != EFunctionStatus.UNSUPPORT) custom.isOpenAutoTemperatureDetect = toggleStatus(current.autoTemperatureDetect)
                    "glucose_auto" -> if (current.bloodGlucoseDetection != EFunctionStatus.UNSUPPORT) custom.isOpenBloodGlucoseDetect = toggleStatus(current.bloodGlucoseDetection)
                    "stress_auto" -> if (current.stressDetect != EFunctionStatus.UNSUPPORT) custom.stressDetect = toggleStatus(current.stressDetect)
                }
                val applied = changeCustomSettingSuspend(custom)
                if (applied != null) latestCustomSettingData = applied
                publishSensorSwitches()
            }
        }
    }

    private fun toggleStatus(status: EFunctionStatus): EFunctionStatus =
        if (status == EFunctionStatus.SUPPORT_OPEN) EFunctionStatus.SUPPORT_CLOSE else EFunctionStatus.SUPPORT_OPEN

    private fun enableIfSupported(status: EFunctionStatus?): EFunctionStatus =
        if (status == null || status == EFunctionStatus.UNSUPPORT) EFunctionStatus.UNSUPPORT else EFunctionStatus.SUPPORT_OPEN

    private fun buildCustomSettingFromData(d: CustomSettingData, enableAllHealth: Boolean): CustomSetting {
        val openHr = if (enableAllHealth) true else d.isOpenAutoHeartDetect
        val openBp = if (enableAllHealth) true else d.isOpenAutoBpDetect
        val openHrv = if (enableAllHealth) enableIfSupported(d.autoHrv) else d.autoHrv

        val setting = CustomSetting(
            d.isHaveMetricSystem,
            d.isMetricSystemValue,
            d.isIs24Hour,
            openHr,
            openBp,
            d.sportOverRemain,
            d.voiceBpHeart,
            d.findPhoneUi,
            d.secondsWatch,
            if (enableAllHealth) enableIfSupported(d.lowSpo2hRemain) else d.lowSpo2hRemain,
            d.skin,
            d.autoIncall,
            openHrv,
            d.disconnectRemind,
            d.sos
        )
        setting.isOpenPPG = if (enableAllHealth) enableIfSupported(d.ppg) else d.ppg
        setting.isOpenMusicControl = d.musicControl
        setting.isOpenLongClickLockScreen = d.longClickLockScreen
        setting.isOpenMessageScreenLight = d.messageScreenLight
        setting.isOpenAutoTemperatureDetect = if (enableAllHealth) enableIfSupported(d.autoTemperatureDetect) else d.autoTemperatureDetect
        setting.temperatureUnit = d.temperatureUnit
        setting.ecgAlwaysOpen = if (enableAllHealth) enableIfSupported(d.ecgAlwaysOpen) else d.ecgAlwaysOpen
        setting.isOpenBloodGlucoseDetect = if (enableAllHealth) enableIfSupported(d.bloodGlucoseDetection) else d.bloodGlucoseDetection
        setting.metDetect = if (enableAllHealth) enableIfSupported(d.metDetect) else d.metDetect
        setting.stressDetect = if (enableAllHealth) enableIfSupported(d.stressDetect) else d.stressDetect
        setting.bloodGlucoseUnit = d.bloodGlucoseUnit
        return setting
    }

    private fun publishSensorSwitches() {
        val c = latestCustomSettingData
        val switches = mutableListOf<SensorSwitchUi>()
        if (c != null) {
            switches += SensorSwitchUi("hr_auto", "5-Min Auto Heart Rate", "${c.autoHeartDetect}", c.autoHeartDetect != EFunctionStatus.UNSUPPORT, c.isOpenAutoHeartDetect || c.autoHeartDetect == EFunctionStatus.SUPPORT_OPEN)
            switches += SensorSwitchUi("hrv_auto", "24/7 Auto HRV", "${c.autoHrv}", c.autoHrv != EFunctionStatus.UNSUPPORT, c.autoHrv == EFunctionStatus.SUPPORT_OPEN)
            switches += SensorSwitchUi("temp_auto", "Auto Skin Temperature", "${c.autoTemperatureDetect}", c.autoTemperatureDetect != EFunctionStatus.UNSUPPORT, c.autoTemperatureDetect == EFunctionStatus.SUPPORT_OPEN)
            switches += SensorSwitchUi("bp_auto", "5-Min Auto BP", "${c.autoBpDetect}", c.autoBpDetect != EFunctionStatus.UNSUPPORT, c.isOpenAutoBpDetect || c.autoBpDetect == EFunctionStatus.SUPPORT_OPEN)
            if (c.bloodGlucoseDetection != EFunctionStatus.UNSUPPORT) {
                switches += SensorSwitchUi("glucose_auto", "Auto Blood Glucose Trend", "${c.bloodGlucoseDetection}", true, c.bloodGlucoseDetection == EFunctionStatus.SUPPORT_OPEN)
            }
            if (c.stressDetect != EFunctionStatus.UNSUPPORT) {
                switches += SensorSwitchUi("stress_auto", "Auto Stress Tracking", "${c.stressDetect}", true, c.stressDetect == EFunctionStatus.SUPPORT_OPEN)
            }
        }
        latestSpo2AutoOpen?.let { isOpen ->
            val win = _state.value.spo2Window.formattedRange()
            switches += SensorSwitchUi("spo2_auto", "Auto SpO2 ($win)", if (isOpen) "OPEN • $win" else "CLOSED • $win", true, isOpen)
        }
        _state.update { it.copy(sensorSwitches = switches) }
    }

    // ---- On-Demand Daytime Spot Checks & Haptic Vibrate ----

    fun vibrateBand() {
        if (_state.value.connectionState != ConnectionState.CONNECTED) return
        vp.startFindDeviceByPhone(defaultWriteResponse, object : IFindDevicelistener {
            override fun unSupportFindDeviceByPhone() { log("Vibrate unsupported") }
            override fun findedDevice() { log("Band acknowledged haptic ping") }
            override fun unFindDevice() {}
            override fun findingDevice() { log("Buzzing E500...") }
        })
    }

    fun startSpotCheck(type: SpotCheckType) {
        if (_state.value.connectionState != ConnectionState.CONNECTED) {
            log("Connect E500 to run ${type.title}")
            return
        }
        stopSpotCheck()
        _state.update {
            it.copy(
                spotCheck = it.spotCheck.copy(
                    activeType = type,
                    statusText = "Measuring ${type.title}... Keep wrist still",
                    progress = 5
                )
            )
        }
        when (type) {
            SpotCheckType.HEART_RATE -> {
                vp.startDetectHeart(defaultWriteResponse, object : IHeartDataListener {
                    override fun onDataChange(heartData: HeartData) {
                        val bpm = heartData.data
                        _state.update { st ->
                            st.copy(
                                isLiveHrActive = true,
                                liveHrBpm = bpm,
                                spotCheck = st.spotCheck.copy(
                                    heartRate = if (bpm > 0) bpm else st.spotCheck.heartRate,
                                    statusText = if (bpm > 0) "$bpm bpm (${heartData.heartStatus})" else "Acquiring PPG pulse..."
                                )
                            )
                        }
                    }
                })
            }
            SpotCheckType.HRV -> {
                vp.startDetectHrv(defaultWriteResponse, object : IHrvDetectListener {
                    override fun onHrvDetect(hrv: Int) {
                        _state.update { st ->
                            st.copy(spotCheck = st.spotCheck.copy(hrv = hrv, statusText = "HRV: $hrv ms", progress = 100))
                        }
                    }
                    override fun onDetectFailed(detectState: HrvDetectState) {
                        _state.update { st -> st.copy(spotCheck = st.spotCheck.copy(activeType = null, statusText = "HRV check failed: $detectState")) }
                    }
                    override fun onDetectStop() {
                        _state.update { st -> st.copy(spotCheck = st.spotCheck.copy(activeType = null)) }
                    }
                })
            }
            SpotCheckType.SPO2 -> {
                vp.startDetectSPO2H(defaultWriteResponse, object : ISpo2hDataListener {
                    override fun onSpO2HADataChange(spo2: Spo2hData) {
                        _state.update { st ->
                            st.copy(
                                spotCheck = st.spotCheck.copy(
                                    spo2 = if (spo2.value > 0) spo2.value else st.spotCheck.spo2,
                                    heartRate = if (spo2.rateValue > 0) spo2.rateValue else st.spotCheck.heartRate,
                                    progress = spo2.checkingProgress,
                                    statusText = if (spo2.value > 0) "SpO2 ${spo2.value}% • HR ${spo2.rateValue} (${spo2.checkingProgress}%)" else "Measuring SpO2 (${spo2.checkingProgress}%)..."
                                )
                            )
                        }
                    }
                }, object : ILightDataCallBack {
                    override fun onGreenLightDataChange(data: IntArray?) {}
                })
            }
            SpotCheckType.TEMP -> {
                vp.startDetectTempture(defaultWriteResponse, object : ITemptureDetectDataListener {
                    override fun onDataChange(t: TemptureDetectData) {
                        val validTemp = t.tempture in 25f..43f
                        _state.update { st ->
                            st.copy(
                                spotCheck = st.spotCheck.copy(
                                    tempC = if (validTemp) t.tempture else st.spotCheck.tempC,
                                    progress = t.progress,
                                    statusText = "Temp ${t.tempture}°C (${t.progress}%)"
                                )
                            )
                        }
                        val now = System.currentTimeMillis()
                        if (validTemp && t.progress >= 80 && now - lastTempSpotSaveMs > 10_000L) {
                            lastTempSpotSaveMs = now
                            saveLiveTemperatureToCloud(t.tempture.toDouble(), t.temptureBase.toDouble())
                        }
                    }
                })
            }
            SpotCheckType.BP -> {
                vp.startDetectBP(defaultWriteResponse, object : IBPDetectDataListener {
                    override fun onDataChange(bp: BpData) {
                        _state.update { st ->
                            st.copy(
                                spotCheck = st.spotCheck.copy(
                                    bpHigh = if (bp.highPressure > 0) bp.highPressure else st.spotCheck.bpHigh,
                                    bpLow = if (bp.lowPressure > 0) bp.lowPressure else st.spotCheck.bpLow,
                                    progress = bp.progress,
                                    statusText = if (bp.highPressure > 0) "BP ${bp.highPressure}/${bp.lowPressure} mmHg (${bp.progress}%)" else "Measuring BP (${bp.progress}%)..."
                                )
                            )
                        }
                    }
                }, EBPDetectModel.DETECT_MODEL_PUBLIC)
            }
            SpotCheckType.STRESS -> {
                vp.startDetectFatigue(defaultWriteResponse, object : IFatigueDataListener {
                    override fun onFatigueDataListener(f: FatigueData) {
                        _state.update { st ->
                            st.copy(
                                spotCheck = st.spotCheck.copy(
                                    fatigueLevel = f.value,
                                    progress = f.progress,
                                    statusText = "Stress/Fatigue: ${f.value} (${f.progress}%)"
                                )
                            )
                        }
                    }
                })
            }
            SpotCheckType.GLUCOSE -> {
                vp.startBloodGlucoseDetect(defaultWriteResponse, object : AbsBloodGlucoseChangeListener() {
                    override fun onDetectError(opt: Int, status: EBloodGlucoseStatus?) {
                        _state.update { st -> st.copy(spotCheck = st.spotCheck.copy(activeType = null, statusText = "Glucose check error: $status")) }
                    }
                    override fun onBloodGlucoseDetect(progress: Int, bloodGlucose: Float, level: EBloodGlucoseRiskLevel?) {
                        _state.update { st ->
                            st.copy(
                                spotCheck = st.spotCheck.copy(
                                    bloodGlucose = if (bloodGlucose > 0f) bloodGlucose else st.spotCheck.bloodGlucose,
                                    progress = progress,
                                    statusText = "Glucose trend: $bloodGlucose mmol/L ($progress%)"
                                )
                            )
                        }
                    }
                    override fun onBloodGlucoseStopDetect() {
                        _state.update { st -> st.copy(spotCheck = st.spotCheck.copy(activeType = null)) }
                    }
                })
            }
        }
    }

    fun stopSpotCheck() {
        val current = _state.value.spotCheck.activeType ?: return
        if (_state.value.connectionState == ConnectionState.CONNECTED) {
            when (current) {
                SpotCheckType.HEART_RATE -> vp.stopDetectHeart(defaultWriteResponse)
                SpotCheckType.HRV -> vp.stopDetectHrv(defaultWriteResponse, object : IHrvDetectListener {
                    override fun onHrvDetect(hrv: Int) {}
                    override fun onDetectFailed(detectState: HrvDetectState) {}
                    override fun onDetectStop() {}
                })
                SpotCheckType.SPO2 -> vp.stopDetectSPO2H(defaultWriteResponse, object : ISpo2hDataListener {
                    override fun onSpO2HADataChange(spo2: Spo2hData) {}
                })
                SpotCheckType.TEMP -> vp.stopDetectTempture(defaultWriteResponse, object : ITemptureDetectDataListener {
                    override fun onDataChange(t: TemptureDetectData) {}
                })
                SpotCheckType.BP -> vp.stopDetectBP(defaultWriteResponse, EBPDetectModel.DETECT_MODEL_PUBLIC)
                SpotCheckType.STRESS -> vp.stopDetectFatigue(defaultWriteResponse, object : IFatigueDataListener {
                    override fun onFatigueDataListener(f: FatigueData) {}
                })
                SpotCheckType.GLUCOSE -> vp.stopBloodGlucoseDetect(defaultWriteResponse, object : AbsBloodGlucoseChangeListener() {
                    override fun onDetectError(opt: Int, status: EBloodGlucoseStatus?) {}
                    override fun onBloodGlucoseDetect(progress: Int, bloodGlucose: Float, level: EBloodGlucoseRiskLevel?) {}
                    override fun onBloodGlucoseStopDetect() {}
                })
            }
        }
        _state.update { it.copy(isLiveHrActive = false, spotCheck = it.spotCheck.copy(activeType = null)) }
    }

    fun toggleLiveHeartRate() {
        if (_state.value.isLiveHrActive) {
            stopSpotCheck()
        } else {
            startSpotCheck(SpotCheckType.HEART_RATE)
        }
    }

    // ---- Haptic Wake Alarms (Alarm2) ----

    fun readBandAlarms() {
        if (_state.value.connectionState != ConnectionState.CONNECTED) return
        vp.readAlarm2(defaultWriteResponse, object : IAlarm2DataListListener {
            override fun onAlarmDataChangeListListener(alarmData2: AlarmData2?) {
                val mapped = alarmData2?.alarm2SettingList.orEmpty().map { a ->
                    BandAlarmUi(
                        alarmId = a.alarmId,
                        hour = a.alarmHour,
                        minute = a.alarmMinute,
                        repeatStatus = a.repeatStatus ?: "1111111",
                        isOpen = a.isOpen,
                        scene = a.scene
                    )
                }
                _state.update { it.copy(alarms = mapped) }
            }
        })
    }

    fun addBandAlarm(hour: Int, minute: Int, repeatMask: String = "1111111") {
        if (_state.value.connectionState != ConnectionState.CONNECTED) return
        val setting = Alarm2Setting(hour.coerceIn(0, 23), minute.coerceIn(0, 59), repeatMask, 1, "0000-00-00", true)
        vp.addAlarm2(defaultWriteResponse, object : IAlarm2DataListListener {
            override fun onAlarmDataChangeListListener(alarmData2: AlarmData2?) {
                log("Added haptic alarm ${String.format(Locale.US, "%02d:%02d", hour, minute)}")
                readBandAlarms()
            }
        }, setting)
    }

    fun toggleBandAlarm(alarm: BandAlarmUi) {
        if (_state.value.connectionState != ConnectionState.CONNECTED) return
        val setting = Alarm2Setting(alarm.hour, alarm.minute, alarm.repeatStatus, alarm.scene, "0000-00-00", !alarm.isOpen).apply {
            alarmId = alarm.alarmId
        }
        vp.modifyAlarm2(defaultWriteResponse, object : IAlarm2DataListListener {
            override fun onAlarmDataChangeListListener(alarmData2: AlarmData2?) {
                readBandAlarms()
            }
        }, setting)
    }

    fun deleteBandAlarm(alarm: BandAlarmUi) {
        if (_state.value.connectionState != ConnectionState.CONNECTED) return
        val setting = Alarm2Setting(alarm.hour, alarm.minute, alarm.repeatStatus, alarm.scene, "0000-00-00", alarm.isOpen).apply {
            alarmId = alarm.alarmId
        }
        vp.deleteAlarm2(defaultWriteResponse, object : IAlarm2DataListListener {
            override fun onAlarmDataChangeListListener(alarmData2: AlarmData2?) {
                log("Deleted haptic alarm #${alarm.alarmId}")
                readBandAlarms()
            }
        }, setting)
    }

    // ---- Full Sync to Supabase Cloud ----

    fun syncAllToCloud(quiet: Boolean = false) {
        scope.launch { syncAllToCloudSuspend(quiet) }
    }

    private suspend fun syncAllToCloudSuspend(quiet: Boolean) {
        if (_state.value.connectionState != ConnectionState.CONNECTED) {
            if (!quiet) log("Connect to E500 first.")
            return
        }
        if (!supabase.loadConfig().isConfigured) {
            _state.update { it.copy(syncStatus = "Supabase not configured") }
            return
        }
        if (_state.value.isSyncing) return

        bleMutex.withLock {
            _state.update { it.copy(isSyncing = true, syncStatus = "1/5 Reading Battery & Upserting device...") }
            readBatterySuspend()
            val snap = _state.value
            val mac = snap.connectedMac
            val days = snap.watchDataDay

            supabase.upsertDevice(
                mac = mac,
                name = snap.connectedName,
                deviceNumber = snap.deviceNumber,
                firmwareVersion = snap.firmwareVersion,
                batteryPercent = snap.batteryPercent
            ).onFailure {
                val msg = "Device upsert failed: ${it.message}"
                log(msg)
                _state.update { s -> s.copy(isSyncing = false, syncStatus = msg) }
                return@withLock
            }

            _state.update { it.copy(syncStatus = "2/5 Reading Health & Sleep...") }
            val (healthList, sleepList, originTempList) = readHealthAndSleepSuspend(mac, days)

            _state.update { it.copy(syncStatus = "3/5 Reading HRV...") }
            val hrvList = readHrvSuspend(mac, days)

            _state.update { it.copy(syncStatus = "4/5 Reading SpO2 & Resp...") }
            val spo2List = readSpo2Suspend(mac, days)

            _state.update { it.copy(syncStatus = "5/5 Reading Skin Temp...") }
            val dedicatedTempList = readTemperatureSuspend(mac, days)
            val tempList = (originTempList + dedicatedTempList)
                .filter { it.temperatureC in 25.0..43.0 || it.baseTemperatureC in 25.0..43.0 }
                .distinctBy { it.recordedAt }

            _state.update { it.copy(syncStatus = "Auto-saving to Supabase Cloud...") }
            val hUp = supabase.upsertHealthSamples(healthList).getOrElse { -1 }
            val sUp = supabase.upsertSleepSessions(sleepList).getOrElse { -1 }
            val hrvUp = supabase.upsertHrvSamples(hrvList).getOrElse { -1 }
            val spUp = supabase.upsertSpo2Samples(spo2List).getOrElse { -1 }
            val tUp = supabase.upsertTemperatureSamples(tempList).getOrElse { 0 }

            val nowLabel = timeFmt.format(Date())
            val summaryMsg = "Auto-saved ($nowLabel): HR=$hUp, Sleep=$sUp, HRV=$hrvUp, SpO2=$spUp, Temp=$tUp"
            log(summaryMsg)
            _state.update {
                it.copy(
                    isSyncing = false,
                    syncStatus = summaryMsg,
                    lastSyncedLabel = nowLabel
                )
            }
            loadCloudAnalyticsSuspend()
        }
    }

    fun buildExportJson(): String {
        val snap = _state.value.analytics
        val root = JSONObject()
        root.put("app", "Fit Tracker by Zawad")
        root.put("exported_at", isoFmt.format(Date()))
        root.put("device_mac", snap.activeMac)
        val daysArr = JSONArray()
        snap.history.forEach { d ->
            daysArr.put(JSONObject().apply {
                put("date", d.date)
                put("recovery_pct", d.recoveryPct)
                put("strain_score", d.strainScore)
                put("stress_score", d.stressScore)
                put("sleep_perf_pct", d.sleepPerfPct)
                put("sleep_total_min", d.sleepTotalMin)
                put("deep_min", d.deepMin)
                put("light_min", d.lightMin)
                put("other_min", d.otherMin)
                put("rhr_bpm", d.rhrBpm)
                put("hrv_ms", d.hrvMs)
                put("spo2_avg", d.spo2Avg)
                put("resp_rate", d.respRate)
                put("skin_temp_c", d.skinTempC)
                put("steps", d.stepsTotal)
                put("calories", d.caloriesTotal)
            })
        }
        root.put("daily_analytics", daysArr)
        return root.toString(2)
    }

    private suspend fun readCustomSettingSuspend(): CustomSettingData? = withTimeoutOrNull(8_000L) {
        suspendCancellableCoroutine { cont ->
            vp.readCustomSetting(defaultWriteResponse, object : ICustomSettingDataListener {
                override fun OnSettingDataChange(data: CustomSettingData?) {
                    if (cont.isActive) cont.resume(data)
                }
            })
        }
    }

    private suspend fun changeCustomSettingSuspend(setting: CustomSetting): CustomSettingData? = withTimeoutOrNull(8_000L) {
        suspendCancellableCoroutine { cont ->
            vp.changeCustomSetting(defaultWriteResponse, object : ICustomSettingDataListener {
                override fun OnSettingDataChange(data: CustomSettingData?) {
                    if (cont.isActive) cont.resume(data)
                }
            }, setting)
        }
    }

    private suspend fun readSpo2AutoSuspend(): AllSetData? = withTimeoutOrNull(6_000L) {
        suspendCancellableCoroutine { cont ->
            vp.readSpo2hAutoDetect(defaultWriteResponse, object : IAllSetDataListener {
                override fun onAllSetDataChangeListener(allSetData: AllSetData?) {
                    if (cont.isActive) cont.resume(allSetData)
                }
            })
        }
    }

    private suspend fun setSpo2AutoSuspend(startH: Int, startM: Int, endH: Int, endM: Int, open: Boolean): AllSetData? =
        withTimeoutOrNull(6_000L) {
            suspendCancellableCoroutine { cont ->
                val setting = AllSetSetting(EAllSetType.SPO2H_NIGHT_AUTO_DETECT, startH, startM, endH, endM, 0, if (open) 1 else 0)
                vp.settingSpo2hAutoDetect(defaultWriteResponse, object : IAllSetDataListener {
                    override fun onAllSetDataChangeListener(allSetData: AllSetData?) {
                        if (cont.isActive) cont.resume(allSetData)
                    }
                }, setting)
            }
        }

    private suspend fun readHealthAndSleepSuspend(
        mac: String,
        days: Int
    ): Triple<List<HealthSampleDto>, List<SleepSessionDto>, List<TemperatureSampleDto>> {
        val healthSamples = mutableListOf<HealthSampleDto>()
        val sleepSessions = mutableListOf<SleepSessionDto>()
        val originTempSamples = mutableListOf<TemperatureSampleDto>()
        withTimeoutOrNull(90_000L) {
            suspendCancellableCoroutine<Unit> { cont ->
                var originDone = false
                var sleepDone = false
                fun tryFinish() {
                    if (originDone && sleepDone && cont.isActive) cont.resume(Unit)
                }
                vp.readAllHealthData(object : IAllHealthDataListener {
                    override fun onProgress(progress: Float) {
                        val pct = (progress * 100).toInt()
                        _state.update { it.copy(syncStatus = "2/5 Reading Health & Sleep ($pct%)...") }
                    }
                    override fun onOringinFiveMinuteDataChange(o: OriginData) {
                        val dateStr = o.date.orEmpty()
                        val recordedAt = o.getmTime().toIsoTimestamp(dateStr)
                        healthSamples.add(
                            HealthSampleDto(
                                deviceMac = mac,
                                recordedAt = recordedAt,
                                date = dateStr,
                                heartRate = o.rateValue,
                                steps = o.stepValue,
                                calories = o.calValue,
                                distanceKm = o.disValue,
                                bpHigh = o.highValue,
                                bpLow = o.lowValue,
                                tempOne = o.tempOne,
                                tempTwo = o.tempTwo,
                                wearState = o.wear
                            )
                        )
                        val bodyTemp = o.temperature
                        val baseTemp = o.baseTemperature
                        if (bodyTemp in 25.0..43.0 || baseTemp in 25.0..43.0) {
                            originTempSamples.add(
                                TemperatureSampleDto(
                                    deviceMac = mac,
                                    recordedAt = recordedAt,
                                    date = dateStr,
                                    temperatureC = if (bodyTemp in 25.0..43.0) bodyTemp else baseTemp,
                                    baseTemperatureC = if (baseTemp in 25.0..43.0) baseTemp else bodyTemp
                                )
                            )
                        }
                    }
                    override fun onOringinHalfHourDataChange(halfHour: OriginHalfHourData) {}
                    override fun onReadOriginComplete() { originDone = true; tryFinish() }
                    override fun onReadTimeout(day: Int) { originDone = true; sleepDone = true; tryFinish() }
                    override fun onSleepDataChange(day: String, s: SleepData) {
                        val dateStr = s.date.orEmpty()
                        val precisionLine = if (s is SleepPrecisionData) s.sleepLine.orEmpty() else ""
                        sleepSessions.add(
                            SleepSessionDto(
                                deviceMac = mac,
                                date = dateStr,
                                sleepDown = s.sleepDown.toIsoTimestamp(dateStr),
                                sleepUp = s.sleepUp.toIsoTimestamp(dateStr),
                                totalMin = s.allSleepTime,
                                deepMin = s.deepSleepTime,
                                lightMin = s.lowSleepTime,
                                otherMin = if (s is SleepPrecisionData) s.otherDuration else 0,
                                wakeCount = s.wakeCount,
                                sleepQuality = s.sleepQulity,
                                sleepLine = precisionLine
                            )
                        )
                    }
                    override fun onReadSleepComplete() { sleepDone = true; tryFinish() }
                }, days)
            }
        }
        return Triple(healthSamples, sleepSessions, originTempSamples)
    }

    private suspend fun readHrvSuspend(mac: String, days: Int): List<HrvSampleDto> {
        val list = mutableListOf<HrvSampleDto>()
        val dayScores = mutableMapOf<String, Int>()
        withTimeoutOrNull(45_000L) {
            suspendCancellableCoroutine<Unit> { cont ->
                vp.readHRVOrigin(defaultWriteResponse, object : IHRVOriginDataListener {
                    override fun onReadOriginProgress(progress: Float) {}
                    override fun onReadOriginProgressDetail(day: Int, date: String, allPkg: Int, curPkg: Int) {}
                    override fun onHRVOriginListener(h: HRVOriginData) {
                        val dateStr = h.date.orEmpty()
                        list.add(
                            HrvSampleDto(
                                deviceMac = mac,
                                recordedAt = h.getmTime().toIsoTimestamp(dateStr),
                                date = dateStr,
                                hrvValue = h.hrvValue,
                                dayScore = dayScores[dateStr] ?: 0,
                                ratesCsv = h.rate.orEmpty(),
                                tempOne = h.tempOne
                            )
                        )
                    }
                    override fun onDayHrvScore(day: Int, date: String, hrvScore: Int) { dayScores[date] = hrvScore }
                    override fun onReadOriginComplete() { if (cont.isActive) cont.resume(Unit) }
                }, days)
            }
        }
        return list.map { it.copy(dayScore = dayScores[it.date] ?: it.dayScore) }
    }

    private suspend fun readSpo2Suspend(mac: String, days: Int): List<Spo2SampleDto> {
        val list = mutableListOf<Spo2SampleDto>()
        withTimeoutOrNull(45_000L) {
            suspendCancellableCoroutine<Unit> { cont ->
                vp.readSpo2hOrigin(defaultWriteResponse, object : ISpo2hOriginDataListener {
                    override fun onReadOriginProgress(progress: Float) {}
                    override fun onReadOriginProgressDetail(day: Int, date: String, allPkg: Int, curPkg: Int) {}
                    override fun onSpo2hOriginListener(s: Spo2hOriginData) {
                        val dateStr = s.date.orEmpty()
                        list.add(
                            Spo2SampleDto(
                                deviceMac = mac,
                                recordedAt = s.getmTime().toIsoTimestamp(dateStr),
                                date = dateStr,
                                spo2Value = s.oxygenValue,
                                heartRate = s.heartValue,
                                respirationRate = s.respirationRate,
                                cardiacLoad = s.cardiacLoad,
                                hrVariation = s.gethRVariation(),
                                tempOne = s.temp1
                            )
                        )
                    }
                    override fun onReadOriginComplete() { if (cont.isActive) cont.resume(Unit) }
                }, days)
            }
        }
        return list
    }

    private suspend fun readTemperatureSuspend(mac: String, days: Int): List<TemperatureSampleDto> {
        val sp = vp.vpDeviceSP
        if (sp == null || !sp.isSupportReadTempture || sp.temperatureType == 5) {
            log("Temp history uses 5-min OriginData (support=${sp?.isSupportReadTempture}, type=${sp?.temperatureType ?: -1})")
            return emptyList()
        }
        val list = mutableListOf<TemperatureSampleDto>()
        withTimeoutOrNull(30_000L) {
            suspendCancellableCoroutine<Unit> { cont ->
                val setting = ReadOriginSetting(0, 1, false, days)
                vp.readTemptureDataBySetting(defaultWriteResponse, object : ITemptureDataListener {
                    override fun onTemptureDataListDataChange(temptureDataList: MutableList<TemptureData>?) {
                        temptureDataList.orEmpty().forEach { t ->
                            val ts = t.getmTime().toIsoTimestamp("")
                            val dateStr = ts.take(10)
                            val validTemp = t.tempture in 25f..43f
                            val validBase = t.baseTempture in 25f..43f
                            if (validTemp || validBase) {
                                list.add(
                                    TemperatureSampleDto(
                                        deviceMac = mac,
                                        recordedAt = ts,
                                        date = dateStr,
                                        temperatureC = (if (validTemp) t.tempture else t.baseTempture).toDouble(),
                                        baseTemperatureC = (if (validBase) t.baseTempture else t.tempture).toDouble()
                                    )
                                )
                            }
                        }
                    }
                    override fun onReadOriginProgressDetail(day: Int, date: String?, allPkg: Int, curPkg: Int) {}
                    override fun onReadOriginProgress(progress: Float) {}
                    override fun onReadOriginComplete() { if (cont.isActive) cont.resume(Unit) }
                    override fun onReadTimeout(day: Int) { if (cont.isActive) cont.resume(Unit) }
                }, setting)
            }
        }
        return list
    }

    private fun TimeData?.toIsoTimestamp(fallbackDate: String): String {
        if (this == null) return "$fallbackDate 00:00:00"
        return String.format(Locale.US, "%04d-%02d-%02d %02d:%02d:%02d", year, month, day, hour, minute, second)
    }
}

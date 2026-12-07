package com.loopband.app.cloud

import android.content.Context
import com.loopband.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SupabaseConfig(
    val url: String,
    val anonKey: String
) {
    val isConfigured: Boolean
        get() = url.isNotBlank() && anonKey.isNotBlank()
}

data class UserProfileSettings(
    val age: Int = 28,
    val sleepGoalMinutes: Int = 480,
    val weightKg: Double = 70.0
) {
    val maxHr: Int get() = (220 - age).coerceIn(140, 210)
}

data class Spo2WindowSettings(
    val startHour: Int = 3,
    val startMinute: Int = 0,
    val endHour: Int = 11,
    val endMinute: Int = 0
) {
    fun formattedRange(): String = String.format(
        Locale.US,
        "%02d:%02d – %02d:%02d",
        startHour, startMinute, endHour, endMinute
    )
}

data class BackgroundSyncConfig(
    val enabled: Boolean = true,
    val intervalMinutes: Int = 45
)

data class HomeWidgetPrefs(
    val showMyDay: Boolean = true,
    val showStressMonitor: Boolean = true,
    val showBiometrics: Boolean = true,
    val showHrZones: Boolean = true,
    val showNutrition: Boolean = true,
    val showJournal: Boolean = true
)

data class HealthSampleDto(
    val deviceMac: String,
    val recordedAt: String,
    val date: String,
    val heartRate: Int,
    val steps: Int,
    val calories: Double,
    val distanceKm: Double,
    val bpHigh: Int,
    val bpLow: Int,
    val tempOne: Int,
    val tempTwo: Int,
    val wearState: Int
)

data class SleepSessionDto(
    val deviceMac: String,
    val date: String,
    val sleepDown: String,
    val sleepUp: String,
    val totalMin: Int,
    val deepMin: Int,
    val lightMin: Int,
    val otherMin: Int,
    val wakeCount: Int,
    val sleepQuality: Int,
    val sleepLine: String
)

data class HrvSampleDto(
    val deviceMac: String,
    val recordedAt: String,
    val date: String,
    val hrvValue: Int,
    val dayScore: Int,
    val ratesCsv: String,
    val tempOne: Int
)

data class Spo2SampleDto(
    val deviceMac: String,
    val recordedAt: String,
    val date: String,
    val spo2Value: Int,
    val heartRate: Int,
    val respirationRate: Int,
    val cardiacLoad: Int,
    val hrVariation: Int,
    val tempOne: Int
)

data class TemperatureSampleDto(
    val deviceMac: String,
    val recordedAt: String,
    val date: String,
    val temperatureC: Double,
    val baseTemperatureC: Double
)

data class DailyJournalDto(
    val deviceMac: String,
    val date: String,
    val caffeine: Boolean = false,
    val alcohol: Boolean = false,
    val lateMeal: Boolean = false,
    val hydration: Boolean = false,
    val creatine: Boolean = false,
    val highStress: Boolean = false,
    val customTags: List<String> = emptyList(),
    val notes: String = ""
)

data class StrengthExerciseEntry(
    val name: String,
    val sets: Int,
    val reps: Int,
    val weightKg: Double
)

data class WorkoutDto(
    val deviceMac: String,
    val date: String,
    val startedAt: String,
    val endedAt: String,
    val activityType: String,
    val durationMin: Int,
    val avgHr: Int,
    val maxHr: Int,
    val strainAdded: Double,
    val calories: Double,
    val exercises: List<StrengthExerciseEntry> = emptyList(),
    val notes: String = ""
)

data class NutritionLogDto(
    val deviceMac: String,
    val date: String,
    val waterMl: Int = 0,
    val calories: Int = 0,
    val proteinG: Int = 0,
    val carbsG: Int = 0,
    val fatG: Int = 0
)

data class DailyScoreDto(
    val deviceMac: String,
    val date: String,
    val recoveryPct: Int,
    val strainScore: Double,
    val sleepPerfPct: Int,
    val rhrBpm: Int,
    val hrvMs: Int,
    val respRate: Double,
    val spo2Avg: Double,
    val skinTempC: Double,
    val stepsTotal: Int,
    val caloriesTotal: Double
)

data class CloudSummary(
    val healthRows: Int = 0,
    val sleepRows: Int = 0,
    val hrvRows: Int = 0,
    val spo2Rows: Int = 0,
    val tempRows: Int = 0,
    val workoutRows: Int = 0,
    val latestSleepLine: String = "No cloud sleep yet",
    val latestHeartRateLine: String = "No cloud HR yet"
)

data class CloudDataset(
    val activeMac: String = "",
    val healthSamples: List<HealthSampleDto> = emptyList(),
    val sleepSessions: List<SleepSessionDto> = emptyList(),
    val hrvSamples: List<HrvSampleDto> = emptyList(),
    val spo2Samples: List<Spo2SampleDto> = emptyList(),
    val temperatureSamples: List<TemperatureSampleDto> = emptyList(),
    val journals: List<DailyJournalDto> = emptyList(),
    val workouts: List<WorkoutDto> = emptyList(),
    val nutritionLogs: List<NutritionLogDto> = emptyList(),
    val missingNewTables: Boolean = false
)

class SupabaseClient(context: Context) {
    private val prefs = context.getSharedPreferences("loopband_cloud_prefs", Context.MODE_PRIVATE)
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun loadConfig(): SupabaseConfig {
        val defaultUrl = BuildConfig.DEFAULT_SUPABASE_URL.trim()
        val defaultKey = BuildConfig.DEFAULT_SUPABASE_KEY.trim()
        val url = prefs.getString("supabase_url", defaultUrl)?.trim().orEmpty().ifBlank { defaultUrl }
        val key = prefs.getString("supabase_anon_key", defaultKey)?.trim().orEmpty().ifBlank { defaultKey }
        return SupabaseConfig(url = url, anonKey = key)
    }

    fun saveConfig(url: String, anonKey: String) {
        prefs.edit()
            .putString("supabase_url", url.trim().trimEnd('/'))
            .putString("supabase_anon_key", anonKey.trim())
            .apply()
    }

    fun loadProfile(): UserProfileSettings {
        return UserProfileSettings(
            age = prefs.getInt("user_age", 28).coerceIn(14, 95),
            sleepGoalMinutes = prefs.getInt("sleep_goal_min", 480).coerceIn(300, 660),
            weightKg = prefs.getFloat("user_weight_kg", 70f).toDouble().coerceIn(35.0, 200.0)
        )
    }

    fun saveProfile(age: Int, sleepGoalMinutes: Int, weightKg: Double = 70.0) {
        prefs.edit()
            .putInt("user_age", age.coerceIn(14, 95))
            .putInt("sleep_goal_min", sleepGoalMinutes.coerceIn(300, 660))
            .putFloat("user_weight_kg", weightKg.toFloat().coerceIn(35f, 200f))
            .apply()
    }

    fun loadSpo2Window(): Spo2WindowSettings {
        return Spo2WindowSettings(
            startHour = prefs.getInt("spo2_start_h", 3).coerceIn(0, 23),
            startMinute = prefs.getInt("spo2_start_m", 0).coerceIn(0, 59),
            endHour = prefs.getInt("spo2_end_h", 11).coerceIn(0, 23),
            endMinute = prefs.getInt("spo2_end_m", 0).coerceIn(0, 59)
        )
    }

    fun saveSpo2Window(startHour: Int, startMinute: Int, endHour: Int, endMinute: Int) {
        prefs.edit()
            .putInt("spo2_start_h", startHour.coerceIn(0, 23))
            .putInt("spo2_start_m", startMinute.coerceIn(0, 59))
            .putInt("spo2_end_h", endHour.coerceIn(0, 23))
            .putInt("spo2_end_m", endMinute.coerceIn(0, 59))
            .apply()
    }

    fun loadBackgroundSyncConfig(): BackgroundSyncConfig {
        return BackgroundSyncConfig(
            enabled = prefs.getBoolean("bg_service_enabled", true),
            intervalMinutes = prefs.getInt("bg_sync_interval_min", 45).coerceIn(15, 180)
        )
    }

    fun saveBackgroundSyncConfig(enabled: Boolean, intervalMinutes: Int) {
        prefs.edit()
            .putBoolean("bg_service_enabled", enabled)
            .putInt("bg_sync_interval_min", intervalMinutes.coerceIn(15, 180))
            .apply()
    }

    fun loadCustomTagDefs(): List<String> {
        val raw = prefs.getString("custom_journal_tag_defs", "[\"Magnesium\",\"Cold Shower\",\"Meditation\",\"Late Screen\"]").orEmpty()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrElse { listOf("Magnesium", "Cold Shower", "Meditation") }
    }

    fun saveCustomTagDefs(tags: List<String>) {
        val arr = JSONArray()
        tags.distinct().forEach { arr.put(it) }
        prefs.edit().putString("custom_journal_tag_defs", arr.toString()).apply()
    }

    fun loadHomeWidgetPrefs(): HomeWidgetPrefs {
        return HomeWidgetPrefs(
            showMyDay = prefs.getBoolean("w_my_day", true),
            showStressMonitor = prefs.getBoolean("w_stress", true),
            showBiometrics = prefs.getBoolean("w_biometrics", true),
            showHrZones = prefs.getBoolean("w_hr_zones", true),
            showNutrition = prefs.getBoolean("w_nutrition", true),
            showJournal = prefs.getBoolean("w_journal", true)
        )
    }

    fun saveHomeWidgetPrefs(w: HomeWidgetPrefs) {
        prefs.edit()
            .putBoolean("w_my_day", w.showMyDay)
            .putBoolean("w_stress", w.showStressMonitor)
            .putBoolean("w_biometrics", w.showBiometrics)
            .putBoolean("w_hr_zones", w.showHrZones)
            .putBoolean("w_nutrition", w.showNutrition)
            .putBoolean("w_journal", w.showJournal)
            .apply()
    }

    fun getLastMac(): String = prefs.getString("last_device_mac", "").orEmpty()
    fun getLastName(): String = prefs.getString("last_device_name", "E500").orEmpty()

    fun saveLastDevice(mac: String, name: String) {
        if (mac.isNotBlank()) {
            prefs.edit()
                .putString("last_device_mac", mac)
                .putString("last_device_name", name.ifBlank { "E500" })
                .apply()
        }
    }

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase URL & Key required"))
        val req = baseRequest(cfg, "${cfg.url}/rest/v1/devices?select=mac&limit=1").get().build()
        runCatching {
            http.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}: $body")
                "Connected (${resp.code})"
            }
        }
    }

    suspend fun upsertDevice(
        mac: String,
        name: String,
        deviceNumber: String,
        firmwareVersion: String,
        batteryPercent: Int?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        saveLastDevice(mac, name)
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        val obj = JSONObject().apply {
            put("mac", mac)
            put("name", name)
            put("device_number", deviceNumber)
            put("firmware_version", firmwareVersion)
            if (batteryPercent != null) put("battery_percent", batteryPercent)
        }
        postUpsert(cfg, "devices?on_conflict=mac", JSONArray().put(obj))
    }

    suspend fun upsertHealthSamples(samples: List<HealthSampleDto>): Result<Int> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        if (samples.isEmpty()) return@withContext Result.success(0)
        var uploaded = 0
        samples.chunked(200).forEach { batch ->
            val arr = JSONArray()
            batch.forEach { s ->
                arr.put(JSONObject().apply {
                    put("device_mac", s.deviceMac)
                    put("recorded_at", s.recordedAt)
                    put("date", s.date)
                    put("heart_rate", s.heartRate)
                    put("steps", s.steps)
                    put("calories", s.calories)
                    put("distance_km", s.distanceKm)
                    put("bp_high", s.bpHigh)
                    put("bp_low", s.bpLow)
                    put("temp_one", s.tempOne)
                    put("temp_two", s.tempTwo)
                    put("wear_state", s.wearState)
                })
            }
            val res = postUpsert(cfg, "health_samples?on_conflict=device_mac,recorded_at", arr)
            if (res.isFailure) return@withContext Result.failure(res.exceptionOrNull()!!)
            uploaded += batch.size
        }
        Result.success(uploaded)
    }

    suspend fun upsertSleepSessions(sessions: List<SleepSessionDto>): Result<Int> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        if (sessions.isEmpty()) return@withContext Result.success(0)
        val arr = JSONArray()
        sessions.forEach { s ->
            arr.put(JSONObject().apply {
                put("device_mac", s.deviceMac)
                put("date", s.date)
                put("sleep_down", s.sleepDown)
                put("sleep_up", s.sleepUp)
                put("total_min", s.totalMin)
                put("deep_min", s.deepMin)
                put("light_min", s.lightMin)
                put("other_min", s.otherMin)
                put("wake_count", s.wakeCount)
                put("sleep_quality", s.sleepQuality)
                put("sleep_line", s.sleepLine)
            })
        }
        postUpsert(cfg, "sleep_sessions?on_conflict=device_mac,date,sleep_down", arr).map { sessions.size }
    }

    suspend fun deleteSleepSession(deviceMac: String, date: String, sleepDown: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val cfg = loadConfig()
            if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
            val url = "${cfg.url}/rest/v1/sleep_sessions?device_mac=eq.${enc(deviceMac)}&date=eq.${enc(date)}&sleep_down=eq.${enc(sleepDown)}"
            deleteRequest(cfg, url)
        }

    suspend fun upsertHrvSamples(samples: List<HrvSampleDto>): Result<Int> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        if (samples.isEmpty()) return@withContext Result.success(0)
        var uploaded = 0
        samples.chunked(200).forEach { batch ->
            val arr = JSONArray()
            batch.forEach { s ->
                arr.put(JSONObject().apply {
                    put("device_mac", s.deviceMac)
                    put("recorded_at", s.recordedAt)
                    put("date", s.date)
                    put("hrv_value", s.hrvValue)
                    put("day_score", s.dayScore)
                    put("rates_csv", s.ratesCsv)
                    put("temp_one", s.tempOne)
                })
            }
            val res = postUpsert(cfg, "hrv_samples?on_conflict=device_mac,recorded_at", arr)
            if (res.isFailure) return@withContext Result.failure(res.exceptionOrNull()!!)
            uploaded += batch.size
        }
        Result.success(uploaded)
    }

    suspend fun upsertSpo2Samples(samples: List<Spo2SampleDto>): Result<Int> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        if (samples.isEmpty()) return@withContext Result.success(0)
        var uploaded = 0
        samples.chunked(200).forEach { batch ->
            val arr = JSONArray()
            batch.forEach { s ->
                arr.put(JSONObject().apply {
                    put("device_mac", s.deviceMac)
                    put("recorded_at", s.recordedAt)
                    put("date", s.date)
                    put("spo2_value", s.spo2Value)
                    put("heart_rate", s.heartRate)
                    put("respiration_rate", s.respirationRate)
                    put("cardiac_load", s.cardiacLoad)
                    put("hr_variation", s.hrVariation)
                    put("temp_one", s.tempOne)
                })
            }
            val res = postUpsert(cfg, "spo2_samples?on_conflict=device_mac,recorded_at", arr)
            if (res.isFailure) return@withContext Result.failure(res.exceptionOrNull()!!)
            uploaded += batch.size
        }
        Result.success(uploaded)
    }

    suspend fun upsertTemperatureSamples(samples: List<TemperatureSampleDto>): Result<Int> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured || samples.isEmpty()) return@withContext Result.success(0)
        var uploaded = 0
        samples.chunked(200).forEach { batch ->
            val arr = JSONArray()
            batch.forEach { s ->
                arr.put(JSONObject().apply {
                    put("device_mac", s.deviceMac)
                    put("recorded_at", s.recordedAt)
                    put("date", s.date)
                    put("temperature_c", s.temperatureC)
                    put("base_temperature_c", s.baseTemperatureC)
                })
            }
            val res = postUpsert(cfg, "temperature_samples?on_conflict=device_mac,recorded_at", arr)
            if (res.isFailure) return@withContext Result.failure(res.exceptionOrNull()!!)
            uploaded += batch.size
        }
        Result.success(uploaded)
    }

    suspend fun upsertDailyJournal(j: DailyJournalDto): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        val tagsArr = JSONArray().apply { j.customTags.forEach { put(it) } }
        val obj = JSONObject().apply {
            put("device_mac", j.deviceMac)
            put("date", j.date)
            put("caffeine", j.caffeine)
            put("alcohol", j.alcohol)
            put("late_meal", j.lateMeal)
            put("hydration", j.hydration)
            put("creatine", j.creatine)
            put("high_stress", j.highStress)
            put("custom_tags_json", tagsArr.toString())
            put("notes", j.notes)
        }
        postUpsert(cfg, "daily_journal?on_conflict=device_mac,date", JSONArray().put(obj))
    }

    suspend fun upsertWorkout(w: WorkoutDto): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        val exArr = JSONArray().apply {
            w.exercises.forEach { ex ->
                put(JSONObject().apply {
                    put("name", ex.name)
                    put("sets", ex.sets)
                    put("reps", ex.reps)
                    put("weight_kg", ex.weightKg)
                })
            }
        }
        val obj = JSONObject().apply {
            put("device_mac", w.deviceMac)
            put("date", w.date)
            put("started_at", w.startedAt)
            put("ended_at", w.endedAt)
            put("activity_type", w.activityType)
            put("duration_min", w.durationMin)
            put("avg_hr", w.avgHr)
            put("max_hr", w.maxHr)
            put("strain_added", w.strainAdded)
            put("calories", w.calories)
            put("exercises_json", exArr.toString())
            put("notes", w.notes)
        }
        postUpsert(cfg, "workouts?on_conflict=device_mac,started_at", JSONArray().put(obj))
    }

    suspend fun deleteWorkout(deviceMac: String, startedAt: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        val url = "${cfg.url}/rest/v1/workouts?device_mac=eq.${enc(deviceMac)}&started_at=eq.${enc(startedAt)}"
        deleteRequest(cfg, url)
    }

    suspend fun upsertNutrition(n: NutritionLogDto): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        val obj = JSONObject().apply {
            put("device_mac", n.deviceMac)
            put("date", n.date)
            put("water_ml", n.waterMl)
            put("calories", n.calories)
            put("protein_g", n.proteinG)
            put("carbs_g", n.carbsG)
            put("fat_g", n.fatG)
        }
        postUpsert(cfg, "nutrition_logs?on_conflict=device_mac,date", JSONArray().put(obj))
    }

    suspend fun upsertDailyScores(scores: List<DailyScoreDto>): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured || scores.isEmpty()) return@withContext Result.success(Unit)
        val arr = JSONArray()
        scores.forEach { d ->
            arr.put(JSONObject().apply {
                put("device_mac", d.deviceMac)
                put("date", d.date)
                put("recovery_pct", d.recoveryPct)
                put("strain_score", d.strainScore)
                put("sleep_perf_pct", d.sleepPerfPct)
                put("rhr_bpm", d.rhrBpm)
                put("hrv_ms", d.hrvMs)
                put("resp_rate", d.respRate)
                put("spo2_avg", d.spo2Avg)
                put("skin_temp_c", d.skinTempC)
                put("steps_total", d.stepsTotal)
                put("calories_total", d.caloriesTotal)
            })
        }
        postUpsert(cfg, "daily_scores?on_conflict=device_mac,date", arr)
    }

    suspend fun fetchCloudDataset(preferredMac: String = ""): Result<CloudDataset> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        runCatching {
            val activeMac = preferredMac.ifBlank { getLastMac() }.ifBlank { fetchLatestDeviceMac(cfg).orEmpty() }
            if (activeMac.isNotBlank()) saveLastDevice(activeMac, getLastName())
            val macFilter = if (activeMac.isNotBlank()) "&device_mac=eq.$activeMac" else ""

            val healthArr = getJsonArray(cfg, "health_samples?select=*${macFilter}&order=recorded_at.desc&limit=5000")
            val sleepArr = getJsonArray(cfg, "sleep_sessions?select=*${macFilter}&order=date.desc,sleep_down.desc&limit=120")
            val hrvArr = getJsonArray(cfg, "hrv_samples?select=*${macFilter}&order=recorded_at.desc&limit=3000")
            val spo2Arr = getJsonArray(cfg, "spo2_samples?select=*${macFilter}&order=recorded_at.desc&limit=3000")

            var missingNewTables = false
            val tempArr = getJsonArrayOptional(cfg, "temperature_samples?select=*${macFilter}&order=recorded_at.desc&limit=3000")
                .also { if (it == null) missingNewTables = true } ?: JSONArray()
            val journalArr = getJsonArrayOptional(cfg, "daily_journal?select=*${macFilter}&order=date.desc&limit=60")
                .also { if (it == null) missingNewTables = true } ?: JSONArray()
            val workoutsArr = getJsonArrayOptional(cfg, "workouts?select=*${macFilter}&order=started_at.desc&limit=120")
                .also { if (it == null) missingNewTables = true } ?: JSONArray()
            val nutritionArr = getJsonArrayOptional(cfg, "nutrition_logs?select=*${macFilter}&order=date.desc&limit=60")
                .also { if (it == null) missingNewTables = true } ?: JSONArray()

            val health = (0 until healthArr.length()).map { i ->
                val o = healthArr.getJSONObject(i)
                HealthSampleDto(
                    deviceMac = o.optString("device_mac"),
                    recordedAt = o.optString("recorded_at"),
                    date = o.optString("date"),
                    heartRate = o.optInt("heart_rate"),
                    steps = o.optInt("steps"),
                    calories = o.optDouble("calories", 0.0),
                    distanceKm = o.optDouble("distance_km", 0.0),
                    bpHigh = o.optInt("bp_high"),
                    bpLow = o.optInt("bp_low"),
                    tempOne = o.optInt("temp_one"),
                    tempTwo = o.optInt("temp_two"),
                    wearState = o.optInt("wear_state")
                )
            }

            val sleep = (0 until sleepArr.length()).map { i ->
                val o = sleepArr.getJSONObject(i)
                SleepSessionDto(
                    deviceMac = o.optString("device_mac"),
                    date = o.optString("date"),
                    sleepDown = o.optString("sleep_down"),
                    sleepUp = o.optString("sleep_up"),
                    totalMin = o.optInt("total_min"),
                    deepMin = o.optInt("deep_min"),
                    lightMin = o.optInt("light_min"),
                    otherMin = o.optInt("other_min"),
                    wakeCount = o.optInt("wake_count"),
                    sleepQuality = o.optInt("sleep_quality"),
                    sleepLine = o.optCleanString("sleep_line")
                )
            }

            val hrv = (0 until hrvArr.length()).map { i ->
                val o = hrvArr.getJSONObject(i)
                HrvSampleDto(
                    deviceMac = o.optString("device_mac"),
                    recordedAt = o.optString("recorded_at"),
                    date = o.optString("date"),
                    hrvValue = o.optInt("hrv_value"),
                    dayScore = o.optInt("day_score"),
                    ratesCsv = o.optCleanString("rates_csv"),
                    tempOne = o.optInt("temp_one")
                )
            }

            val spo2 = (0 until spo2Arr.length()).map { i ->
                val o = spo2Arr.getJSONObject(i)
                Spo2SampleDto(
                    deviceMac = o.optString("device_mac"),
                    recordedAt = o.optString("recorded_at"),
                    date = o.optString("date"),
                    spo2Value = o.optInt("spo2_value"),
                    heartRate = o.optInt("heart_rate"),
                    respirationRate = o.optInt("respiration_rate"),
                    cardiacLoad = o.optInt("cardiac_load"),
                    hrVariation = o.optInt("hr_variation"),
                    tempOne = o.optInt("temp_one")
                )
            }

            val temps = (0 until tempArr.length()).map { i ->
                val o = tempArr.getJSONObject(i)
                TemperatureSampleDto(
                    deviceMac = o.optString("device_mac"),
                    recordedAt = o.optString("recorded_at"),
                    date = o.optString("date"),
                    temperatureC = o.optDouble("temperature_c", 0.0),
                    baseTemperatureC = o.optDouble("base_temperature_c", 0.0)
                )
            }

            val journals = (0 until journalArr.length()).map { i ->
                val o = journalArr.getJSONObject(i)
                val tagsJson = o.optString("custom_tags_json", "[]")
                val parsedTags = runCatching {
                    val arr = JSONArray(tagsJson)
                    (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
                }.getOrElse { emptyList() }
                DailyJournalDto(
                    deviceMac = o.optString("device_mac"),
                    date = o.optString("date"),
                    caffeine = o.optBoolean("caffeine", false),
                    alcohol = o.optBoolean("alcohol", false),
                    lateMeal = o.optBoolean("late_meal", false),
                    hydration = o.optBoolean("hydration", false),
                    creatine = o.optBoolean("creatine", false),
                    highStress = o.optBoolean("high_stress", false),
                    customTags = parsedTags,
                    notes = o.optString("notes", "")
                )
            }

            val workouts = (0 until workoutsArr.length()).map { i ->
                val o = workoutsArr.getJSONObject(i)
                val exJson = o.optString("exercises_json", "[]")
                val exercises = runCatching {
                    val arr = JSONArray(exJson)
                    (0 until arr.length()).map { idx ->
                        val ex = arr.getJSONObject(idx)
                        StrengthExerciseEntry(
                            name = ex.optString("name"),
                            sets = ex.optInt("sets"),
                            reps = ex.optInt("reps"),
                            weightKg = ex.optDouble("weight_kg", 0.0)
                        )
                    }
                }.getOrElse { emptyList() }
                WorkoutDto(
                    deviceMac = o.optString("device_mac"),
                    date = o.optString("date"),
                    startedAt = o.optString("started_at"),
                    endedAt = o.optString("ended_at"),
                    activityType = o.optString("activity_type"),
                    durationMin = o.optInt("duration_min"),
                    avgHr = o.optInt("avg_hr"),
                    maxHr = o.optInt("max_hr"),
                    strainAdded = o.optDouble("strain_added", 0.0),
                    calories = o.optDouble("calories", 0.0),
                    exercises = exercises,
                    notes = o.optString("notes", "")
                )
            }

            val nutrition = (0 until nutritionArr.length()).map { i ->
                val o = nutritionArr.getJSONObject(i)
                NutritionLogDto(
                    deviceMac = o.optString("device_mac"),
                    date = o.optString("date"),
                    waterMl = o.optInt("water_ml"),
                    calories = o.optInt("calories"),
                    proteinG = o.optInt("protein_g"),
                    carbsG = o.optInt("carbs_g"),
                    fatG = o.optInt("fat_g")
                )
            }

            CloudDataset(
                activeMac = activeMac,
                healthSamples = health,
                sleepSessions = sleep,
                hrvSamples = hrv,
                spo2Samples = spo2,
                temperatureSamples = temps,
                journals = journals,
                workouts = workouts,
                nutritionLogs = nutrition,
                missingNewTables = missingNewTables
            )
        }
    }

    suspend fun fetchCloudSummary(): Result<CloudSummary> = withContext(Dispatchers.IO) {
        val cfg = loadConfig()
        if (!cfg.isConfigured) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        runCatching {
            val healthCount = fetchCount(cfg, "health_samples")
            val sleepCount = fetchCount(cfg, "sleep_sessions")
            val hrvCount = fetchCount(cfg, "hrv_samples")
            val spo2Count = fetchCount(cfg, "spo2_samples")
            val tempCount = fetchCount(cfg, "temperature_samples")
            val workoutCount = fetchCount(cfg, "workouts")

            val latestSleep = fetchLatestLine(
                cfg,
                "sleep_sessions?select=date,total_min,deep_min,light_min&order=date.desc,sleep_down.desc&limit=1"
            ) { obj ->
                "${obj.optString("date")}: ${obj.optInt("total_min")}m (Deep ${obj.optInt("deep_min")}m / Light ${obj.optInt("light_min")}m)"
            } ?: "No cloud sleep yet"

            val latestHr = fetchLatestLine(
                cfg,
                "health_samples?select=recorded_at,heart_rate,steps&heart_rate=gt.0&order=recorded_at.desc&limit=1"
            ) { obj ->
                "${obj.optString("recorded_at")}: ${obj.optInt("heart_rate")} bpm"
            } ?: "No cloud HR yet"

            CloudSummary(
                healthRows = healthCount,
                sleepRows = sleepCount,
                hrvRows = hrvCount,
                spo2Rows = spo2Count,
                tempRows = tempCount,
                workoutRows = workoutCount,
                latestSleepLine = latestSleep,
                latestHeartRateLine = latestHr
            )
        }
    }

    private fun fetchLatestDeviceMac(cfg: SupabaseConfig): String? {
        val req = baseRequest(cfg, "${cfg.url}/rest/v1/devices?select=mac&order=last_synced_at.desc&limit=1").get().build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val arr = JSONArray(resp.body?.string().orEmpty())
            return if (arr.length() > 0) arr.getJSONObject(0).optString("mac") else null
        }
    }

    private fun getJsonArray(cfg: SupabaseConfig, path: String): JSONArray {
        val req = baseRequest(cfg, "${cfg.url}/rest/v1/$path").get().build()
        http.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("Supabase HTTP ${resp.code} on $path: $body")
            return JSONArray(body)
        }
    }

    private fun getJsonArrayOptional(cfg: SupabaseConfig, path: String): JSONArray? {
        val req = baseRequest(cfg, "${cfg.url}/rest/v1/$path").get().build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return JSONArray(resp.body?.string().orEmpty())
        }
    }

    private fun fetchCount(cfg: SupabaseConfig, table: String): Int {
        val req = baseRequest(cfg, "${cfg.url}/rest/v1/$table?select=id")
            .header("Prefer", "count=exact")
            .header("Range", "0-0")
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return 0
            val range = resp.header("Content-Range") ?: return 0
            return range.substringAfter("/", "0").toIntOrNull() ?: 0
        }
    }

    private fun fetchLatestLine(
        cfg: SupabaseConfig,
        path: String,
        formatter: (JSONObject) -> String
    ): String? {
        val req = baseRequest(cfg, "${cfg.url}/rest/v1/$path").get().build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val arr = JSONArray(resp.body?.string().orEmpty())
            if (arr.length() == 0) return null
            return formatter(arr.getJSONObject(0))
        }
    }

    private fun postUpsert(cfg: SupabaseConfig, path: String, payload: JSONArray): Result<Unit> {
        val body = payload.toString().toRequestBody(jsonMedia)
        val req = baseRequest(cfg, "${cfg.url}/rest/v1/$path")
            .header("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(body)
            .build()
        return runCatching {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    error("Supabase HTTP ${resp.code} on $path: $err")
                }
            }
        }
    }

    private fun deleteRequest(cfg: SupabaseConfig, url: String): Result<Unit> {
        val req = baseRequest(cfg, url).delete().build()
        return runCatching {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    error("Supabase DELETE HTTP ${resp.code}: $err")
                }
            }
        }
    }

    private fun baseRequest(cfg: SupabaseConfig, url: String): Request.Builder {
        return Request.Builder()
            .url(url)
            .header("apikey", cfg.anonKey)
            .header("Authorization", "Bearer ${cfg.anonKey}")
            .header("Content-Type", "application/json")
    }

    private fun JSONObject.optCleanString(key: String): String {
        return if (isNull(key)) "" else optString(key, "")
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}

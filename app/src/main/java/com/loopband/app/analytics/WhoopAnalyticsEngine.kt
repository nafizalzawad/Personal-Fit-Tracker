package com.loopband.app.analytics

import com.loopband.app.cloud.CloudDataset
import com.loopband.app.cloud.DailyJournalDto
import com.loopband.app.cloud.DailyScoreDto
import com.loopband.app.cloud.HealthSampleDto
import com.loopband.app.cloud.HrvSampleDto
import com.loopband.app.cloud.NutritionLogDto
import com.loopband.app.cloud.SleepSessionDto
import com.loopband.app.cloud.Spo2SampleDto
import com.loopband.app.cloud.TemperatureSampleDto
import com.loopband.app.cloud.UserProfileSettings
import com.loopband.app.cloud.WorkoutDto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

enum class RecoveryZone {
    GREEN,
    YELLOW,
    RED
}

data class HabitImpact(
    val tag: String,
    val sampleCount: Int,
    val recoveryDeltaPct: Int,
    val hrvDeltaMs: Int
)

data class ExercisePrSummary(
    val exerciseName: String,
    val bestWeightKg: Double,
    val bestReps: Int,
    val suggestion: String
)

data class HealthspanSummary(
    val chronologicalAge: Int,
    val biologicalAge: Double,
    val paceOfAging: Double,
    val summaryNote: String
)

data class SleepPlannerRecommendation(
    val sleepNeedMin: Int,
    val sleepDebtMin: Int,
    val targetBedtime: String,
    val targetWakeTime: String,
    val coachNote: String
)

data class WeeklyPlanProgress(
    val greenRecoveryDays: Int,
    val greenGoal: Int,
    val strainTargetDays: Int,
    val strainGoal: Int,
    val sleepGoalDays: Int,
    val sleepGoal: Int
)

data class DailyAnalytics(
    val date: String,
    val recoveryPct: Int,
    val recoveryZone: RecoveryZone,
    val recoverySignalsNote: String,
    val strainScore: Double,
    val strainZoneMinutes: List<Int>,
    val stressScore: Double,
    val stressLabel: String,
    val hourlyStressTimeline: List<Pair<String, Double>>,
    val hourlyHrTimeline: List<Pair<String, Int>>,
    val sleepPerfPct: Int,
    val sleepEfficiencyPct: Int,
    val sleepConsistencyPct: Int,
    val sleepTotalMin: Int,
    val sleepNeedMin: Int,
    val deepMin: Int,
    val lightMin: Int,
    val otherMin: Int,
    val wakeCount: Int,
    val sleepDownTime: String,
    val sleepUpTime: String,
    val sleepLine: String,
    val sleepSessions: List<SleepSessionDto>,
    val workouts: List<WorkoutDto>,
    val nutrition: NutritionLogDto,
    val rhrBpm: Int,
    val avgHrBpm: Int,
    val maxHrBpm: Int,
    val hrvMs: Int,
    val spo2Avg: Double,
    val respRate: Double,
    val skinTempC: Double,
    val bpHighAvg: Int,
    val bpLowAvg: Int,
    val stepsTotal: Int,
    val caloriesTotal: Double,
    val distanceKmTotal: Double,
    val coachHeadline: String,
    val coachAdvice: String,
    val targetStrainRange: String
)

data class AnalyticsSnapshot(
    val activeMac: String,
    val streakDays: Int,
    val today: DailyAnalytics,
    val history: List<DailyAnalytics>,
    val baselineRhr: Double,
    val baselineHrv: Double,
    val baselineSleepMin: Double,
    val baselineTempC: Double,
    val baselineRespRate: Double,
    val weeklyPlan: WeeklyPlanProgress,
    val healthspan: HealthspanSummary,
    val sleepPlanner: SleepPlannerRecommendation,
    val habitImpacts: List<HabitImpact>,
    val strengthPrs: List<ExercisePrSummary>,
    val journalByDate: Map<String, DailyJournalDto>,
    val missingNewTables: Boolean
)

object WhoopAnalyticsEngine {
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun compute(dataset: CloudDataset, profile: UserProfileSettings): AnalyticsSnapshot {
        val todayStr = dateFmt.format(Date())

        val healthByDate = dataset.healthSamples.groupBy { it.date.take(10) }
        val sleepByDate = dataset.sleepSessions.groupBy { it.date.take(10) }
        val hrvByDate = dataset.hrvSamples.groupBy { it.date.take(10) }
        val spo2ByDate = dataset.spo2Samples.groupBy { it.date.take(10) }
        val tempByDate = dataset.temperatureSamples.groupBy { it.date.take(10) }
        val workoutsByDate = dataset.workouts.groupBy { it.date.take(10) }
        val nutritionByDate = dataset.nutritionLogs.associateBy { it.date.take(10) }
        val journalByDate = dataset.journals.associateBy { it.date.take(10) }

        val allDates = (
            healthByDate.keys + sleepByDate.keys + hrvByDate.keys +
                spo2ByDate.keys + tempByDate.keys + workoutsByDate.keys + setOf(todayStr)
            )
            .filter { it.isNotBlank() }
            .distinct()
            .sortedDescending()
            .take(30)

        val rawDays = allDates.map { date ->
            extractRawDay(
                date = date,
                health = healthByDate[date].orEmpty(),
                sleeps = sleepByDate[date].orEmpty(),
                hrvs = hrvByDate[date].orEmpty(),
                spo2s = spo2ByDate[date].orEmpty(),
                temps = tempByDate[date].orEmpty(),
                workouts = workoutsByDate[date].orEmpty(),
                nutrition = nutritionByDate[date] ?: NutritionLogDto(dataset.activeMac, date),
                profile = profile
            )
        }

        val validRhrs = rawDays.map { it.rhrBpm }.filter { it in 35..110 }
        val validHrvs = rawDays.map { it.hrvMs }.filter { it > 0 }
        val validSleeps = rawDays.map { it.sleepTotalMin }.filter { it > 60 }
        val validTemps = rawDays.map { it.skinTempC }.filter { it in 25.0..43.0 }
        val validResps = rawDays.map { it.respRate }.filter { it in 6.0..40.0 }

        val baseRhr = if (validRhrs.isNotEmpty()) validRhrs.average() else 62.0
        val baseHrv = if (validHrvs.isNotEmpty()) validHrvs.average() else 50.0
        val baseSleepMin = if (validSleeps.isNotEmpty()) validSleeps.average() else profile.sleepGoalMinutes.toDouble()
        val baseTempC = if (validTemps.isNotEmpty()) validTemps.average() else 36.4
        val baseResp = if (validResps.isNotEmpty()) validResps.average() else 15.0

        // Typical bedtime for sleep consistency calculation
        val bedMinutesList = rawDays.mapNotNull { parseClockMinutes(it.sleepDownTime) }
        val avgBedMin = if (bedMinutesList.isNotEmpty()) bedMinutesList.average() else null

        val history = rawDays.mapIndexed { idx, raw ->
            val prevDayStrain = rawDays.getOrNull(idx + 1)?.strainScore ?: 10.0
            val sleepNeed = (profile.sleepGoalMinutes + (prevDayStrain * 3.5).roundToInt()).coerceIn(390, 600)
            val sleepPerf = if (raw.sleepTotalMin > 0) {
                val durationRatio = (raw.sleepTotalMin.toDouble() / sleepNeed).coerceIn(0.0, 1.1)
                val restorative = (raw.deepMin + raw.otherMin).toDouble() / raw.sleepTotalMin.coerceAtLeast(1)
                val restorativeScore = (restorative / 0.42).coerceIn(0.0, 1.0)
                val continuityScore = (1.0 - (raw.wakeCount * 0.08)).coerceIn(0.4, 1.0)
                ((durationRatio * 0.72 + restorativeScore * 0.18 + continuityScore * 0.10) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
            } else {
                0
            }

            val sleepEfficiency = if (raw.sleepTotalMin > 0) {
                (100 - raw.wakeCount * 3).coerceIn(65, 99)
            } else 0

            val bedMin = parseClockMinutes(raw.sleepDownTime)
            val sleepConsistency = if (raw.sleepTotalMin > 0 && bedMin != null && avgBedMin != null) {
                val diff = abs(bedMin - avgBedMin).coerceAtMost(180.0)
                (100 - (diff / 180.0 * 45.0)).roundToInt().coerceIn(50, 99)
            } else if (raw.sleepTotalMin > 0) 85 else 0

            val (recoveryPct, signalsNote) = computeRecovery(
                raw = raw,
                sleepPerfPct = sleepPerf,
                baseRhr = baseRhr,
                baseHrv = baseHrv,
                baseTempC = baseTempC
            )

            val zone = when {
                recoveryPct >= 67 -> RecoveryZone.GREEN
                recoveryPct >= 34 -> RecoveryZone.YELLOW
                else -> RecoveryZone.RED
            }

            val (stressScore, stressLabel, stressTimeline) = computeStress(raw, baseRhr, baseHrv)
            val (headline, advice, targetRange) = coachCopy(
                zone = zone,
                recoveryPct = recoveryPct,
                strain = raw.strainScore,
                sleepPerf = sleepPerf,
                hasAnyData = raw.hasAnyData
            )

            DailyAnalytics(
                date = raw.date,
                recoveryPct = recoveryPct,
                recoveryZone = zone,
                recoverySignalsNote = signalsNote,
                strainScore = raw.strainScore,
                strainZoneMinutes = raw.zoneMinutes,
                stressScore = stressScore,
                stressLabel = stressLabel,
                hourlyStressTimeline = stressTimeline,
                hourlyHrTimeline = raw.hourlyHrTimeline,
                sleepPerfPct = sleepPerf,
                sleepEfficiencyPct = sleepEfficiency,
                sleepConsistencyPct = sleepConsistency,
                sleepTotalMin = raw.sleepTotalMin,
                sleepNeedMin = sleepNeed,
                deepMin = raw.deepMin,
                lightMin = raw.lightMin,
                otherMin = raw.otherMin,
                wakeCount = raw.wakeCount,
                sleepDownTime = raw.sleepDownTime,
                sleepUpTime = raw.sleepUpTime,
                sleepLine = raw.sleepLine,
                sleepSessions = raw.sleepSessions,
                workouts = raw.workouts,
                nutrition = raw.nutrition,
                rhrBpm = raw.rhrBpm,
                avgHrBpm = raw.avgHrBpm,
                maxHrBpm = raw.maxHrBpm,
                hrvMs = raw.hrvMs,
                spo2Avg = raw.spo2Avg,
                respRate = raw.respRate,
                skinTempC = raw.skinTempC,
                bpHighAvg = raw.bpHighAvg,
                bpLowAvg = raw.bpLowAvg,
                stepsTotal = raw.stepsTotal,
                caloriesTotal = raw.caloriesTotal,
                distanceKmTotal = raw.distanceKmTotal,
                coachHeadline = headline,
                coachAdvice = advice,
                targetStrainRange = targetRange
            )
        }

        val today = history.firstOrNull { it.date == todayStr } ?: history.first()
        val streak = rawDays.takeWhile { it.hasAnyData }.size
        val last7 = history.take(7)
        val weeklyPlan = WeeklyPlanProgress(
            greenRecoveryDays = last7.count { it.recoveryZone == RecoveryZone.GREEN && it.recoveryPct > 0 },
            greenGoal = 5,
            strainTargetDays = last7.count { it.strainScore >= 8.0 },
            strainGoal = 5,
            sleepGoalDays = last7.count { it.sleepPerfPct >= 80 },
            sleepGoal = 5
        )
        val healthspan = computeHealthspan(profile, history, baseRhr, baseHrv, baseSleepMin)
        val sleepPlanner = computeSleepPlanner(today, history, profile)
        val habitImpacts = computeHabitImpacts(history, journalByDate)
        val strengthPrs = computeStrengthPrs(dataset.workouts, today.recoveryZone)

        return AnalyticsSnapshot(
            activeMac = dataset.activeMac,
            streakDays = streak,
            today = today,
            history = history,
            baselineRhr = baseRhr,
            baselineHrv = baseHrv,
            baselineSleepMin = baseSleepMin,
            baselineTempC = baseTempC,
            baselineRespRate = baseResp,
            weeklyPlan = weeklyPlan,
            healthspan = healthspan,
            sleepPlanner = sleepPlanner,
            habitImpacts = habitImpacts,
            strengthPrs = strengthPrs,
            journalByDate = journalByDate,
            missingNewTables = dataset.missingNewTables
        )
    }

    fun answerCoachQuestion(question: String, snapshot: AnalyticsSnapshot): String {
        val q = question.lowercase(Locale.US)
        val today = snapshot.today
        return when {
            q.contains("recovery") || q.contains("ready") || q.contains("low") || q.contains("high") -> {
                val rhrDiff = if (today.rhrBpm > 0) today.rhrBpm - snapshot.baselineRhr.roundToInt() else 0
                "Your Recovery is ${today.recoveryPct}% (${today.recoveryZone.name}). " +
                    "RHR is ${if (today.rhrBpm > 0) "${today.rhrBpm} bpm (${if (rhrDiff <= 0) "$rhrDiff" else "+$rhrDiff"} vs baseline)" else "unavailable"}, " +
                    "HRV is ${if (today.hrvMs > 0) "${today.hrvMs} ms (base ${snapshot.baselineHrv.roundToInt()} ms)" else "awaiting overnight HRV"}, " +
                    "and Sleep Performance is ${today.sleepPerfPct}%. ${today.targetStrainRange}."
            }
            q.contains("hrv") || q.contains("habit") || q.contains("journal") -> {
                val best = snapshot.habitImpacts.maxByOrNull { it.recoveryDeltaPct }
                if (best != null) {
                    "Your strongest positive habit so far is ${best.tag} (${best.recoveryDeltaPct}% Recovery delta, ${best.hrvDeltaMs}ms HRV across ${best.sampleCount} days). Keep logging daily habits to sharpen this."
                } else {
                    "Your 30-day baseline HRV is ${snapshot.baselineHrv.roundToInt()} ms. Log journal tags over 2+ days to reveal exact habit-to-HRV impacts."
                }
            }
            q.contains("sleep") || q.contains("bed") || q.contains("shift") -> {
                val p = snapshot.sleepPlanner
                "Sleep Debt is ${p.sleepDebtMin}m. Tonight's Sleep Need is ${p.sleepNeedMin / 60}h ${p.sleepNeedMin % 60}m — aim for bed by ${p.targetBedtime} to wake at ${p.targetWakeTime}."
            }
            q.contains("strain") || q.contains("workout") || q.contains("train") -> {
                val prNote = snapshot.strengthPrs.firstOrNull()?.let { " Top Strength suggestion: ${it.exerciseName} → ${it.suggestion}." } ?: ""
                "Today's Strain is ${today.strainScore} / 21.0 (${today.targetStrainRange}).$prNote"
            }
            else -> {
                "Today: Recovery ${today.recoveryPct}%, Strain ${today.strainScore}, Sleep ${today.sleepPerfPct}% (${today.sleepTotalMin / 60}h ${today.sleepTotalMin % 60}m), Stress ${today.stressScore}/3.0. Pace of Aging: ${snapshot.healthspan.paceOfAging}x."
            }
        }
    }

    fun computeWorkoutStrain(avgHr: Int, durationMin: Int, profile: UserProfileSettings): Double {
        if (durationMin <= 0) return 0.0
        val effectiveHr = if (avgHr > 40) avgHr else 115
        val pct = effectiveHr / profile.maxHr.toDouble()
        val weight = when {
            pct >= 0.90 -> 14.0
            pct >= 0.80 -> 8.0
            pct >= 0.70 -> 4.0
            pct >= 0.60 -> 2.0
            else -> 1.2
        }
        val load = durationMin * weight
        val strain = 21.0 * (1.0 - exp(-load / 380.0))
        return ((strain * 10.0).roundToInt() / 10.0).coerceIn(0.2, 20.5)
    }

    fun toDailyScoreDtos(mac: String, history: List<DailyAnalytics>): List<DailyScoreDto> {
        if (mac.isBlank()) return emptyList()
        return history.map { d ->
            DailyScoreDto(
                deviceMac = mac,
                date = d.date,
                recoveryPct = d.recoveryPct,
                strainScore = d.strainScore,
                sleepPerfPct = d.sleepPerfPct,
                rhrBpm = d.rhrBpm,
                hrvMs = d.hrvMs,
                respRate = d.respRate,
                spo2Avg = d.spo2Avg,
                skinTempC = d.skinTempC,
                stepsTotal = d.stepsTotal,
                caloriesTotal = d.caloriesTotal
            )
        }
    }

    private fun parseClockMinutes(hhmm: String): Double? {
        if (!hhmm.contains(":")) return null
        val p = hhmm.split(":")
        val h = p.getOrNull(0)?.toIntOrNull() ?: return null
        val m = p.getOrNull(1)?.toIntOrNull() ?: return null
        return (h * 60 + m).toDouble()
    }

    private data class RawDay(
        val date: String,
        val hasAnyData: Boolean,
        val strainScore: Double,
        val zoneMinutes: List<Int>,
        val hourlyHrTimeline: List<Pair<String, Int>>,
        val healthOrdered: List<HealthSampleDto>,
        val sleepTotalMin: Int,
        val deepMin: Int,
        val lightMin: Int,
        val otherMin: Int,
        val wakeCount: Int,
        val sleepDownTime: String,
        val sleepUpTime: String,
        val sleepLine: String,
        val sleepSessions: List<SleepSessionDto>,
        val workouts: List<WorkoutDto>,
        val nutrition: NutritionLogDto,
        val rhrBpm: Int,
        val avgHrBpm: Int,
        val maxHrBpm: Int,
        val hrvMs: Int,
        val spo2Avg: Double,
        val respRate: Double,
        val skinTempC: Double,
        val bpHighAvg: Int,
        val bpLowAvg: Int,
        val stepsTotal: Int,
        val caloriesTotal: Double,
        val distanceKmTotal: Double
    )

    private fun extractRawDay(
        date: String,
        health: List<HealthSampleDto>,
        sleeps: List<SleepSessionDto>,
        hrvs: List<HrvSampleDto>,
        spo2s: List<Spo2SampleDto>,
        temps: List<TemperatureSampleDto>,
        workouts: List<WorkoutDto>,
        nutrition: NutritionLogDto,
        profile: UserProfileSettings
    ): RawDay {
        val orderedHealth = health.sortedBy { it.recordedAt }
        val validHrs = orderedHealth.map { it.heartRate }.filter { it in 35..220 }
        val sortedHrs = validHrs.sorted()
        val rhr = if (sortedHrs.isNotEmpty()) {
            val lowSliceCount = (sortedHrs.size * 0.12).roundToInt().coerceAtLeast(1)
            sortedHrs.take(lowSliceCount).average().roundToInt()
        } else {
            0
        }
        val avgHr = if (validHrs.isNotEmpty()) validHrs.average().roundToInt() else 0
        val maxHrObserved = maxOf(validHrs.maxOrNull() ?: 0, workouts.maxOfOrNull { it.maxHr } ?: 0)

        // Bucket HR by hour ("00".."23") for crisp 24h chart
        val hrTimeline = orderedHealth
            .filter { it.heartRate in 35..220 }
            .groupBy { it.recordedAt.takeLast(8).take(2) }
            .mapNotNull { (hour, list) ->
                if (hour.isBlank()) null else "$hour:00" to list.map { it.heartRate }.average().roundToInt()
            }
            .sortedBy { it.first }

        val userMaxHr = profile.maxHr.toDouble()
        val zones = IntArray(5)
        var weightedLoad = 0.0
        for (hr in validHrs) {
            val pct = hr / userMaxHr
            when {
                pct >= 0.90 -> { zones[4] += 5; weightedLoad += 5.0 * 14.0 }
                pct >= 0.80 -> { zones[3] += 5; weightedLoad += 5.0 * 8.0 }
                pct >= 0.70 -> { zones[2] += 5; weightedLoad += 5.0 * 4.0 }
                pct >= 0.60 -> { zones[1] += 5; weightedLoad += 5.0 * 2.0 }
                pct >= 0.50 -> { zones[0] += 5; weightedLoad += 5.0 * 1.0 }
            }
        }

        val stepsTotal = health.sumOf { it.steps.coerceAtLeast(0) }
        val workoutCalories = workouts.sumOf { it.calories }
        val caloriesTotal = health.sumOf { it.calories.coerceAtLeast(0.0) } + workoutCalories
        val distanceKmTotal = health.sumOf { it.distanceKm.coerceAtLeast(0.0) }

        val stepLoadFallback = (stepsTotal / 1000.0) * 18.0
        val workoutLoadBonus = workouts.sumOf { it.strainAdded * 24.0 }
        val effectiveLoad = maxOf(weightedLoad, stepLoadFallback * 0.7 + weightedLoad * 0.3) + workoutLoadBonus
        val strain = if (validHrs.isEmpty() && stepsTotal == 0 && workouts.isEmpty()) {
            0.0
        } else {
            val rawStrain = 21.0 * (1.0 - exp(-effectiveLoad / 420.0))
            ((rawStrain * 10.0).roundToInt() / 10.0).coerceIn(0.0, 21.0)
        }

        val orderedSleeps = sleeps.sortedByDescending { it.totalMin }
        val primarySleep = orderedSleeps.firstOrNull()
        val sleepTotalMin = sleeps.sumOf { it.totalMin }
        val deepMin = sleeps.sumOf { it.deepMin }
        val lightMin = sleeps.sumOf { it.lightMin }
        val otherMin = sleeps.sumOf { it.otherMin }
        val wakeCount = sleeps.sumOf { it.wakeCount }

        val hrvVals = hrvs.map { it.hrvValue }.filter { it > 0 }
        val hrvScores = hrvs.map { it.dayScore }.filter { it > 0 }
        val spo2HrvVars = spo2s.map { it.hrVariation }.filter { it > 0 }
        val hrvMs = when {
            hrvVals.isNotEmpty() -> hrvVals.average().roundToInt()
            hrvScores.isNotEmpty() -> hrvScores.average().roundToInt()
            spo2HrvVars.isNotEmpty() -> spo2HrvVars.average().roundToInt()
            else -> 0
        }

        val spo2Vals = spo2s.map { it.spo2Value }.filter { it in 70..100 }
        val spo2Avg = if (spo2Vals.isNotEmpty()) ((spo2Vals.average() * 10.0).roundToInt() / 10.0) else 0.0

        val respVals = spo2s.map { it.respirationRate }.filter { it in 6..40 }
        val respRate = if (respVals.isNotEmpty()) ((respVals.average() * 10.0).roundToInt() / 10.0) else 0.0

        // Skin Temperature: prefer dedicated temperatureSamples (populated from OriginData.baseTemperature/temperature + TemptureData + Spot Check)
        val dedicatedTemps = temps.map { it.temperatureC }.filter { it in 25.0..43.0 }
        val dedicatedBaseTemps = temps.map { it.baseTemperatureC }.filter { it in 25.0..43.0 }
        val originTempOnes = health.mapNotNull { h ->
            when {
                h.tempOne in 250..430 -> h.tempOne / 10.0
                h.tempOne in 2500..4300 -> h.tempOne / 100.0
                h.tempOne in 25..43 -> h.tempOne.toDouble()
                else -> null
            }
        }
        val skinTempC = when {
            dedicatedTemps.isNotEmpty() -> (dedicatedTemps.average() * 10.0).roundToInt() / 10.0
            dedicatedBaseTemps.isNotEmpty() -> (dedicatedBaseTemps.average() * 10.0).roundToInt() / 10.0
            originTempOnes.isNotEmpty() -> (originTempOnes.average() * 10.0).roundToInt() / 10.0
            else -> 0.0
        }

        val bpHighs = health.map { it.bpHigh }.filter { it in 70..220 }
        val bpLows = health.map { it.bpLow }.filter { it in 40..140 }

        return RawDay(
            date = date,
            hasAnyData = health.isNotEmpty() || sleeps.isNotEmpty() || hrvs.isNotEmpty() ||
                spo2s.isNotEmpty() || temps.isNotEmpty() || workouts.isNotEmpty(),
            strainScore = strain,
            zoneMinutes = zones.toList(),
            hourlyHrTimeline = hrTimeline,
            healthOrdered = orderedHealth,
            sleepTotalMin = sleepTotalMin,
            deepMin = deepMin,
            lightMin = lightMin,
            otherMin = otherMin,
            wakeCount = wakeCount,
            sleepDownTime = primarySleep?.sleepDown?.takeLast(8)?.take(5) ?: "--:--",
            sleepUpTime = primarySleep?.sleepUp?.takeLast(8)?.take(5) ?: "--:--",
            sleepLine = primarySleep?.sleepLine.orEmpty(),
            sleepSessions = orderedSleeps,
            workouts = workouts.sortedByDescending { it.startedAt },
            nutrition = nutrition,
            rhrBpm = rhr,
            avgHrBpm = avgHr,
            maxHrBpm = maxHrObserved,
            hrvMs = hrvMs,
            spo2Avg = spo2Avg,
            respRate = respRate,
            skinTempC = skinTempC,
            bpHighAvg = if (bpHighs.isNotEmpty()) bpHighs.average().roundToInt() else 0,
            bpLowAvg = if (bpLows.isNotEmpty()) bpLows.average().roundToInt() else 0,
            stepsTotal = stepsTotal,
            caloriesTotal = (caloriesTotal * 10.0).roundToInt() / 10.0,
            distanceKmTotal = (distanceKmTotal * 100.0).roundToInt() / 100.0
        )
    }

    private fun computeRecovery(
        raw: RawDay,
        sleepPerfPct: Int,
        baseRhr: Double,
        baseHrv: Double,
        baseTempC: Double
    ): Pair<Int, String> {
        if (!raw.hasAnyData) return 0 to "No sensor data synced yet"

        var weightedScore = 0.0
        var totalWeight = 0.0
        val usedSignals = mutableListOf<String>()

        if (raw.hrvMs > 0) {
            val hrvRatio = (raw.hrvMs / baseHrv.coerceAtLeast(20.0))
            val hrvScore = (50.0 + (hrvRatio - 1.0) * 85.0).coerceIn(5.0, 100.0)
            weightedScore += hrvScore * 0.45
            totalWeight += 0.45
            usedSignals += "HRV"
        }

        if (raw.rhrBpm > 0) {
            val rhrDelta = baseRhr - raw.rhrBpm
            val rhrScore = (68.0 + rhrDelta * 4.5).coerceIn(10.0, 100.0)
            weightedScore += rhrScore * 0.25
            totalWeight += 0.25
            usedSignals += "RHR"
        }

        if (sleepPerfPct > 0) {
            weightedScore += sleepPerfPct * 0.20
            totalWeight += 0.20
            usedSignals += "Sleep"
        }

        if (raw.spo2Avg > 0.0) {
            val spo2Score = ((raw.spo2Avg - 90.0) / 8.0 * 100.0).coerceIn(20.0, 100.0)
            weightedScore += spo2Score * 0.05
            totalWeight += 0.05
            usedSignals += "SpO2"
        }

        if (raw.skinTempC in 25.0..43.0) {
            val tempDeviation = abs(raw.skinTempC - baseTempC)
            val tempScore = (100.0 - tempDeviation * 35.0).coerceIn(20.0, 100.0)
            weightedScore += tempScore * 0.05
            totalWeight += 0.05
            usedSignals += "Temp"
        }

        if (totalWeight <= 0.0) return 0 to "Waiting for biometrics"
        val finalPct = (weightedScore / totalWeight).roundToInt().coerceIn(1, 100)
        val note = if (raw.hrvMs == 0) {
            "${usedSignals.joinToString(" + ")} (awaiting overnight HRV)"
        } else {
            usedSignals.joinToString(" + ")
        }
        return finalPct to note
    }

    private fun computeStress(
        raw: RawDay,
        baseRhr: Double,
        baseHrv: Double
    ): Triple<Double, String, List<Pair<String, Double>>> {
        if (raw.avgHrBpm <= 0) return Triple(0.0, "No data", emptyList())

        // Motion-filtered stress timeline (buckets with low step movement but elevated HR -> higher non-exercise stress)
        val timeline = raw.healthOrdered
            .filter { it.heartRate in 35..220 }
            .groupBy { it.recordedAt.takeLast(8).take(2) }
            .mapNotNull { (hour, samples) ->
                if (hour.isBlank()) null else {
                    val avgH = samples.map { it.heartRate }.average()
                    val avgSteps = samples.map { it.steps }.average()
                    // Filter out high-motion exertion from pure physiological stress
                    val motionDiscount = if (avgSteps > 180) 0.55 else 1.0
                    val s = (((avgH - baseRhr) / 26.0) * motionDiscount + 0.35).coerceIn(0.1, 3.0)
                    "$hour:00" to ((s * 10.0).roundToInt() / 10.0)
                }
            }
            .sortedBy { it.first }

        val hrElevation = ((raw.avgHrBpm - baseRhr) / 30.0).coerceIn(0.0, 2.2)
        val hrvFactor = if (raw.hrvMs > 0) ((baseHrv - raw.hrvMs) / baseHrv.coerceAtLeast(20.0)).coerceIn(-0.4, 0.8) else 0.2
        val rawStress = (hrElevation + hrvFactor + 0.35).coerceIn(0.1, 3.0)
        val rounded = (rawStress * 10.0).roundToInt() / 10.0
        val label = when {
            rounded < 1.0 -> "Low"
            rounded < 2.0 -> "Medium"
            else -> "High"
        }
        return Triple(rounded, label, timeline)
    }

    private fun computeHealthspan(
        profile: UserProfileSettings,
        history: List<DailyAnalytics>,
        baseRhr: Double,
        baseHrv: Double,
        baseSleepMin: Double
    ): HealthspanSummary {
        val activeDays = history.filter { it.rhrBpm > 0 || it.sleepTotalMin > 0 }
        if (activeDays.isEmpty()) {
            return HealthspanSummary(
                chronologicalAge = profile.age,
                biologicalAge = profile.age.toDouble(),
                paceOfAging = 1.0,
                summaryNote = "Sync 3+ days to calculate Pace of Aging"
            )
        }
        val rhrShift = (baseRhr - 62.0) * 0.14
        val hrvShift = if (baseHrv > 0) (52.0 - baseHrv) * 0.07 else 0.0
        val sleepShift = ((450.0 - baseSleepMin) / 60.0) * 0.8
        val avgStrain = activeDays.map { it.strainScore }.average()
        val fitnessShift = (10.0 - avgStrain) * 0.12

        val ageDelta = (rhrShift + hrvShift + sleepShift + fitnessShift).coerceIn(-7.0, 7.0)
        val bioAge = ((profile.age + ageDelta) * 10.0).roundToInt() / 10.0
        val pace = (1.0 + ageDelta / 15.0).coerceIn(0.6, 1.4)
        val paceRounded = (pace * 10.0).roundToInt() / 10.0
        val note = if (ageDelta <= -0.5) {
            "Your cardiovascular fitness & recovery trend younger than your chronological age."
        } else if (ageDelta >= 0.5) {
            "Prioritize sleep consistency and aerobic conditioning to lower your Pace of Aging."
        } else {
            "Tracking right on pace with your chronological age."
        }
        return HealthspanSummary(
            chronologicalAge = profile.age,
            biologicalAge = bioAge,
            paceOfAging = paceRounded,
            summaryNote = note
        )
    }

    private fun computeSleepPlanner(
        today: DailyAnalytics,
        history: List<DailyAnalytics>,
        profile: UserProfileSettings
    ): SleepPlannerRecommendation {
        val recentSleeps = history.filter { it.sleepTotalMin > 120 }.take(5)
        val avgActual = if (recentSleeps.isNotEmpty()) recentSleeps.map { it.sleepTotalMin }.average().roundToInt() else profile.sleepGoalMinutes
        val debt = (profile.sleepGoalMinutes - avgActual).coerceIn(0, 120)
        val totalNeed = (profile.sleepGoalMinutes + (today.strainScore * 3.5).roundToInt() + (debt / 2)).coerceIn(390, 600)

        val wakeStr = history.firstOrNull { it.sleepUpTime != "--:--" }?.sleepUpTime ?: "11:00"
        val wakeParts = wakeStr.split(":")
        val wakeH = wakeParts.getOrNull(0)?.toIntOrNull() ?: 11
        val wakeM = wakeParts.getOrNull(1)?.toIntOrNull() ?: 0
        val wakeTotalMin = wakeH * 60 + wakeM
        val bedTotalMin = ((wakeTotalMin - totalNeed) % 1440 + 1440) % 1440
        val bedStr = String.format(Locale.US, "%02d:%02d", bedTotalMin / 60, bedTotalMin % 60)

        return SleepPlannerRecommendation(
            sleepNeedMin = totalNeed,
            sleepDebtMin = debt,
            targetBedtime = bedStr,
            targetWakeTime = wakeStr,
            coachNote = if (debt > 30) {
                "Sleep debt of ${debt}m detected. Aim for bed by $bedStr to hit ${totalNeed / 60}h ${totalNeed % 60}m."
            } else {
                "Recommended bedtime $bedStr for full ${totalNeed / 60}h ${totalNeed % 60}m recovery."
            }
        )
    }

    private fun computeHabitImpacts(
        history: List<DailyAnalytics>,
        journals: Map<String, DailyJournalDto>
    ): List<HabitImpact> {
        if (history.size < 2) return emptyList()
        val builtInExtractors: Map<String, (DailyJournalDto) -> Boolean> = linkedMapOf(
            "Caffeine" to { it.caffeine },
            "Alcohol" to { it.alcohol },
            "Late Meal" to { it.lateMeal },
            "Hydrated" to { it.hydration },
            "Creatine" to { it.creatine },
            "High Stress" to { it.highStress }
        )
        val customTags = journals.values.flatMap { it.customTags }.distinct()
        val allTagNames = builtInExtractors.keys + customTags
        val impacts = mutableListOf<HabitImpact>()

        allTagNames.forEach { tag ->
            val withTag = mutableListOf<DailyAnalytics>()
            val withoutTag = mutableListOf<DailyAnalytics>()
            history.forEach { day ->
                val journal = journals[day.date]
                if (day.recoveryPct > 0 && journal != null) {
                    val hasTag = builtInExtractors[tag]?.invoke(journal) ?: journal.customTags.contains(tag)
                    if (hasTag) withTag += day else withoutTag += day
                }
            }
            if (withTag.isNotEmpty() && withoutTag.isNotEmpty()) {
                val recDelta = (withTag.map { it.recoveryPct }.average() - withoutTag.map { it.recoveryPct }.average()).roundToInt()
                val hrvWith = withTag.map { it.hrvMs }.filter { it > 0 }
                val hrvWithout = withoutTag.map { it.hrvMs }.filter { it > 0 }
                val hrvDelta = if (hrvWith.isNotEmpty() && hrvWithout.isNotEmpty()) {
                    (hrvWith.average() - hrvWithout.average()).roundToInt()
                } else 0
                impacts += HabitImpact(tag = tag, sampleCount = withTag.size, recoveryDeltaPct = recDelta, hrvDeltaMs = hrvDelta)
            }
        }
        return impacts.sortedByDescending { abs(it.recoveryDeltaPct) }
    }

    private fun computeStrengthPrs(workouts: List<WorkoutDto>, todayZone: RecoveryZone): List<ExercisePrSummary> {
        val grouped = workouts.flatMap { it.exercises }.groupBy { it.name.trim() }.filterKeys { it.isNotBlank() }
        return grouped.map { (name, entries) ->
            val bestWeight = entries.maxOfOrNull { it.weightKg } ?: 0.0
            val bestRepsAtMax = entries.filter { it.weightKg == bestWeight }.maxOfOrNull { it.reps } ?: 0
            val suggestion = when (todayZone) {
                RecoveryZone.GREEN -> "Primed: try ${bestWeight + 2.5} kg × $bestRepsAtMax reps"
                RecoveryZone.YELLOW -> "Steady: repeat $bestWeight kg × $bestRepsAtMax reps"
                RecoveryZone.RED -> "Deload: drop 15% (${((bestWeight * 0.85) * 2).roundToInt() / 2.0} kg)"
            }
            ExercisePrSummary(
                exerciseName = name,
                bestWeightKg = bestWeight,
                bestReps = bestRepsAtMax,
                suggestion = suggestion
            )
        }.sortedByDescending { it.bestWeightKg }
    }

    private fun coachCopy(
        zone: RecoveryZone,
        recoveryPct: Int,
        strain: Double,
        sleepPerf: Int,
        hasAnyData: Boolean
    ): Triple<String, String, String> {
        if (!hasAnyData) {
            return Triple(
                "Ready to Sync",
                "Slide down to refresh or connect your E500 to load Recovery, Strain, and Sleep insights.",
                "Target: --"
            )
        }
        return when (zone) {
            RecoveryZone.GREEN -> Triple(
                "Primed to Perform ($recoveryPct%)",
                "Physiology is recovered. Ideal day to push cardiovascular strain or aim for progressive overload.",
                "Target 14.0 – 18.0"
            )
            RecoveryZone.YELLOW -> Triple(
                "Moderate Readiness ($recoveryPct%)",
                if (sleepPerf < 75) "Maintain steady aerobic work today and prioritize extra sleep tonight."
                else "Balanced baseline. Train at moderate intensity without overreaching.",
                "Target 9.0 – 13.5"
            )
            RecoveryZone.RED -> Triple(
                "Focus on Recovery ($recoveryPct%)",
                if (strain > 10.0) "Strain is elevated on low recovery. Shift to mobility, hydration, and earlier rest."
                else "Keep strain light today — focus on hydration, nutrition, and sleep.",
                "Target 0.0 – 8.0"
            )
        }
    }
}

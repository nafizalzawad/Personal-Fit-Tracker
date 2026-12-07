package com.loopband.app

import com.loopband.app.analytics.RecoveryZone
import com.loopband.app.analytics.WhoopAnalyticsEngine
import com.loopband.app.cloud.CloudDataset
import com.loopband.app.cloud.DailyJournalDto
import com.loopband.app.cloud.HealthSampleDto
import com.loopband.app.cloud.HrvSampleDto
import com.loopband.app.cloud.SleepSessionDto
import com.loopband.app.cloud.Spo2SampleDto
import com.loopband.app.cloud.StrengthExerciseEntry
import com.loopband.app.cloud.TemperatureSampleDto
import com.loopband.app.cloud.UserProfileSettings
import com.loopband.app.cloud.WorkoutDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WhoopAnalyticsEngineTest {

    @Test
    fun computesRecoveryStrainStressHealthspanAndCorrelations() {
        val mac = "A6:3E:99:B5:27:54"
        val date = "2026-12-07"
        val prevDate = "2026-12-06"

        val health = listOf(
            HealthSampleDto(mac, "$date 02:00:00", date, heartRate = 52, steps = 0, calories = 5.0, distanceKm = 0.0, bpHigh = 112, bpLow = 72, tempOne = 364, tempTwo = 0, wearState = 1),
            HealthSampleDto(mac, "$date 03:00:00", date, heartRate = 54, steps = 0, calories = 5.0, distanceKm = 0.0, bpHigh = 110, bpLow = 70, tempOne = 365, tempTwo = 0, wearState = 1),
            HealthSampleDto(mac, "$date 10:00:00", date, heartRate = 156, steps = 650, calories = 55.0, distanceKm = 0.6, bpHigh = 128, bpLow = 80, tempOne = 368, tempTwo = 0, wearState = 1),
            HealthSampleDto(mac, "$date 10:05:00", date, heartRate = 162, steps = 700, calories = 62.0, distanceKm = 0.7, bpHigh = 130, bpLow = 82, tempOne = 368, tempTwo = 0, wearState = 1),
            HealthSampleDto(mac, "$date 10:10:00", date, heartRate = 165, steps = 720, calories = 64.0, distanceKm = 0.7, bpHigh = 132, bpLow = 82, tempOne = 368, tempTwo = 0, wearState = 1),
            HealthSampleDto(mac, "$prevDate 03:00:00", prevDate, heartRate = 66, steps = 2000, calories = 100.0, distanceKm = 1.5, bpHigh = 118, bpLow = 76, tempOne = 365, tempTwo = 0, wearState = 1)
        )

        val sleeps = listOf(
            SleepSessionDto(mac, date, "$date 03:00:00", "$date 11:00:00", totalMin = 480, deepMin = 110, lightMin = 280, otherMin = 90, wakeCount = 1, sleepQuality = 3, sleepLine = "11223311"),
            SleepSessionDto(mac, prevDate, "$prevDate 03:30:00", "$prevDate 09:30:00", totalMin = 360, deepMin = 60, lightMin = 250, otherMin = 50, wakeCount = 3, sleepQuality = 2, sleepLine = "111211")
        )

        val hrvs = listOf(
            HrvSampleDto(mac, "$date 04:00:00", date, hrvValue = 72, dayScore = 75, ratesCsv = "54,52", tempOne = 364),
            HrvSampleDto(mac, "$prevDate 04:00:00", prevDate, hrvValue = 44, dayScore = 44, ratesCsv = "66,65", tempOne = 365)
        )

        val spo2s = listOf(
            Spo2SampleDto(mac, "$date 04:00:00", date, spo2Value = 98, heartRate = 53, respirationRate = 15, cardiacLoad = 12, hrVariation = 70, tempOne = 364)
        )

        val temps = listOf(
            TemperatureSampleDto(mac, "$date 04:00:00", date, temperatureC = 36.4, baseTemperatureC = 36.4)
        )

        val journals = listOf(
            DailyJournalDto(mac, prevDate, hydration = true, customTags = listOf("Magnesium")),
            DailyJournalDto(mac, date, alcohol = true)
        )

        val workouts = listOf(
            WorkoutDto(
                deviceMac = mac,
                date = date,
                startedAt = "$date 18:00:00",
                endedAt = "$date 18:45:00",
                activityType = "Strength Training",
                durationMin = 45,
                avgHr = 138,
                maxHr = 165,
                strainAdded = 9.2,
                calories = 420.0,
                exercises = listOf(StrengthExerciseEntry("Bench Press", 4, 8, 80.0))
            )
        )

        val snapshot = WhoopAnalyticsEngine.compute(
            CloudDataset(
                activeMac = mac,
                healthSamples = health,
                sleepSessions = sleeps,
                hrvSamples = hrvs,
                spo2Samples = spo2s,
                temperatureSamples = temps,
                journals = journals,
                workouts = workouts
            ),
            UserProfileSettings(age = 28, sleepGoalMinutes = 480)
        )

        val day = snapshot.history.first { it.date == date }
        assertEquals(52, day.rhrBpm)
        assertEquals(72, day.hrvMs)
        assertEquals(98.0, day.spo2Avg, 0.1)
        assertEquals(15.0, day.respRate, 0.1)
        assertEquals(36.4, day.skinTempC, 0.1)
        assertEquals(2070, day.stepsTotal)
        assertTrue("Expected high recovery, got ${day.recoveryPct}", day.recoveryPct >= 70)
        assertEquals(RecoveryZone.GREEN, day.recoveryZone)
        assertTrue("Expected workout-boosted strain, got ${day.strainScore}", day.strainScore > 7.0)
        assertTrue("Expected stress in 0.1..3.0", day.stressScore in 0.1..3.0)
        assertEquals("11:00", snapshot.sleepPlanner.targetWakeTime)
        assertTrue("Expected habit impacts", snapshot.habitImpacts.isNotEmpty())
        assertEquals(1, snapshot.strengthPrs.size)
        assertEquals("Bench Press", snapshot.strengthPrs.first().exerciseName)
        assertTrue(snapshot.strengthPrs.first().suggestion.contains("82.5"))
        assertTrue("Expected streak >= 1", snapshot.streakDays >= 1)
        assertTrue("Expected non-empty HR timeline", day.hourlyHrTimeline.isNotEmpty())
        assertTrue("Expected green day in weeklyPlan", snapshot.weeklyPlan.greenRecoveryDays >= 1)
        assertTrue("Expected sleepEfficiencyPct > 0", day.sleepEfficiencyPct > 0)

        val coachRecAnswer = WhoopAnalyticsEngine.answerCoachQuestion("Why is my recovery today?", snapshot)
        assertTrue(coachRecAnswer.contains("Recovery"))
        val coachHrvAnswer = WhoopAnalyticsEngine.answerCoachQuestion("Which habit improves my HRV?", snapshot)
        assertTrue(coachHrvAnswer.contains("HRV"))
    }

    @Test
    fun fallsBackToBaseTemperatureWhenSkinTempZero() {
        val mac = "A6:3E:99:B5:27:54"
        val date = "2026-12-07"
        val snapshot = WhoopAnalyticsEngine.compute(
            CloudDataset(
                activeMac = mac,
                temperatureSamples = listOf(
                    TemperatureSampleDto(mac, "$date 05:00:00", date, temperatureC = 0.0, baseTemperatureC = 36.6)
                )
            ),
            UserProfileSettings()
        )
        val day = snapshot.history.first { it.date == date }
        assertEquals(36.6, day.skinTempC, 0.05)
    }

    @Test
    fun handlesEmptyDatasetSafely() {
        val snapshot = WhoopAnalyticsEngine.compute(CloudDataset(), UserProfileSettings())
        assertEquals(0, snapshot.today.recoveryPct)
        assertEquals(0.0, snapshot.today.strainScore, 0.01)
        assertEquals(0, snapshot.today.sleepPerfPct)
        assertEquals(0.0, snapshot.today.stressScore, 0.01)
    }
}

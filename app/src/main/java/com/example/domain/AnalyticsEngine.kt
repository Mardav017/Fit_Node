package com.example.domain

import com.example.data.ExerciseCatalog
import com.example.data.PersonalRecord
import com.example.data.PrType
import com.example.data.RecommendationKind
import com.example.data.SetType
import com.example.data.SmartRecommendation
import com.example.data.UserProfile
import com.example.data.WorkoutRecord
import com.example.data.WorkoutSet
import com.example.data.WorkoutStatus
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

enum class DateRangeFilter(val label: String, val days: Int?) {
    DAYS_7("7D", 7),
    DAYS_30("30D", 30),
    DAYS_90("90D", 90),
    MONTHS_6("6M", 180),
    YEAR_1("1Y", 365),
    ALL_TIME("All", null)
}

data class OverviewMetrics(
    val totalWorkouts: Int,
    val totalDurationSeconds: Long,
    val totalVolumeKg: Double,
    val totalSets: Long,
    val avgDurationSeconds: Long,
    val weeklyFrequency: Double,
    val consistencyPercent: Int,
    val currentStreakWeeks: Int,
    val workoutsThisWeek: Int,
    val volumeThisWeekKg: Double
)

data class ExerciseSessionPoint(
    val dateMillis: Long,
    val maxWeightKg: Double,
    val bestReps: Long,
    val totalVolumeKg: Double,
    val bestEst1RmKg: Double,
    val bestSetLabel: String
)

data class ExerciseBestStats(
    val heaviestWeightKg: Double,
    val bestReps: Long,
    val bestRepsWeightKg: Double,
    val highestSessionVolumeKg: Double,
    val bestEst1RmKg: Double
)

data class ChartDataPoint(
    val label: String,
    val value: Double,
    val secondaryLabel: String = ""
)

object AnalyticsEngine {

    const val KG_TO_LBS = 2.20462262

    fun displayWeight(weightKg: Double, unit: String): Double {
        val raw = if (unit == "lbs") weightKg * KG_TO_LBS else weightKg
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun toKg(displayValue: Double, unit: String): Double {
        val raw = if (unit == "lbs") displayValue / KG_TO_LBS else displayValue
        return (raw * 100.0).roundToInt() / 100.0
    }

    fun formatWeight(weightKg: Double, unit: String): String {
        val v = displayWeight(weightKg, unit)
        val formatted = if (v % 1.0 == 0.0) v.toInt().toString() else String.format("%.1f", v)
        return "$formatted $unit"
    }

    fun formatVolume(volumeKg: Double, unit: String): String {
        val v = displayWeight(volumeKg, unit)
        return when {
            v >= 1000.0 -> String.format("%.1fk %s", v / 1000.0, unit)
            else -> "${v.roundToInt()} $unit"
        }
    }

    fun formatDuration(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    }

    fun formatDurationShort(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${max(1L, m)}m"
        }
    }

    // Epley Formula: Estimated 1RM = weight * (1 + reps / 30)
    fun estimate1Rm(weightKg: Double, reps: Long): Double {
        if (weightKg <= 0.0 || reps <= 0L) return 0.0
        if (reps == 1L) return weightKg
        val raw = weightKg * (1.0 + reps.toDouble() / 30.0)
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun completedWorkouts(workouts: List<WorkoutRecord>): List<WorkoutRecord> =
        workouts.filter { it.statusEnum() == WorkoutStatus.COMPLETED }
            .sortedByDescending { it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis }

    fun filterByRange(workouts: List<WorkoutRecord>, range: DateRangeFilter, nowMillis: Long = System.currentTimeMillis()): List<WorkoutRecord> {
        val completed = completedWorkouts(workouts)
        val days = range.days ?: return completed
        val cutoff = nowMillis - days.toLong() * 86_400_000L
        return completed.filter { (it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis) >= cutoff }
    }

    fun computeOverview(
        allWorkouts: List<WorkoutRecord>,
        range: DateRangeFilter,
        targetDaysPerWeek: Int = 4,
        nowMillis: Long = System.currentTimeMillis()
    ): OverviewMetrics {
        val completedAll = completedWorkouts(allWorkouts)
        val filtered = filterByRange(completedAll, range, nowMillis)

        val totalWorkouts = filtered.size
        val totalDuration = filtered.sumOf { it.durationSeconds }
        val totalVolume = filtered.sumOf { it.totalVolumeKg }
        val totalSets = filtered.sumOf { it.totalSets }
        val avgDuration = if (totalWorkouts > 0) totalDuration / totalWorkouts else 0L

        val spanDays = range.days?.toDouble() ?: run {
            if (filtered.size < 2) 7.0
            else {
                val oldest = filtered.minOf { it.startedAtMillis }
                max(7.0, (nowMillis - oldest) / 86_400_000.0)
            }
        }
        val weeks = max(1.0, spanDays / 7.0)
        val weeklyFreq = ((totalWorkouts / weeks) * 10.0).roundToInt() / 10.0
        val expectedWorkouts = max(1.0, weeks * targetDaysPerWeek)
        val consistency = ((totalWorkouts / expectedWorkouts) * 100.0).roundToInt().coerceIn(0, 100)

        val sevenDaysAgo = nowMillis - 7L * 86_400_000L
        val thisWeek = completedAll.filter { (it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis) >= sevenDaysAgo }
        val streak = computeWeeklyStreak(completedAll, nowMillis)

        return OverviewMetrics(
            totalWorkouts = totalWorkouts,
            totalDurationSeconds = totalDuration,
            totalVolumeKg = totalVolume,
            totalSets = totalSets,
            avgDurationSeconds = avgDuration,
            weeklyFrequency = weeklyFreq,
            consistencyPercent = consistency,
            currentStreakWeeks = streak,
            workoutsThisWeek = thisWeek.size,
            volumeThisWeekKg = thisWeek.sumOf { it.totalVolumeKg }
        )
    }

    private fun computeWeeklyStreak(completed: List<WorkoutRecord>, nowMillis: Long): Int {
        if (completed.isEmpty()) return 0
        var streak = 0
        val weekMs = 7L * 86_400_000L
        for (w in 0 until 52) {
            val end = nowMillis - w * weekMs
            val start = end - weekMs
            val hasWorkout = completed.any {
                val ts = it.completedAtMillis.takeIf { c -> c > 0 } ?: it.startedAtMillis
                ts in start..end
            }
            if (hasWorkout) streak++ else if (w > 0) break
        }
        return streak
    }

    fun weeklyActivityChart(workouts: List<WorkoutRecord>, unit: String, nowMillis: Long = System.currentTimeMillis()): List<ChartDataPoint> {
        val completed = completedWorkouts(workouts)
        val cal = Calendar.getInstance()
        val dayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val results = mutableListOf<ChartDataPoint>()
        for (offset in 6 downTo 0) {
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis - offset * 86_400_000L
            }
            val y = dayCal.get(Calendar.YEAR)
            val doy = dayCal.get(Calendar.DAY_OF_YEAR)
            val dayVol = completed.filter {
                cal.timeInMillis = it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis
                cal.get(Calendar.YEAR) == y && cal.get(Calendar.DAY_OF_YEAR) == doy
            }.sumOf { it.totalVolumeKg }
            val label = dayLabels[dayCal.get(Calendar.DAY_OF_WEEK) - 1]
            results.add(
                ChartDataPoint(
                    label = label,
                    value = displayWeight(dayVol, unit),
                    secondaryLabel = if (dayVol > 0) formatVolume(dayVol, unit) else "Rest"
                )
            )
        }
        return results
    }

    fun weeklyFrequencyChart(workouts: List<WorkoutRecord>, nowMillis: Long = System.currentTimeMillis()): List<ChartDataPoint> {
        val completed = completedWorkouts(workouts)
        val weekMs = 7L * 86_400_000L
        return (5 downTo 0).map { w ->
            val end = nowMillis - w * weekMs
            val start = end - weekMs
            val count = completed.count {
                val ts = it.completedAtMillis.takeIf { c -> c > 0 } ?: it.startedAtMillis
                ts in start..end
            }
            val label = if (w == 0) "Now" else "-${w}w"
            ChartDataPoint(label = label, value = count.toDouble(), secondaryLabel = "$count sessions")
        }
    }

    fun volumeOverTimeChart(workouts: List<WorkoutRecord>, unit: String): List<ChartDataPoint> {
        return workouts
            .sortedBy { it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis }
            .takeLast(12)
            .mapIndexed { idx, w ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = w.completedAtMillis.takeIf { ts -> ts > 0 } ?: w.startedAtMillis
                }
                val label = "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
                ChartDataPoint(
                    label = label,
                    value = displayWeight(w.totalVolumeKg, unit),
                    secondaryLabel = "${w.name}: ${formatVolume(w.totalVolumeKg, unit)}"
                )
            }
    }

    fun setsOverTimeChart(workouts: List<WorkoutRecord>): List<ChartDataPoint> {
        return workouts
            .sortedBy { it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis }
            .takeLast(12)
            .map { w ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = w.completedAtMillis.takeIf { ts -> ts > 0 } ?: w.startedAtMillis
                }
                val label = "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
                ChartDataPoint(
                    label = label,
                    value = w.totalSets.toDouble(),
                    secondaryLabel = "${w.totalSets} sets"
                )
            }
    }

    fun muscleGroupDistribution(workouts: List<WorkoutRecord>): List<ChartDataPoint> {
        val counts = mutableMapOf<String, Int>()
        workouts.forEach { w ->
            w.exercises.forEach { ex ->
                val workingSets = ex.sets.count { it.completed && it.setTypeEnum() != SetType.WARMUP }
                if (workingSets > 0) {
                    val m = ex.primaryMuscle.ifBlank {
                        ExerciseCatalog.findById(ex.exerciseId)?.primaryMuscle ?: "Other"
                    }
                    counts[m] = (counts[m] ?: 0) + workingSets
                }
            }
        }
        return counts.entries
            .sortedByDescending { it.value }
            .take(8)
            .map { ChartDataPoint(label = it.key, value = it.value.toDouble(), secondaryLabel = "${it.value} sets") }
    }

    fun exerciseHistoryPoints(
        workouts: List<WorkoutRecord>,
        exerciseId: String,
        unit: String
    ): List<ExerciseSessionPoint> {
        return completedWorkouts(workouts)
            .reversed() // chronological
            .mapNotNull { w ->
                val ex = w.exercises.firstOrNull { it.exerciseId == exerciseId } ?: return@mapNotNull null
                val doneSets = ex.sets.filter { it.completed && it.setTypeEnum() != SetType.WARMUP }
                if (doneSets.isEmpty()) return@mapNotNull null
                val maxW = doneSets.maxOf { it.weightKg }
                val bestReps = doneSets.maxOf { it.reps }
                val vol = doneSets.sumOf { it.weightKg * it.reps }
                val best1RmSet = doneSets.maxByOrNull { estimate1Rm(it.weightKg, it.reps) }
                val best1Rm = best1RmSet?.let { estimate1Rm(it.weightKg, it.reps) } ?: 0.0
                val bestLabel = best1RmSet?.let { "${formatWeight(it.weightKg, unit)} × ${it.reps}" } ?: "-"
                ExerciseSessionPoint(
                    dateMillis = w.completedAtMillis.takeIf { ts -> ts > 0 } ?: w.startedAtMillis,
                    maxWeightKg = maxW,
                    bestReps = bestReps,
                    totalVolumeKg = vol,
                    bestEst1RmKg = best1Rm,
                    bestSetLabel = bestLabel
                )
            }
    }

    fun exerciseBestStats(points: List<ExerciseSessionPoint>): ExerciseBestStats? {
        if (points.isEmpty()) return null
        val maxW = points.maxOf { it.maxWeightKg }
        val maxRepsPoint = points.maxByOrNull { it.bestReps }
        val maxVol = points.maxOf { it.totalVolumeKg }
        val max1Rm = points.maxOf { it.bestEst1RmKg }
        return ExerciseBestStats(
            heaviestWeightKg = maxW,
            bestReps = maxRepsPoint?.bestReps ?: 0L,
            bestRepsWeightKg = maxRepsPoint?.maxWeightKg ?: 0.0,
            highestSessionVolumeKg = maxVol,
            bestEst1RmKg = max1Rm
        )
    }

    fun previousPerformanceForExercise(
        workouts: List<WorkoutRecord>,
        exerciseId: String
    ): List<WorkoutSet> {
        val last = completedWorkouts(workouts)
            .firstOrNull { w -> w.exercises.any { it.exerciseId == exerciseId && it.sets.any { s -> s.completed } } }
            ?: return emptyList()
        return last.exercises.firstOrNull { it.exerciseId == exerciseId }
            ?.sets
            ?.filter { it.completed }
            .orEmpty()
    }

    /**
     * Checks if a newly completed set breaks any historical PR for that exercise.
     */
    fun detectSetPrs(
        exerciseId: String,
        exerciseName: String,
        set: WorkoutSet,
        historicalWorkouts: List<WorkoutRecord>,
        existingPrs: List<PersonalRecord>,
        workoutId: String,
        uid: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PersonalRecord> {
        if (!set.completed || set.setTypeEnum() == SetType.WARMUP || set.reps <= 0L) return emptyList()

        val pastSets = completedWorkouts(historicalWorkouts)
            .filter { it.id != workoutId }
            .flatMap { w -> w.exercises.filter { it.exerciseId == exerciseId }.flatMap { it.sets } }
            .filter { it.completed && it.setTypeEnum() != SetType.WARMUP }

        val prevMaxWeight = max(
            pastSets.maxOfOrNull { it.weightKg } ?: 0.0,
            existingPrs.filter { it.exerciseId == exerciseId && it.prTypeEnum() == PrType.MAX_WEIGHT }
                .maxOfOrNull { it.newValue } ?: 0.0
        )
        val prevMaxReps = max(
            (pastSets.maxOfOrNull { it.reps } ?: 0L).toDouble(),
            existingPrs.filter { it.exerciseId == exerciseId && it.prTypeEnum() == PrType.MAX_REPS }
                .maxOfOrNull { it.newValue } ?: 0.0
        )
        val prevMaxSetVol = max(
            pastSets.maxOfOrNull { it.weightKg * it.reps } ?: 0.0,
            existingPrs.filter { it.exerciseId == exerciseId && it.prTypeEnum() == PrType.MAX_SET_VOLUME }
                .maxOfOrNull { it.newValue } ?: 0.0
        )
        val prevEst1Rm = max(
            pastSets.maxOfOrNull { estimate1Rm(it.weightKg, it.reps) } ?: 0.0,
            existingPrs.filter { it.exerciseId == exerciseId && it.prTypeEnum() == PrType.EST_1RM }
                .maxOfOrNull { it.newValue } ?: 0.0
        )

        val achieved = mutableListOf<PersonalRecord>()
        if (set.weightKg > 0.0 && set.weightKg > prevMaxWeight) {
            achieved.add(
                PersonalRecord(
                    userId = uid,
                    exerciseId = exerciseId,
                    exerciseName = exerciseName,
                    recordType = PrType.MAX_WEIGHT.name,
                    newValue = set.weightKg,
                    previousValue = prevMaxWeight,
                    weightKg = set.weightKg,
                    reps = set.reps,
                    achievedAtMillis = nowMillis,
                    workoutId = workoutId,
                    demoData = false
                )
            )
        }
        val est1Rm = estimate1Rm(set.weightKg, set.reps)
        if (est1Rm > 0.0 && est1Rm > prevEst1Rm) {
            achieved.add(
                PersonalRecord(
                    userId = uid,
                    exerciseId = exerciseId,
                    exerciseName = exerciseName,
                    recordType = PrType.EST_1RM.name,
                    newValue = est1Rm,
                    previousValue = prevEst1Rm,
                    weightKg = set.weightKg,
                    reps = set.reps,
                    achievedAtMillis = nowMillis,
                    workoutId = workoutId,
                    demoData = false
                )
            )
        }
        val setVol = set.weightKg * set.reps
        if (setVol > 0.0 && setVol > prevMaxSetVol && achieved.none { it.prTypeEnum() == PrType.MAX_WEIGHT }) {
            achieved.add(
                PersonalRecord(
                    userId = uid,
                    exerciseId = exerciseId,
                    exerciseName = exerciseName,
                    recordType = PrType.MAX_SET_VOLUME.name,
                    newValue = setVol,
                    previousValue = prevMaxSetVol,
                    weightKg = set.weightKg,
                    reps = set.reps,
                    achievedAtMillis = nowMillis,
                    workoutId = workoutId,
                    demoData = false
                )
            )
        }
        if (set.weightKg == 0.0 && set.reps.toDouble() > prevMaxReps) {
            achieved.add(
                PersonalRecord(
                    userId = uid,
                    exerciseId = exerciseId,
                    exerciseName = exerciseName,
                    recordType = PrType.MAX_REPS.name,
                    newValue = set.reps.toDouble(),
                    previousValue = prevMaxReps,
                    weightKg = 0.0,
                    reps = set.reps,
                    achievedAtMillis = nowMillis,
                    workoutId = workoutId,
                    demoData = false
                )
            )
        }
        return achieved
    }

    /**
     * Rule-based Smart Workout Recommendations Engine (no AI API required).
     * Always provides clear reasoning and never auto-modifies user plans.
     */
    fun generateSmartRecommendations(
        workouts: List<WorkoutRecord>,
        profile: UserProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): List<SmartRecommendation> {
        val completed = completedWorkouts(workouts)
        val unit = profile.weightUnit
        val recommendations = mutableListOf<SmartRecommendation>()

        if (completed.isEmpty()) {
            recommendations.add(
                SmartRecommendation(
                    id = "rec_first",
                    kind = RecommendationKind.CONSISTENCY,
                    title = "Log your baseline session",
                    reasoning = "Complete your first workout so FitNode can analyze progressive overload, volume trends, and load targets."
                )
            )
            return recommendations
        }

        // 1. Progressive overload / maintain / deload per frequently performed exercise
        val exerciseIds = completed.flatMap { it.exercises }.map { it.exerciseId }.distinct()
        for (exId in exerciseIds) {
            val sessions = exerciseHistoryPoints(completed, exId, unit)
            if (sessions.size >= 2) {
                val latest = sessions.last()
                val previous = sessions[sessions.size - 2]
                val exName = completed.flatMap { it.exercises }.firstOrNull { it.exerciseId == exId }?.name ?: exId

                val volChange = if (previous.totalVolumeKg > 0.0) {
                    (latest.totalVolumeKg - previous.totalVolumeKg) / previous.totalVolumeKg
                } else 0.0

                when {
                    latest.maxWeightKg >= previous.maxWeightKg && latest.bestReps >= 8L && volChange >= 0.0 -> {
                        val bumpKg = if (unit == "lbs") toKg(5.0, "lbs") else 2.5
                        val nextWeight = formatWeight(latest.maxWeightKg + bumpKg, unit)
                        recommendations.add(
                            SmartRecommendation(
                                id = "rec_inc_$exId",
                                kind = RecommendationKind.INCREASE_LOAD,
                                title = "Increase $exName to $nextWeight",
                                reasoning = "You hit ${latest.bestSetLabel} with steady or rising volume (+${(volChange * 100).roundToInt()}%) across your last two sessions. Ready for a small progressive overload bump.",
                                relatedExerciseId = exId
                            )
                        )
                    }
                    volChange <= -0.15 -> {
                        val deloadKg = (latest.maxWeightKg * 0.9 / 2.5).roundToInt() * 2.5
                        recommendations.add(
                            SmartRecommendation(
                                id = "rec_deload_$exId",
                                kind = RecommendationKind.DELOAD,
                                title = "Consider reducing load on $exName",
                                reasoning = "Volume dropped ${(-volChange * 100).roundToInt()}% compared to your prior session. A light reset near ${formatWeight(deloadKg, unit)} can help clear fatigue.",
                                relatedExerciseId = exId
                            )
                        )
                    }
                    else -> {
                        if (recommendations.count { it.kind == RecommendationKind.MAINTAIN_LOAD } == 0) {
                            recommendations.add(
                                SmartRecommendation(
                                    id = "rec_hold_$exId",
                                    kind = RecommendationKind.MAINTAIN_LOAD,
                                    title = "Consolidate ${formatWeight(latest.maxWeightKg, unit)} on $exName",
                                    reasoning = "Performance is steady at ${latest.bestSetLabel}. Aim to add 1 extra clean rep before increasing weight.",
                                    relatedExerciseId = exId
                                )
                            )
                        }
                    }
                }
            }
            if (recommendations.size >= 3) break
        }

        // 2. Undertrained muscle group in last 14 days
        val last14Days = filterByRange(completed, DateRangeFilter.DAYS_30, nowMillis)
            .filter { (nowMillis - (it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis)) <= 14L * 86_400_000L }
        val muscleCounts = mutableMapOf<String, Int>()
        val coreGroups = listOf("Chest", "Back", "Shoulders", "Quadriceps", "Hamstrings", "Glutes", "Abs")
        coreGroups.forEach { muscleCounts[it] = 0 }
        last14Days.forEach { w ->
            w.exercises.forEach { ex ->
                val sets = ex.sets.count { it.completed && it.setTypeEnum() != SetType.WARMUP }
                if (ex.primaryMuscle in muscleCounts) {
                    muscleCounts[ex.primaryMuscle] = (muscleCounts[ex.primaryMuscle] ?: 0) + sets
                }
            }
        }
        val lowestMuscle = muscleCounts.entries.minByOrNull { it.value }
        if (lowestMuscle != null && lowestMuscle.value < 4) {
            recommendations.add(
                SmartRecommendation(
                    id = "rec_muscle_${lowestMuscle.key}",
                    kind = RecommendationKind.UNDERTRAINED_MUSCLE,
                    title = "Low training volume for ${lowestMuscle.key}",
                    reasoning = "Only ${lowestMuscle.value} working sets logged for ${lowestMuscle.key} in the past 14 days. Consider adding 2-3 focused sets this week."
                )
            )
        }

        // 3. Neglected exercise (>14 days since last performed)
        val neglected = exerciseIds.mapNotNull { exId ->
            val lastTs = completed.firstOrNull { w -> w.exercises.any { it.exerciseId == exId } }
                ?.let { it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis }
                ?: return@mapNotNull null
            val daysSince = ((nowMillis - lastTs) / 86_400_000L).toInt()
            if (daysSince >= 14) exId to daysSince else null
        }.maxByOrNull { it.second }

        if (neglected != null) {
            val exName = ExerciseCatalog.findById(neglected.first)?.name ?: neglected.first
            recommendations.add(
                SmartRecommendation(
                    id = "rec_neglected_${neglected.first}",
                    kind = RecommendationKind.NEGLECTED_EXERCISE,
                    title = "Revisit $exName",
                    reasoning = "You haven't logged $exName in ${neglected.second} days. Rotating it back helps maintain movement skill and strength.",
                    relatedExerciseId = neglected.first
                )
            )
        }

        // 4. Consistency or Repeat Last Workout
        val lastWorkout = completed.first()
        val daysSinceLast = ((nowMillis - (lastWorkout.completedAtMillis.takeIf { ts -> ts > 0 } ?: lastWorkout.startedAtMillis)) / 86_400_000L).toInt()
        if (daysSinceLast >= 4) {
            recommendations.add(
                SmartRecommendation(
                    id = "rec_gap",
                    kind = RecommendationKind.CONSISTENCY,
                    title = "Resume your weekly momentum",
                    reasoning = "It has been $daysSinceLast days since your last session (${lastWorkout.name}). Even a quick 35-minute session keeps your streak alive.",
                    actionLabel = "Repeat ${lastWorkout.name}",
                    relatedWorkoutId = lastWorkout.id
                )
            )
        } else {
            recommendations.add(
                SmartRecommendation(
                    id = "rec_repeat",
                    kind = RecommendationKind.REPEAT_WORKOUT,
                    title = "Repeat or progress ${lastWorkout.name}",
                    reasoning = "Last logged ${if (daysSinceLast == 0) "today" else "$daysSinceLast day(s) ago"} with ${lastWorkout.totalSets} sets and ${formatVolume(lastWorkout.totalVolumeKg, unit)} volume.",
                    actionLabel = "Repeat",
                    relatedWorkoutId = lastWorkout.id
                )
            )
        }

        return recommendations.take(5)
    }
}

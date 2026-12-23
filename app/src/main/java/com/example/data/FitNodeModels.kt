package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SetType(val code: String, val label: String) {
    NORMAL("N", "Working"),
    WARMUP("W", "Warm-up"),
    DROPSET("D", "Drop Set"),
    FAILURE("F", "Failure");

    companion object {
        fun fromRaw(raw: String?): SetType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

enum class WorkoutStatus {
    ACTIVE,
    PAUSED,
    COMPLETED;

    companion object {
        fun fromRaw(raw: String?): WorkoutStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMPLETED
    }
}

enum class PrType(val label: String) {
    MAX_WEIGHT("Heaviest Weight"),
    MAX_REPS("Max Reps"),
    MAX_SET_VOLUME("Best Set Volume"),
    EST_1RM("Estimated 1RM"),
    TOTAL_VOLUME("Exercise Volume");

    companion object {
        fun fromRaw(raw: String?): PrType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MAX_WEIGHT
    }
}

@Keep
@IgnoreExtraProperties
data class MuscleImpactEntry(
    val muscleId: String = "",
    val muscleName: String = "",
    val score: Long = 0L,
    val setsCount: Long = 0L,
    val primarySets: Long = 0L,
    val secondarySets: Long = 0L,
    val exercises: List<String> = emptyList(),
    val weightedVolumeKg: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "muscleId" to muscleId.take(40),
        "muscleName" to muscleName.take(60),
        "score" to score.coerceIn(0L, 100L),
        "setsCount" to setsCount.coerceIn(0L, 500L),
        "primarySets" to primarySets.coerceIn(0L, 500L),
        "secondarySets" to secondarySets.coerceIn(0L, 500L),
        "exercises" to exercises.take(25).map { it.take(100) },
        "weightedVolumeKg" to weightedVolumeKg.coerceIn(0.0, 2000000.0)
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Athlete",
    val photoUrl: String? = null,
    val age: Long? = null,
    val sex: String? = null,
    val fitnessGoal: String = "Build muscle",
    val fitnessGoals: List<String> = emptyList(),
    val experienceLevel: String = "Intermediate",
    val weightUnit: String = "kg",
    val heightUnit: String = "cm",
    val heightCm: Double = 0.0,
    val bodyWeightKg: Double = 0.0,
    val bmiValue: Double? = null,
    val bmiCategory: String? = null,
    val trainingDaysPerWeek: Long = 4L,
    val preferredDurationMin: Long = 60L,
    val equipmentAccess: List<String> = emptyList(),
    val preferredSplit: String? = null,
    val onboardingCompleted: Boolean? = null,
    val darkTheme: Boolean = true,
    val defaultRestSeconds: Long = 90L,
    val autoRestTimer: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val remindersEnabled: Boolean = false,
    val weekStartDay: String = "Monday",
    val trackedMetrics: List<String> = listOf("bodyWeightKg", "bodyFatPercent", "waistCm", "chestCm", "armsCm"),
    val favoriteExerciseIds: List<String> = emptyList(),
    val weeklySchedule: Map<String, String> = mapOf(
        "MON" to "REST",
        "TUE" to "REST",
        "WED" to "REST",
        "THU" to "REST",
        "FRI" to "REST",
        "SAT" to "REST",
        "SUN" to "REST"
    ),
    val demoSeeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun primaryGoalsDisplay(): List<String> =
        if (fitnessGoals.isNotEmpty()) fitnessGoals
        else listOfNotNull(fitnessGoal.takeIf { it.isNotBlank() })

    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "username" to username.ifBlank { "Athlete" }.take(60),
            "photoUrl" to photoUrl?.take(500),
            "age" to age?.coerceIn(13L, 120L),
            "sex" to sex?.takeIf { it.isNotBlank() }?.take(30),
            "fitnessGoal" to (fitnessGoals.firstOrNull() ?: fitnessGoal).ifBlank { "Build muscle" }.take(60),
            "fitnessGoals" to fitnessGoals.take(8).map { it.take(60) },
            "experienceLevel" to experienceLevel.ifBlank { "Intermediate" }.take(40),
            "weightUnit" to if (weightUnit == "lbs") "lbs" else "kg",
            "heightUnit" to if (heightUnit == "ft_in") "ft_in" else "cm",
            "heightCm" to heightCm.coerceIn(0.0, 300.0),
            "bodyWeightKg" to bodyWeightKg.coerceIn(0.0, 500.0),
            "bmiValue" to bmiValue?.coerceIn(0.0, 100.0),
            "bmiCategory" to bmiCategory?.takeIf { it.isNotBlank() }?.take(40),
            "trainingDaysPerWeek" to trainingDaysPerWeek.coerceIn(1L, 7L),
            "preferredDurationMin" to preferredDurationMin.coerceIn(15L, 240L),
            "equipmentAccess" to equipmentAccess.take(12).map { it.take(50) },
            "preferredSplit" to preferredSplit?.takeIf { it.isNotBlank() }?.take(60),
            "onboardingCompleted" to (onboardingCompleted ?: true),
            "darkTheme" to darkTheme,
            "defaultRestSeconds" to defaultRestSeconds.coerceIn(15L, 600L),
            "autoRestTimer" to autoRestTimer,
            "soundEnabled" to soundEnabled,
            "vibrationEnabled" to vibrationEnabled,
            "remindersEnabled" to remindersEnabled,
            "weekStartDay" to if (weekStartDay == "Sunday") "Sunday" else "Monday",
            "trackedMetrics" to trackedMetrics.take(12),
            "favoriteExerciseIds" to favoriteExerciseIds.take(250),
            "weeklySchedule" to weeklySchedule.entries.take(7).associate { it.key to it.value },
            "demoSeeded" to demoSeeded,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class WorkoutSet(
    val setId: String = "",
    val type: String = SetType.NORMAL.name,
    val weightKg: Double = 0.0,
    val reps: Long = 0L,
    val completed: Boolean = false,
    val completedAtMillis: Long = 0L,
    val prAchieved: Boolean = false
) {
    fun setTypeEnum(): SetType = SetType.fromRaw(type)

    fun toMap(): Map<String, Any> = mapOf(
        "setId" to setId,
        "type" to SetType.fromRaw(type).name,
        "weightKg" to weightKg.coerceIn(0.0, 2000.0),
        "reps" to reps.coerceIn(0L, 1000L),
        "completed" to completed,
        "completedAtMillis" to completedAtMillis.coerceAtLeast(0L),
        "prAchieved" to prAchieved
    )
}

@Keep
@IgnoreExtraProperties
data class WorkoutExercise(
    val exerciseId: String = "",
    val name: String = "",
    val primaryMuscle: String = "",
    val equipment: String = "",
    val order: Long = 0L,
    val restSeconds: Long = 90L,
    val notes: String = "",
    val sets: List<WorkoutSet> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "exerciseId" to exerciseId.take(128),
        "name" to name.take(100),
        "primaryMuscle" to primaryMuscle.take(50),
        "equipment" to equipment.take(50),
        "order" to order,
        "restSeconds" to restSeconds.coerceIn(15L, 600L),
        "notes" to notes.take(500),
        "sets" to sets.take(30).map { it.toMap() }
    )
}

@Keep
@IgnoreExtraProperties
data class WorkoutRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Workout",
    val routineId: String? = null,
    val startedAtMillis: Long = 0L,
    val completedAtMillis: Long = 0L,
    val durationSeconds: Long = 0L,
    val status: String = WorkoutStatus.COMPLETED.name,
    val totalSets: Long = 0L,
    val totalVolumeKg: Double = 0.0,
    val prCount: Long = 0L,
    val estimatedCalories: Long = 0L,
    val notes: String = "",
    val demoData: Boolean = false,
    val exercises: List<WorkoutExercise> = emptyList(),
    val muscleImpacts: List<MuscleImpactEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): WorkoutStatus = WorkoutStatus.fromRaw(status)

    fun recalculated(): WorkoutRecord {
        var setsCount = 0L
        var vol = 0.0
        var prs = 0L
        exercises.forEach { ex ->
            ex.sets.forEach { s ->
                if (s.completed) {
                    setsCount++
                    if (s.setTypeEnum() != SetType.WARMUP) {
                        vol += s.weightKg * s.reps
                    }
                    if (s.prAchieved) prs++
                }
            }
        }
        return copy(
            totalSets = setsCount,
            totalVolumeKg = vol,
            prCount = prs
        )
    }

    fun toCreateMap(uid: String): Map<String, Any> {
        val calc = recalculated()
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "name" to calc.name.ifBlank { "Workout" }.take(100),
            "routineId" to calc.routineId?.take(128),
            "startedAtMillis" to calc.startedAtMillis.coerceAtLeast(0L),
            "completedAtMillis" to calc.completedAtMillis.coerceAtLeast(0L),
            "durationSeconds" to calc.durationSeconds.coerceIn(0L, 86400L),
            "status" to calc.statusEnum().name,
            "totalSets" to calc.totalSets.coerceIn(0L, 500L),
            "totalVolumeKg" to calc.totalVolumeKg.coerceIn(0.0, 2000000.0),
            "prCount" to calc.prCount.coerceIn(0L, 200L),
            "estimatedCalories" to calc.estimatedCalories.coerceIn(0L, 10000L),
            "notes" to calc.notes.take(1000),
            "demoData" to calc.demoData,
            "exercises" to calc.exercises.take(40).map { it.toMap() },
            "muscleImpacts" to calc.muscleImpacts.take(25).map { it.toMap() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val calc = recalculated()
        val raw = mutableMapOf<String, Any?>(
            "name" to calc.name.ifBlank { "Workout" }.take(100),
            "routineId" to calc.routineId?.take(128),
            "startedAtMillis" to calc.startedAtMillis.coerceAtLeast(0L),
            "completedAtMillis" to calc.completedAtMillis.coerceAtLeast(0L),
            "durationSeconds" to calc.durationSeconds.coerceIn(0L, 86400L),
            "status" to calc.statusEnum().name,
            "totalSets" to calc.totalSets.coerceIn(0L, 500L),
            "totalVolumeKg" to calc.totalVolumeKg.coerceIn(0.0, 2000000.0),
            "prCount" to calc.prCount.coerceIn(0L, 200L),
            "estimatedCalories" to calc.estimatedCalories.coerceIn(0L, 10000L),
            "notes" to calc.notes.take(1000),
            "demoData" to calc.demoData,
            "exercises" to calc.exercises.take(40).map { it.toMap() },
            "muscleImpacts" to calc.muscleImpacts.take(25).map { it.toMap() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class RoutineExercise(
    val exerciseId: String = "",
    val name: String = "",
    val primaryMuscle: String = "",
    val equipment: String = "",
    val order: Long = 0L,
    val targetSets: Long = 3L,
    val targetReps: Long = 10L,
    val targetWeightKg: Double = 0.0,
    val restSeconds: Long = 90L,
    val notes: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "exerciseId" to exerciseId.take(128),
        "name" to name.take(100),
        "primaryMuscle" to primaryMuscle.take(50),
        "equipment" to equipment.take(50),
        "order" to order,
        "targetSets" to targetSets.coerceIn(1L, 20L),
        "targetReps" to targetReps.coerceIn(1L, 100L),
        "targetWeightKg" to targetWeightKg.coerceIn(0.0, 1000.0),
        "restSeconds" to restSeconds.coerceIn(15L, 600L),
        "notes" to notes.take(500)
    )
}

@Keep
@IgnoreExtraProperties
data class Routine(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Routine",
    val splitCategory: String = "Custom",
    val targetDays: List<String> = emptyList(),
    val targetSets: Long = 0L,
    val estimatedMinutes: Long = 45L,
    val notes: String = "",
    val demoData: Boolean = false,
    val exercises: List<RoutineExercise> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val totalSets = exercises.sumOf { it.targetSets }.coerceIn(0L, 200L)
        return mapOf(
            "userId" to uid,
            "name" to name.ifBlank { "Routine" }.take(100),
            "splitCategory" to splitCategory.ifBlank { "Custom" }.take(60),
            "targetDays" to targetDays.take(7),
            "targetSets" to totalSets,
            "estimatedMinutes" to estimatedMinutes.coerceIn(5L, 300L),
            "notes" to notes.take(1000),
            "demoData" to demoData,
            "exercises" to exercises.take(40).map { it.toMap() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(): Map<String, Any> {
        val totalSets = exercises.sumOf { it.targetSets }.coerceIn(0L, 200L)
        return mapOf(
            "name" to name.ifBlank { "Routine" }.take(100),
            "splitCategory" to splitCategory.ifBlank { "Custom" }.take(60),
            "targetDays" to targetDays.take(7),
            "targetSets" to totalSets,
            "estimatedMinutes" to estimatedMinutes.coerceIn(5L, 300L),
            "notes" to notes.take(1000),
            "demoData" to demoData,
            "exercises" to exercises.take(40).map { it.toMap() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CustomExercise(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val primaryMuscle: String = "Chest",
    val secondaryMuscles: List<String> = emptyList(),
    val equipment: String = "Barbell",
    val movementType: String = "Compound",
    val difficulty: String = "Intermediate",
    val startingPosition: String = "",
    val executionSteps: List<String> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val tips: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toExercise(): Exercise = Exercise(
        id = id,
        name = name,
        primaryMuscle = primaryMuscle,
        secondaryMuscles = secondaryMuscles,
        equipment = equipment,
        movementType = movementType,
        difficulty = difficulty,
        startingPosition = startingPosition,
        executionSteps = executionSteps,
        commonMistakes = commonMistakes,
        tips = tips,
        custom = true
    )

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.ifBlank { "Custom Exercise" }.take(100),
        "primaryMuscle" to primaryMuscle.ifBlank { "Full body" }.take(50),
        "secondaryMuscles" to secondaryMuscles.take(8),
        "equipment" to equipment.ifBlank { "Bodyweight" }.take(50),
        "movementType" to if (movementType == "Isolation") "Isolation" else "Compound",
        "difficulty" to if (difficulty in listOf("Beginner", "Intermediate", "Advanced")) difficulty else "Intermediate",
        "startingPosition" to startingPosition.take(500),
        "executionSteps" to executionSteps.take(15),
        "commonMistakes" to commonMistakes.take(10),
        "tips" to tips.take(10),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.ifBlank { "Custom Exercise" }.take(100),
        "primaryMuscle" to primaryMuscle.ifBlank { "Full body" }.take(50),
        "secondaryMuscles" to secondaryMuscles.take(8),
        "equipment" to equipment.ifBlank { "Bodyweight" }.take(50),
        "movementType" to if (movementType == "Isolation") "Isolation" else "Compound",
        "difficulty" to if (difficulty in listOf("Beginner", "Intermediate", "Advanced")) difficulty else "Intermediate",
        "startingPosition" to startingPosition.take(500),
        "executionSteps" to executionSteps.take(15),
        "commonMistakes" to commonMistakes.take(10),
        "tips" to tips.take(10),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class Exercise(
    val id: String,
    val name: String,
    val primaryMuscle: String,
    val secondaryMuscles: List<String>,
    val equipment: String,
    val movementType: String, // Compound | Isolation
    val difficulty: String, // Beginner | Intermediate | Advanced
    val startingPosition: String,
    val executionSteps: List<String>,
    val commonMistakes: List<String>,
    val tips: List<String>,
    val custom: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class BodyMeasurement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateMillis: Long = 0L,
    val bodyWeightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val armsCm: Double? = null,
    val thighsCm: Double? = null,
    val calvesCm: Double? = null,
    val photoUri: String? = null,
    val notes: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "dateMillis" to dateMillis.coerceAtLeast(1L),
            "bodyWeightKg" to bodyWeightKg?.coerceIn(0.0, 500.0),
            "bodyFatPercent" to bodyFatPercent?.coerceIn(0.0, 80.0),
            "chestCm" to chestCm?.coerceIn(0.0, 300.0),
            "waistCm" to waistCm?.coerceIn(0.0, 300.0),
            "hipsCm" to hipsCm?.coerceIn(0.0, 300.0),
            "armsCm" to armsCm?.coerceIn(0.0, 150.0),
            "thighsCm" to thighsCm?.coerceIn(0.0, 200.0),
            "calvesCm" to calvesCm?.coerceIn(0.0, 150.0),
            "photoUri" to photoUri?.take(1000),
            "notes" to notes.take(500),
            "demoData" to demoData,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class PersonalRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val recordType: String = PrType.MAX_WEIGHT.name,
    val newValue: Double = 0.0,
    val previousValue: Double = 0.0,
    val weightKg: Double = 0.0,
    val reps: Long = 0L,
    val achievedAtMillis: Long = 0L,
    val workoutId: String = "",
    val demoData: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun prTypeEnum(): PrType = PrType.fromRaw(recordType)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "exerciseId" to exerciseId.ifBlank { "unknown" }.take(128),
        "exerciseName" to exerciseName.ifBlank { "Exercise" }.take(100),
        "recordType" to prTypeEnum().name,
        "newValue" to newValue.coerceIn(0.0, 2000000.0),
        "previousValue" to previousValue.coerceIn(0.0, 2000000.0),
        "weightKg" to weightKg.coerceIn(0.0, 2000.0),
        "reps" to reps.coerceIn(0L, 1000L),
        "achievedAtMillis" to achievedAtMillis.coerceAtLeast(1L),
        "workoutId" to workoutId.take(128),
        "demoData" to demoData,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class RecommendationKind {
    INCREASE_LOAD,
    MAINTAIN_LOAD,
    DELOAD,
    UNDERTRAINED_MUSCLE,
    NEGLECTED_EXERCISE,
    CONSISTENCY,
    REPEAT_WORKOUT
}

data class SmartRecommendation(
    val id: String,
    val kind: RecommendationKind,
    val title: String,
    val reasoning: String,
    val actionLabel: String? = null,
    val relatedExerciseId: String? = null,
    val relatedWorkoutId: String? = null
)

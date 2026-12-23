package com.example.domain

import com.example.data.ExerciseCatalog
import com.example.data.MuscleImpactEntry
import com.example.data.SetType
import com.example.data.UserProfile
import com.example.data.WorkoutExercise
import com.example.data.WorkoutRecord
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class TrackedMuscle(
    val displayName: String,
    val shortName: String,
    val visibleFront: Boolean,
    val visibleBack: Boolean,
    val regionGroup: String // Push, Pull, Lower, Core
) {
    CHEST("Chest", "Chest", true, false, "Push"),
    FRONT_DELTS("Front Deltoids", "Front Delts", true, false, "Push"),
    SIDE_DELTS("Side Deltoids", "Side Delts", true, true, "Push"),
    REAR_DELTS("Rear Deltoids", "Rear Delts", false, true, "Pull"),
    BICEPS("Biceps", "Biceps", true, false, "Pull"),
    TRICEPS("Triceps", "Triceps", false, true, "Push"),
    FOREARMS("Forearms", "Forearms", true, true, "Pull"),
    UPPER_BACK("Upper Back", "Upper Back", false, true, "Pull"),
    TRAPS("Traps", "Traps", true, true, "Pull"),
    LATS("Lats", "Lats", false, true, "Pull"),
    LOWER_BACK("Lower Back", "Lower Back", false, true, "Pull"),
    ABS("Abs", "Abs", true, false, "Core"),
    OBLIQUES("Obliques", "Obliques", true, false, "Core"),
    GLUTES("Glutes", "Glutes", false, true, "Lower"),
    QUADS("Quadriceps", "Quads", true, false, "Lower"),
    HAMSTRINGS("Hamstrings", "Hamstrings", false, true, "Lower"),
    CALVES("Calves", "Calves", true, true, "Lower");

    companion object {
        fun fromId(id: String?): TrackedMuscle? =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
    }
}

data class BmiResult(
    val value: Double,
    val category: String,
    val summary: String
)

data class WeeklyMuscleStat(
    val muscle: TrackedMuscle,
    val score: Int, // 0..100 normalized weekly activation
    val weightedVolumeKg: Double,
    val effectiveSets: Double,
    val sessionsThisWeek: Int,
    val undertrained: Boolean
)

data class WeeklyMuscleAnalytics(
    val hasSufficientData: Boolean,
    val statusNote: String,
    val muscleStats: List<WeeklyMuscleStat>,
    val trainedThisWeek: List<WeeklyMuscleStat>,
    val undertrainedMuscles: List<WeeklyMuscleStat>,
    val pushPullRatio: Pair<Int, Int>, // % push vs % pull
    val upperLowerRatio: Pair<Int, Int>, // % upper vs % lower
    val weeklyImpactEntries: List<MuscleImpactEntry>
)

object MuscleImpactEngine {

    /**
     * Exact BMI calculation using metric weight (kg) and height (cm).
     * Adult WHO screening categories (non-diagnostic).
     */
    fun calculateBmi(weightKg: Double, heightCm: Double): BmiResult {
        if (weightKg <= 0.0 || heightCm <= 0.0) {
            return BmiResult(0.0, "Not calculated", "Enter your height and weight to view your BMI estimate.")
        }
        val heightM = heightCm / 100.0
        val raw = weightKg / (heightM * heightM)
        val rounded = (raw * 10.0).roundToInt() / 10.0
        val (category, summary) = when {
            rounded < 18.5 -> "Underweight" to "Falls below the typical adult screening range of 18.5–24.9. Focus on consistent resistance training and supportive nutrition."
            rounded < 25.0 -> "Normal range" to "Falls within the standard adult screening range of 18.5–24.9. A solid baseline for building strength, endurance, or muscle."
            rounded < 30.0 -> "Overweight" to "Falls between 25.0 and 29.9 on the standard adult screening scale. Note that lean muscle mass can elevate BMI in strength athletes."
            else -> "Obesity range" to "Falls at or above 30.0 on the standard adult screening scale. Pair sustainable movement habits with guidance from a healthcare professional if needed."
        }
        return BmiResult(value = rounded, category = category, summary = summary)
    }

    fun feetInchesToCm(feet: Int, inches: Double): Double {
        val totalInches = feet.coerceAtLeast(0) * 12.0 + inches.coerceAtLeast(0.0)
        return ((totalInches * 2.54) * 10.0).roundToInt() / 10.0
    }

    fun cmToFeetInches(cm: Double): Pair<Int, Int> {
        if (cm <= 0.0) return 5 to 8
        val totalInches = (cm / 2.54).roundToInt()
        return (totalInches / 12) to (totalInches % 12)
    }

    /**
     * Biomechanical muscle contribution weights per exercise (sum ~1.00).
     * Covers specific compounds, isolations, and exact reference mappings.
     */
    private val exactExerciseWeights: Map<String, Map<TrackedMuscle, Double>> = mapOf(
        // === CHEST ===
        "barbell_bench_press" to mapOf(TrackedMuscle.CHEST to 0.60, TrackedMuscle.TRICEPS to 0.25, TrackedMuscle.FRONT_DELTS to 0.15),
        "flat_dumbbell_press" to mapOf(TrackedMuscle.CHEST to 0.60, TrackedMuscle.TRICEPS to 0.25, TrackedMuscle.FRONT_DELTS to 0.15),
        "incline_barbell_press" to mapOf(TrackedMuscle.CHEST to 0.55, TrackedMuscle.FRONT_DELTS to 0.25, TrackedMuscle.TRICEPS to 0.20),
        "incline_dumbbell_press" to mapOf(TrackedMuscle.CHEST to 0.55, TrackedMuscle.FRONT_DELTS to 0.25, TrackedMuscle.TRICEPS to 0.20),
        "smith_incline_press" to mapOf(TrackedMuscle.CHEST to 0.58, TrackedMuscle.FRONT_DELTS to 0.24, TrackedMuscle.TRICEPS to 0.18),
        "machine_chest_press" to mapOf(TrackedMuscle.CHEST to 0.65, TrackedMuscle.TRICEPS to 0.20, TrackedMuscle.FRONT_DELTS to 0.15),
        "cable_chest_fly" to mapOf(TrackedMuscle.CHEST to 0.80, TrackedMuscle.FRONT_DELTS to 0.20),
        "pec_deck_fly" to mapOf(TrackedMuscle.CHEST to 0.82, TrackedMuscle.FRONT_DELTS to 0.18),
        "chest_dips" to mapOf(TrackedMuscle.CHEST to 0.50, TrackedMuscle.TRICEPS to 0.35, TrackedMuscle.FRONT_DELTS to 0.15),
        "push_ups" to mapOf(TrackedMuscle.CHEST to 0.55, TrackedMuscle.TRICEPS to 0.25, TrackedMuscle.FRONT_DELTS to 0.12, TrackedMuscle.ABS to 0.08),

        // === BACK ===
        "conventional_deadlift" to mapOf(
            TrackedMuscle.LOWER_BACK to 0.25, TrackedMuscle.GLUTES to 0.25, TrackedMuscle.HAMSTRINGS to 0.25,
            TrackedMuscle.UPPER_BACK to 0.10, TrackedMuscle.TRAPS to 0.08, TrackedMuscle.FOREARMS to 0.07
        ),
        "lat_pulldown" to mapOf(TrackedMuscle.LATS to 0.55, TrackedMuscle.BICEPS to 0.25, TrackedMuscle.UPPER_BACK to 0.20),
        "pull_ups" to mapOf(TrackedMuscle.LATS to 0.52, TrackedMuscle.UPPER_BACK to 0.20, TrackedMuscle.BICEPS to 0.20, TrackedMuscle.FOREARMS to 0.08),
        "chin_ups" to mapOf(TrackedMuscle.LATS to 0.45, TrackedMuscle.BICEPS to 0.35, TrackedMuscle.UPPER_BACK to 0.12, TrackedMuscle.FOREARMS to 0.08),
        "barbell_bent_over_row" to mapOf(
            TrackedMuscle.UPPER_BACK to 0.35, TrackedMuscle.LATS to 0.30, TrackedMuscle.REAR_DELTS to 0.12,
            TrackedMuscle.BICEPS to 0.13, TrackedMuscle.LOWER_BACK to 0.10
        ),
        "seated_cable_row" to mapOf(TrackedMuscle.UPPER_BACK to 0.40, TrackedMuscle.LATS to 0.30, TrackedMuscle.BICEPS to 0.18, TrackedMuscle.REAR_DELTS to 0.12),
        "single_arm_db_row" to mapOf(TrackedMuscle.LATS to 0.48, TrackedMuscle.UPPER_BACK to 0.24, TrackedMuscle.BICEPS to 0.18, TrackedMuscle.REAR_DELTS to 0.10),
        "t_bar_row" to mapOf(TrackedMuscle.UPPER_BACK to 0.44, TrackedMuscle.LATS to 0.26, TrackedMuscle.TRAPS to 0.15, TrackedMuscle.BICEPS to 0.15),
        "straight_arm_pulldown" to mapOf(TrackedMuscle.LATS to 0.78, TrackedMuscle.TRICEPS to 0.12, TrackedMuscle.ABS to 0.10),
        "pendlay_row" to mapOf(TrackedMuscle.UPPER_BACK to 0.38, TrackedMuscle.LATS to 0.28, TrackedMuscle.LOWER_BACK to 0.16, TrackedMuscle.BICEPS to 0.18),
        "band_pull_apart" to mapOf(TrackedMuscle.REAR_DELTS to 0.45, TrackedMuscle.UPPER_BACK to 0.40, TrackedMuscle.TRAPS to 0.15),

        // === SHOULDERS ===
        "overhead_barbell_press" to mapOf(TrackedMuscle.FRONT_DELTS to 0.45, TrackedMuscle.SIDE_DELTS to 0.20, TrackedMuscle.TRICEPS to 0.25, TrackedMuscle.ABS to 0.10),
        "seated_db_shoulder_press" to mapOf(TrackedMuscle.FRONT_DELTS to 0.48, TrackedMuscle.SIDE_DELTS to 0.24, TrackedMuscle.TRICEPS to 0.28),
        "arnold_press" to mapOf(TrackedMuscle.FRONT_DELTS to 0.45, TrackedMuscle.SIDE_DELTS to 0.30, TrackedMuscle.TRICEPS to 0.25),
        "machine_shoulder_press" to mapOf(TrackedMuscle.FRONT_DELTS to 0.50, TrackedMuscle.SIDE_DELTS to 0.22, TrackedMuscle.TRICEPS to 0.28),
        "smith_overhead_press" to mapOf(TrackedMuscle.FRONT_DELTS to 0.48, TrackedMuscle.SIDE_DELTS to 0.22, TrackedMuscle.TRICEPS to 0.30),
        "dumbbell_lateral_raise" to mapOf(TrackedMuscle.SIDE_DELTS to 0.80, TrackedMuscle.TRAPS to 0.12, TrackedMuscle.FRONT_DELTS to 0.08),
        "cable_lateral_raise" to mapOf(TrackedMuscle.SIDE_DELTS to 0.85, TrackedMuscle.TRAPS to 0.15),
        "face_pull" to mapOf(TrackedMuscle.REAR_DELTS to 0.50, TrackedMuscle.UPPER_BACK to 0.30, TrackedMuscle.TRAPS to 0.20),
        "rear_delt_fly" to mapOf(TrackedMuscle.REAR_DELTS to 0.72, TrackedMuscle.UPPER_BACK to 0.28),
        "barbell_upright_row" to mapOf(TrackedMuscle.SIDE_DELTS to 0.42, TrackedMuscle.TRAPS to 0.38, TrackedMuscle.BICEPS to 0.20),
        "barbell_shrug" to mapOf(TrackedMuscle.TRAPS to 0.82, TrackedMuscle.FOREARMS to 0.18),
        "dumbbell_shrug" to mapOf(TrackedMuscle.TRAPS to 0.85, TrackedMuscle.FOREARMS to 0.15),

        // === BICEPS & FOREARMS ===
        "barbell_bicep_curl" to mapOf(TrackedMuscle.BICEPS to 0.82, TrackedMuscle.FOREARMS to 0.18),
        "dumbbell_bicep_curl" to mapOf(TrackedMuscle.BICEPS to 0.82, TrackedMuscle.FOREARMS to 0.18),
        "hammer_curl" to mapOf(TrackedMuscle.BICEPS to 0.62, TrackedMuscle.FOREARMS to 0.38),
        "incline_db_curl" to mapOf(TrackedMuscle.BICEPS to 0.88, TrackedMuscle.FOREARMS to 0.12),
        "preacher_curl" to mapOf(TrackedMuscle.BICEPS to 0.88, TrackedMuscle.FOREARMS to 0.12),
        "cable_bicep_curl" to mapOf(TrackedMuscle.BICEPS to 0.85, TrackedMuscle.FOREARMS to 0.15),
        "concentration_curl" to mapOf(TrackedMuscle.BICEPS to 0.90, TrackedMuscle.FOREARMS to 0.10),
        "ez_bar_curl" to mapOf(TrackedMuscle.BICEPS to 0.80, TrackedMuscle.FOREARMS to 0.20),
        "reverse_barbell_curl" to mapOf(TrackedMuscle.FOREARMS to 0.65, TrackedMuscle.BICEPS to 0.35),
        "wrist_curl" to mapOf(TrackedMuscle.FOREARMS to 1.0),
        "farmers_walk" to mapOf(TrackedMuscle.FOREARMS to 0.42, TrackedMuscle.TRAPS to 0.33, TrackedMuscle.ABS to 0.15, TrackedMuscle.CALVES to 0.10),

        // === TRICEPS ===
        "tricep_rope_pushdown" to mapOf(TrackedMuscle.TRICEPS to 0.90, TrackedMuscle.FOREARMS to 0.10),
        "tricep_bar_pushdown" to mapOf(TrackedMuscle.TRICEPS to 0.90, TrackedMuscle.FOREARMS to 0.10),
        "skull_crusher" to mapOf(TrackedMuscle.TRICEPS to 0.88, TrackedMuscle.FOREARMS to 0.12),
        "overhead_tricep_extension" to mapOf(TrackedMuscle.TRICEPS to 0.92, TrackedMuscle.ABS to 0.08),
        "close_grip_bench_press" to mapOf(TrackedMuscle.TRICEPS to 0.52, TrackedMuscle.CHEST to 0.33, TrackedMuscle.FRONT_DELTS to 0.15),
        "tricep_dips" to mapOf(TrackedMuscle.TRICEPS to 0.62, TrackedMuscle.CHEST to 0.23, TrackedMuscle.FRONT_DELTS to 0.15),
        "cable_overhead_extension" to mapOf(TrackedMuscle.TRICEPS to 0.92, TrackedMuscle.ABS to 0.08),

        // === LEGS ===
        "barbell_back_squat" to mapOf(TrackedMuscle.QUADS to 0.45, TrackedMuscle.GLUTES to 0.30, TrackedMuscle.HAMSTRINGS to 0.15, TrackedMuscle.CALVES to 0.10),
        "front_squat" to mapOf(TrackedMuscle.QUADS to 0.56, TrackedMuscle.GLUTES to 0.24, TrackedMuscle.ABS to 0.12, TrackedMuscle.UPPER_BACK to 0.08),
        "goblet_squat" to mapOf(TrackedMuscle.QUADS to 0.50, TrackedMuscle.GLUTES to 0.32, TrackedMuscle.ABS to 0.10, TrackedMuscle.HAMSTRINGS to 0.08),
        "leg_press" to mapOf(TrackedMuscle.QUADS to 0.55, TrackedMuscle.GLUTES to 0.28, TrackedMuscle.HAMSTRINGS to 0.12, TrackedMuscle.CALVES to 0.05),
        "hack_squat" to mapOf(TrackedMuscle.QUADS to 0.65, TrackedMuscle.GLUTES to 0.25, TrackedMuscle.CALVES to 0.10),
        "bulgarian_split_squat" to mapOf(TrackedMuscle.QUADS to 0.48, TrackedMuscle.GLUTES to 0.36, TrackedMuscle.HAMSTRINGS to 0.16),
        "walking_lunges" to mapOf(TrackedMuscle.QUADS to 0.45, TrackedMuscle.GLUTES to 0.35, TrackedMuscle.HAMSTRINGS to 0.12, TrackedMuscle.CALVES to 0.08),
        "leg_extension" to mapOf(TrackedMuscle.QUADS to 1.0),
        "romanian_deadlift" to mapOf(TrackedMuscle.HAMSTRINGS to 0.48, TrackedMuscle.GLUTES to 0.32, TrackedMuscle.LOWER_BACK to 0.20),
        "dumbbell_rdl" to mapOf(TrackedMuscle.HAMSTRINGS to 0.48, TrackedMuscle.GLUTES to 0.32, TrackedMuscle.LOWER_BACK to 0.20),
        "lying_leg_curl" to mapOf(TrackedMuscle.HAMSTRINGS to 0.90, TrackedMuscle.CALVES to 0.10),
        "seated_leg_curl" to mapOf(TrackedMuscle.HAMSTRINGS to 0.92, TrackedMuscle.CALVES to 0.08),
        "nordic_hamstring_curl" to mapOf(TrackedMuscle.HAMSTRINGS to 0.85, TrackedMuscle.GLUTES to 0.15),
        "barbell_hip_thrust" to mapOf(TrackedMuscle.GLUTES to 0.72, TrackedMuscle.HAMSTRINGS to 0.18, TrackedMuscle.QUADS to 0.10),
        "glute_bridge" to mapOf(TrackedMuscle.GLUTES to 0.75, TrackedMuscle.HAMSTRINGS to 0.15, TrackedMuscle.LOWER_BACK to 0.10),
        "cable_glute_kickback" to mapOf(TrackedMuscle.GLUTES to 0.85, TrackedMuscle.HAMSTRINGS to 0.15),
        "standing_calf_raise" to mapOf(TrackedMuscle.CALVES to 1.0),
        "seated_calf_raise" to mapOf(TrackedMuscle.CALVES to 1.0),
        "donkey_calf_raise" to mapOf(TrackedMuscle.CALVES to 1.0),

        // === CORE ===
        "hanging_leg_raise" to mapOf(TrackedMuscle.ABS to 0.72, TrackedMuscle.OBLIQUES to 0.18, TrackedMuscle.FOREARMS to 0.10),
        "cable_crunch" to mapOf(TrackedMuscle.ABS to 0.85, TrackedMuscle.OBLIQUES to 0.15),
        "plank" to mapOf(TrackedMuscle.ABS to 0.65, TrackedMuscle.OBLIQUES to 0.25, TrackedMuscle.LOWER_BACK to 0.10),
        "russian_twist" to mapOf(TrackedMuscle.OBLIQUES to 0.65, TrackedMuscle.ABS to 0.35),
        "ab_wheel_rollout" to mapOf(TrackedMuscle.ABS to 0.70, TrackedMuscle.LATS to 0.15, TrackedMuscle.OBLIQUES to 0.15),
        "side_plank" to mapOf(TrackedMuscle.OBLIQUES to 0.75, TrackedMuscle.ABS to 0.25),
        "cable_woodchopper" to mapOf(TrackedMuscle.OBLIQUES to 0.68, TrackedMuscle.ABS to 0.22, TrackedMuscle.FRONT_DELTS to 0.10),
        "hyperextension" to mapOf(TrackedMuscle.LOWER_BACK to 0.55, TrackedMuscle.GLUTES to 0.25, TrackedMuscle.HAMSTRINGS to 0.20),

        // === FULL BODY ===
        "kettlebell_swing" to mapOf(TrackedMuscle.GLUTES to 0.35, TrackedMuscle.HAMSTRINGS to 0.30, TrackedMuscle.LOWER_BACK to 0.20, TrackedMuscle.ABS to 0.15),
        "thruster" to mapOf(TrackedMuscle.QUADS to 0.32, TrackedMuscle.GLUTES to 0.20, TrackedMuscle.FRONT_DELTS to 0.24, TrackedMuscle.TRICEPS to 0.14, TrackedMuscle.ABS to 0.10),
        "clean_and_press" to mapOf(TrackedMuscle.QUADS to 0.22, TrackedMuscle.GLUTES to 0.20, TrackedMuscle.TRAPS to 0.18, TrackedMuscle.FRONT_DELTS to 0.22, TrackedMuscle.TRICEPS to 0.18)
    )

    /**
     * Resolves muscle contribution weights for any built-in or custom exercise.
     */
    fun contributionWeightsFor(exercise: WorkoutExercise): Map<TrackedMuscle, Double> {
        exactExerciseWeights[exercise.exerciseId]?.let { return it }

        val catalogMatch = ExerciseCatalog.findById(exercise.exerciseId)
        val nameLower = (catalogMatch?.name ?: exercise.name).lowercase()
        val primaryRaw = (catalogMatch?.primaryMuscle ?: exercise.primaryMuscle).lowercase()
        val secondaryRaw = catalogMatch?.secondaryMuscles.orEmpty().map { it.lowercase() }

        // Smart anatomical resolution by exercise name + primary/secondary metadata
        val weights = LinkedHashMap<TrackedMuscle, Double>()

        fun addWeight(m: TrackedMuscle, w: Double) {
            weights[m] = (weights[m] ?: 0.0) + w
        }

        // Primary muscle group mapping
        when {
            "rear delt" in nameLower || "face pull" in nameLower || "reverse fly" in nameLower || "reverse pec" in nameLower -> {
                addWeight(TrackedMuscle.REAR_DELTS, 0.62)
                addWeight(TrackedMuscle.UPPER_BACK, 0.26)
                addWeight(TrackedMuscle.TRAPS, 0.12)
            }
            "lateral raise" in nameLower || "side raise" in nameLower -> {
                addWeight(TrackedMuscle.SIDE_DELTS, 0.80)
                addWeight(TrackedMuscle.TRAPS, 0.12)
                addWeight(TrackedMuscle.FRONT_DELTS, 0.08)
            }
            "shrug" in nameLower -> {
                addWeight(TrackedMuscle.TRAPS, 0.82)
                addWeight(TrackedMuscle.FOREARMS, 0.18)
            }
            "oblique" in nameLower || "twist" in nameLower || "woodchop" in nameLower || "side bend" in nameLower || "side plank" in nameLower -> {
                addWeight(TrackedMuscle.OBLIQUES, 0.70)
                addWeight(TrackedMuscle.ABS, 0.30)
            }
            "back extension" in nameLower || "hyperextension" in nameLower || "good morning" in nameLower -> {
                addWeight(TrackedMuscle.LOWER_BACK, 0.55)
                addWeight(TrackedMuscle.GLUTES, 0.25)
                addWeight(TrackedMuscle.HAMSTRINGS, 0.20)
            }
            "pulldown" in nameLower || "pull-up" in nameLower || "pull up" in nameLower || "chin-up" in nameLower || "chin up" in nameLower -> {
                addWeight(TrackedMuscle.LATS, 0.55)
                addWeight(TrackedMuscle.BICEPS, 0.25)
                addWeight(TrackedMuscle.UPPER_BACK, 0.20)
            }
            "row" in nameLower -> {
                addWeight(TrackedMuscle.UPPER_BACK, 0.38)
                addWeight(TrackedMuscle.LATS, 0.32)
                addWeight(TrackedMuscle.BICEPS, 0.18)
                addWeight(TrackedMuscle.REAR_DELTS, 0.12)
            }
            "deadlift" in nameLower || "rdl" in nameLower -> {
                addWeight(TrackedMuscle.HAMSTRINGS, 0.35)
                addWeight(TrackedMuscle.GLUTES, 0.30)
                addWeight(TrackedMuscle.LOWER_BACK, 0.25)
                addWeight(TrackedMuscle.UPPER_BACK, 0.10)
            }
            "squat" in nameLower || "lunge" in nameLower || "split squat" in nameLower || "step-up" in nameLower || "step up" in nameLower -> {
                addWeight(TrackedMuscle.QUADS, 0.45)
                addWeight(TrackedMuscle.GLUTES, 0.30)
                addWeight(TrackedMuscle.HAMSTRINGS, 0.15)
                addWeight(TrackedMuscle.CALVES, 0.10)
            }
            "chest" in primaryRaw -> {
                if ("fly" in nameLower || "pec" in nameLower || "crossover" in nameLower) {
                    addWeight(TrackedMuscle.CHEST, 0.80)
                    addWeight(TrackedMuscle.FRONT_DELTS, 0.20)
                } else {
                    addWeight(TrackedMuscle.CHEST, 0.60)
                    addWeight(TrackedMuscle.TRICEPS, 0.25)
                    addWeight(TrackedMuscle.FRONT_DELTS, 0.15)
                }
            }
            "back" in primaryRaw -> {
                addWeight(TrackedMuscle.LATS, 0.45)
                addWeight(TrackedMuscle.UPPER_BACK, 0.30)
                addWeight(TrackedMuscle.BICEPS, 0.15)
                addWeight(TrackedMuscle.LOWER_BACK, 0.10)
            }
            "shoulder" in primaryRaw -> {
                if ("front raise" in nameLower) {
                    addWeight(TrackedMuscle.FRONT_DELTS, 0.80)
                    addWeight(TrackedMuscle.SIDE_DELTS, 0.20)
                } else {
                    addWeight(TrackedMuscle.FRONT_DELTS, 0.45)
                    addWeight(TrackedMuscle.SIDE_DELTS, 0.30)
                    addWeight(TrackedMuscle.TRICEPS, 0.25)
                }
            }
            "bicep" in primaryRaw -> {
                addWeight(TrackedMuscle.BICEPS, 0.82)
                addWeight(TrackedMuscle.FOREARMS, 0.18)
            }
            "tricep" in primaryRaw -> {
                addWeight(TrackedMuscle.TRICEPS, 0.88)
                addWeight(TrackedMuscle.FOREARMS, 0.12)
            }
            "forearm" in primaryRaw -> {
                addWeight(TrackedMuscle.FOREARMS, 0.85)
                addWeight(TrackedMuscle.BICEPS, 0.15)
            }
            "quad" in primaryRaw -> {
                addWeight(TrackedMuscle.QUADS, 0.65)
                addWeight(TrackedMuscle.GLUTES, 0.25)
                addWeight(TrackedMuscle.CALVES, 0.10)
            }
            "hamstring" in primaryRaw -> {
                addWeight(TrackedMuscle.HAMSTRINGS, 0.72)
                addWeight(TrackedMuscle.GLUTES, 0.18)
                addWeight(TrackedMuscle.CALVES, 0.10)
            }
            "glute" in primaryRaw -> {
                addWeight(TrackedMuscle.GLUTES, 0.72)
                addWeight(TrackedMuscle.HAMSTRINGS, 0.18)
                addWeight(TrackedMuscle.QUADS, 0.10)
            }
            "calv" in primaryRaw || "calf" in primaryRaw -> {
                addWeight(TrackedMuscle.CALVES, 1.0)
            }
            "abs" in primaryRaw || "core" in primaryRaw -> {
                addWeight(TrackedMuscle.ABS, 0.75)
                addWeight(TrackedMuscle.OBLIQUES, 0.25)
            }
            else -> {
                // Full body fallback
                addWeight(TrackedMuscle.QUADS, 0.25)
                addWeight(TrackedMuscle.GLUTES, 0.20)
                addWeight(TrackedMuscle.CHEST, 0.15)
                addWeight(TrackedMuscle.UPPER_BACK, 0.15)
                addWeight(TrackedMuscle.FRONT_DELTS, 0.15)
                addWeight(TrackedMuscle.ABS, 0.10)
            }
        }

        // Incorporate any extra declared secondary muscles not yet represented
        secondaryRaw.forEach { sec ->
            val target = when {
                "chest" in sec -> TrackedMuscle.CHEST
                "tricep" in sec -> TrackedMuscle.TRICEPS
                "bicep" in sec -> TrackedMuscle.BICEPS
                "forearm" in sec -> TrackedMuscle.FOREARMS
                "quad" in sec -> TrackedMuscle.QUADS
                "hamstring" in sec -> TrackedMuscle.HAMSTRINGS
                "glute" in sec -> TrackedMuscle.GLUTES
                "calv" in sec || "calf" in sec -> TrackedMuscle.CALVES
                "abs" in sec || "core" in sec -> TrackedMuscle.ABS
                "back" in sec -> TrackedMuscle.UPPER_BACK
                "shoulder" in sec -> TrackedMuscle.FRONT_DELTS
                else -> null
            }
            if (target != null && target !in weights) {
                addWeight(target, 0.12)
            }
        }

        val total = weights.values.sum().takeIf { it > 0.0 } ?: 1.0
        return weights.mapValues { (_, v) -> v / total }
    }

    /**
     * Calculates normalized 0-100 muscle impact scores from actual completed sets and exercises.
     */
    fun calculateWorkoutImpact(workout: WorkoutRecord): List<MuscleImpactEntry> {
        data class Accum(
            var rawScore: Double = 0.0,
            var setsCount: Long = 0L,
            var primarySets: Long = 0L,
            var secondarySets: Long = 0L,
            var weightedVolKg: Double = 0.0,
            val exerciseNames: LinkedHashSet<String> = linkedSetOf()
        )

        val map = LinkedHashMap<TrackedMuscle, Accum>()

        workout.exercises.forEach { ex ->
            val completedSets = ex.sets.filter { it.completed }
            if (completedSets.isEmpty()) return@forEach

            val weights = contributionWeightsFor(ex)
            weights.forEach { (muscle, pct) ->
                if (pct <= 0.0) return@forEach
                val acc = map.getOrPut(muscle) { Accum() }
                val isPrimary = pct >= 0.35
                var anySetAdded = false

                completedSets.forEach { set ->
                    val typeMultiplier = when (set.setTypeEnum()) {
                        SetType.WARMUP -> 0.35
                        SetType.NORMAL -> 1.0
                        SetType.DROPSET -> 1.15
                        SetType.FAILURE -> 1.20
                    }
                    val setVolume = (set.weightKg * set.reps).coerceAtLeast(0.0)
                    val intensityBonus = if (setVolume > 0.0) {
                        1.0 + (ln(1.0 + setVolume / 250.0) * 0.14).coerceAtMost(0.45)
                    } else if (set.reps > 0L) {
                        1.0 + (set.reps.coerceAtMost(25L) / 100.0)
                    } else 1.0

                    acc.rawScore += pct * typeMultiplier * intensityBonus
                    if (set.setTypeEnum() != SetType.WARMUP) {
                        acc.setsCount += 1L
                        if (isPrimary) acc.primarySets += 1L else acc.secondarySets += 1L
                        acc.weightedVolKg += setVolume * pct
                        anySetAdded = true
                    } else if (acc.setsCount == 0L) {
                        // Still track warm-up if only warm-ups were logged
                        anySetAdded = true
                    }
                }
                if (anySetAdded) {
                    acc.exerciseNames.add(ex.name)
                }
            }
        }

        val activeEntries = map.entries.filter { it.value.rawScore > 0.01 }
        if (activeEntries.isEmpty()) return emptyList()

        val maxRaw = activeEntries.maxOf { it.value.rawScore }
        // Blend relative peak with physiological session saturation (~4.2 weighted prime units = 100%)
        val saturationBaseline = max(maxRaw, 3.6)

        return activeEntries
            .map { (muscle, acc) ->
                val relScore = (acc.rawScore / maxRaw) * 100.0
                val absScore = min(100.0, (acc.rawScore / saturationBaseline) * 100.0)
                // Weighted blend so the top muscle pops clearly without falsely showing 100% for 1 light set
                val blended = (absScore * 0.65 + relScore * 0.35).roundToInt().coerceIn(8, 100)
                val totalSetsShown = max(acc.setsCount, if (acc.exerciseNames.isNotEmpty()) 1L else 0L)
                MuscleImpactEntry(
                    muscleId = muscle.name,
                    muscleName = muscle.displayName,
                    score = blended.toLong(),
                    setsCount = totalSetsShown,
                    primarySets = acc.primarySets,
                    secondarySets = acc.secondarySets,
                    exercises = acc.exerciseNames.toList(),
                    weightedVolumeKg = (acc.weightedVolKg * 10.0).roundToInt() / 10.0
                )
            }
            .sortedWith(compareByDescending<MuscleImpactEntry> { it.score }.thenByDescending { it.setsCount })
    }

    /**
     * Returns saved muscle impacts or dynamically computes them for older historical workouts.
     */
    fun resolveWorkoutImpacts(workout: WorkoutRecord): List<MuscleImpactEntry> {
        return if (workout.muscleImpacts.isNotEmpty()) {
            workout.muscleImpacts.sortedByDescending { it.score }
        } else {
            calculateWorkoutImpact(workout)
        }
    }

    /**
     * Rough, transparent MET-based calorie burn estimate for resistance training.
     * Always labeled as an estimate in UI.
     */
    fun estimateWorkoutCalories(workout: WorkoutRecord, bodyWeightKg: Double): Long {
        val durationMin = (workout.durationSeconds / 60.0).coerceAtLeast(1.0)
        val effectiveWeightKg = if (bodyWeightKg in 30.0..250.0) bodyWeightKg else 75.0
        val completedWorkingSets = workout.exercises.sumOf { ex ->
            ex.sets.count { it.completed && it.setTypeEnum() != SetType.WARMUP }
        }
        val setsPerMin = completedWorkingSets / durationMin
        // Resistance training MET typically ranges ~3.5 (light/long rests) to ~6.0 (vigorous compound density)
        val met = (3.4 + setsPerMin * 4.5).coerceIn(3.5, 6.2)
        val kcal = (met * 3.5 * effectiveWeightKg / 200.0) * durationMin
        return kcal.roundToInt().toLong().coerceIn(5L, 5000L)
    }

    /**
     * Weekly muscle distribution & balance analytics.
     * Evaluates against user's training goals, weekly schedule, and history — never falsely labels
     * muscles undertrained from a single session.
     */
    fun computeWeeklyMuscleAnalytics(
        allWorkouts: List<WorkoutRecord>,
        profile: UserProfile,
        nowMillis: Long = System.currentTimeMillis()
    ): WeeklyMuscleAnalytics {
        val completed = AnalyticsEngine.completedWorkouts(allWorkouts)
        val sevenDaysAgo = nowMillis - 7L * 86_400_000L
        val fourteenDaysAgo = nowMillis - 14L * 86_400_000L

        val last7Days = completed.filter {
            (it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis) >= sevenDaysAgo
        }
        val last14Days = completed.filter {
            (it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis) >= fourteenDaysAgo
        }

        if (completed.isEmpty()) {
            return WeeklyMuscleAnalytics(
                hasSufficientData = false,
                statusNote = "Muscle impact data will appear after your first completed workout.",
                muscleStats = emptyList(),
                trainedThisWeek = emptyList(),
                undertrainedMuscles = emptyList(),
                pushPullRatio = 50 to 50,
                upperLowerRatio = 50 to 50,
                weeklyImpactEntries = emptyList()
            )
        }

        val volMap = LinkedHashMap<TrackedMuscle, Double>()
        val setsMap = LinkedHashMap<TrackedMuscle, Double>()
        val freqMap = LinkedHashMap<TrackedMuscle, Int>()
        val exNamesMap = LinkedHashMap<TrackedMuscle, LinkedHashSet<String>>()
        val primarySetsMap = LinkedHashMap<TrackedMuscle, Long>()
        val secondarySetsMap = LinkedHashMap<TrackedMuscle, Long>()

        TrackedMuscle.entries.forEach { m ->
            volMap[m] = 0.0
            setsMap[m] = 0.0
            freqMap[m] = 0
            exNamesMap[m] = linkedSetOf()
            primarySetsMap[m] = 0L
            secondarySetsMap[m] = 0L
        }

        // Accumulate 7-day weekly muscle impact
        last7Days.forEach { workout ->
            val hitInSession = hashSetOf<TrackedMuscle>()
            workout.exercises.forEach { ex ->
                val done = ex.sets.filter { it.completed && it.setTypeEnum() != SetType.WARMUP }
                if (done.isEmpty()) return@forEach
                val weights = contributionWeightsFor(ex)
                val exVol = done.sumOf { it.weightKg * it.reps }
                weights.forEach { (muscle, pct) ->
                    if (pct > 0.0) {
                        volMap[muscle] = (volMap[muscle] ?: 0.0) + exVol * pct
                        setsMap[muscle] = (setsMap[muscle] ?: 0.0) + done.size * pct
                        if (pct >= 0.35) {
                            primarySetsMap[muscle] = (primarySetsMap[muscle] ?: 0L) + done.size
                        } else {
                            secondarySetsMap[muscle] = (secondarySetsMap[muscle] ?: 0L) + done.size
                        }
                        exNamesMap[muscle]?.add(ex.name)
                        hitInSession.add(muscle)
                    }
                }
            }
            hitInSession.forEach { m -> freqMap[m] = (freqMap[m] ?: 0) + 1 }
        }

        val maxSets = max(1.0, setsMap.values.maxOrNull() ?: 1.0)
        val goalsLower = profile.primaryGoalsDisplay().joinToString(" ").lowercase()
        val goalSetThreshold = when {
            "muscle" in goalsLower || "hypertrophy" in goalsLower -> 4.0
            "strength" in goalsLower -> 3.0
            else -> 2.5
        }
        val scheduledActiveDays = profile.weeklySchedule.values.count { it != "REST" && it.isNotBlank() }
        val targetWeeklySessions = max(2, if (scheduledActiveDays > 0) scheduledActiveDays else profile.trainingDaysPerWeek.toInt())

        // Require at least 2 recent workouts in 14 days (and >= 2 in history) before calling any muscle "undertrained"
        val hasSufficientDataForUndertrained = last14Days.size >= 2 && last7Days.isNotEmpty()

        // Major compound/balance muscles evaluated for undertraining
        val coreBalanceMuscles = setOf(
            TrackedMuscle.CHEST, TrackedMuscle.LATS, TrackedMuscle.UPPER_BACK,
            TrackedMuscle.FRONT_DELTS, TrackedMuscle.SIDE_DELTS,
            TrackedMuscle.QUADS, TrackedMuscle.HAMSTRINGS, TrackedMuscle.GLUTES,
            TrackedMuscle.ABS
        )

        val stats = TrackedMuscle.entries.map { m ->
            val effSets = ((setsMap[m] ?: 0.0) * 10.0).roundToInt() / 10.0
            val vol = ((volMap[m] ?: 0.0) * 10.0).roundToInt() / 10.0
            val freq = freqMap[m] ?: 0
            val score = if (effSets <= 0.0) 0 else ((effSets / max(maxSets, goalSetThreshold * 1.5)) * 100.0).roundToInt().coerceIn(10, 100)
            val isUndertrained = hasSufficientDataForUndertrained &&
                m in coreBalanceMuscles &&
                last7Days.size >= min(2, targetWeeklySessions) &&
                effSets < goalSetThreshold * 0.5
            WeeklyMuscleStat(
                muscle = m,
                score = score,
                weightedVolumeKg = vol,
                effectiveSets = effSets,
                sessionsThisWeek = freq,
                undertrained = isUndertrained
            )
        }.sortedByDescending { it.effectiveSets }

        val trainedThisWeek = stats.filter { it.effectiveSets > 0.0 }
        val undertrained = if (hasSufficientDataForUndertrained) {
            stats.filter { it.undertrained }.sortedBy { it.effectiveSets }
        } else emptyList()

        // Push vs Pull and Upper vs Lower balance
        val pushLoad = stats.filter { it.muscle.regionGroup == "Push" }.sumOf { it.effectiveSets }
        val pullLoad = stats.filter { it.muscle.regionGroup == "Pull" }.sumOf { it.effectiveSets }
        val ppTotal = pushLoad + pullLoad
        val pushPct = if (ppTotal > 0.0) ((pushLoad / ppTotal) * 100.0).roundToInt() else 50
        val pullPct = 100 - pushPct

        val upperLoad = pushLoad + pullLoad
        val lowerLoad = stats.filter { it.muscle.regionGroup == "Lower" }.sumOf { it.effectiveSets }
        val ulTotal = upperLoad + lowerLoad
        val upperPct = if (ulTotal > 0.0) ((upperLoad / ulTotal) * 100.0).roundToInt() else 50
        val lowerPct = 100 - upperPct

        val weeklyEntries = trainedThisWeek.map { st ->
            MuscleImpactEntry(
                muscleId = st.muscle.name,
                muscleName = st.muscle.displayName,
                score = st.score.toLong(),
                setsCount = max(1L, st.effectiveSets.roundToInt().toLong()),
                primarySets = primarySetsMap[st.muscle] ?: 0L,
                secondarySets = secondarySetsMap[st.muscle] ?: 0L,
                exercises = exNamesMap[st.muscle]?.toList().orEmpty(),
                weightedVolumeKg = st.weightedVolumeKg
            )
        }

        val statusNote = when {
            last7Days.isEmpty() -> "No recent training data in the last 7 days."
            !hasSufficientDataForUndertrained -> "No recent training data — log at least 2 sessions across the week to evaluate undertrained muscle groups against your ${profile.primaryGoalsDisplay().firstOrNull() ?: "training"} goal."
            undertrained.isEmpty() -> "Balanced weekly muscle coverage across your ${last7Days.size} sessions this week."
            else -> "Evaluated against your ${profile.trainingDaysPerWeek}d/wk schedule and ${profile.primaryGoalsDisplay().firstOrNull() ?: "fitness"} goal."
        }

        return WeeklyMuscleAnalytics(
            hasSufficientData = hasSufficientDataForUndertrained,
            statusNote = statusNote,
            muscleStats = stats,
            trainedThisWeek = trainedThisWeek,
            undertrainedMuscles = undertrained,
            pushPullRatio = pushPct to pullPct,
            upperLowerRatio = upperPct to lowerPct,
            weeklyImpactEntries = weeklyEntries
        )
    }
}

package com.example.data

import kotlin.math.roundToInt

object StarterDataFactory {

    data class RoutineTemplate(
        val id: String,
        val name: String,
        val splitCategory: String,
        val estimatedMinutes: Long,
        val description: String,
        val exercises: List<RoutineExercise>
    )

    private fun re(
        exId: String,
        order: Int,
        sets: Long,
        reps: Long,
        weightKg: Double,
        restSec: Long = 90L
    ): RoutineExercise {
        val ex = ExerciseCatalog.findById(exId)
        return RoutineExercise(
            exerciseId = exId,
            name = ex?.name ?: exId,
            primaryMuscle = ex?.primaryMuscle ?: "Full body",
            equipment = ex?.equipment ?: "Barbell",
            order = order.toLong(),
            targetSets = sets,
            targetReps = reps,
            targetWeightKg = weightKg,
            restSeconds = restSec,
            notes = ""
        )
    }

    // All 10 requested routine templates
    val routineTemplates: List<RoutineTemplate> = listOf(
        RoutineTemplate(
            id = "tpl_push",
            name = "Push Day",
            splitCategory = "Push",
            estimatedMinutes = 55,
            description = "Heavy chest, anterior/lateral shoulders, and triceps hypertrophy.",
            exercises = listOf(
                re("barbell_bench_press", 0, 4, 8, 80.0, 120),
                re("incline_dumbbell_press", 1, 3, 10, 30.0, 90),
                re("overhead_barbell_press", 2, 3, 8, 50.0, 120),
                re("dumbbell_lateral_raise", 3, 4, 15, 12.0, 60),
                re("tricep_rope_pushdown", 4, 3, 12, 27.5, 60)
            )
        ),
        RoutineTemplate(
            id = "tpl_pull",
            name = "Pull Day",
            splitCategory = "Pull",
            estimatedMinutes = 55,
            description = "Lat width, upper-back thickness, rear delts, and biceps.",
            exercises = listOf(
                re("pull_ups", 0, 4, 8, 0.0, 120),
                re("barbell_bent_over_row", 1, 4, 8, 75.0, 120),
                re("seated_cable_row", 2, 3, 12, 60.0, 90),
                re("face_pull", 3, 3, 15, 22.5, 60),
                re("incline_db_curl", 4, 3, 12, 14.0, 60)
            )
        ),
        RoutineTemplate(
            id = "tpl_legs",
            name = "Leg Day",
            splitCategory = "Legs",
            estimatedMinutes = 60,
            description = "Compound quad & posterior chain strength with calves and core.",
            exercises = listOf(
                re("barbell_back_squat", 0, 4, 6, 110.0, 180),
                re("romanian_deadlift", 1, 3, 8, 95.0, 120),
                re("leg_press", 2, 3, 12, 180.0, 90),
                re("seated_leg_curl", 3, 3, 12, 55.0, 60),
                re("standing_calf_raise", 4, 4, 15, 70.0, 45)
            )
        ),
        RoutineTemplate(
            id = "tpl_upper",
            name = "Upper Body",
            splitCategory = "Upper / Lower",
            estimatedMinutes = 60,
            description = "Balanced horizontal & vertical push/pull upper-body session.",
            exercises = listOf(
                re("incline_barbell_press", 0, 4, 8, 70.0, 120),
                re("lat_pulldown", 1, 4, 10, 65.0, 90),
                re("seated_db_shoulder_press", 2, 3, 10, 24.0, 90),
                re("single_arm_db_row", 3, 3, 10, 34.0, 90),
                re("ez_bar_curl", 4, 3, 12, 30.0, 60),
                re("overhead_cable_extension", 5, 3, 12, 25.0, 60)
            )
        ),
        RoutineTemplate(
            id = "tpl_lower",
            name = "Lower Body",
            splitCategory = "Upper / Lower",
            estimatedMinutes = 55,
            description = "Posterior-chain dominant lower body plus unilateral quad work.",
            exercises = listOf(
                re("conventional_deadlift", 0, 3, 5, 140.0, 180),
                re("bulgarian_split_squat", 1, 3, 10, 22.5, 90),
                re("barbell_hip_thrust", 2, 3, 10, 110.0, 90),
                re("leg_extension", 3, 3, 15, 50.0, 60),
                re("hanging_leg_raise", 4, 3, 12, 0.0, 60)
            )
        ),
        RoutineTemplate(
            id = "tpl_chest_tri",
            name = "Chest & Triceps",
            splitCategory = "Body Part",
            estimatedMinutes = 50,
            description = "Dedicated pec hypertrophy paired with heavy tricep isolation.",
            exercises = listOf(
                re("barbell_bench_press", 0, 4, 8, 80.0, 120),
                re("incline_dumbbell_press", 1, 3, 10, 30.0, 90),
                re("cable_chest_fly", 2, 3, 15, 17.5, 60),
                re("ez_bar_skullcrusher", 3, 3, 10, 32.5, 90),
                re("tricep_rope_pushdown", 4, 3, 15, 25.0, 60)
            )
        ),
        RoutineTemplate(
            id = "tpl_back_bi",
            name = "Back & Biceps",
            splitCategory = "Body Part",
            estimatedMinutes = 50,
            description = "Classic rowing, vertical pulling, and dual-angle bicep curls.",
            exercises = listOf(
                re("pull_ups", 0, 4, 8, 0.0, 120),
                re("t_bar_row", 1, 4, 10, 60.0, 90),
                re("straight_arm_pulldown", 2, 3, 14, 25.0, 60),
                re("barbell_curl", 3, 3, 10, 35.0, 60),
                re("hammer_curl", 4, 3, 12, 16.0, 60)
            )
        ),
        RoutineTemplate(
            id = "tpl_full_body",
            name = "Full Body",
            splitCategory = "Full Body",
            estimatedMinutes = 60,
            description = "High-efficiency compound lifts hitting every major muscle group.",
            exercises = listOf(
                re("barbell_back_squat", 0, 3, 6, 105.0, 150),
                re("barbell_bench_press", 1, 3, 8, 77.5, 120),
                re("barbell_bent_over_row", 2, 3, 8, 72.5, 120),
                re("romanian_deadlift", 3, 3, 10, 85.0, 90),
                re("dumbbell_lateral_raise", 4, 3, 15, 12.0, 60),
                re("cable_crunch", 5, 3, 15, 35.0, 60)
            )
        ),
        RoutineTemplate(
            id = "tpl_arnold",
            name = "Arnold Split — Chest & Back",
            splitCategory = "Arnold Split",
            estimatedMinutes = 65,
            description = "Antagonist supersets for massive upper-torso pump and density.",
            exercises = listOf(
                re("barbell_bench_press", 0, 4, 10, 77.5, 90),
                re("pull_ups", 1, 4, 10, 0.0, 90),
                re("incline_dumbbell_press", 2, 4, 10, 28.0, 90),
                re("barbell_bent_over_row", 3, 4, 10, 70.0, 90),
                re("pec_deck_fly", 4, 3, 15, 50.0, 60),
                re("seated_cable_row", 5, 3, 12, 60.0, 60)
            )
        ),
        RoutineTemplate(
            id = "tpl_bro",
            name = "Bro Split — Shoulders & Arms",
            splitCategory = "Bro Split",
            estimatedMinutes = 55,
            description = "High-volume delts, biceps, triceps, and forearms pump session.",
            exercises = listOf(
                re("arnold_press", 0, 4, 10, 22.5, 90),
                re("cable_lateral_raise", 1, 4, 15, 10.0, 60),
                re("rear_delt_pec_deck", 2, 3, 15, 45.0, 60),
                re("preacher_curl", 3, 3, 12, 30.0, 60),
                re("overhead_cable_extension", 4, 3, 12, 27.5, 60),
                re("farmers_walk", 5, 3, 40, 32.0, 90)
            )
        )
    )

    // 6 initial seeded user routines
    fun createStarterRoutines(uid: String): List<Pair<String, Routine>> {
        val starterIds = listOf(
            "demo_r_push" to routineTemplates[0],
            "demo_r_pull" to routineTemplates[1],
            "demo_r_legs" to routineTemplates[2],
            "demo_r_upper" to routineTemplates[3],
            "demo_r_lower" to routineTemplates[4],
            "demo_r_full" to routineTemplates[7]
        )
        val dayMap = mapOf(
            "demo_r_push" to listOf("MON"),
            "demo_r_pull" to listOf("TUE"),
            "demo_r_legs" to listOf("THU"),
            "demo_r_upper" to listOf("FRI"),
            "demo_r_lower" to emptyList(),
            "demo_r_full" to emptyList()
        )
        return starterIds.map { (docId, tpl) ->
            docId to Routine(
                id = docId,
                userId = uid,
                name = tpl.name,
                splitCategory = tpl.splitCategory,
                targetDays = dayMap[docId].orEmpty(),
                targetSets = tpl.exercises.sumOf { it.targetSets },
                estimatedMinutes = tpl.estimatedMinutes,
                notes = tpl.description,
                demoData = true,
                exercises = tpl.exercises
            )
        }
    }

    fun defaultWeeklySchedule(): Map<String, String> = mapOf(
        "MON" to "demo_r_push",
        "TUE" to "demo_r_pull",
        "WED" to "REST",
        "THU" to "demo_r_legs",
        "FRI" to "demo_r_upper",
        "SAT" to "REST",
        "SUN" to "REST"
    )

    fun createStarterWorkouts(uid: String, nowMillis: Long): List<Pair<String, WorkoutRecord>> {
        val dayMs = 86_400_000L

        fun makeWorkout(
            id: String,
            name: String,
            routineId: String,
            daysAgo: Int,
            durationSec: Long,
            notes: String,
            exercises: List<WorkoutExercise>
        ): Pair<String, WorkoutRecord> {
            val started = nowMillis - daysAgo * dayMs - durationSec * 1000L
            val completed = started + durationSec * 1000L
            return id to WorkoutRecord(
                id = id,
                userId = uid,
                name = name,
                routineId = routineId,
                startedAtMillis = started,
                completedAtMillis = completed,
                durationSeconds = durationSec,
                status = WorkoutStatus.COMPLETED.name,
                notes = notes,
                demoData = true,
                exercises = exercises
            ).recalculated()
        }

        fun makeEx(
            exId: String,
            order: Long,
            sets: List<Triple<Double, Long, Boolean>>,
            notes: String = ""
        ): WorkoutExercise {
            val catalog = ExerciseCatalog.findById(exId)
            return WorkoutExercise(
                exerciseId = exId,
                name = catalog?.name ?: exId,
                primaryMuscle = catalog?.primaryMuscle ?: "Chest",
                equipment = catalog?.equipment ?: "Barbell",
                order = order,
                restSeconds = 90L,
                notes = notes,
                sets = sets.mapIndexed { idx, (w, r, pr) ->
                    WorkoutSet(
                        setId = "${exId}_s$idx",
                        type = SetType.NORMAL.name,
                        weightKg = w,
                        reps = r,
                        completed = true,
                        completedAtMillis = nowMillis,
                        prAchieved = pr
                    )
                }
            )
        }

        return listOf(
            makeWorkout(
                "demo_w_1", "Push Day", "demo_r_push", 22, 3180,
                "Baseline push session, felt snappy.",
                listOf(
                    makeEx("barbell_bench_press", 0, listOf(Triple(75.0, 8L, false), Triple(75.0, 8L, false), Triple(75.0, 8L, false))),
                    makeEx("incline_dumbbell_press", 1, listOf(Triple(26.0, 10L, false), Triple(26.0, 10L, false), Triple(26.0, 9L, false))),
                    makeEx("overhead_barbell_press", 2, listOf(Triple(45.0, 8L, false), Triple(45.0, 8L, false), Triple(45.0, 7L, false))),
                    makeEx("dumbbell_lateral_raise", 3, listOf(Triple(10.0, 15L, false), Triple(10.0, 15L, false), Triple(10.0, 14L, false))),
                    makeEx("tricep_rope_pushdown", 4, listOf(Triple(25.0, 12L, false), Triple(25.0, 12L, false), Triple(25.0, 12L, false)))
                )
            ),
            makeWorkout(
                "demo_w_2", "Pull Day", "demo_r_pull", 19, 3240,
                "Clean vertical & horizontal pulls.",
                listOf(
                    makeEx("pull_ups", 0, listOf(Triple(0.0, 8L, false), Triple(0.0, 8L, false), Triple(0.0, 7L, false))),
                    makeEx("barbell_bent_over_row", 1, listOf(Triple(70.0, 8L, false), Triple(70.0, 8L, false), Triple(70.0, 8L, false))),
                    makeEx("seated_cable_row", 2, listOf(Triple(55.0, 12L, false), Triple(55.0, 12L, false), Triple(55.0, 11L, false))),
                    makeEx("incline_db_curl", 3, listOf(Triple(12.0, 12L, false), Triple(12.0, 12L, false), Triple(12.0, 11L, false)))
                )
            ),
            makeWorkout(
                "demo_w_3", "Leg Day", "demo_r_legs", 16, 3660,
                "Deep squats, controlled RDL tempo.",
                listOf(
                    makeEx("barbell_back_squat", 0, listOf(Triple(100.0, 6L, false), Triple(100.0, 6L, false), Triple(100.0, 6L, false))),
                    makeEx("romanian_deadlift", 1, listOf(Triple(85.0, 8L, false), Triple(85.0, 8L, false), Triple(85.0, 8L, false))),
                    makeEx("leg_press", 2, listOf(Triple(160.0, 12L, false), Triple(160.0, 12L, false), Triple(160.0, 12L, false))),
                    makeEx("standing_calf_raise", 3, listOf(Triple(65.0, 15L, false), Triple(65.0, 15L, false), Triple(65.0, 15L, false)))
                )
            ),
            makeWorkout(
                "demo_w_4", "Push Day", "demo_r_push", 12, 3300,
                "Added +2.5 kg to bench, smooth bar speed.",
                listOf(
                    makeEx("barbell_bench_press", 0, listOf(Triple(77.5, 8L, true), Triple(77.5, 8L, false), Triple(77.5, 8L, false))),
                    makeEx("incline_dumbbell_press", 1, listOf(Triple(28.0, 10L, true), Triple(28.0, 10L, false), Triple(28.0, 10L, false))),
                    makeEx("overhead_barbell_press", 2, listOf(Triple(47.5, 8L, true), Triple(47.5, 8L, false), Triple(47.5, 8L, false))),
                    makeEx("dumbbell_lateral_raise", 3, listOf(Triple(12.0, 15L, true), Triple(12.0, 15L, false), Triple(12.0, 14L, false))),
                    makeEx("tricep_rope_pushdown", 4, listOf(Triple(27.5, 12L, true), Triple(27.5, 12L, false), Triple(27.5, 11L, false)))
                )
            ),
            makeWorkout(
                "demo_w_5", "Pull Day", "demo_r_pull", 9, 3420,
                "Locked in barbell rows at 75 kg.",
                listOf(
                    makeEx("pull_ups", 0, listOf(Triple(0.0, 9L, true), Triple(0.0, 9L, false), Triple(0.0, 8L, false))),
                    makeEx("barbell_bent_over_row", 1, listOf(Triple(75.0, 8L, true), Triple(75.0, 8L, false), Triple(75.0, 8L, false))),
                    makeEx("seated_cable_row", 2, listOf(Triple(60.0, 12L, true), Triple(60.0, 12L, false), Triple(60.0, 12L, false))),
                    makeEx("face_pull", 3, listOf(Triple(22.5, 15L, false), Triple(22.5, 15L, false), Triple(22.5, 15L, false))),
                    makeEx("incline_db_curl", 4, listOf(Triple(14.0, 12L, true), Triple(14.0, 12L, false), Triple(14.0, 11L, false)))
                )
            ),
            makeWorkout(
                "demo_w_6", "Leg Day", "demo_r_legs", 6, 3720,
                "Hit 110 kg × 6 PR on back squat!",
                listOf(
                    makeEx("barbell_back_squat", 0, listOf(Triple(110.0, 6L, true), Triple(110.0, 6L, false), Triple(110.0, 6L, false))),
                    makeEx("romanian_deadlift", 1, listOf(Triple(95.0, 8L, true), Triple(95.0, 8L, false), Triple(95.0, 8L, false))),
                    makeEx("leg_press", 2, listOf(Triple(180.0, 12L, true), Triple(180.0, 12L, false), Triple(180.0, 12L, false))),
                    makeEx("seated_leg_curl", 3, listOf(Triple(55.0, 12L, false), Triple(55.0, 12L, false), Triple(55.0, 12L, false))),
                    makeEx("standing_calf_raise", 4, listOf(Triple(70.0, 15L, true), Triple(70.0, 15L, false), Triple(70.0, 15L, false)))
                )
            ),
            makeWorkout(
                "demo_w_7", "Push Day", "demo_r_push", 3, 3360,
                "Bench PR 82.5 kg × 8! Great lockout.",
                listOf(
                    makeEx("barbell_bench_press", 0, listOf(Triple(82.5, 8L, true), Triple(82.5, 8L, false), Triple(82.5, 8L, false)), "All sets crisp — ready for 85 kg"),
                    makeEx("incline_dumbbell_press", 1, listOf(Triple(30.0, 10L, true), Triple(30.0, 10L, false), Triple(30.0, 10L, false))),
                    makeEx("overhead_barbell_press", 2, listOf(Triple(50.0, 8L, true), Triple(50.0, 8L, false), Triple(50.0, 8L, false))),
                    makeEx("dumbbell_lateral_raise", 3, listOf(Triple(12.0, 16L, true), Triple(12.0, 15L, false), Triple(12.0, 15L, false))),
                    makeEx("tricep_rope_pushdown", 4, listOf(Triple(27.5, 13L, false), Triple(27.5, 12L, false), Triple(27.5, 12L, false)))
                )
            ),
            makeWorkout(
                "demo_w_8", "Upper Body", "demo_r_upper", 1, 3120,
                "Strong vertical pull and arm pump.",
                listOf(
                    makeEx("incline_barbell_press", 0, listOf(Triple(72.5, 8L, true), Triple(72.5, 8L, false), Triple(72.5, 8L, false))),
                    makeEx("lat_pulldown", 1, listOf(Triple(67.5, 10L, true), Triple(67.5, 10L, false), Triple(67.5, 10L, false))),
                    makeEx("single_arm_db_row", 2, listOf(Triple(34.0, 10L, false), Triple(34.0, 10L, false), Triple(34.0, 10L, false))),
                    makeEx("ez_bar_curl", 3, listOf(Triple(32.5, 12L, true), Triple(32.5, 12L, false), Triple(32.5, 11L, false))),
                    makeEx("overhead_cable_extension", 4, listOf(Triple(27.5, 12L, false), Triple(27.5, 12L, false), Triple(27.5, 12L, false)))
                )
            )
        )
    }

    fun createStarterPersonalRecords(uid: String, nowMillis: Long): List<Pair<String, PersonalRecord>> {
        val dayMs = 86_400_000L
        fun epley(w: Double, r: Long) = ((w * (1.0 + r / 30.0)) * 10.0).roundToInt() / 10.0

        return listOf(
            "demo_pr_bench_w" to PersonalRecord(
                id = "demo_pr_bench_w",
                userId = uid,
                exerciseId = "barbell_bench_press",
                exerciseName = "Barbell Bench Press",
                recordType = PrType.MAX_WEIGHT.name,
                newValue = 82.5,
                previousValue = 77.5,
                weightKg = 82.5,
                reps = 8,
                achievedAtMillis = nowMillis - 3 * dayMs,
                workoutId = "demo_w_7",
                demoData = true
            ),
            "demo_pr_bench_1rm" to PersonalRecord(
                id = "demo_pr_bench_1rm",
                userId = uid,
                exerciseId = "barbell_bench_press",
                exerciseName = "Barbell Bench Press",
                recordType = PrType.EST_1RM.name,
                newValue = epley(82.5, 8),
                previousValue = epley(77.5, 8),
                weightKg = 82.5,
                reps = 8,
                achievedAtMillis = nowMillis - 3 * dayMs,
                workoutId = "demo_w_7",
                demoData = true
            ),
            "demo_pr_squat_w" to PersonalRecord(
                id = "demo_pr_squat_w",
                userId = uid,
                exerciseId = "barbell_back_squat",
                exerciseName = "Barbell Back Squat",
                recordType = PrType.MAX_WEIGHT.name,
                newValue = 110.0,
                previousValue = 100.0,
                weightKg = 110.0,
                reps = 6,
                achievedAtMillis = nowMillis - 6 * dayMs,
                workoutId = "demo_w_6",
                demoData = true
            ),
            "demo_pr_squat_1rm" to PersonalRecord(
                id = "demo_pr_squat_1rm",
                userId = uid,
                exerciseId = "barbell_back_squat",
                exerciseName = "Barbell Back Squat",
                recordType = PrType.EST_1RM.name,
                newValue = epley(110.0, 6),
                previousValue = epley(100.0, 6),
                weightKg = 110.0,
                reps = 6,
                achievedAtMillis = nowMillis - 6 * dayMs,
                workoutId = "demo_w_6",
                demoData = true
            ),
            "demo_pr_rdl_w" to PersonalRecord(
                id = "demo_pr_rdl_w",
                userId = uid,
                exerciseId = "romanian_deadlift",
                exerciseName = "Barbell Romanian Deadlift",
                recordType = PrType.MAX_WEIGHT.name,
                newValue = 95.0,
                previousValue = 85.0,
                weightKg = 95.0,
                reps = 8,
                achievedAtMillis = nowMillis - 6 * dayMs,
                workoutId = "demo_w_6",
                demoData = true
            ),
            "demo_pr_ohp_w" to PersonalRecord(
                id = "demo_pr_ohp_w",
                userId = uid,
                exerciseId = "overhead_barbell_press",
                exerciseName = "Barbell Overhead Press",
                recordType = PrType.MAX_WEIGHT.name,
                newValue = 50.0,
                previousValue = 47.5,
                weightKg = 50.0,
                reps = 8,
                achievedAtMillis = nowMillis - 3 * dayMs,
                workoutId = "demo_w_7",
                demoData = true
            )
        )
    }

    fun createStarterMeasurements(uid: String, nowMillis: Long): List<Pair<String, BodyMeasurement>> {
        val dayMs = 86_400_000L
        val points = listOf(
            Triple(35, 79.6, 15.8),
            Triple(28, 79.2, 15.5),
            Triple(21, 78.8, 15.1),
            Triple(14, 78.5, 14.8),
            Triple(7, 78.1, 14.5),
            Triple(1, 77.9, 14.2)
        )
        return points.mapIndexed { idx, (daysAgo, bw, bf) ->
            val id = "demo_m_${idx + 1}"
            id to BodyMeasurement(
                id = id,
                userId = uid,
                dateMillis = nowMillis - daysAgo * dayMs,
                bodyWeightKg = bw,
                bodyFatPercent = bf,
                chestCm = 103.0 + idx * 0.2,
                waistCm = 82.8 - idx * 0.3,
                hipsCm = 96.5 - idx * 0.1,
                armsCm = 37.2 + idx * 0.15,
                thighsCm = 58.5 + idx * 0.1,
                calvesCm = 38.0,
                notes = if (idx == points.lastIndex) "Morning fasted check-in" else "",
                demoData = true
            )
        }
    }
}

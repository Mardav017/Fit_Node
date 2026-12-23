package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class FitNodeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.withFirestoreLogging(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .withFirestoreLogging(uid, OperationType.GET, path)
        )
    }

    fun observeWorkouts(userId: String): Flow<List<WorkoutRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/workouts"
        emitAll(
            userDoc(uid).collection("workouts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WorkoutRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startedAtMillis }
                }
                .withFirestoreLogging(uid, OperationType.LIST, path)
        )
    }

    fun observeRoutines(userId: String): Flow<List<Routine>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/routines"
        emitAll(
            userDoc(uid).collection("routines")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Routine::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .withFirestoreLogging(uid, OperationType.LIST, path)
        )
    }

    fun observeCustomExercises(userId: String): Flow<List<CustomExercise>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/custom_exercises"
        emitAll(
            userDoc(uid).collection("custom_exercises")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomExercise::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .withFirestoreLogging(uid, OperationType.LIST, path)
        )
    }

    fun observeMeasurements(userId: String): Flow<List<BodyMeasurement>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/measurements"
        emitAll(
            userDoc(uid).collection("measurements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BodyMeasurement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateMillis }
                }
                .withFirestoreLogging(uid, OperationType.LIST, path)
        )
    }

    fun observePersonalRecords(userId: String): Flow<List<PersonalRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/personal_records"
        emitAll(
            userDoc(uid).collection("personal_records")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PersonalRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.achievedAtMillis }
                }
                .withFirestoreLogging(uid, OperationType.LIST, path)
        )
    }

    /**
     * Saves the user's completed onboarding profile without seeding any fake workouts,
     * routines, measurements, or PRs. Preserves existing profile documents cleanly if updated.
     */
    suspend fun saveOnboardingProfile(
        userId: String,
        profile: UserProfile
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            val finalized = profile.copy(
                userId = uid,
                onboardingCompleted = true,
                demoSeeded = false
            )
            if (!snap.exists()) {
                userDoc(uid).set(finalized.toCreateMap(uid)).await()
            } else {
                val updateFields = mutableMapOf<String, Any?>(
                    "username" to finalized.username.ifBlank { "Athlete" }.take(60),
                    "age" to finalized.age?.coerceIn(13L, 120L),
                    "sex" to finalized.sex?.takeIf { it.isNotBlank() }?.take(30),
                    "fitnessGoal" to (finalized.fitnessGoals.firstOrNull() ?: finalized.fitnessGoal).ifBlank { "Build muscle" }.take(60),
                    "fitnessGoals" to finalized.fitnessGoals.take(8).map { it.take(60) },
                    "experienceLevel" to finalized.experienceLevel.ifBlank { "Intermediate" }.take(40),
                    "weightUnit" to if (finalized.weightUnit == "lbs") "lbs" else "kg",
                    "heightUnit" to if (finalized.heightUnit == "ft_in") "ft_in" else "cm",
                    "heightCm" to finalized.heightCm.coerceIn(0.0, 300.0),
                    "bodyWeightKg" to finalized.bodyWeightKg.coerceIn(0.0, 500.0),
                    "bmiValue" to finalized.bmiValue?.coerceIn(0.0, 100.0),
                    "bmiCategory" to finalized.bmiCategory?.takeIf { it.isNotBlank() }?.take(40),
                    "trainingDaysPerWeek" to finalized.trainingDaysPerWeek.coerceIn(1L, 7L),
                    "preferredDurationMin" to finalized.preferredDurationMin.coerceIn(15L, 240L),
                    "equipmentAccess" to finalized.equipmentAccess.take(12).map { it.take(50) },
                    "preferredSplit" to finalized.preferredSplit?.takeIf { it.isNotBlank() }?.take(60),
                    "defaultRestSeconds" to finalized.defaultRestSeconds.coerceIn(15L, 600L),
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                userDoc(uid).update(updateFields as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(userId: String, fields: Map<String, Any?>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleaned = fields.filterValues { it != null }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            @Suppress("UNCHECKED_CAST")
            userDoc(uid).update(cleaned as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorkout(userId: String, workout: WorkoutRecord, isNew: Boolean): Result<String> {
        val docId = workout.id.ifBlank { "w_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val path = "users/$userId/workouts/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("workouts").document(docId)
            if (isNew) {
                docRef.set(workout.toCreateMap(uid)).await()
            } else {
                docRef.update(workout.toUpdateMap()).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkout(userId: String, workoutId: String): Result<Unit> {
        val path = "users/$userId/workouts/$workoutId"
        return try {
            val uid = requireUserId(userId)
            require(workoutId.isNotBlank())
            userDoc(uid).collection("workouts").document(workoutId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRoutine(userId: String, routine: Routine, isNew: Boolean): Result<String> {
        val docId = routine.id.ifBlank { "r_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val path = "users/$userId/routines/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("routines").document(docId)
            if (isNew) {
                docRef.set(routine.toCreateMap(uid)).await()
            } else {
                docRef.update(routine.toUpdateMap()).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutine(userId: String, routineId: String): Result<Unit> {
        val path = "users/$userId/routines/$routineId"
        return try {
            val uid = requireUserId(userId)
            require(routineId.isNotBlank())
            userDoc(uid).collection("routines").document(routineId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomExercise(userId: String, exercise: CustomExercise, isNew: Boolean): Result<String> {
        val docId = exercise.id.ifBlank { "ex_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val path = "users/$userId/custom_exercises/$docId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("custom_exercises").document(docId)
            if (isNew) {
                docRef.set(exercise.toCreateMap(uid)).await()
            } else {
                docRef.update(exercise.toUpdateMap()).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomExercise(userId: String, exerciseId: String): Result<Unit> {
        val path = "users/$userId/custom_exercises/$exerciseId"
        return try {
            val uid = requireUserId(userId)
            require(exerciseId.isNotBlank())
            userDoc(uid).collection("custom_exercises").document(exerciseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMeasurement(userId: String, measurement: BodyMeasurement): Result<String> {
        val docId = measurement.id.ifBlank { "m_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val path = "users/$userId/measurements/$docId"
        return try {
            val uid = requireUserId(userId)
            userDoc(uid).collection("measurements").document(docId)
                .set(measurement.toCreateMap(uid)).await()
            if (measurement.bodyWeightKg != null && measurement.bodyWeightKg > 0.0) {
                userDoc(uid).update(
                    mapOf(
                        "bodyWeightKg" to measurement.bodyWeightKg.coerceIn(0.0, 500.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMeasurement(userId: String, measurementId: String): Result<Unit> {
        val path = "users/$userId/measurements/$measurementId"
        return try {
            val uid = requireUserId(userId)
            require(measurementId.isNotBlank())
            userDoc(uid).collection("measurements").document(measurementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePersonalRecords(userId: String, records: List<PersonalRecord>): Result<Unit> {
        if (records.isEmpty()) return Result.success(Unit)
        val path = "users/$userId/personal_records"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            records.forEach { pr ->
                val id = pr.id.ifBlank { "pr_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
                batch.set(userDoc(uid).collection("personal_records").document(id), pr.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearDemoData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val collections = listOf("workouts", "routines", "measurements", "personal_records")
            val batch = db.batch()
            for (col in collections) {
                val docs = userDoc(uid).collection(col).whereEqualTo("demoData", true).get().await()
                docs.documents.forEach { batch.delete(it.reference) }
            }
            batch.update(
                userDoc(uid),
                mapOf(
                    "demoSeeded" to false,
                    "weeklySchedule" to mapOf(
                        "MON" to "REST", "TUE" to "REST", "WED" to "REST",
                        "THU" to "REST", "FRI" to "REST", "SAT" to "REST", "SUN" to "REST"
                    ),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun resetAllData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val collections = listOf("workouts", "routines", "custom_exercises", "measurements", "personal_records")
            val batch = db.batch()
            for (col in collections) {
                val docs = userDoc(uid).collection(col).get().await()
                docs.documents.forEach { batch.delete(it.reference) }
            }
            batch.update(
                userDoc(uid),
                mapOf(
                    "demoSeeded" to false,
                    "favoriteExerciseIds" to emptyList<String>(),
                    "weeklySchedule" to mapOf(
                        "MON" to "REST", "TUE" to "REST", "WED" to "REST",
                        "THU" to "REST", "FRI" to "REST", "SAT" to "REST", "SUN" to "REST"
                    ),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun buildExportJson(
        profile: UserProfile,
        routines: List<Routine>,
        workouts: List<WorkoutRecord>,
        measurements: List<BodyMeasurement>
    ): String {
        val root = JSONObject()
        root.put("app", "FitNode")
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("username", profile.username)
        root.put("weightUnit", profile.weightUnit)

        val routinesArr = JSONArray()
        routines.forEach { r ->
            routinesArr.put(JSONObject().apply {
                put("name", r.name)
                put("splitCategory", r.splitCategory)
                put("estimatedMinutes", r.estimatedMinutes)
                put("notes", r.notes)
                put("exercises", JSONArray().apply {
                    r.exercises.forEach { ex ->
                        put(JSONObject().apply {
                            put("exerciseId", ex.exerciseId)
                            put("name", ex.name)
                            put("primaryMuscle", ex.primaryMuscle)
                            put("equipment", ex.equipment)
                            put("targetSets", ex.targetSets)
                            put("targetReps", ex.targetReps)
                            put("targetWeightKg", ex.targetWeightKg)
                            put("restSeconds", ex.restSeconds)
                        })
                    }
                })
            })
        }
        root.put("routines", routinesArr)

        val workoutsArr = JSONArray()
        workouts.filter { it.statusEnum() == WorkoutStatus.COMPLETED }.forEach { w ->
            workoutsArr.put(JSONObject().apply {
                put("name", w.name)
                put("startedAtMillis", w.startedAtMillis)
                put("completedAtMillis", w.completedAtMillis)
                put("durationSeconds", w.durationSeconds)
                put("notes", w.notes)
                put("exercises", JSONArray().apply {
                    w.exercises.forEach { ex ->
                        put(JSONObject().apply {
                            put("exerciseId", ex.exerciseId)
                            put("name", ex.name)
                            put("primaryMuscle", ex.primaryMuscle)
                            put("equipment", ex.equipment)
                            put("sets", JSONArray().apply {
                                ex.sets.forEach { s ->
                                    put(JSONObject().apply {
                                        put("type", s.type)
                                        put("weightKg", s.weightKg)
                                        put("reps", s.reps)
                                        put("completed", s.completed)
                                    })
                                }
                            })
                        })
                    }
                })
            })
        }
        root.put("workouts", workoutsArr)

        val measArr = JSONArray()
        measurements.forEach { m ->
            measArr.put(JSONObject().apply {
                put("dateMillis", m.dateMillis)
                m.bodyWeightKg?.let { put("bodyWeightKg", it) }
                m.bodyFatPercent?.let { put("bodyFatPercent", it) }
                m.waistCm?.let { put("waistCm", it) }
                put("notes", m.notes)
            })
        }
        root.put("measurements", measArr)
        return root.toString(2)
    }

    suspend fun importDataJson(userId: String, jsonText: String): Result<Int> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val root = JSONObject(jsonText)
            val batch = db.batch()
            var importedCount = 0

            val routinesArr = root.optJSONArray("routines")
            if (routinesArr != null) {
                for (i in 0 until routinesArr.length().coerceAtMost(30)) {
                    val obj = routinesArr.getJSONObject(i)
                    val exArr = obj.optJSONArray("exercises") ?: JSONArray()
                    val exercises = mutableListOf<RoutineExercise>()
                    for (j in 0 until exArr.length().coerceAtMost(30)) {
                        val eObj = exArr.getJSONObject(j)
                        exercises.add(
                            RoutineExercise(
                                exerciseId = eObj.optString("exerciseId", "custom_$j"),
                                name = eObj.optString("name", "Exercise"),
                                primaryMuscle = eObj.optString("primaryMuscle", "Full body"),
                                equipment = eObj.optString("equipment", "Barbell"),
                                order = j.toLong(),
                                targetSets = eObj.optLong("targetSets", 3L),
                                targetReps = eObj.optLong("targetReps", 10L),
                                targetWeightKg = eObj.optDouble("targetWeightKg", 0.0),
                                restSeconds = eObj.optLong("restSeconds", 90L)
                            )
                        )
                    }
                    val routine = Routine(
                        userId = uid,
                        name = obj.optString("name", "Imported Routine"),
                        splitCategory = obj.optString("splitCategory", "Custom"),
                        estimatedMinutes = obj.optLong("estimatedMinutes", 45L),
                        notes = obj.optString("notes", ""),
                        demoData = false,
                        exercises = exercises
                    )
                    val docId = "imp_r_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                    batch.set(userDoc(uid).collection("routines").document(docId), routine.toCreateMap(uid))
                    importedCount++
                }
            }

            val workoutsArr = root.optJSONArray("workouts")
            if (workoutsArr != null) {
                for (i in 0 until workoutsArr.length().coerceAtMost(40)) {
                    val obj = workoutsArr.getJSONObject(i)
                    val exArr = obj.optJSONArray("exercises") ?: JSONArray()
                    val exercises = mutableListOf<WorkoutExercise>()
                    for (j in 0 until exArr.length().coerceAtMost(30)) {
                        val eObj = exArr.getJSONObject(j)
                        val setsArr = eObj.optJSONArray("sets") ?: JSONArray()
                        val sets = mutableListOf<WorkoutSet>()
                        for (k in 0 until setsArr.length().coerceAtMost(20)) {
                            val sObj = setsArr.getJSONObject(k)
                            sets.add(
                                WorkoutSet(
                                    setId = "s_${j}_$k",
                                    type = sObj.optString("type", SetType.NORMAL.name),
                                    weightKg = sObj.optDouble("weightKg", 0.0),
                                    reps = sObj.optLong("reps", 0L),
                                    completed = sObj.optBoolean("completed", true)
                                )
                            )
                        }
                        exercises.add(
                            WorkoutExercise(
                                exerciseId = eObj.optString("exerciseId", "custom_$j"),
                                name = eObj.optString("name", "Exercise"),
                                primaryMuscle = eObj.optString("primaryMuscle", "Full body"),
                                equipment = eObj.optString("equipment", "Barbell"),
                                order = j.toLong(),
                                sets = sets
                            )
                        )
                    }
                    val workout = WorkoutRecord(
                        userId = uid,
                        name = obj.optString("name", "Imported Workout"),
                        startedAtMillis = obj.optLong("startedAtMillis", System.currentTimeMillis()),
                        completedAtMillis = obj.optLong("completedAtMillis", System.currentTimeMillis()),
                        durationSeconds = obj.optLong("durationSeconds", 1800L),
                        status = WorkoutStatus.COMPLETED.name,
                        notes = obj.optString("notes", ""),
                        demoData = false,
                        exercises = exercises
                    ).recalculated()
                    val docId = "imp_w_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                    batch.set(userDoc(uid).collection("workouts").document(docId), workout.toCreateMap(uid))
                    importedCount++
                }
            }

            if (importedCount > 0) {
                batch.commit().await()
            }
            Result.success(importedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

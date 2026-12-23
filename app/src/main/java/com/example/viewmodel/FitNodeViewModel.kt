package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BodyMeasurement
import com.example.data.CustomExercise
import com.example.data.Exercise
import com.example.data.ExerciseCatalog
import com.example.data.FitNodeRepository
import com.example.data.PersonalRecord
import com.example.data.PrType
import com.example.data.Routine
import com.example.data.RoutineExercise
import com.example.data.SetType
import com.example.data.StarterDataFactory
import com.example.data.UserProfile
import com.example.data.WorkoutExercise
import com.example.data.WorkoutRecord
import com.example.data.WorkoutSet
import com.example.data.WorkoutStatus
import com.example.domain.AnalyticsEngine
import com.example.domain.MuscleImpactEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class RestTimerState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 0,
    val fullScreen: Boolean = false,
    val completedEventId: Long = 0L
)

data class CompletedWorkoutSummary(
    val workout: WorkoutRecord,
    val achievedPrs: List<PersonalRecord>
)

data class FitNodeDataBundle(
    val profile: UserProfile = UserProfile(),
    val profileExists: Boolean = false,
    val needsOnboarding: Boolean = false,
    val demoMode: Boolean = false,
    val workouts: List<WorkoutRecord> = emptyList(),
    val routines: List<Routine> = emptyList(),
    val customExercises: List<CustomExercise> = emptyList(),
    val measurements: List<BodyMeasurement> = emptyList(),
    val personalRecords: List<PersonalRecord> = emptyList()
) {
    val allExercises: List<Exercise>
        get() = ExerciseCatalog.builtInExercises + customExercises.map { it.toExercise() }

    val activeWorkout: WorkoutRecord?
        get() = workouts.firstOrNull {
            it.statusEnum() == WorkoutStatus.ACTIVE || it.statusEnum() == WorkoutStatus.PAUSED
        }

    val completedWorkouts: List<WorkoutRecord>
        get() = AnalyticsEngine.completedWorkouts(workouts)

    val hasLegacyDemoData: Boolean
        get() = !demoMode && (
            profile.demoSeeded ||
                workouts.any { it.demoData } ||
                routines.any { it.demoData } ||
                measurements.any { it.demoData } ||
                personalRecords.any { it.demoData }
            )
}

class FitNodeViewModel(
    private val repository: FitNodeRepository,
    val currentUserId: String,
    val initialDisplayName: String,
    val initialPhotoUrl: String?
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _prCelebration = MutableStateFlow<PersonalRecord?>(null)
    val prCelebration: StateFlow<PersonalRecord?> = _prCelebration.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _activeElapsedSeconds = MutableStateFlow(0L)
    val activeElapsedSeconds: StateFlow<Long> = _activeElapsedSeconds.asStateFlow()

    private val _activeWorkoutVisible = MutableStateFlow(false)
    val activeWorkoutVisible: StateFlow<Boolean> = _activeWorkoutVisible.asStateFlow()

    private val _completedSummary = MutableStateFlow<CompletedWorkoutSummary?>(null)
    val completedSummary: StateFlow<CompletedWorkoutSummary?> = _completedSummary.asStateFlow()

    // Isolated in-memory Demo Mode (never merges with or mutates Firestore)
    private val _demoBundle = MutableStateFlow<FitNodeDataBundle?>(null)

    private var restTimerJob: Job? = null
    private var workoutTickerJob: Job? = null
    private var lastSyncedActiveId: String? = null
    private val sessionPrs = mutableListOf<PersonalRecord>()

    private fun <T> kotlinx.coroutines.flow.Flow<T>.unwrapFirestoreErrors(label: String) =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing $label", root)
            throw root
        }

    private val liveDataFlow = combine(
        repository.observeProfile(currentUserId).unwrapFirestoreErrors("profile"),
        repository.observeWorkouts(currentUserId).unwrapFirestoreErrors("workouts"),
        repository.observeRoutines(currentUserId).unwrapFirestoreErrors("routines"),
        repository.observeCustomExercises(currentUserId).unwrapFirestoreErrors("custom_exercises"),
        repository.observeMeasurements(currentUserId).unwrapFirestoreErrors("measurements"),
        repository.observePersonalRecords(currentUserId).unwrapFirestoreErrors("personal_records")
    ) { arr ->
        val rawProfile = arr[0] as UserProfile?
        @Suppress("UNCHECKED_CAST")
        val workouts = arr[1] as List<WorkoutRecord>
        @Suppress("UNCHECKED_CAST")
        val routines = arr[2] as List<Routine>
        @Suppress("UNCHECKED_CAST")
        val customEx = arr[3] as List<CustomExercise>
        @Suppress("UNCHECKED_CAST")
        val measurements = arr[4] as List<BodyMeasurement>
        @Suppress("UNCHECKED_CAST")
        val prs = arr[5] as List<PersonalRecord>

        val exists = rawProfile != null
        // Preserve existing pre-upgrade accounts (where onboardingCompleted is null) while
        // requiring onboarding for brand-new users (profile doesn't exist or explicitly false).
        val needsOnboarding = when {
            !exists -> true
            rawProfile.onboardingCompleted == false -> true
            else -> false
        }

        val effectiveProfile = rawProfile ?: UserProfile(
            userId = currentUserId,
            username = initialDisplayName.ifBlank { "Athlete" },
            photoUrl = initialPhotoUrl
        )

        FitNodeDataBundle(
            profile = effectiveProfile,
            profileExists = exists,
            needsOnboarding = needsOnboarding,
            demoMode = false,
            workouts = workouts,
            routines = routines,
            customExercises = customEx,
            measurements = measurements,
            personalRecords = prs
        )
    }

    val uiState: StateFlow<UiState<FitNodeDataBundle>> = combine(
        liveDataFlow,
        _demoBundle
    ) { live, demo ->
        val effective = demo ?: live
        syncWorkoutTicker(effective.activeWorkout)
        UiState.Success(effective) as UiState<FitNodeDataBundle>
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "FitNode stream failed", root)
        emit(UiState.Error(root.message ?: "Unable to sync FitNode data"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    private fun currentBundle(): FitNodeDataBundle? = (uiState.value as? UiState.Success)?.data
    private fun isDemoMode(): Boolean = _demoBundle.value != null

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun dismissPrCelebration() {
        _prCelebration.value = null
    }

    fun dismissCompletedSummary() {
        _completedSummary.value = null
    }

    fun openActiveWorkout() {
        _activeWorkoutVisible.value = true
    }

    fun minimizeActiveWorkout() {
        _activeWorkoutVisible.value = false
    }

    // --- ONBOARDING ---
    fun completeOnboarding(profile: UserProfile, onComplete: () -> Unit = {}) {
        val bmi = MuscleImpactEngine.calculateBmi(profile.bodyWeightKg, profile.heightCm)
        val enriched = profile.copy(
            userId = currentUserId,
            photoUrl = profile.photoUrl ?: initialPhotoUrl,
            bmiValue = bmi.value.takeIf { it > 0.0 },
            bmiCategory = bmi.category.takeIf { bmi.value > 0.0 },
            onboardingCompleted = true,
            demoSeeded = false
        )
        viewModelScope.launch {
            repository.saveOnboardingProfile(currentUserId, enriched)
                .onSuccess {
                    showToast("Welcome to FitNode, ${enriched.username}!")
                    onComplete()
                }
                .onFailure {
                    showToast("Could not save profile: ${it.localizedMessage ?: "Try again"}")
                }
        }
    }

    // --- ISOLATED DEMO MODE ---
    fun enterDemoMode() {
        val now = System.currentTimeMillis()
        val demoUid = "demo_sandbox"
        val demoProfile = UserProfile(
            id = demoUid,
            userId = demoUid,
            username = "Demo Athlete",
            age = 27L,
            sex = "Prefer not to say",
            fitnessGoal = "Build muscle",
            fitnessGoals = listOf("Build muscle", "Increase strength"),
            experienceLevel = "Intermediate",
            weightUnit = currentBundle()?.profile?.weightUnit ?: "kg",
            heightUnit = currentBundle()?.profile?.heightUnit ?: "cm",
            heightCm = 178.0,
            bodyWeightKg = 78.4,
            bmiValue = 24.7,
            bmiCategory = "Normal range",
            trainingDaysPerWeek = 4L,
            preferredDurationMin = 60L,
            equipmentAccess = listOf("Full Commercial Gym", "Barbell & Rack"),
            preferredSplit = "Push / Pull / Legs",
            onboardingCompleted = true,
            darkTheme = currentBundle()?.profile?.darkTheme ?: true,
            defaultRestSeconds = 90L,
            weeklySchedule = StarterDataFactory.defaultWeeklySchedule(),
            favoriteExerciseIds = listOf(
                "barbell_bench_press",
                "barbell_back_squat",
                "conventional_deadlift",
                "pull_ups"
            ),
            demoSeeded = true
        )
        val demoRoutines = StarterDataFactory.createStarterRoutines(demoUid).map { (id, r) ->
            r.copy(id = id, demoData = true)
        }
        val demoWorkouts = StarterDataFactory.createStarterWorkouts(demoUid, now).map { (id, w) ->
            val withId = w.copy(id = id, demoData = true)
            withId.copy(
                muscleImpacts = MuscleImpactEngine.calculateWorkoutImpact(withId),
                estimatedCalories = MuscleImpactEngine.estimateWorkoutCalories(withId, demoProfile.bodyWeightKg)
            )
        }.sortedByDescending { it.startedAtMillis }
        val demoPrs = StarterDataFactory.createStarterPersonalRecords(demoUid, now).map { (id, pr) ->
            pr.copy(id = id, demoData = true)
        }
        val demoMeasurements = StarterDataFactory.createStarterMeasurements(demoUid, now).map { (id, m) ->
            m.copy(id = id, demoData = true)
        }

        stopRestTimer()
        _activeWorkoutVisible.value = false
        _completedSummary.value = null
        _demoBundle.value = FitNodeDataBundle(
            profile = demoProfile,
            profileExists = true,
            needsOnboarding = false,
            demoMode = true,
            workouts = demoWorkouts,
            routines = demoRoutines,
            customExercises = emptyList(),
            measurements = demoMeasurements,
            personalRecords = demoPrs
        )
        showToast("Demo Mode active — isolated from your real account")
    }

    fun exitDemoMode() {
        stopRestTimer()
        _activeWorkoutVisible.value = false
        _completedSummary.value = null
        _demoBundle.value = null
        showToast("Exited Demo Mode — back to your personal FitNode")
    }

    // --- WORKOUT DURATION TICKER ---
    private fun syncWorkoutTicker(active: WorkoutRecord?) {
        if (active == null) {
            workoutTickerJob?.cancel()
            workoutTickerJob = null
            lastSyncedActiveId = null
            _activeElapsedSeconds.value = 0L
            return
        }
        if (lastSyncedActiveId != active.id) {
            lastSyncedActiveId = active.id
            val computed = if (active.statusEnum() == WorkoutStatus.ACTIVE && active.startedAtMillis > 0L) {
                val liveDiff = ((System.currentTimeMillis() - active.startedAtMillis) / 1000L).coerceAtLeast(0L)
                maxOf(active.durationSeconds, liveDiff).coerceAtMost(86400L)
            } else {
                active.durationSeconds
            }
            _activeElapsedSeconds.value = computed
        }
        if (active.statusEnum() == WorkoutStatus.ACTIVE) {
            if (workoutTickerJob == null || workoutTickerJob?.isActive != true) {
                workoutTickerJob = viewModelScope.launch {
                    while (true) {
                        delay(1000L)
                        _activeElapsedSeconds.update { it + 1L }
                    }
                }
            }
        } else {
            workoutTickerJob?.cancel()
            workoutTickerJob = null
        }
    }

    // --- START / RESUME / PAUSE / FINISH / CANCEL WORKOUT ---
    private fun persistNewWorkout(workout: WorkoutRecord) {
        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(workouts = listOf(workout) + b.workouts)
            }
        } else {
            viewModelScope.launch {
                repository.saveWorkout(currentUserId, workout, isNew = true)
                    .onFailure { showToast("Failed to start workout: ${it.localizedMessage}") }
            }
        }
    }

    fun startEmptyWorkout(name: String = "Quick Workout") {
        val bundle = currentBundle() ?: return
        if (bundle.activeWorkout != null) {
            _activeWorkoutVisible.value = true
            showToast("Resumed your active workout")
            return
        }
        sessionPrs.clear()
        val now = System.currentTimeMillis()
        val workout = WorkoutRecord(
            id = "w_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            userId = bundle.profile.userId.ifBlank { currentUserId },
            name = name.ifBlank { "Quick Workout" },
            startedAtMillis = now,
            completedAtMillis = 0L,
            durationSeconds = 0L,
            status = WorkoutStatus.ACTIVE.name,
            demoData = bundle.demoMode,
            exercises = emptyList()
        )
        _activeElapsedSeconds.value = 0L
        _activeWorkoutVisible.value = true
        persistNewWorkout(workout)
    }

    fun startWorkoutFromRoutine(routine: Routine) {
        val bundle = currentBundle() ?: return
        if (bundle.activeWorkout != null) {
            _activeWorkoutVisible.value = true
            showToast("Finish or cancel current workout before starting a new one")
            return
        }
        sessionPrs.clear()
        val now = System.currentTimeMillis()
        val exercises = routine.exercises.sortedBy { it.order }.mapIndexed { idx, re ->
            val prevSets = AnalyticsEngine.previousPerformanceForExercise(bundle.workouts, re.exerciseId)
            val setCount = re.targetSets.toInt().coerceIn(1, 10)
            val sets = (0 until setCount).map { sIdx ->
                val prev = prevSets.getOrNull(sIdx) ?: prevSets.lastOrNull()
                WorkoutSet(
                    setId = "s_${idx}_${sIdx}_${System.nanoTime().toString().takeLast(4)}",
                    type = SetType.NORMAL.name,
                    weightKg = prev?.weightKg ?: re.targetWeightKg,
                    reps = prev?.reps ?: re.targetReps,
                    completed = false,
                    completedAtMillis = 0L,
                    prAchieved = false
                )
            }
            WorkoutExercise(
                exerciseId = re.exerciseId,
                name = re.name,
                primaryMuscle = re.primaryMuscle,
                equipment = re.equipment,
                order = idx.toLong(),
                restSeconds = re.restSeconds,
                notes = re.notes,
                sets = sets
            )
        }
        val workout = WorkoutRecord(
            id = "w_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            userId = bundle.profile.userId.ifBlank { currentUserId },
            name = routine.name,
            routineId = routine.id.ifBlank { null },
            startedAtMillis = now,
            completedAtMillis = 0L,
            durationSeconds = 0L,
            status = WorkoutStatus.ACTIVE.name,
            notes = "",
            demoData = bundle.demoMode,
            exercises = exercises
        )
        _activeElapsedSeconds.value = 0L
        _activeWorkoutVisible.value = true
        persistNewWorkout(workout)
    }

    fun startWorkoutFromTemplate(template: StarterDataFactory.RoutineTemplate) {
        val tempRoutine = Routine(
            id = "",
            userId = currentUserId,
            name = template.name,
            splitCategory = template.splitCategory,
            estimatedMinutes = template.estimatedMinutes,
            notes = template.description,
            exercises = template.exercises
        )
        startWorkoutFromRoutine(tempRoutine)
    }

    fun repeatWorkout(source: WorkoutRecord) {
        val bundle = currentBundle() ?: return
        if (bundle.activeWorkout != null) {
            _activeWorkoutVisible.value = true
            showToast("You already have an active workout")
            return
        }
        sessionPrs.clear()
        val now = System.currentTimeMillis()
        val copiedExercises = source.exercises.mapIndexed { idx, ex ->
            ex.copy(
                order = idx.toLong(),
                sets = ex.sets.mapIndexed { sIdx, s ->
                    s.copy(
                        setId = "s_${idx}_${sIdx}_${System.nanoTime().toString().takeLast(4)}",
                        completed = false,
                        completedAtMillis = 0L,
                        prAchieved = false
                    )
                }
            )
        }
        val workout = WorkoutRecord(
            id = "w_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            userId = bundle.profile.userId.ifBlank { currentUserId },
            name = source.name,
            routineId = source.routineId,
            startedAtMillis = now,
            completedAtMillis = 0L,
            durationSeconds = 0L,
            status = WorkoutStatus.ACTIVE.name,
            notes = "",
            demoData = bundle.demoMode,
            exercises = copiedExercises
        )
        _activeElapsedSeconds.value = 0L
        _activeWorkoutVisible.value = true
        persistNewWorkout(workout)
    }

    fun startQuickExerciseWorkout(exercise: Exercise) {
        val bundle = currentBundle() ?: return
        if (bundle.activeWorkout != null) {
            addExerciseToActiveWorkout(exercise)
            _activeWorkoutVisible.value = true
            showToast("Added ${exercise.name} to active workout")
            return
        }
        sessionPrs.clear()
        val prevSets = AnalyticsEngine.previousPerformanceForExercise(bundle.workouts, exercise.id)
        val defaultWeight = prevSets.firstOrNull()?.weightKg ?: 20.0
        val defaultReps = prevSets.firstOrNull()?.reps ?: 10L
        val workout = WorkoutRecord(
            id = "w_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            userId = bundle.profile.userId.ifBlank { currentUserId },
            name = "${exercise.primaryMuscle} Session",
            startedAtMillis = System.currentTimeMillis(),
            durationSeconds = 0L,
            status = WorkoutStatus.ACTIVE.name,
            demoData = bundle.demoMode,
            exercises = listOf(
                WorkoutExercise(
                    exerciseId = exercise.id,
                    name = exercise.name,
                    primaryMuscle = exercise.primaryMuscle,
                    equipment = exercise.equipment,
                    order = 0L,
                    restSeconds = bundle.profile.defaultRestSeconds,
                    sets = (0..2).map { i ->
                        WorkoutSet(
                            setId = "s_0_$i",
                            type = SetType.NORMAL.name,
                            weightKg = prevSets.getOrNull(i)?.weightKg ?: defaultWeight,
                            reps = prevSets.getOrNull(i)?.reps ?: defaultReps,
                            completed = false
                        )
                    }
                )
            )
        )
        _activeElapsedSeconds.value = 0L
        _activeWorkoutVisible.value = true
        persistNewWorkout(workout)
    }

    private fun updateActiveWorkout(transform: (WorkoutRecord) -> WorkoutRecord) {
        val active = currentBundle()?.activeWorkout ?: return
        val updated = transform(active).copy(
            durationSeconds = _activeElapsedSeconds.value.coerceIn(0L, 86400L)
        ).recalculated()
        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(workouts = b.workouts.map { if (it.id == updated.id) updated else it })
            }
        } else {
            viewModelScope.launch {
                repository.saveWorkout(currentUserId, updated, isNew = false)
                    .onFailure { showToast("Autosave error: ${it.localizedMessage}") }
            }
        }
    }

    fun togglePauseActiveWorkout() {
        updateActiveWorkout { w ->
            val nextStatus = if (w.statusEnum() == WorkoutStatus.ACTIVE) WorkoutStatus.PAUSED else WorkoutStatus.ACTIVE
            w.copy(status = nextStatus.name)
        }
    }

    fun updateActiveWorkoutMeta(name: String, notes: String) {
        updateActiveWorkout { w -> w.copy(name = name.ifBlank { w.name }, notes = notes) }
    }

    fun addExerciseToActiveWorkout(exercise: Exercise) {
        val bundle = currentBundle() ?: return
        val prevSets = AnalyticsEngine.previousPerformanceForExercise(bundle.workouts, exercise.id)
        val defaultWeight = prevSets.firstOrNull()?.weightKg ?: 0.0
        val defaultReps = prevSets.firstOrNull()?.reps ?: 10L
        updateActiveWorkout { w ->
            val idx = w.exercises.size
            val newEx = WorkoutExercise(
                exerciseId = exercise.id,
                name = exercise.name,
                primaryMuscle = exercise.primaryMuscle,
                equipment = exercise.equipment,
                order = idx.toLong(),
                restSeconds = bundle.profile.defaultRestSeconds,
                notes = "",
                sets = (0..2).map { sIdx ->
                    WorkoutSet(
                        setId = "s_${idx}_${sIdx}_${System.nanoTime().toString().takeLast(4)}",
                        type = SetType.NORMAL.name,
                        weightKg = prevSets.getOrNull(sIdx)?.weightKg ?: defaultWeight,
                        reps = prevSets.getOrNull(sIdx)?.reps ?: defaultReps,
                        completed = false
                    )
                }
            )
            w.copy(exercises = w.exercises + newEx)
        }
    }

    fun removeExerciseFromActiveWorkout(exerciseIndex: Int) {
        updateActiveWorkout { w ->
            val mutable = w.exercises.toMutableList()
            if (exerciseIndex in mutable.indices) mutable.removeAt(exerciseIndex)
            w.copy(exercises = mutable.mapIndexed { idx, ex -> ex.copy(order = idx.toLong()) })
        }
    }

    fun moveExerciseInActiveWorkout(exerciseIndex: Int, delta: Int) {
        updateActiveWorkout { w ->
            val target = exerciseIndex + delta
            if (exerciseIndex !in w.exercises.indices || target !in w.exercises.indices) return@updateActiveWorkout w
            val mutable = w.exercises.toMutableList()
            val item = mutable.removeAt(exerciseIndex)
            mutable.add(target, item)
            w.copy(exercises = mutable.mapIndexed { idx, ex -> ex.copy(order = idx.toLong()) })
        }
    }

    fun updateExerciseNotesInActiveWorkout(exerciseIndex: Int, notes: String) {
        updateActiveWorkout { w ->
            val mutable = w.exercises.toMutableList()
            if (exerciseIndex in mutable.indices) {
                mutable[exerciseIndex] = mutable[exerciseIndex].copy(notes = notes.take(500))
            }
            w.copy(exercises = mutable)
        }
    }

    fun updateExerciseRestSeconds(exerciseIndex: Int, restSeconds: Long) {
        updateActiveWorkout { w ->
            val mutable = w.exercises.toMutableList()
            if (exerciseIndex in mutable.indices) {
                mutable[exerciseIndex] = mutable[exerciseIndex].copy(restSeconds = restSeconds.coerceIn(15L, 600L))
            }
            w.copy(exercises = mutable)
        }
    }

    fun addSetToActiveExercise(exerciseIndex: Int, setType: SetType = SetType.NORMAL) {
        updateActiveWorkout { w ->
            val mutable = w.exercises.toMutableList()
            if (exerciseIndex in mutable.indices) {
                val ex = mutable[exerciseIndex]
                val last = ex.sets.lastOrNull()
                val newSet = WorkoutSet(
                    setId = "s_${exerciseIndex}_${ex.sets.size}_${System.nanoTime().toString().takeLast(5)}",
                    type = setType.name,
                    weightKg = last?.weightKg ?: 0.0,
                    reps = last?.reps ?: 10L,
                    completed = false
                )
                mutable[exerciseIndex] = ex.copy(sets = ex.sets + newSet)
            }
            w.copy(exercises = mutable)
        }
    }

    fun deleteSetFromActiveExercise(exerciseIndex: Int, setIndex: Int) {
        updateActiveWorkout { w ->
            val mutable = w.exercises.toMutableList()
            if (exerciseIndex in mutable.indices) {
                val ex = mutable[exerciseIndex]
                val sets = ex.sets.toMutableList()
                if (setIndex in sets.indices) sets.removeAt(setIndex)
                mutable[exerciseIndex] = ex.copy(sets = sets)
            }
            w.copy(exercises = mutable)
        }
    }

    fun cycleSetType(exerciseIndex: Int, setIndex: Int) {
        val types = SetType.entries
        updateActiveWorkout { w ->
            val mutable = w.exercises.toMutableList()
            if (exerciseIndex in mutable.indices) {
                val ex = mutable[exerciseIndex]
                val sets = ex.sets.toMutableList()
                if (setIndex in sets.indices) {
                    val current = sets[setIndex].setTypeEnum()
                    val next = types[(types.indexOf(current) + 1) % types.size]
                    sets[setIndex] = sets[setIndex].copy(type = next.name)
                }
                mutable[exerciseIndex] = ex.copy(sets = sets)
            }
            w.copy(exercises = mutable)
        }
    }

    fun updateSetWeightReps(exerciseIndex: Int, setIndex: Int, weightKg: Double, reps: Long) {
        updateActiveWorkout { w ->
            val mutable = w.exercises.toMutableList()
            if (exerciseIndex in mutable.indices) {
                val ex = mutable[exerciseIndex]
                val sets = ex.sets.toMutableList()
                if (setIndex in sets.indices) {
                    sets[setIndex] = sets[setIndex].copy(
                        weightKg = weightKg.coerceIn(0.0, 2000.0),
                        reps = reps.coerceIn(0L, 1000L)
                    )
                }
                mutable[exerciseIndex] = ex.copy(sets = sets)
            }
            w.copy(exercises = mutable)
        }
    }

    fun toggleSetCompletion(exerciseIndex: Int, setIndex: Int): Boolean {
        val bundle = currentBundle() ?: return false
        val active = bundle.activeWorkout ?: return false
        val ex = active.exercises.getOrNull(exerciseIndex) ?: return false
        val currentSet = ex.sets.getOrNull(setIndex) ?: return false
        val nowCompleting = !currentSet.completed
        val now = System.currentTimeMillis()

        val candidateSet = currentSet.copy(
            completed = nowCompleting,
            completedAtMillis = if (nowCompleting) now else 0L,
            prAchieved = false
        )

        val newPrs = if (nowCompleting) {
            AnalyticsEngine.detectSetPrs(
                exerciseId = ex.exerciseId,
                exerciseName = ex.name,
                set = candidateSet,
                historicalWorkouts = bundle.workouts,
                existingPrs = bundle.personalRecords,
                workoutId = active.id,
                uid = bundle.profile.userId.ifBlank { currentUserId },
                nowMillis = now
            )
        } else emptyList()

        val finalSet = candidateSet.copy(prAchieved = newPrs.isNotEmpty())

        updateActiveWorkout { w ->
            val mutable = w.exercises.toMutableList()
            if (exerciseIndex in mutable.indices) {
                val sets = mutable[exerciseIndex].sets.toMutableList()
                if (setIndex in sets.indices) sets[setIndex] = finalSet
                mutable[exerciseIndex] = mutable[exerciseIndex].copy(sets = sets)
            }
            w.copy(exercises = mutable)
        }

        if (nowCompleting) {
            if (newPrs.isNotEmpty()) {
                sessionPrs.addAll(newPrs)
                _prCelebration.value = newPrs.first()
                if (isDemoMode()) {
                    _demoBundle.update { b ->
                        b?.copy(personalRecords = newPrs + b.personalRecords)
                    }
                } else {
                    viewModelScope.launch {
                        repository.savePersonalRecords(currentUserId, newPrs)
                    }
                }
            }
            if (bundle.profile.autoRestTimer) {
                val restSec = ex.restSeconds.toInt().takeIf { it > 0 }
                    ?: bundle.profile.defaultRestSeconds.toInt()
                startRestTimer(restSec)
            }
        }
        return nowCompleting
    }

    fun finishActiveWorkout() {
        val bundle = currentBundle() ?: return
        val active = bundle.activeWorkout ?: return
        val now = System.currentTimeMillis()
        val baseFinished = active.copy(
            status = WorkoutStatus.COMPLETED.name,
            completedAtMillis = now,
            durationSeconds = _activeElapsedSeconds.value.coerceIn(1L, 86400L)
        ).recalculated()

        // Calculate muscle impact scores & rough calorie estimate
        val muscleImpacts = MuscleImpactEngine.calculateWorkoutImpact(baseFinished)
        val estimatedCalories = MuscleImpactEngine.estimateWorkoutCalories(
            workout = baseFinished,
            bodyWeightKg = bundle.profile.bodyWeightKg
        )
        val finished = baseFinished.copy(
            muscleImpacts = muscleImpacts,
            estimatedCalories = estimatedCalories
        )

        // Check total exercise volume PRs upon finishing
        val volumePrs = mutableListOf<PersonalRecord>()
        finished.exercises.forEach { ex ->
            val sessionVol = ex.sets.filter { it.completed && it.setTypeEnum() != SetType.WARMUP }
                .sumOf { it.weightKg * it.reps }
            if (sessionVol > 0.0) {
                val prevVol = AnalyticsEngine.exerciseHistoryPoints(
                    bundle.workouts.filter { it.id != finished.id },
                    ex.exerciseId,
                    bundle.profile.weightUnit
                ).maxOfOrNull { it.totalVolumeKg } ?: 0.0
                if (sessionVol > prevVol && prevVol > 0.0) {
                    volumePrs.add(
                        PersonalRecord(
                            id = "pr_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                            userId = bundle.profile.userId.ifBlank { currentUserId },
                            exerciseId = ex.exerciseId,
                            exerciseName = ex.name,
                            recordType = PrType.TOTAL_VOLUME.name,
                            newValue = sessionVol,
                            previousValue = prevVol,
                            achievedAtMillis = now,
                            workoutId = finished.id,
                            demoData = bundle.demoMode
                        )
                    )
                }
            }
        }

        val allWorkoutPrs = (sessionPrs.filter { it.workoutId == finished.id } + volumePrs)
            .distinctBy { "${it.exerciseId}_${it.recordType}" }

        stopRestTimer()
        _activeWorkoutVisible.value = false
        _completedSummary.value = CompletedWorkoutSummary(
            workout = finished,
            achievedPrs = allWorkoutPrs
        )
        sessionPrs.clear()

        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(
                    workouts = b.workouts.map { if (it.id == finished.id) finished else it },
                    personalRecords = volumePrs + b.personalRecords
                )
            }
            showToast("Demo workout completed!")
        } else {
            viewModelScope.launch {
                repository.saveWorkout(currentUserId, finished, isNew = false)
                    .onSuccess {
                        if (volumePrs.isNotEmpty()) {
                            repository.savePersonalRecords(currentUserId, volumePrs)
                        }
                    }
                    .onFailure { showToast("Could not finish workout: ${it.localizedMessage}") }
            }
        }
    }

    fun cancelActiveWorkout() {
        val active = currentBundle()?.activeWorkout ?: return
        stopRestTimer()
        sessionPrs.clear()
        _activeWorkoutVisible.value = false
        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(workouts = b.workouts.filterNot { it.id == active.id })
            }
            showToast("Workout discarded")
        } else {
            viewModelScope.launch {
                repository.deleteWorkout(currentUserId, active.id)
                    .onSuccess { showToast("Workout discarded") }
                    .onFailure { showToast("Error discarding workout: ${it.localizedMessage}") }
            }
        }
    }

    // --- REST TIMER ---
    fun startRestTimer(seconds: Int) {
        val safeSec = seconds.coerceIn(15, 600)
        restTimerJob?.cancel()
        _restTimer.update {
            it.copy(
                running = true,
                paused = false,
                totalSeconds = safeSec,
                remainingSeconds = safeSec
            )
        }
        launchRestTicker()
    }

    private fun launchRestTicker() {
        restTimerJob?.cancel()
        restTimerJob = viewModelScope.launch {
            while (_restTimer.value.running && !_restTimer.value.paused && _restTimer.value.remainingSeconds > 0) {
                delay(1000L)
                val next = (_restTimer.value.remainingSeconds - 1).coerceAtLeast(0)
                if (next == 0) {
                    _restTimer.update {
                        it.copy(
                            running = false,
                            paused = false,
                            remainingSeconds = 0,
                            completedEventId = System.currentTimeMillis()
                        )
                    }
                    break
                } else {
                    _restTimer.update { it.copy(remainingSeconds = next) }
                }
            }
        }
    }

    fun togglePauseRestTimer() {
        val current = _restTimer.value
        if (!current.running) return
        val nextPaused = !current.paused
        _restTimer.update { it.copy(paused = nextPaused) }
        if (nextPaused) {
            restTimerJob?.cancel()
        } else {
            launchRestTicker()
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        val current = _restTimer.value
        if (!current.running) {
            startRestTimer((current.totalSeconds + deltaSeconds).coerceIn(15, 600))
            return
        }
        val nextRem = (current.remainingSeconds + deltaSeconds).coerceIn(5, 600)
        val nextTotal = maxOf(current.totalSeconds, nextRem)
        _restTimer.update { it.copy(remainingSeconds = nextRem, totalSeconds = nextTotal) }
    }

    fun stopRestTimer() {
        restTimerJob?.cancel()
        _restTimer.update { it.copy(running = false, paused = false, remainingSeconds = 0, fullScreen = false) }
    }

    fun setRestTimerFullScreen(fullScreen: Boolean) {
        _restTimer.update { it.copy(fullScreen = fullScreen) }
    }

    // --- WORKOUT HISTORY EDITS ---
    fun updateCompletedWorkout(workout: WorkoutRecord) {
        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(workouts = b.workouts.map { if (it.id == workout.id) workout else it })
            }
            showToast("Demo workout updated")
            return
        }
        viewModelScope.launch {
            repository.saveWorkout(currentUserId, workout, isNew = false)
                .onSuccess { showToast("Workout record updated") }
                .onFailure { showToast("Update failed: ${it.localizedMessage}") }
        }
    }

    fun deleteWorkout(workoutId: String) {
        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(workouts = b.workouts.filterNot { it.id == workoutId })
            }
            showToast("Demo workout removed")
            return
        }
        viewModelScope.launch {
            repository.deleteWorkout(currentUserId, workoutId)
                .onSuccess { showToast("Workout deleted") }
                .onFailure { showToast("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun copyWorkoutToRoutine(workout: WorkoutRecord) {
        val routine = Routine(
            userId = currentUserId,
            name = "${workout.name} Routine",
            splitCategory = "Custom",
            estimatedMinutes = (workout.durationSeconds / 60L).coerceIn(15L, 180L),
            notes = workout.notes,
            demoData = isDemoMode(),
            exercises = workout.exercises.mapIndexed { idx, ex ->
                RoutineExercise(
                    exerciseId = ex.exerciseId,
                    name = ex.name,
                    primaryMuscle = ex.primaryMuscle,
                    equipment = ex.equipment,
                    order = idx.toLong(),
                    targetSets = ex.sets.size.toLong().coerceIn(1L, 12L),
                    targetReps = ex.sets.firstOrNull()?.reps?.coerceIn(1L, 50L) ?: 10L,
                    targetWeightKg = ex.sets.firstOrNull()?.weightKg ?: 0.0,
                    restSeconds = ex.restSeconds,
                    notes = ex.notes
                )
            }
        )
        saveRoutine(routine, isNew = true)
    }

    // --- ROUTINES & WEEKLY PLANNER ---
    fun saveRoutine(routine: Routine, isNew: Boolean) {
        if (isDemoMode()) {
            val id = routine.id.ifBlank { "demo_r_${UUID.randomUUID().toString().replace("-", "").take(8)}" }
            val next = routine.copy(id = id, demoData = true)
            _demoBundle.update { b ->
                if (b == null) null
                else if (isNew) b.copy(routines = b.routines + next)
                else b.copy(routines = b.routines.map { if (it.id == next.id) next else it })
            }
            showToast(if (isNew) "Demo routine added" else "Demo routine updated")
            return
        }
        viewModelScope.launch {
            repository.saveRoutine(currentUserId, routine.copy(demoData = false), isNew)
                .onSuccess { showToast(if (isNew) "Routine created" else "Routine updated") }
                .onFailure { showToast("Could not save routine: ${it.localizedMessage}") }
        }
    }

    fun duplicateRoutine(routine: Routine) {
        val copy = routine.copy(
            id = "",
            name = "${routine.name} (Copy)",
            demoData = isDemoMode()
        )
        saveRoutine(copy, isNew = true)
    }

    fun deleteRoutine(routineId: String) {
        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(routines = b.routines.filterNot { it.id == routineId })
            }
            showToast("Demo routine deleted")
            return
        }
        viewModelScope.launch {
            repository.deleteRoutine(currentUserId, routineId)
                .onSuccess { showToast("Routine deleted") }
                .onFailure { showToast("Delete failed: ${it.localizedMessage}") }
        }
    }

    fun saveTemplateAsRoutine(template: StarterDataFactory.RoutineTemplate) {
        val routine = Routine(
            userId = currentUserId,
            name = template.name,
            splitCategory = template.splitCategory,
            estimatedMinutes = template.estimatedMinutes,
            notes = template.description,
            demoData = isDemoMode(),
            exercises = template.exercises
        )
        saveRoutine(routine, isNew = true)
    }

    fun updateWeeklyScheduleDay(dayKey: String, routineIdOrRest: String) {
        val profile = currentBundle()?.profile ?: return
        val next = profile.weeklySchedule.toMutableMap()
        next[dayKey] = routineIdOrRest
        if (isDemoMode()) {
            _demoBundle.update { b -> b?.copy(profile = b.profile.copy(weeklySchedule = next)) }
            return
        }
        viewModelScope.launch {
            repository.updateProfile(currentUserId, mapOf("weeklySchedule" to next))
                .onFailure { showToast("Could not update schedule") }
        }
    }

    fun swapWeeklyScheduleDays(dayA: String, dayB: String) {
        val profile = currentBundle()?.profile ?: return
        val next = profile.weeklySchedule.toMutableMap()
        val valA = next[dayA] ?: "REST"
        val valB = next[dayB] ?: "REST"
        next[dayA] = valB
        next[dayB] = valA
        if (isDemoMode()) {
            _demoBundle.update { b -> b?.copy(profile = b.profile.copy(weeklySchedule = next)) }
            showToast("Swapped $dayA and $dayB")
            return
        }
        viewModelScope.launch {
            repository.updateProfile(currentUserId, mapOf("weeklySchedule" to next))
                .onSuccess { showToast("Swapped $dayA and $dayB") }
                .onFailure { showToast("Could not swap days") }
        }
    }

    // --- EXERCISES ---
    fun toggleFavoriteExercise(exerciseId: String) {
        val profile = currentBundle()?.profile ?: return
        val next = profile.favoriteExerciseIds.toMutableList()
        if (exerciseId in next) next.remove(exerciseId) else next.add(exerciseId)
        if (isDemoMode()) {
            _demoBundle.update { b -> b?.copy(profile = b.profile.copy(favoriteExerciseIds = next)) }
            return
        }
        viewModelScope.launch {
            repository.updateProfile(currentUserId, mapOf("favoriteExerciseIds" to next))
        }
    }

    fun saveCustomExercise(exercise: CustomExercise, isNew: Boolean) {
        if (isDemoMode()) {
            val id = exercise.id.ifBlank { "demo_ex_${UUID.randomUUID().toString().replace("-", "").take(8)}" }
            val saved = exercise.copy(id = id)
            _demoBundle.update { b ->
                if (b == null) null
                else if (isNew) b.copy(customExercises = b.customExercises + saved)
                else b.copy(customExercises = b.customExercises.map { if (it.id == saved.id) saved else it })
            }
            showToast("Demo custom exercise saved")
            return
        }
        viewModelScope.launch {
            repository.saveCustomExercise(currentUserId, exercise, isNew)
                .onSuccess { showToast(if (isNew) "Custom exercise added" else "Exercise updated") }
                .onFailure { showToast("Failed to save exercise: ${it.localizedMessage}") }
        }
    }

    fun deleteCustomExercise(exerciseId: String) {
        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(customExercises = b.customExercises.filterNot { it.id == exerciseId })
            }
            return
        }
        viewModelScope.launch {
            repository.deleteCustomExercise(currentUserId, exerciseId)
                .onSuccess { showToast("Custom exercise deleted") }
        }
    }

    // --- BODY TRACKING ---
    fun saveMeasurement(measurement: BodyMeasurement) {
        if (isDemoMode()) {
            val id = "demo_m_${UUID.randomUUID().toString().replace("-", "").take(8)}"
            val next = measurement.copy(id = id, demoData = true)
            _demoBundle.update { b ->
                b?.copy(
                    measurements = listOf(next) + b.measurements,
                    profile = next.bodyWeightKg?.let { b.profile.copy(bodyWeightKg = it) } ?: b.profile
                )
            }
            showToast("Demo measurement logged")
            return
        }
        viewModelScope.launch {
            repository.saveMeasurement(currentUserId, measurement.copy(demoData = false))
                .onSuccess { showToast("Measurement logged") }
                .onFailure { showToast("Failed to save measurement: ${it.localizedMessage}") }
        }
    }

    fun deleteMeasurement(measurementId: String) {
        if (isDemoMode()) {
            _demoBundle.update { b ->
                b?.copy(measurements = b.measurements.filterNot { it.id == measurementId })
            }
            return
        }
        viewModelScope.launch {
            repository.deleteMeasurement(currentUserId, measurementId)
                .onSuccess { showToast("Measurement removed") }
        }
    }

    fun updateTrackedMetrics(metrics: List<String>) {
        if (isDemoMode()) {
            _demoBundle.update { b -> b?.copy(profile = b.profile.copy(trackedMetrics = metrics.take(12))) }
            return
        }
        viewModelScope.launch {
            repository.updateProfile(currentUserId, mapOf("trackedMetrics" to metrics.take(12)))
        }
    }

    // --- PROFILE, SETTINGS & DATA MANAGEMENT ---
    fun updateProfileFields(fields: Map<String, Any?>) {
        val currentProfile = currentBundle()?.profile
        val enriched = fields.toMutableMap()
        if (currentProfile != null && ("heightCm" in fields || "bodyWeightKg" in fields)) {
            val nextH = (fields["heightCm"] as? Number)?.toDouble() ?: currentProfile.heightCm
            val nextW = (fields["bodyWeightKg"] as? Number)?.toDouble() ?: currentProfile.bodyWeightKg
            val bmi = MuscleImpactEngine.calculateBmi(nextW, nextH)
            if (bmi.value > 0.0) {
                enriched["bmiValue"] = bmi.value
                enriched["bmiCategory"] = bmi.category
            }
        }
        if (isDemoMode()) {
            _demoBundle.update { b ->
                if (b == null) null
                else {
                    val p = b.profile
                    @Suppress("UNCHECKED_CAST")
                    val nextGoals = (enriched["fitnessGoals"] as? List<String>) ?: p.fitnessGoals
                    @Suppress("UNCHECKED_CAST")
                    val nextEquip = (enriched["equipmentAccess"] as? List<String>) ?: p.equipmentAccess
                    b.copy(
                        profile = p.copy(
                            username = (enriched["username"] as? String) ?: p.username,
                            photoUrl = if ("photoUrl" in enriched) enriched["photoUrl"] as? String else p.photoUrl,
                            age = if ("age" in enriched) (enriched["age"] as? Number)?.toLong() else p.age,
                            sex = if ("sex" in enriched) enriched["sex"] as? String else p.sex,
                            darkTheme = (enriched["darkTheme"] as? Boolean) ?: p.darkTheme,
                            weightUnit = (enriched["weightUnit"] as? String) ?: p.weightUnit,
                            heightUnit = (enriched["heightUnit"] as? String) ?: p.heightUnit,
                            defaultRestSeconds = (enriched["defaultRestSeconds"] as? Number)?.toLong() ?: p.defaultRestSeconds,
                            autoRestTimer = (enriched["autoRestTimer"] as? Boolean) ?: p.autoRestTimer,
                            soundEnabled = (enriched["soundEnabled"] as? Boolean) ?: p.soundEnabled,
                            vibrationEnabled = (enriched["vibrationEnabled"] as? Boolean) ?: p.vibrationEnabled,
                            remindersEnabled = (enriched["remindersEnabled"] as? Boolean) ?: p.remindersEnabled,
                            weekStartDay = (enriched["weekStartDay"] as? String) ?: p.weekStartDay,
                            fitnessGoal = (enriched["fitnessGoal"] as? String) ?: p.fitnessGoal,
                            fitnessGoals = nextGoals,
                            experienceLevel = (enriched["experienceLevel"] as? String) ?: p.experienceLevel,
                            heightCm = (enriched["heightCm"] as? Number)?.toDouble() ?: p.heightCm,
                            bodyWeightKg = (enriched["bodyWeightKg"] as? Number)?.toDouble() ?: p.bodyWeightKg,
                            bmiValue = if ("bmiValue" in enriched) (enriched["bmiValue"] as? Number)?.toDouble() else p.bmiValue,
                            bmiCategory = if ("bmiCategory" in enriched) enriched["bmiCategory"] as? String else p.bmiCategory,
                            trainingDaysPerWeek = (enriched["trainingDaysPerWeek"] as? Number)?.toLong() ?: p.trainingDaysPerWeek,
                            preferredDurationMin = (enriched["preferredDurationMin"] as? Number)?.toLong() ?: p.preferredDurationMin,
                            equipmentAccess = nextEquip,
                            preferredSplit = if ("preferredSplit" in enriched) enriched["preferredSplit"] as? String else p.preferredSplit
                        )
                    )
                }
            }
            return
        }
        viewModelScope.launch {
            repository.updateProfile(currentUserId, enriched)
                .onFailure { showToast("Settings update failed: ${it.localizedMessage}") }
        }
    }

    fun clearDemoData() {
        if (isDemoMode()) {
            exitDemoMode()
            return
        }
        viewModelScope.launch {
            repository.clearDemoData(currentUserId)
                .onSuccess { showToast("Legacy sample data removed!") }
                .onFailure { showToast("Failed to remove sample data: ${it.localizedMessage}") }
        }
    }

    fun resetAllData() {
        if (isDemoMode()) {
            exitDemoMode()
            return
        }
        stopRestTimer()
        _activeWorkoutVisible.value = false
        _completedSummary.value = null
        viewModelScope.launch {
            repository.resetAllData(currentUserId)
                .onSuccess { showToast("All workout data cleared") }
                .onFailure { showToast("Reset failed: ${it.localizedMessage}") }
        }
    }

    fun exportDataJson(): String {
        val bundle = currentBundle() ?: return "{}"
        return repository.buildExportJson(
            profile = bundle.profile,
            routines = bundle.routines,
            workouts = bundle.workouts,
            measurements = bundle.measurements
        )
    }

    fun importDataJson(json: String) {
        if (isDemoMode()) {
            showToast("Exit Demo Mode to import data into your personal account")
            return
        }
        viewModelScope.launch {
            repository.importDataJson(currentUserId, json)
                .onSuccess { count -> showToast("Imported $count items successfully") }
                .onFailure { showToast("Invalid JSON import: ${it.localizedMessage}") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        restTimerJob?.cancel()
        workoutTickerJob?.cancel()
    }

    private companion object {
        const val TAG = "FitNodeVM"
    }
}

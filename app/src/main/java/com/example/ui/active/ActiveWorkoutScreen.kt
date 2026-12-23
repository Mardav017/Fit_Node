package com.example.ui.active

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Exercise
import com.example.data.ExerciseCatalog
import com.example.data.PersonalRecord
import com.example.data.SetType
import com.example.data.WorkoutExercise
import com.example.data.WorkoutRecord
import com.example.data.WorkoutSet
import com.example.data.WorkoutStatus
import com.example.domain.AnalyticsEngine
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FitNodePanel
import com.example.ui.components.GymFeedbackHelper
import com.example.ui.components.MuscleTagPill
import com.example.ui.components.RestTimerArc
import com.example.ui.theme.DropsetCyan
import com.example.ui.theme.FailureCrimson
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrGold
import com.example.ui.theme.WarmupAmber
import com.example.viewmodel.FitNodeDataBundle
import com.example.viewmodel.FitNodeViewModel
import com.example.viewmodel.RestTimerState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    bundle: FitNodeDataBundle,
    workout: WorkoutRecord,
    elapsedSeconds: Long,
    restTimer: RestTimerState,
    prCelebration: PersonalRecord?,
    viewModel: FitNodeViewModel,
    onMinimize: () -> Unit
) {
    val context = LocalContext.current
    val unit = bundle.profile.weightUnit
    val isPaused = workout.statusEnum() == WorkoutStatus.PAUSED

    var showFinishDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showAddExerciseSheet by remember { mutableStateOf(false) }
    var showEditMetaDialog by remember { mutableStateOf(false) }
    var showRestPresetSheet by remember { mutableStateOf(false) }

    // Minimize active workout on system Back press
    BackHandler {
        if (restTimer.fullScreen) {
            viewModel.setRestTimerFullScreen(false)
        } else {
            onMinimize()
        }
    }

    // Auto-dismiss PR celebration after 4.5s
    LaunchedEffect(prCelebration) {
        if (prCelebration != null) {
            delay(4500L)
            viewModel.dismissPrCelebration()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Gym Workout Header
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onMinimize,
                                modifier = Modifier.testTag("minimize_workout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ExpandMore,
                                    contentDescription = "Minimize workout",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .clickable { showEditMetaDialog = true }
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = workout.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = AnalyticsEngine.formatDuration(elapsedSeconds),
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isPaused) WarmupAmber else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "• ${workout.exercises.size} ex • ${workout.totalSets} sets",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.togglePauseActiveWorkout() },
                                modifier = Modifier.testTag("pause_resume_workout_button")
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = if (isPaused) "Resume workout" else "Pause workout",
                                    tint = if (isPaused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = { showFinishDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("finish_workout_button")
                            ) {
                                Text(
                                    text = "FINISH",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Live Volume + Quick Rest Timer Strip
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "VOL ${AnalyticsEngine.formatVolume(workout.totalVolumeKg, unit)}",
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (workout.prCount > 0) {
                                Text(
                                    text = "★ ${workout.prCount} PR",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrGold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (restTimer.running) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .clickable {
                                    if (restTimer.running) viewModel.setRestTimerFullScreen(true)
                                    else showRestPresetSheet = true
                                }
                                .testTag("rest_timer_trigger")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = "Rest timer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (restTimer.running) {
                                        AnalyticsEngine.formatDuration(restTimer.remainingSeconds.toLong())
                                    } else {
                                        "Rest ${bundle.profile.defaultRestSeconds}s"
                                    },
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Inline Active Rest Timer Strip
            AnimatedVisibility(visible = restTimer.running) {
                InlineRestTimerBar(
                    restTimer = restTimer,
                    onAdjust = { viewModel.adjustRestTimer(it) },
                    onTogglePause = { viewModel.togglePauseRestTimer() },
                    onSkip = { viewModel.stopRestTimer() },
                    onExpandFullScreen = { viewModel.setRestTimerFullScreen(true) }
                )
            }

            // PR Celebration Banner
            AnimatedVisibility(
                visible = prCelebration != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                prCelebration?.let { pr ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, PrGold, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Personal record",
                                tint = PrGold,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "NEW PERSONAL RECORD!",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${pr.exerciseName} • ${pr.prTypeEnum().label}: ${
                                        AnalyticsEngine.formatWeight(pr.newValue, unit)
                                    } (prev ${AnalyticsEngine.formatWeight(pr.previousValue, unit)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = { viewModel.dismissPrCelebration() }) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = PrGold)
                            }
                        }
                    }
                }
            }

            // Exercise Logging List
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (workout.notes.isNotBlank()) {
                    item {
                        FitNodePanel(
                            contentPadding = 12.dp,
                            onClick = { showEditMetaDialog = true }
                        ) {
                            Text(
                                text = "SESSION NOTES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = workout.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (workout.exercises.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Filled.FitnessCenter,
                            title = "Ready to lift",
                            description = "Add your first exercise below to start logging sets, reps, and weights with instant autosave.",
                            actionLabel = "+ Add Exercise",
                            onActionClick = { showAddExerciseSheet = true }
                        )
                    }
                }

                itemsIndexed(
                    items = workout.exercises,
                    key = { idx, ex -> "${ex.exerciseId}_$idx" }
                ) { exIndex, exercise ->
                    val previousSets = remember(bundle.workouts, exercise.exerciseId) {
                        AnalyticsEngine.previousPerformanceForExercise(
                            bundle.workouts.filter { it.id != workout.id },
                            exercise.exerciseId
                        )
                    }
                    ActiveExerciseCard(
                        exercise = exercise,
                        exerciseIndex = exIndex,
                        totalExercises = workout.exercises.size,
                        previousSets = previousSets,
                        unit = unit,
                        onStartExerciseRest = { viewModel.startRestTimer(exercise.restSeconds.toInt()) },
                        onMoveUp = { viewModel.moveExerciseInActiveWorkout(exIndex, -1) },
                        onMoveDown = { viewModel.moveExerciseInActiveWorkout(exIndex, 1) },
                        onRemoveExercise = { viewModel.removeExerciseFromActiveWorkout(exIndex) },
                        onNotesChange = { viewModel.updateExerciseNotesInActiveWorkout(exIndex, it) },
                        onSetTypeCycle = { setIdx -> viewModel.cycleSetType(exIndex, setIdx) },
                        onWeightRepsChange = { setIdx, wKg, reps ->
                            viewModel.updateSetWeightReps(exIndex, setIdx, wKg, reps)
                        },
                        onToggleSetComplete = { setIdx ->
                            val completedNow = viewModel.toggleSetCompletion(exIndex, setIdx)
                            if (completedNow) {
                                GymFeedbackHelper.vibrateSetDone(context, bundle.profile.vibrationEnabled)
                            }
                        },
                        onDeleteSet = { setIdx -> viewModel.deleteSetFromActiveExercise(exIndex, setIdx) },
                        onAddSet = { setType -> viewModel.addSetToActiveExercise(exIndex, setType) }
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showAddExerciseSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("add_exercise_active_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add Exercise", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditMetaDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Workout Notes")
                            }
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FailureCrimson),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cancel_workout_button")
                            ) {
                                Text("Cancel Workout")
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }

        // Full-Screen Rest Timer Overlay
        if (restTimer.fullScreen) {
            FullScreenRestTimerOverlay(
                restTimer = restTimer,
                onPreset = { viewModel.startRestTimer(it) },
                onAdjust = { viewModel.adjustRestTimer(it) },
                onTogglePause = { viewModel.togglePauseRestTimer() },
                onSkip = { viewModel.stopRestTimer() },
                onClose = { viewModel.setRestTimerFullScreen(false) }
            )
        }
    }

    // Add Exercise Picker Modal Sheet
    if (showAddExerciseSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddExerciseSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ExercisePickerSheetContent(
                exercises = bundle.allExercises,
                favorites = bundle.profile.favoriteExerciseIds.toSet(),
                onPick = { ex ->
                    viewModel.addExerciseToActiveWorkout(ex)
                    showAddExerciseSheet = false
                }
            )
        }
    }

    // Rest Timer Preset Picker Sheet
    if (showRestPresetSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRestPresetSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Start Rest Timer", style = MaterialTheme.typography.titleLarge)
                val presets = listOf(30, 45, 60, 90, 120, 180)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { sec ->
                        Button(
                            onClick = {
                                viewModel.startRestTimer(sec)
                                showRestPresetSheet = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("${sec}s", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Edit Workout Name / Notes Dialog
    if (showEditMetaDialog) {
        var nameInput by remember(workout.name) { mutableStateOf(workout.name) }
        var notesInput by remember(workout.notes) { mutableStateOf(workout.notes) }
        AlertDialog(
            onDismissRequest = { showEditMetaDialog = false },
            title = { Text("Workout Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Workout Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("Session Notes") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateActiveWorkoutMeta(nameInput, notesInput)
                    showEditMetaDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditMetaDialog = false }) { Text("Close") }
            }
        )
    }

    // Finish Confirmation Dialog
    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Finish Workout?") },
            text = {
                Text(
                    "Save ${workout.name} with ${workout.totalSets} completed sets and ${
                        AnalyticsEngine.formatVolume(workout.totalVolumeKg, unit)
                    } total volume to your history?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFinishDialog = false
                        viewModel.finishActiveWorkout()
                    },
                    modifier = Modifier.testTag("confirm_finish_workout_button")
                ) { Text("Finish & Save") }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text("Keep Lifting") }
            }
        )
    }

    // Cancel Confirmation Dialog
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Discard Active Workout?") },
            text = { Text("This will permanently discard your current session and logged sets.") },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        viewModel.cancelActiveWorkout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FailureCrimson)
                ) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ActiveExerciseCard(
    exercise: WorkoutExercise,
    exerciseIndex: Int,
    totalExercises: Int,
    previousSets: List<WorkoutSet>,
    unit: String,
    onStartExerciseRest: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemoveExercise: () -> Unit,
    onNotesChange: (String) -> Unit,
    onSetTypeCycle: (Int) -> Unit,
    onWeightRepsChange: (Int, Double, Long) -> Unit,
    onToggleSetComplete: (Int) -> Unit,
    onDeleteSet: (Int) -> Unit,
    onAddSet: (SetType) -> Unit
) {
    var showNotesField by remember { mutableStateOf(exercise.notes.isNotBlank()) }
    var notesDraft by remember(exercise.notes) { mutableStateOf(exercise.notes) }

    FitNodePanel(contentPadding = 14.dp) {
        // Card Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MuscleTagPill(exercise.primaryMuscle)
                    MuscleTagPill(exercise.equipment)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable(onClick = onStartExerciseRest)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Filled.Timer,
                                contentDescription = "Start rest",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${exercise.restSeconds}s",
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (exerciseIndex > 0) {
                    IconButton(onClick = onMoveUp, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                    }
                }
                if (exerciseIndex < totalExercises - 1) {
                    IconButton(onClick = onMoveDown, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onRemoveExercise, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Remove exercise",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Inline Exercise Notes
        Spacer(Modifier.height(8.dp))
        if (showNotesField) {
            OutlinedTextField(
                value = notesDraft,
                onValueChange = {
                    notesDraft = it
                    onNotesChange(it)
                },
                placeholder = { Text("Form cues, seat pin, tempo...") },
                textStyle = MaterialTheme.typography.bodySmall,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
        } else {
            Text(
                text = "+ Add exercise note",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable { showNotesField = true }
                    .padding(vertical = 2.dp)
            )
            Spacer(Modifier.height(8.dp))
        }

        // Table Header: SET | PREVIOUS | WEIGHT | REPS | DONE
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(42.dp))
            Text("PREVIOUS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.1f))
            Text(unit.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(68.dp))
            Spacer(Modifier.width(6.dp))
            Text("REPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(58.dp))
            Spacer(Modifier.width(6.dp))
            Text("✓", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(48.dp))
        }

        // Set Rows
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            exercise.sets.forEachIndexed { setIdx, set ->
                val prev = previousSets.getOrNull(setIdx)
                val prevLabel = if (prev != null) {
                    "${AnalyticsEngine.displayWeight(prev.weightKg, unit).let { if (it % 1.0 == 0.0) it.toInt().toString() else String.format("%.1f", it) }}×${prev.reps}"
                } else "—"

                ActiveSetRow(
                    setIndex = setIdx,
                    set = set,
                    prevLabel = prevLabel,
                    unit = unit,
                    onCycleType = { onSetTypeCycle(setIdx) },
                    onUpdateValues = { wKg, reps -> onWeightRepsChange(setIdx, wKg, reps) },
                    onToggleComplete = { onToggleSetComplete(setIdx) },
                    onDelete = { onDeleteSet(setIdx) }
                )
            }
        }

        // Quick Add Set Bar (Normal, Warm-up, Drop, Failure)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickAddSetPill("+ Set", MaterialTheme.colorScheme.primary) { onAddSet(SetType.NORMAL) }
            QuickAddSetPill("+ Warm-up", WarmupAmber) { onAddSet(SetType.WARMUP) }
            QuickAddSetPill("+ Drop", DropsetCyan) { onAddSet(SetType.DROPSET) }
            QuickAddSetPill("+ Failure", FailureCrimson) { onAddSet(SetType.FAILURE) }
        }
    }
}

@Composable
private fun ActiveSetRow(
    setIndex: Int,
    set: WorkoutSet,
    prevLabel: String,
    unit: String,
    onCycleType: () -> Unit,
    onUpdateValues: (Double, Long) -> Unit,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val displayW = AnalyticsEngine.displayWeight(set.weightKg, unit)
    val initialWeightText = if (displayW == 0.0) "" else if (displayW % 1.0 == 0.0) displayW.toInt().toString() else String.format("%.1f", displayW)
    val initialRepsText = if (set.reps == 0L) "" else set.reps.toString()

    var weightText by remember(set.setId, unit) { mutableStateOf(initialWeightText) }
    var repsText by remember(set.setId) { mutableStateOf(initialRepsText) }

    val setType = set.setTypeEnum()
    val badgeColor = when (setType) {
        SetType.NORMAL -> MaterialTheme.colorScheme.onSurface
        SetType.WARMUP -> WarmupAmber
        SetType.DROPSET -> DropsetCyan
        SetType.FAILURE -> FailureCrimson
    }
    val badgeText = if (setType == SetType.NORMAL) "${setIndex + 1}" else setType.code

    val rowBg = if (set.completed) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(rowBg)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Set Number / Type cycler
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onCycleType)
        ) {
            Text(
                text = badgeText,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = badgeColor
            )
        }

        // Previous performance + PR star
        Row(
            modifier = Modifier
                .weight(1.1f)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = prevLabel,
                fontFamily = MonoFontFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (set.prAchieved) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "PR",
                    tint = PrGold,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Inline Weight Field
        CompactNumberBox(
            value = weightText,
            placeholder = "0",
            decimal = true,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() || it == '.' }.take(6)
                weightText = filtered
                val parsed = filtered.toDoubleOrNull() ?: 0.0
                onUpdateValues(AnalyticsEngine.toKg(parsed, unit), repsText.toLongOrNull() ?: 0L)
            },
            modifier = Modifier.width(68.dp)
        )

        Spacer(Modifier.width(6.dp))

        // Inline Reps Field
        CompactNumberBox(
            value = repsText,
            placeholder = "0",
            decimal = false,
            onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() }.take(3)
                repsText = filtered
                val parsedW = weightText.toDoubleOrNull() ?: 0.0
                onUpdateValues(AnalyticsEngine.toKg(parsedW, unit), filtered.toLongOrNull() ?: 0L)
            },
            modifier = Modifier.width(58.dp)
        )

        Spacer(Modifier.width(6.dp))

        // 1-Tap Completion Checkmark (48dp touch target)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (set.completed) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface
                )
                .border(
                    width = 1.dp,
                    color = if (set.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable(onClick = onToggleComplete)
                .testTag("complete_set_${setIndex}")
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = if (set.completed) "Undo set" else "Complete set",
                tint = if (set.completed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Delete set",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun CompactNumberBox(
    value: String,
    placeholder: String,
    decimal: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontFamily = MonoFontFamily,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number
            ),
            textStyle = TextStyle(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun QuickAddSetPill(label: String, tint: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.14f),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun InlineRestTimerBar(
    restTimer: RestTimerState,
    onAdjust: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onExpandFullScreen: () -> Unit
) {
    val progress = if (restTimer.totalSeconds > 0) {
        restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.toFloat()
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "REST",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = AnalyticsEngine.formatDuration(restTimer.remainingSeconds.toLong()),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onAdjust(-15) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("-15s", fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.primary)
                }
                TextButton(onClick = { onAdjust(15) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("+15s", fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onTogglePause, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (restTimer.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = "Pause rest",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onSkip, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Skip rest", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                IconButton(onClick = onExpandFullScreen, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = "Full screen timer", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
private fun FullScreenRestTimerOverlay(
    restTimer: RestTimerState,
    onPreset: (Int) -> Unit,
    onAdjust: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onSkip: () -> Unit,
    onClose: () -> Unit
) {
    val progress = if (restTimer.totalSeconds > 0) {
        restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.toFloat()
    } else 0f

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("REST TIMER", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close full screen timer")
                }
            }

            RestTimerArc(
                progress = progress,
                timeLabel = AnalyticsEngine.formatDuration(restTimer.remainingSeconds.toLong()),
                subtitle = if (restTimer.paused) "PAUSED" else "RECOVERY COUNTDOWN"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Presets
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30, 45, 60, 90, 120, 180).forEach { sec ->
                        FilterChip(
                            selected = restTimer.totalSeconds == sec,
                            onClick = { onPreset(sec) },
                            label = { Text("${sec}s", fontFamily = MonoFontFamily) }
                        )
                    }
                }

                // Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAdjust(-15) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) { Text("-15s", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold) }

                    Button(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(52.dp)
                    ) {
                        Text(if (restTimer.paused) "Resume" else "Pause", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onAdjust(15) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) { Text("+15s", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold) }
                }

                TextButton(onClick = onSkip) {
                    Text("Skip Rest Timer", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ExercisePickerSheetContent(
    exercises: List<Exercise>,
    favorites: Set<String>,
    onPick: (Exercise) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf("All") }

    val filtered = remember(exercises, query, selectedMuscle, favorites) {
        exercises.filter { ex ->
            val matchesQ = query.isBlank() ||
                ex.name.contains(query, ignoreCase = true) ||
                ex.primaryMuscle.contains(query, ignoreCase = true) ||
                ex.equipment.contains(query, ignoreCase = true)
            val matchesM = selectedMuscle == "All" ||
                (selectedMuscle == "Favorites" && ex.id in favorites) ||
                ex.primaryMuscle.equals(selectedMuscle, ignoreCase = true)
            matchesQ && matchesM
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(540.dp)
            .padding(horizontal = 16.dp)
    ) {
        Text("Add Exercise", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("Search 108+ exercises...") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (listOf("All", "Favorites") + ExerciseCatalog.muscleGroups).forEach { muscle ->
                FilterChip(
                    selected = selectedMuscle == muscle,
                    onClick = { selectedMuscle = muscle },
                    label = { Text(muscle) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(filtered, key = { it.id }) { ex ->
                FitNodePanel(
                    contentPadding = 12.dp,
                    onClick = { onPick(ex) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${ex.primaryMuscle} • ${ex.equipment} • ${ex.movementType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Add ${ex.name}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

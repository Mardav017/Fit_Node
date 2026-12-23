package com.example.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SetType
import com.example.data.WorkoutRecord
import com.example.domain.AnalyticsEngine
import com.example.domain.MuscleImpactEngine
import com.example.ui.components.BodyViewMode
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FitNodePanel
import com.example.ui.components.InteractiveMuscleImpactPanel
import com.example.ui.components.MuscleTagPill
import com.example.ui.theme.FailureCrimson
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrGold
import com.example.viewmodel.FitNodeDataBundle
import com.example.viewmodel.FitNodeViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    bundle: FitNodeDataBundle,
    viewModel: FitNodeViewModel
) {
    val completed = bundle.completedWorkouts
    val unit = bundle.profile.weightUnit

    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDayOfMonth by remember { mutableStateOf<Int?>(null) }
    var selectedWorkout by remember { mutableStateOf<WorkoutRecord?>(null) }
    var editingWorkout by remember { mutableStateOf<WorkoutRecord?>(null) }
    var deletingWorkout by remember { mutableStateOf<WorkoutRecord?>(null) }

    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val displayYear = displayCal.get(Calendar.YEAR)
    val displayMonth = displayCal.get(Calendar.MONTH)
    val monthHeader = remember(displayYear, displayMonth) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayCal.time)
    }

    val workoutDaysInMonth = remember(completed, displayYear, displayMonth) {
        val cal = Calendar.getInstance()
        completed.mapNotNull { w ->
            cal.timeInMillis = w.completedAtMillis.takeIf { it > 0 } ?: w.startedAtMillis
            if (cal.get(Calendar.YEAR) == displayYear && cal.get(Calendar.MONTH) == displayMonth) {
                cal.get(Calendar.DAY_OF_MONTH)
            } else null
        }.toSet()
    }

    val filteredWorkouts = remember(completed, selectedDayOfMonth, displayYear, displayMonth) {
        val day = selectedDayOfMonth ?: return@remember completed
        val cal = Calendar.getInstance()
        completed.filter { w ->
            cal.timeInMillis = w.completedAtMillis.takeIf { it > 0 } ?: w.startedAtMillis
            cal.get(Calendar.YEAR) == displayYear &&
                cal.get(Calendar.MONTH) == displayMonth &&
                cal.get(Calendar.DAY_OF_MONTH) == day
        }
    }

    val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("History", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${completed.size} completed workouts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedDayOfMonth != null) {
                    TextButton(onClick = { selectedDayOfMonth = null }) {
                        Text("Show All")
                    }
                }
            }
        }

        // Interactive Monthly Calendar Card
        item {
            FitNodePanel(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        monthOffset--
                        selectedDayOfMonth = null
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(monthHeader, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = {
                        monthOffset++
                        selectedDayOfMonth = null
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                // Weekday labels
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(36.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))

                val firstDow = displayCal.get(Calendar.DAY_OF_WEEK) - 1
                val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val totalCells = firstDow + daysInMonth
                val rows = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            for (c in 0 until 7) {
                                val cell = r * 7 + c
                                val dayNum = cell - firstDow + 1
                                if (dayNum in 1..daysInMonth) {
                                    val hasWorkout = dayNum in workoutDaysInMonth
                                    val isSelected = selectedDayOfMonth == dayNum
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    hasWorkout -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .clickable {
                                                selectedDayOfMonth = if (isSelected) null else dayNum
                                            }
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dayNum",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = if (hasWorkout || isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    hasWorkout -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            if (hasWorkout && !isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.size(36.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filteredWorkouts.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.History,
                    title = if (selectedDayOfMonth != null) "No workout logged on this day" else "No workouts logged yet.",
                    description = if (selectedDayOfMonth != null) {
                        "Tap another highlighted calendar date or show all workouts."
                    } else {
                        "Completed workouts will appear here with full set breakdowns, volume metrics, and muscle impact maps."
                    },
                    actionLabel = if (selectedDayOfMonth == null) "Start Empty Workout" else null,
                    onActionClick = if (selectedDayOfMonth == null) {
                        { viewModel.startEmptyWorkout() }
                    } else null
                )
            }
        }

        items(filteredWorkouts, key = { it.id }) { workout ->
            FitNodePanel(
                contentPadding = 14.dp,
                onClick = { selectedWorkout = workout },
                modifier = Modifier.testTag("history_card_${workout.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(workout.name, style = MaterialTheme.typography.titleMedium)
                            if (workout.demoData) MuscleTagPill("DEMO")
                        }
                        Text(
                            text = dateFmt.format(Date(workout.completedAtMillis.takeIf { it > 0 } ?: workout.startedAtMillis)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (workout.prCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = "PRs", tint = PrGold, modifier = Modifier.size(14.dp))
                            Text("${workout.prCount} PR", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrGold)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HistoryStatChip("DURATION", AnalyticsEngine.formatDurationShort(workout.durationSeconds))
                    HistoryStatChip("EXERCISES", "${workout.exercises.size}")
                    HistoryStatChip("SETS", "${workout.totalSets}")
                    HistoryStatChip("VOLUME", AnalyticsEngine.formatVolume(workout.totalVolumeKg, unit))
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    // Detailed Workout Recap Sheet
    selectedWorkout?.let { workout ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedWorkout = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            WorkoutRecapContent(
                workout = workout,
                unit = unit,
                onRepeat = {
                    viewModel.repeatWorkout(workout)
                    selectedWorkout = null
                },
                onEdit = {
                    editingWorkout = workout
                    selectedWorkout = null
                },
                onCopyToRoutine = {
                    viewModel.copyWorkoutToRoutine(workout)
                    selectedWorkout = null
                },
                onDelete = {
                    deletingWorkout = workout
                    selectedWorkout = null
                }
            )
        }
    }

    // Edit Workout Record Dialog
    editingWorkout?.let { workout ->
        var nameInput by remember(workout.id) { mutableStateOf(workout.name) }
        var notesInput by remember(workout.id) { mutableStateOf(workout.notes) }
        AlertDialog(
            onDismissRequest = { editingWorkout = null },
            title = { Text("Edit Workout Record") },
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
                        label = { Text("Notes") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateCompletedWorkout(
                        workout.copy(name = nameInput.ifBlank { workout.name }, notes = notesInput)
                    )
                    editingWorkout = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingWorkout = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Workout Confirm Dialog
    deletingWorkout?.let { workout ->
        AlertDialog(
            onDismissRequest = { deletingWorkout = null },
            title = { Text("Delete Workout?") },
            text = { Text("Permanently remove \"${workout.name}\" from your history?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteWorkout(workout.id)
                    deletingWorkout = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingWorkout = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HistoryStatChip(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun WorkoutRecapContent(
    workout: WorkoutRecord,
    unit: String,
    onRepeat: () -> Unit,
    onEdit: () -> Unit,
    onCopyToRoutine: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("EEEE, MMM d, yyyy • h:mm a", Locale.getDefault()) }
    val workoutImpacts = remember(workout) { MuscleImpactEngine.resolveWorkoutImpacts(workout) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(620.dp)
            .padding(horizontal = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(workout.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    dateFmt.format(Date(workout.completedAtMillis.takeIf { it > 0 } ?: workout.startedAtMillis)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            FitNodePanel(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HistoryStatChip("DURATION", AnalyticsEngine.formatDurationShort(workout.durationSeconds))
                    HistoryStatChip("SETS", "${workout.totalSets}")
                    HistoryStatChip("VOLUME", AnalyticsEngine.formatVolume(workout.totalVolumeKg, unit))
                    HistoryStatChip("PRs", "${workout.prCount}")
                }
                if (workout.estimatedCalories > 0L) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Est. burn: ~${workout.estimatedCalories} kcal (rough estimate)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (workout.notes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        workout.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Interactive Muscle Impact Map for historical workout
        if (workoutImpacts.isNotEmpty()) {
            item {
                InteractiveMuscleImpactPanel(
                    impacts = workoutImpacts,
                    unit = unit,
                    title = "MUSCLES TARGETED",
                    defaultViewMode = BodyViewMode.BOTH,
                    showRankedList = true,
                    diagramHeight = 230.dp
                )
            }
        }

        // Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRepeat,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Repeat", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onCopyToRoutine,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Routine")
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit workout")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete workout", tint = FailureCrimson)
                }
            }
        }

        // Exercises Breakdown
        items(workout.exercises) { ex ->
            val exVol = ex.sets.filter { it.completed && it.setTypeEnum() != SetType.WARMUP }
                .sumOf { it.weightKg * it.reps }
            val bestSet = ex.sets.filter { it.completed }
                .maxByOrNull { AnalyticsEngine.estimate1Rm(it.weightKg, it.reps) }

            FitNodePanel(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(ex.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        AnalyticsEngine.formatVolume(exVol, unit),
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (bestSet != null) {
                    Text(
                        "Best set: ${AnalyticsEngine.formatWeight(bestSet.weightKg, unit)} × ${bestSet.reps} (1RM ${
                            AnalyticsEngine.formatWeight(AnalyticsEngine.estimate1Rm(bestSet.weightKg, bestSet.reps), unit)
                        })",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrGold
                    )
                }
                Spacer(Modifier.height(6.dp))
                ex.sets.forEachIndexed { idx, s ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (s.setTypeEnum() == SetType.NORMAL) "Set ${idx + 1}" else "${s.setTypeEnum().label} ${idx + 1}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${AnalyticsEngine.formatWeight(s.weightKg, unit)} × ${s.reps}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            if (s.prAchieved) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = "PR", tint = PrGold, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

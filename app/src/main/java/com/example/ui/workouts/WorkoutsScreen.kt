package com.example.ui.workouts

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapVert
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Exercise
import com.example.data.Routine
import com.example.data.RoutineExercise
import com.example.data.StarterDataFactory
import com.example.ui.active.ExercisePickerSheetContent
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FitNodePanel
import com.example.ui.components.MuscleTagPill
import com.example.ui.theme.CompletedEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FitNodeDataBundle
import com.example.viewmodel.FitNodeViewModel
import java.util.Calendar

private val WEEKDAYS = listOf(
    "MON" to "Monday",
    "TUE" to "Tuesday",
    "WED" to "Wednesday",
    "THU" to "Thursday",
    "FRI" to "Friday",
    "SAT" to "Saturday",
    "SUN" to "Sunday"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutsScreen(
    bundle: FitNodeDataBundle,
    viewModel: FitNodeViewModel,
    onOpenExercisesTab: (() -> Unit)? = null,
    onOpenExerciseDetail: (Exercise) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0=Routines, 1=Templates, 2=Planner
    var editingRoutine by remember { mutableStateOf<Routine?>(null) }
    var creatingRoutine by remember { mutableStateOf(false) }
    var deletingRoutine by remember { mutableStateOf<Routine?>(null) }
    var assigningDay by remember { mutableStateOf<String?>(null) }
    var swappingDay by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Quick Empty Start
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Train", style = MaterialTheme.typography.headlineLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onOpenExercisesTab != null) {
                        OutlinedButton(
                            onClick = onOpenExercisesTab,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("open_exercises_library_button")
                        ) {
                            Text("Exercises (108+)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = { viewModel.startEmptyWorkout() },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("train_empty_workout_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Empty", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Segmented Sub-tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("My Routines", "Templates (10)", "Weekly Plan").forEachIndexed { idx, label ->
                    val active = selectedSubTab == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedSubTab = idx }
                            .testTag("train_tab_$idx")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        when (selectedSubTab) {
            0 -> MyRoutinesList(
                routines = bundle.routines,
                onStart = { viewModel.startWorkoutFromRoutine(it) },
                onCreateNew = { creatingRoutine = true },
                onEdit = { editingRoutine = it },
                onDuplicate = { viewModel.duplicateRoutine(it) },
                onDelete = { deletingRoutine = it }
            )
            1 -> TemplatesList(
                onStartTemplate = { viewModel.startWorkoutFromTemplate(it) },
                onSaveTemplate = { viewModel.saveTemplateAsRoutine(it) }
            )
            2 -> WeeklyPlannerList(
                bundle = bundle,
                onAssignDay = { assigningDay = it },
                onSwapDay = { swappingDay = it },
                onStartRoutine = { viewModel.startWorkoutFromRoutine(it) }
            )
        }
    }

    // Create / Edit Routine Modal Sheet
    if (creatingRoutine || editingRoutine != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                creatingRoutine = false
                editingRoutine = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            RoutineEditorSheet(
                initial = editingRoutine,
                allExercises = bundle.allExercises,
                favorites = bundle.profile.favoriteExerciseIds.toSet(),
                onSave = { routine, isNew ->
                    viewModel.saveRoutine(routine, isNew)
                    creatingRoutine = false
                    editingRoutine = null
                },
                onCancel = {
                    creatingRoutine = false
                    editingRoutine = null
                }
            )
        }
    }

    // Delete Routine Confirm Dialog
    deletingRoutine?.let { routine ->
        AlertDialog(
            onDismissRequest = { deletingRoutine = null },
            title = { Text("Delete Routine?") },
            text = { Text("Remove \"${routine.name}\" from your routines?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteRoutine(routine.id)
                    deletingRoutine = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingRoutine = null }) { Text("Cancel") }
            }
        )
    }

    // Assign Routine to Day Dialog
    assigningDay?.let { dayKey ->
        AlertDialog(
            onDismissRequest = { assigningDay = null },
            title = { Text("Assign Workout for $dayKey") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.updateWeeklyScheduleDay(dayKey, "REST")
                                assigningDay = null
                            }
                    ) {
                        Text(
                            "Rest / Recovery Day",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    bundle.routines.forEach { routine ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateWeeklyScheduleDay(dayKey, routine.id)
                                    assigningDay = null
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(routine.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${routine.exercises.size} exercises • ${routine.splitCategory}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assigningDay = null }) { Text("Close") }
            }
        )
    }

    // Swap / Move Workout Between Days Dialog
    swappingDay?.let { sourceDay ->
        AlertDialog(
            onDismissRequest = { swappingDay = null },
            title = { Text("Swap $sourceDay with...") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WEEKDAYS.filter { it.first != sourceDay }.forEach { (targetKey, targetLabel) ->
                        val assignedId = bundle.profile.weeklySchedule[targetKey] ?: "REST"
                        val assignedName = bundle.routines.firstOrNull { it.id == assignedId }?.name ?: "Rest Day"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.swapWeeklyScheduleDays(sourceDay, targetKey)
                                    swappingDay = null
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(targetLabel, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    assignedName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { swappingDay = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MyRoutinesList(
    routines: List<Routine>,
    onStart: (Routine) -> Unit,
    onCreateNew: () -> Unit,
    onEdit: (Routine) -> Unit,
    onDuplicate: (Routine) -> Unit,
    onDelete: (Routine) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onCreateNew,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_routine_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create Custom Routine", fontWeight = FontWeight.Bold)
            }
        }

        if (routines.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.FitnessCenter,
                    title = "No custom routines yet",
                    description = "Build your own split or save one of our 10 ready-made templates."
                )
            }
        }

        items(routines, key = { it.id }) { routine ->
            FitNodePanel(contentPadding = 14.dp) {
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
                            MuscleTagPill(routine.splitCategory, highlighted = true)
                            if (routine.demoData) {
                                MuscleTagPill("DEMO")
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(routine.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${routine.exercises.size} exercises • ${routine.targetSets} sets • ~${routine.estimatedMinutes} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onStart(routine) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("start_routine_${routine.id}")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start", fontWeight = FontWeight.Bold)
                    }
                }

                if (routine.exercises.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = routine.exercises.take(4).joinToString(" • ") { "${it.name} (${it.targetSets}×${it.targetReps})" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = { onEdit(routine) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit routine", modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { onDuplicate(routine) }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate routine", modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = { onDelete(routine) }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete routine",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun TemplatesList(
    onStartTemplate: (StarterDataFactory.RoutineTemplate) -> Unit,
    onSaveTemplate: (StarterDataFactory.RoutineTemplate) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(StarterDataFactory.routineTemplates, key = { it.id }) { tpl ->
            FitNodePanel(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MuscleTagPill(tpl.splitCategory, highlighted = true)
                    Text(
                        text = "~${tpl.estimatedMinutes} min • ${tpl.exercises.size} ex",
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(tpl.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    tpl.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tpl.exercises.joinToString(" • ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onStartTemplate(tpl) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start Now", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onSaveTemplate(tpl) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Routine")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun WeeklyPlannerList(
    bundle: FitNodeDataBundle,
    onAssignDay: (String) -> Unit,
    onSwapDay: (String) -> Unit,
    onStartRoutine: (Routine) -> Unit
) {
    val schedule = bundle.profile.weeklySchedule
    val completedThisWeekDays = remember(bundle.completedWorkouts) {
        val now = System.currentTimeMillis()
        val weekStart = now - 6L * 86_400_000L
        val cal = Calendar.getInstance()
        bundle.completedWorkouts
            .filter { (it.completedAtMillis.takeIf { ts -> ts > 0 } ?: it.startedAtMillis) >= weekStart }
            .map { w ->
                cal.timeInMillis = w.completedAtMillis.takeIf { ts -> ts > 0 } ?: w.startedAtMillis
                when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> "MON"
                    Calendar.TUESDAY -> "TUE"
                    Calendar.WEDNESDAY -> "WED"
                    Calendar.THURSDAY -> "THU"
                    Calendar.FRIDAY -> "FRI"
                    Calendar.SATURDAY -> "SAT"
                    else -> "SUN"
                }
            }.toSet()
    }

    val plannedCount = WEEKDAYS.count { (key, _) -> (schedule[key] ?: "REST") != "REST" }
    val donePlannedCount = WEEKDAYS.count { (key, _) ->
        (schedule[key] ?: "REST") != "REST" && key in completedThisWeekDays
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            FitNodePanel(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Weekly Completion", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap any day to assign a routine or swap days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$donePlannedCount / $plannedCount",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        items(WEEKDAYS, key = { it.first }) { (dayKey, dayName) ->
            val routineId = schedule[dayKey] ?: "REST"
            val routine = bundle.routines.firstOrNull { it.id == routineId }
            val completedDay = dayKey in completedThisWeekDays

            FitNodePanel(
                contentPadding = 12.dp,
                onClick = { onAssignDay(dayKey) }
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
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (routine != null) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        ) {
                            Text(
                                text = dayKey,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (routine != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = routine?.name ?: "Rest Day",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (routine != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (completedDay) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = CompletedEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = routine?.let { "$dayName • ${it.exercises.size} exercises" } ?: "$dayName • Active recovery",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSwapDay(dayKey) }) {
                            Icon(
                                Icons.Filled.SwapVert,
                                contentDescription = "Move or swap $dayName",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (routine != null) {
                            IconButton(onClick = { onStartRoutine(routine) }) {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = "Start ${routine.name}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun RoutineEditorSheet(
    initial: Routine?,
    allExercises: List<Exercise>,
    favorites: Set<String>,
    onSave: (Routine, Boolean) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var splitCategory by remember(initial) { mutableStateOf(initial?.splitCategory ?: "Custom") }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }
    var exercises by remember(initial) { mutableStateOf(initial?.exercises ?: emptyList()) }
    var showPicker by remember { mutableStateOf(false) }

    val splitOptions = listOf("Push", "Pull", "Legs", "Upper / Lower", "Full Body", "Body Part", "Custom")

    if (showPicker) {
        ExercisePickerSheetContent(
            exercises = allExercises,
            favorites = favorites,
            onPick = { ex ->
                exercises = exercises + RoutineExercise(
                    exerciseId = ex.id,
                    name = ex.name,
                    primaryMuscle = ex.primaryMuscle,
                    equipment = ex.equipment,
                    order = exercises.size.toLong(),
                    targetSets = 3L,
                    targetReps = 10L,
                    targetWeightKg = 0.0,
                    restSeconds = 90L
                )
                showPicker = false
            }
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(580.dp)
            .padding(horizontal = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) "Create Routine" else "Edit Routine",
                    style = MaterialTheme.typography.titleLarge
                )
                Button(
                    onClick = {
                        val safeName = name.ifBlank { "Custom Workout" }
                        val finalRoutine = (initial ?: Routine()).copy(
                            name = safeName,
                            splitCategory = splitCategory,
                            notes = notes,
                            estimatedMinutes = (exercises.size * 10L).coerceIn(15L, 180L),
                            exercises = exercises.mapIndexed { idx, ex -> ex.copy(order = idx.toLong()) }
                        )
                        onSave(finalRoutine, initial == null)
                    },
                    enabled = name.isNotBlank() || exercises.isNotEmpty(),
                    modifier = Modifier.testTag("save_routine_button")
                ) { Text("Save") }
            }
        }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Routine Name") },
                placeholder = { Text("e.g., Heavy Push Day") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                splitOptions.forEach { cat ->
                    FilterChip(
                        selected = splitCategory == cat,
                        onClick = { splitCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Routine Notes (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Exercises (${exercises.size})", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showPicker = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Exercise")
                }
            }
        }

        items(exercises.size) { idx ->
            val ex = exercises[idx]
            FitNodePanel(contentPadding = 10.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${ex.targetSets} sets × ${ex.targetReps} reps • ${ex.restSeconds}s rest",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                val nextSets = if (ex.targetSets >= 6L) 2L else ex.targetSets + 1L
                                exercises = exercises.toMutableList().also { it[idx] = ex.copy(targetSets = nextSets) }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text("+Set") }
                        if (idx > 0) {
                            IconButton(
                                onClick = {
                                    val list = exercises.toMutableList()
                                    val item = list.removeAt(idx)
                                    list.add(idx - 1, item)
                                    exercises = list
                                },
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Up", modifier = Modifier.size(16.dp)) }
                        }
                        if (idx < exercises.lastIndex) {
                            IconButton(
                                onClick = {
                                    val list = exercises.toMutableList()
                                    val item = list.removeAt(idx)
                                    list.add(idx + 1, item)
                                    exercises = list
                                },
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Down", modifier = Modifier.size(16.dp)) }
                        }
                        IconButton(
                            onClick = {
                                exercises = exercises.toMutableList().also { it.removeAt(idx) }
                            },
                            modifier = Modifier.size(32.dp)
                        ) { Icon(Icons.Filled.Delete, contentDescription = "Remove", modifier = Modifier.size(16.dp)) }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cancel") }
            Spacer(Modifier.height(16.dp))
        }
    }
}

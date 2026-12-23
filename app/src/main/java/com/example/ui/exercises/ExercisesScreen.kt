package com.example.ui.exercises

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CustomExercise
import com.example.data.Exercise
import com.example.data.ExerciseCatalog
import com.example.domain.AnalyticsEngine
import com.example.domain.ChartDataPoint
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FitNodeLineChart
import com.example.ui.components.FitNodePanel
import com.example.ui.components.MuscleTagPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrGold
import com.example.viewmodel.FitNodeDataBundle
import com.example.viewmodel.FitNodeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(
    bundle: FitNodeDataBundle,
    viewModel: FitNodeViewModel,
    initialSelectedExercise: Exercise? = null,
    onClearInitialExercise: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf("All") }
    var selectedEquipment by remember { mutableStateOf("All") }
    var selectedMovement by remember { mutableStateOf("All") }
    var favoritesOnly by remember { mutableStateOf(false) }

    var detailExercise by remember(initialSelectedExercise) { mutableStateOf(initialSelectedExercise) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCustom by remember { mutableStateOf<CustomExercise?>(null) }

    val favorites = remember(bundle.profile.favoriteExerciseIds) {
        bundle.profile.favoriteExerciseIds.toSet()
    }

    val filtered = remember(
        bundle.allExercises, searchQuery, selectedMuscle, selectedEquipment, selectedMovement, favoritesOnly, favorites
    ) {
        bundle.allExercises.filter { ex ->
            val qMatch = searchQuery.isBlank() ||
                ex.name.contains(searchQuery, ignoreCase = true) ||
                ex.primaryMuscle.contains(searchQuery, ignoreCase = true) ||
                ex.equipment.contains(searchQuery, ignoreCase = true) ||
                ex.secondaryMuscles.any { it.contains(searchQuery, ignoreCase = true) }
            val mMatch = selectedMuscle == "All" || ex.primaryMuscle.equals(selectedMuscle, ignoreCase = true)
            val eqMatch = selectedEquipment == "All" || ex.equipment.equals(selectedEquipment, ignoreCase = true)
            val movMatch = selectedMovement == "All" || ex.movementType.equals(selectedMovement, ignoreCase = true)
            val favMatch = !favoritesOnly || ex.id in favorites
            qMatch && mMatch && eqMatch && movMatch && favMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Search + Multi-filters
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Exercise Library", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${filtered.size} of ${bundle.allExercises.size} movements",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("create_custom_exercise_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                placeholder = { Text("Search chest, barbell, squat...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exercise_search_input")
            )

            // Muscle group row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("★ Favorites") }
                )
                (listOf("All") + ExerciseCatalog.muscleGroups).forEach { m ->
                    FilterChip(
                        selected = selectedMuscle == m,
                        onClick = { selectedMuscle = m },
                        label = { Text(m) }
                    )
                }
            }

            // Equipment & Movement row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (listOf("All") + ExerciseCatalog.movementTypes).forEach { mov ->
                    FilterChip(
                        selected = selectedMovement == mov,
                        onClick = { selectedMovement = mov },
                        label = { Text(if (mov == "All") "All Types" else mov) }
                    )
                }
                (listOf("All") + ExerciseCatalog.equipmentTypes).forEach { eq ->
                    FilterChip(
                        selected = selectedEquipment == eq,
                        onClick = { selectedEquipment = eq },
                        label = { Text(if (eq == "All") "All Gear" else eq) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Filled.FitnessCenter,
                        title = "No matching exercises",
                        description = "Try clearing a filter or create your own custom exercise.",
                        actionLabel = "Reset Filters",
                        onActionClick = {
                            searchQuery = ""
                            selectedMuscle = "All"
                            selectedEquipment = "All"
                            selectedMovement = "All"
                            favoritesOnly = false
                        }
                    )
                }
            }

            items(filtered, key = { it.id }) { ex ->
                val isFav = ex.id in favorites
                FitNodePanel(
                    contentPadding = 14.dp,
                    onClick = { detailExercise = ex }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MuscleTagPill(ex.primaryMuscle, highlighted = true)
                                MuscleTagPill(ex.equipment)
                                if (ex.custom) MuscleTagPill("CUSTOM")
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = ex.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("${ex.movementType} • ${ex.difficulty}")
                                    if (ex.secondaryMuscles.isNotEmpty()) {
                                        append(" • Secondary: ${ex.secondaryMuscles.take(2).joinToString(", ")}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.toggleFavoriteExercise(ex.id) }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (isFav) "Unfavorite" else "Favorite",
                                    tint = if (isFav) PrGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.startQuickExerciseWorkout(ex) }) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add to workout",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    // Exercise Detail Modal Sheet
    detailExercise?.let { ex ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                detailExercise = null
                onClearInitialExercise()
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ExerciseDetailSheetContent(
                exercise = ex,
                bundle = bundle,
                isFavorite = ex.id in favorites,
                onToggleFavorite = { viewModel.toggleFavoriteExercise(ex.id) },
                onAddToWorkout = {
                    viewModel.startQuickExerciseWorkout(ex)
                    detailExercise = null
                    onClearInitialExercise()
                },
                onEditCustom = if (ex.custom) {
                    {
                        val customDoc = bundle.customExercises.firstOrNull { it.id == ex.id }
                        if (customDoc != null) {
                            editingCustom = customDoc
                            detailExercise = null
                        }
                    }
                } else null,
                onDeleteCustom = if (ex.custom) {
                    {
                        viewModel.deleteCustomExercise(ex.id)
                        detailExercise = null
                    }
                } else null
            )
        }
    }

    // Create / Edit Custom Exercise Dialog
    if (showCreateDialog || editingCustom != null) {
        CustomExerciseDialog(
            initial = editingCustom,
            onDismiss = {
                showCreateDialog = false
                editingCustom = null
            },
            onSave = { custom, isNew ->
                viewModel.saveCustomExercise(custom, isNew)
                showCreateDialog = false
                editingCustom = null
            }
        )
    }
}

@Composable
fun ExerciseDetailSheetContent(
    exercise: Exercise,
    bundle: FitNodeDataBundle,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onAddToWorkout: () -> Unit,
    onEditCustom: (() -> Unit)? = null,
    onDeleteCustom: (() -> Unit)? = null
) {
    val unit = bundle.profile.weightUnit
    val historyPoints = remember(bundle.workouts, exercise.id, unit) {
        AnalyticsEngine.exerciseHistoryPoints(bundle.workouts, exercise.id, unit)
    }
    val bestStats = remember(historyPoints) {
        AnalyticsEngine.exerciseBestStats(historyPoints)
    }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .height(620.dp)
            .padding(horizontal = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(exercise.name, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MuscleTagPill(exercise.primaryMuscle, highlighted = true)
                        MuscleTagPill(exercise.equipment)
                        MuscleTagPill(exercise.movementType)
                        MuscleTagPill(exercise.difficulty)
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) PrGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Muscle Diagram Graphic
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_muscle_diagram_1795600340219),
                    contentDescription = "Target muscle anatomy diagram",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = buildString {
                            append("Target: ${exercise.primaryMuscle}")
                            if (exercise.secondaryMuscles.isNotEmpty()) {
                                append("  •  Secondary: ${exercise.secondaryMuscles.joinToString(", ")}")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // CTA Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddToWorkout,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (bundle.activeWorkout != null) "Add to Active Workout" else "Start Quick Session",
                        fontWeight = FontWeight.Bold
                    )
                }
                if (onEditCustom != null) {
                    IconButton(onClick = onEditCustom) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit custom exercise")
                    }
                }
                if (onDeleteCustom != null) {
                    IconButton(onClick = onDeleteCustom) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete custom exercise")
                    }
                }
            }
        }

        // Personal Best & Performance Graph
        if (bestStats != null) {
            item {
                FitNodePanel(contentPadding = 14.dp) {
                    Text("PERSONAL BESTS", style = MaterialTheme.typography.labelSmall, color = PrGold)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Heaviest", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                AnalyticsEngine.formatWeight(bestStats.heaviestWeightKg, unit),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text("Est. 1RM", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                AnalyticsEngine.formatWeight(bestStats.bestEst1RmKg, unit),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = PrGold
                            )
                        }
                        Column {
                            Text("Best Vol", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                AnalyticsEngine.formatVolume(bestStats.highestSessionVolumeKg, unit),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (historyPoints.size >= 2) {
                        Spacer(Modifier.height(14.dp))
                        Text("ESTIMATED 1RM PROGRESSION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        FitNodeLineChart(
                            points = historyPoints.map { pt ->
                                ChartDataPoint(
                                    label = dateFmt.format(Date(pt.dateMillis)),
                                    value = AnalyticsEngine.displayWeight(pt.bestEst1RmKg, unit),
                                    secondaryLabel = "1RM ${AnalyticsEngine.formatWeight(pt.bestEst1RmKg, unit)} (${pt.bestSetLabel})"
                                )
                            },
                            height = 135.dp
                        )
                    }
                }
            }
        }

        // Starting Position & Execution Steps
        item {
            FitNodePanel(contentPadding = 14.dp) {
                Text("STARTING POSITION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text(exercise.startingPosition, style = MaterialTheme.typography.bodyMedium)

                Spacer(Modifier.height(12.dp))
                Text("EXECUTION STEPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                exercise.executionSteps.forEachIndexed { idx, step ->
                    Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text(
                            "${idx + 1}. ",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(step, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                if (exercise.commonMistakes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("COMMON MISTAKES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(4.dp))
                    exercise.commonMistakes.forEach { m ->
                        Text("• $m", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (exercise.tips.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("COACHING TIPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(4.dp))
                    exercise.tips.forEach { t ->
                        Text("• $t", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Recent History for this exercise
        if (historyPoints.isNotEmpty()) {
            item {
                FitNodePanel(contentPadding = 14.dp) {
                    Text("RECENT SESSIONS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    historyPoints.reversed().take(5).forEach { pt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(dateFmt.format(Date(pt.dateMillis)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(pt.bestSetLabel, fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(AnalyticsEngine.formatVolume(pt.totalVolumeKg, unit), fontFamily = MonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CustomExerciseDialog(
    initial: CustomExercise?,
    onDismiss: () -> Unit,
    onSave: (CustomExercise, Boolean) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var primaryMuscle by remember(initial) { mutableStateOf(initial?.primaryMuscle ?: "Chest") }
    var equipment by remember(initial) { mutableStateOf(initial?.equipment ?: "Dumbbell") }
    var movementType by remember(initial) { mutableStateOf(initial?.movementType ?: "Compound") }
    var difficulty by remember(initial) { mutableStateOf(initial?.difficulty ?: "Intermediate") }
    var startPos by remember(initial) { mutableStateOf(initial?.startingPosition ?: "") }
    var stepsText by remember(initial) { mutableStateOf(initial?.executionSteps?.joinToString("\n") ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Custom Exercise" else "Edit Custom Exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exercise Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Primary Muscle", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExerciseCatalog.muscleGroups.forEach { m ->
                        FilterChip(
                            selected = primaryMuscle == m,
                            onClick = { primaryMuscle = m },
                            label = { Text(m) }
                        )
                    }
                }
                Text("Equipment", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExerciseCatalog.equipmentTypes.forEach { eq ->
                        FilterChip(
                            selected = equipment == eq,
                            onClick = { equipment = eq },
                            label = { Text(eq) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExerciseCatalog.movementTypes.forEach { mov ->
                        FilterChip(
                            selected = movementType == mov,
                            onClick = { movementType = mov },
                            label = { Text(mov) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Beginner", "Intermediate", "Advanced").forEach { diff ->
                        FilterChip(
                            selected = difficulty == diff,
                            onClick = { difficulty = diff },
                            label = { Text(diff) }
                        )
                    }
                }
                OutlinedTextField(
                    value = startPos,
                    onValueChange = { startPos = it },
                    label = { Text("Starting Position") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it },
                    label = { Text("Execution Steps (one per line)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val steps = stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val doc = (initial ?: CustomExercise()).copy(
                        name = name.trim(),
                        primaryMuscle = primaryMuscle,
                        equipment = equipment,
                        movementType = movementType,
                        difficulty = difficulty,
                        startingPosition = startPos.ifBlank { "Set up safely with $equipment to target $primaryMuscle." },
                        executionSteps = steps.ifEmpty { listOf("Perform controlled reps through a full range of motion.") }
                    )
                    onSave(doc, initial == null)
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

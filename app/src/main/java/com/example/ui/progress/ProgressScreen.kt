package com.example.ui.progress

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.BodyMeasurement
import com.example.data.PrType
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.AccessibilityNew
import com.example.domain.AnalyticsEngine
import com.example.domain.ChartDataPoint
import com.example.domain.DateRangeFilter
import com.example.domain.MuscleImpactEngine
import com.example.ui.components.BodyViewMode
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FitNodeBarChart
import com.example.ui.components.FitNodeLineChart
import com.example.ui.components.FitNodePanel
import com.example.ui.components.HorizontalMuscleDistribution
import com.example.ui.components.InteractiveMuscleImpactPanel
import com.example.ui.components.MetricKpiTile
import com.example.ui.components.MuscleTagPill
import com.example.ui.theme.DropsetCyan
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrGold
import com.example.ui.theme.WarmupAmber
import com.example.viewmodel.FitNodeDataBundle
import com.example.viewmodel.FitNodeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BODY_METRIC_CATALOG = listOf(
    "bodyWeightKg" to "Weight",
    "bodyFatPercent" to "Body Fat %",
    "chestCm" to "Chest (cm)",
    "waistCm" to "Waist (cm)",
    "hipsCm" to "Hips (cm)",
    "armsCm" to "Arms (cm)",
    "thighsCm" to "Thighs (cm)",
    "calvesCm" to "Calves (cm)"
)

@Composable
fun ProgressScreen(
    bundle: FitNodeDataBundle,
    viewModel: FitNodeViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Exercises, 2=PRs, 3=Body
    var dateRange by remember { mutableStateOf(DateRangeFilter.DAYS_90) }
    var showLogMeasurementDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Progress & Analytics", style = MaterialTheme.typography.headlineLarge)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Overview", "Exercises", "PRs", "Body").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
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
                            .clickable { selectedTab = idx }
                            .testTag("progress_tab_$idx")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0 || selectedTab == 1) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DateRangeFilter.entries.forEach { range ->
                        FilterChip(
                            selected = dateRange == range,
                            onClick = { dateRange = range },
                            label = { Text(range.label, fontFamily = MonoFontFamily) }
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> OverviewAnalyticsTab(
                bundle = bundle,
                range = dateRange,
                onStartEmptyWorkout = { viewModel.startEmptyWorkout() }
            )
            1 -> ExerciseProgressTab(bundle = bundle, range = dateRange)
            2 -> PersonalRecordsTab(bundle = bundle)
            3 -> BodyTrackingTab(
                bundle = bundle,
                onAddMeasurement = { showLogMeasurementDialog = true },
                onDeleteMeasurement = { viewModel.deleteMeasurement(it) },
                onToggleTrackedMetric = { key ->
                    val current = bundle.profile.trackedMetrics.toMutableList()
                    if (key in current) {
                        if (current.size > 1) current.remove(key)
                    } else {
                        current.add(key)
                    }
                    viewModel.updateTrackedMetrics(current)
                }
            )
        }
    }

    if (showLogMeasurementDialog) {
        LogMeasurementDialog(
            unit = bundle.profile.weightUnit,
            trackedMetrics = bundle.profile.trackedMetrics,
            onDismiss = { showLogMeasurementDialog = false },
            onSave = { m ->
                viewModel.saveMeasurement(m)
                showLogMeasurementDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewAnalyticsTab(
    bundle: FitNodeDataBundle,
    range: DateRangeFilter,
    onStartEmptyWorkout: () -> Unit
) {
    val unit = bundle.profile.weightUnit
    val hasAnyCompleted = bundle.completedWorkouts.isNotEmpty()
    val filtered = remember(bundle.workouts, range) {
        AnalyticsEngine.filterByRange(bundle.workouts, range)
    }
    val overview = remember(bundle.workouts, range, bundle.profile.trainingDaysPerWeek) {
        AnalyticsEngine.computeOverview(bundle.workouts, range, bundle.profile.trainingDaysPerWeek.toInt())
    }
    val freqChart = remember(bundle.workouts) { AnalyticsEngine.weeklyFrequencyChart(bundle.workouts) }
    val volumeChart = remember(filtered, unit) { AnalyticsEngine.volumeOverTimeChart(filtered, unit) }
    val setsChart = remember(filtered) { AnalyticsEngine.setsOverTimeChart(filtered) }
    val muscleDist = remember(filtered) { AnalyticsEngine.muscleGroupDistribution(filtered) }
    val weeklyMuscle = remember(bundle.workouts, bundle.profile) {
        MuscleImpactEngine.computeWeeklyMuscleAnalytics(bundle.workouts, bundle.profile)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasAnyCompleted) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.ShowChart,
                    title = "Your progress will appear here as you log workouts.",
                    description = "Muscle impact data will appear after your first completed workout.",
                    actionLabel = "Start Empty Workout",
                    onActionClick = onStartEmptyWorkout
                )
            }
            item { Spacer(Modifier.height(20.dp)) }
            return@LazyColumn
        }

        // Overview KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricKpiTile(
                        label = "Workouts",
                        value = "${overview.totalWorkouts}",
                        subValue = "${overview.weeklyFrequency}/wk avg",
                        icon = Icons.Filled.FitnessCenter,
                        modifier = Modifier.weight(1f)
                    )
                    MetricKpiTile(
                        label = "Total Volume",
                        value = AnalyticsEngine.formatVolume(overview.totalVolumeKg, unit),
                        subValue = "${overview.totalSets} total sets",
                        icon = Icons.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricKpiTile(
                        label = "Training Time",
                        value = AnalyticsEngine.formatDurationShort(overview.totalDurationSeconds),
                        subValue = "avg ${AnalyticsEngine.formatDurationShort(overview.avgDurationSeconds)}",
                        icon = Icons.Filled.Schedule,
                        accentColor = DropsetCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricKpiTile(
                        label = "Consistency",
                        value = "${overview.consistencyPercent}%",
                        subValue = "${overview.currentStreakWeeks}w active streak",
                        icon = Icons.Filled.ShowChart,
                        accentColor = WarmupAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Weekly Muscle Distribution & Interactive Body Map
        item {
            if (weeklyMuscle.weeklyImpactEntries.isNotEmpty()) {
                InteractiveMuscleImpactPanel(
                    impacts = weeklyMuscle.weeklyImpactEntries,
                    unit = unit,
                    title = "WEEKLY MUSCLE IMPACT (LAST 7 DAYS)",
                    defaultViewMode = BodyViewMode.BOTH,
                    showRankedList = false,
                    diagramHeight = 250.dp
                )
            } else {
                EmptyStatePanel(
                    icon = Icons.Filled.AccessibilityNew,
                    title = "No recent training data",
                    description = weeklyMuscle.statusNote
                )
            }
        }

        // Muscle Balance, Frequency & Smart Undertrained Analysis
        item {
            FitNodePanel(contentPadding = 16.dp) {
                Text(
                    text = "MUSCLE BALANCE & FREQUENCY (7D)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))

                // Push vs Pull & Upper vs Lower Balance Bars
                if (weeklyMuscle.trainedThisWeek.isNotEmpty()) {
                    BalanceSplitRow(
                        leftLabel = "Push ${weeklyMuscle.pushPullRatio.first}%",
                        rightLabel = "Pull ${weeklyMuscle.pushPullRatio.second}%",
                        leftFraction = weeklyMuscle.pushPullRatio.first / 100f
                    )
                    Spacer(Modifier.height(8.dp))
                    BalanceSplitRow(
                        leftLabel = "Upper ${weeklyMuscle.upperLowerRatio.first}%",
                        rightLabel = "Lower ${weeklyMuscle.upperLowerRatio.second}%",
                        leftFraction = weeklyMuscle.upperLowerRatio.first / 100f
                    )
                    Spacer(Modifier.height(12.dp))

                    // Volume & frequency per trained muscle this week
                    Text(
                        text = "TRAINED THIS WEEK (${weeklyMuscle.trainedThisWeek.size} MUSCLES)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        weeklyMuscle.trainedThisWeek.take(8).forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = st.muscle.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${st.sessionsThisWeek}x/wk • ${String.format("%.1f", st.effectiveSets)} sets • ${
                                        AnalyticsEngine.formatVolume(st.weightedVolumeKg, unit)
                                    }",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Undertrained Muscles (only when sufficient history exists; never from 1 workout)
                Text(
                    text = if (weeklyMuscle.hasSufficientData) "UNDERTRAINED MUSCLE GROUPS" else "NO RECENT TRAINING DATA",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (weeklyMuscle.hasSufficientData && weeklyMuscle.undertrainedMuscles.isNotEmpty()) {
                        WarmupAmber
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = weeklyMuscle.statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (weeklyMuscle.hasSufficientData && weeklyMuscle.undertrainedMuscles.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weeklyMuscle.undertrainedMuscles.forEach { st ->
                            MuscleTagPill(
                                text = "${st.muscle.shortName} (${st.sessionsThisWeek}x)",
                                highlighted = false
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.ShowChart,
                    title = "No workouts in ${range.label}",
                    description = "Try switching the time range above or start a new workout."
                )
            }
        } else {
            item {
                FitNodePanel {
                    Text("WEEKLY FREQUENCY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    FitNodeBarChart(points = freqChart, height = 135.dp)
                }
            }

            if (volumeChart.isNotEmpty()) {
                item {
                    FitNodePanel {
                        Text("TRAINING VOLUME OVER TIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        FitNodeLineChart(points = volumeChart, height = 150.dp)
                    }
                }
            }

            if (setsChart.isNotEmpty()) {
                item {
                    FitNodePanel {
                        Text("TOTAL SETS OVER TIME", style = MaterialTheme.typography.labelSmall, color = DropsetCyan)
                        Spacer(Modifier.height(8.dp))
                        FitNodeLineChart(points = setsChart, lineColor = DropsetCyan, height = 140.dp)
                    }
                }
            }

            if (muscleDist.isNotEmpty()) {
                item {
                    FitNodePanel {
                        Text("MUSCLE GROUP DISTRIBUTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        HorizontalMuscleDistribution(points = muscleDist)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun BalanceSplitRow(
    leftLabel: String,
    rightLabel: String,
    leftFraction: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(leftLabel, fontFamily = MonoFontFamily, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            Text(rightLabel, fontFamily = MonoFontFamily, fontSize = 12.sp, color = DropsetCyan)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(DropsetCyan.copy(alpha = 0.65f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(leftFraction.coerceIn(0.05f, 0.95f))
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun ExerciseProgressTab(
    bundle: FitNodeDataBundle,
    range: DateRangeFilter
) {
    val unit = bundle.profile.weightUnit
    val filteredWorkouts = remember(bundle.workouts, range) {
        AnalyticsEngine.filterByRange(bundle.workouts, range)
    }
    val performedExercises = remember(filteredWorkouts) {
        val map = LinkedHashMap<String, String>()
        filteredWorkouts.forEach { w ->
            w.exercises.forEach { ex ->
                if (ex.exerciseId !in map) map[ex.exerciseId] = ex.name
            }
        }
        map.entries.map { it.key to it.value }
    }

    var selectedExId by remember(performedExercises) {
        mutableStateOf(performedExercises.firstOrNull()?.first ?: "")
    }
    var selectedMetric by remember { mutableIntStateOf(0) } // 0=Est 1RM, 1=Weight, 2=Volume, 3=Reps

    val points = remember(filteredWorkouts, selectedExId, unit) {
        if (selectedExId.isBlank()) emptyList()
        else AnalyticsEngine.exerciseHistoryPoints(filteredWorkouts, selectedExId, unit)
    }
    val bestStats = remember(points) { AnalyticsEngine.exerciseBestStats(points) }
    val dateFmt = remember { SimpleDateFormat("M/d", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (performedExercises.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.FitnessCenter,
                    title = "No exercise logs yet",
                    description = "Complete workouts to unlock Epley 1RM progression, strength trends, and best sets."
                )
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SELECT EXERCISE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        performedExercises.forEach { (id, name) ->
                            FilterChip(
                                selected = selectedExId == id,
                                onClick = { selectedExId = id },
                                label = { Text(name) }
                            )
                        }
                    }
                }
            }

            if (bestStats != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricKpiTile(
                                label = "Est. 1RM (Epley)",
                                value = AnalyticsEngine.formatWeight(bestStats.bestEst1RmKg, unit),
                                subValue = "peak strength",
                                icon = Icons.Filled.EmojiEvents,
                                accentColor = PrGold,
                                modifier = Modifier.weight(1f)
                            )
                            MetricKpiTile(
                                label = "Heaviest Lift",
                                value = AnalyticsEngine.formatWeight(bestStats.heaviestWeightKg, unit),
                                subValue = "max load",
                                icon = Icons.Filled.FitnessCenter,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricKpiTile(
                                label = "Best Reps",
                                value = "${bestStats.bestReps} reps",
                                subValue = "@ ${AnalyticsEngine.formatWeight(bestStats.bestRepsWeightKg, unit)}",
                                icon = Icons.Filled.TrendingUp,
                                accentColor = DropsetCyan,
                                modifier = Modifier.weight(1f)
                            )
                            MetricKpiTile(
                                label = "Peak Volume",
                                value = AnalyticsEngine.formatVolume(bestStats.highestSessionVolumeKg, unit),
                                subValue = "single session",
                                icon = Icons.Filled.ShowChart,
                                accentColor = WarmupAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (points.isNotEmpty()) {
                item {
                    FitNodePanel {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Est. 1RM", "Weight", "Volume", "Reps").forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = selectedMetric == idx,
                                    onClick = { selectedMetric = idx },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val chartPts = points.map { pt ->
                            val dateStr = dateFmt.format(Date(pt.dateMillis))
                            when (selectedMetric) {
                                0 -> ChartDataPoint(
                                    label = dateStr,
                                    value = AnalyticsEngine.displayWeight(pt.bestEst1RmKg, unit),
                                    secondaryLabel = "1RM ${AnalyticsEngine.formatWeight(pt.bestEst1RmKg, unit)}"
                                )
                                1 -> ChartDataPoint(
                                    label = dateStr,
                                    value = AnalyticsEngine.displayWeight(pt.maxWeightKg, unit),
                                    secondaryLabel = AnalyticsEngine.formatWeight(pt.maxWeightKg, unit)
                                )
                                2 -> ChartDataPoint(
                                    label = dateStr,
                                    value = AnalyticsEngine.displayWeight(pt.totalVolumeKg, unit),
                                    secondaryLabel = AnalyticsEngine.formatVolume(pt.totalVolumeKg, unit)
                                )
                                else -> ChartDataPoint(
                                    label = dateStr,
                                    value = pt.bestReps.toDouble(),
                                    secondaryLabel = "${pt.bestReps} reps"
                                )
                            }
                        }
                        FitNodeLineChart(
                            points = chartPts,
                            lineColor = if (selectedMetric == 0) PrGold else MaterialTheme.colorScheme.primary,
                            height = 165.dp
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun PersonalRecordsTab(bundle: FitNodeDataBundle) {
    val unit = bundle.profile.weightUnit
    var selectedFilter by remember { mutableStateOf<PrType?>(null) }
    val filteredPrs = remember(bundle.personalRecords, selectedFilter) {
        val f = selectedFilter
        if (f == null) bundle.personalRecords
        else bundle.personalRecords.filter { it.prTypeEnum() == f }
    }
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("All (${bundle.personalRecords.size})") }
                )
                PrType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = { selectedFilter = type },
                        label = { Text(type.label) }
                    )
                }
            }
        }

        if (filteredPrs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.EmojiEvents,
                    title = "No personal records yet",
                    description = "Your personal records will be created automatically as you train."
                )
            }
        }

        items(filteredPrs, key = { it.id.ifBlank { "${it.exerciseId}_${it.recordType}_${it.achievedAtMillis}" } }) { pr ->
            val type = pr.prTypeEnum()
            val formattedNew = when (type) {
                PrType.MAX_REPS -> "${pr.newValue.toInt()} reps"
                PrType.MAX_SET_VOLUME, PrType.TOTAL_VOLUME -> AnalyticsEngine.formatVolume(pr.newValue, unit)
                else -> AnalyticsEngine.formatWeight(pr.newValue, unit)
            }
            val formattedPrev = when (type) {
                PrType.MAX_REPS -> "${pr.previousValue.toInt()} reps"
                PrType.MAX_SET_VOLUME, PrType.TOTAL_VOLUME -> AnalyticsEngine.formatVolume(pr.previousValue, unit)
                else -> AnalyticsEngine.formatWeight(pr.previousValue, unit)
            }
            FitNodePanel(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PrGold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(pr.exerciseName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${type.label} • ${dateFmt.format(Date(pr.achievedAtMillis))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(formattedNew, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, color = PrGold, fontSize = 15.sp)
                        if (pr.previousValue > 0.0) {
                            Text("prev $formattedPrev", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun BodyTrackingTab(
    bundle: FitNodeDataBundle,
    onAddMeasurement: () -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onToggleTrackedMetric: (String) -> Unit
) {
    val unit = bundle.profile.weightUnit
    val measurements = bundle.measurements
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    val weightPoints = remember(measurements, unit) {
        measurements
            .filter { it.bodyWeightKg != null && it.bodyWeightKg > 0 }
            .reversed()
            .map { m ->
                val w = m.bodyWeightKg ?: 0.0
                ChartDataPoint(
                    label = dateFmt.format(Date(m.dateMillis)),
                    value = AnalyticsEngine.displayWeight(w, unit),
                    secondaryLabel = AnalyticsEngine.formatWeight(w, unit)
                )
            }
    }

    val photoEntries = remember(measurements) {
        measurements.filter { !it.photoUri.isNullOrBlank() }
    }
    var compareLeftIdx by remember(photoEntries) { mutableIntStateOf(photoEntries.lastIndex.coerceAtLeast(0)) }
    var compareRightIdx by remember(photoEntries) { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onAddMeasurement,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("log_body_measurement_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Body Measurement", fontWeight = FontWeight.Bold)
            }
        }

        // Choose tracked metrics
        item {
            FitNodePanel(contentPadding = 12.dp) {
                Text("TRACKED METRICS (PRIVATE)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BODY_METRIC_CATALOG.forEach { (key, label) ->
                        FilterChip(
                            selected = key in bundle.profile.trackedMetrics,
                            onClick = { onToggleTrackedMetric(key) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (weightPoints.size >= 2) {
            item {
                FitNodePanel {
                    Text("BODY WEIGHT TREND", style = MaterialTheme.typography.labelSmall, color = DropsetCyan)
                    Spacer(Modifier.height(8.dp))
                    FitNodeLineChart(points = weightPoints, lineColor = DropsetCyan, height = 150.dp)
                }
            }
        }

        // Progress Photo Side-by-Side Comparison
        if (photoEntries.size >= 2) {
            item {
                val left = photoEntries.getOrNull(compareLeftIdx)
                val right = photoEntries.getOrNull(compareRightIdx)
                FitNodePanel {
                    Text("PROGRESS PHOTO COMPARE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            AsyncImage(
                                model = left?.photoUri,
                                contentDescription = "Before progress photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        compareLeftIdx = (compareLeftIdx + 1) % photoEntries.size
                                    }
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = left?.let { dateFmt.format(Date(it.dateMillis)) } ?: "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            AsyncImage(
                                model = right?.photoUri,
                                contentDescription = "After progress photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        compareRightIdx = (compareRightIdx + 1) % photoEntries.size
                                    }
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = right?.let { dateFmt.format(Date(it.dateMillis)) } ?: "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tap either photo to cycle comparison dates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (measurements.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.MonitorWeight,
                    title = "No body metrics logged",
                    description = "Track private weight, body fat, tape measurements, and optional progress photos."
                )
            }
        }

        items(measurements, key = { it.id }) { m ->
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
                            Text(
                                SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date(m.dateMillis)),
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (m.demoData) MuscleTagPill("DEMO")
                        }
                        Spacer(Modifier.height(6.dp))
                        val parts = buildList {
                            m.bodyWeightKg?.let { add("Weight: ${AnalyticsEngine.formatWeight(it, unit)}") }
                            m.bodyFatPercent?.let { add("BF: ${String.format("%.1f", it)}%") }
                            m.chestCm?.let { add("Chest: ${String.format("%.1f", it)}cm") }
                            m.waistCm?.let { add("Waist: ${String.format("%.1f", it)}cm") }
                            m.hipsCm?.let { add("Hips: ${String.format("%.1f", it)}cm") }
                            m.armsCm?.let { add("Arms: ${String.format("%.1f", it)}cm") }
                            m.thighsCm?.let { add("Thighs: ${String.format("%.1f", it)}cm") }
                            m.calvesCm?.let { add("Calves: ${String.format("%.1f", it)}cm") }
                        }
                        Text(
                            text = parts.joinToString("  •  ").ifBlank { "Check-in recorded" },
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (m.notes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(m.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    if (!m.photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = m.photoUri,
                            contentDescription = "Progress photo thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(6.dp))
                    }

                    IconButton(onClick = { onDeleteMeasurement(m.id) }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete measurement",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun LogMeasurementDialog(
    unit: String,
    trackedMetrics: List<String>,
    onDismiss: () -> Unit,
    onSave: (BodyMeasurement) -> Unit
) {
    val context = LocalContext.current
    var weight by remember { mutableStateOf("") }
    var bodyFat by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var hips by remember { mutableStateOf("") }
    var arms by remember { mutableStateOf("") }
    var thighs by remember { mutableStateOf("") }
    var calves by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Safe if provider does not support persistable permission
            }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Body Metrics") },
        text = {
            LazyColumn(
                modifier = Modifier.height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if ("bodyWeightKg" in trackedMetrics || trackedMetrics.isEmpty()) {
                    item {
                        MetricNumberField("Body Weight ($unit)", weight) { weight = it }
                    }
                }
                if ("bodyFatPercent" in trackedMetrics) {
                    item { MetricNumberField("Body Fat (%)", bodyFat) { bodyFat = it } }
                }
                if ("chestCm" in trackedMetrics) {
                    item { MetricNumberField("Chest (cm)", chest) { chest = it } }
                }
                if ("waistCm" in trackedMetrics) {
                    item { MetricNumberField("Waist (cm)", waist) { waist = it } }
                }
                if ("hipsCm" in trackedMetrics) {
                    item { MetricNumberField("Hips (cm)", hips) { hips = it } }
                }
                if ("armsCm" in trackedMetrics) {
                    item { MetricNumberField("Arms (cm)", arms) { arms = it } }
                }
                if ("thighsCm" in trackedMetrics) {
                    item { MetricNumberField("Thighs (cm)", thighs) { thighs = it } }
                }
                if ("calvesCm" in trackedMetrics) {
                    item { MetricNumberField("Calves (cm)", calves) { calves = it } }
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (photoUri == null) "Attach Progress Photo (Optional)" else "Photo Attached ✓")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val weightKg = weight.toDoubleOrNull()?.let { AnalyticsEngine.toKg(it, unit) }
                    onSave(
                        BodyMeasurement(
                            dateMillis = System.currentTimeMillis(),
                            bodyWeightKg = weightKg,
                            bodyFatPercent = bodyFat.toDoubleOrNull(),
                            chestCm = chest.toDoubleOrNull(),
                            waistCm = waist.toDoubleOrNull(),
                            hipsCm = hips.toDoubleOrNull(),
                            armsCm = arms.toDoubleOrNull(),
                            thighsCm = thighs.toDoubleOrNull(),
                            calvesCm = calves.toDoubleOrNull(),
                            photoUri = photoUri,
                            notes = notes.trim(),
                            demoData = false
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MetricNumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onChange(raw.filter { it.isDigit() || it == '.' }.take(6)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

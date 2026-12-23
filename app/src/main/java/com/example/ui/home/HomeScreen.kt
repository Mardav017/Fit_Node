package com.example.ui.home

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Exercise
import com.example.data.RecommendationKind
import com.example.data.Routine
import com.example.data.WorkoutRecord
import com.example.domain.AnalyticsEngine
import com.example.domain.DateRangeFilter
import com.example.domain.MuscleImpactEngine
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FitNodeBarChart
import com.example.ui.components.FitNodePanel
import com.example.ui.components.GravityFieldBackground
import com.example.ui.components.MetricKpiTile
import com.example.ui.components.MuscleTagPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DropsetCyan
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrGold
import com.example.ui.theme.WarmupAmber
import com.example.viewmodel.FitNodeDataBundle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    bundle: FitNodeDataBundle,
    activeElapsedSeconds: Long,
    onResumeActiveWorkout: () -> Unit,
    onStartEmptyWorkout: () -> Unit,
    onStartRoutine: (Routine) -> Unit,
    onRepeatWorkout: (WorkoutRecord) -> Unit,
    onOpenExerciseDetail: (Exercise) -> Unit,
    onNavigateToWorkouts: () -> Unit,
    onNavigateToExercises: () -> Unit,
    onNavigateToProgress: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onClearDemoData: () -> Unit,
    onEnterDemoMode: () -> Unit
) {
    val profile = bundle.profile
    val unit = profile.weightUnit
    val completed = bundle.completedWorkouts
    val overview = remember(completed, profile.trainingDaysPerWeek) {
        AnalyticsEngine.computeOverview(completed, DateRangeFilter.DAYS_30, profile.trainingDaysPerWeek.toInt())
    }
    val weeklyActivity = remember(completed, unit) {
        AnalyticsEngine.weeklyActivityChart(completed, unit)
    }
    val recommendations = remember(completed, profile) {
        AnalyticsEngine.generateSmartRecommendations(completed, profile)
    }

    val todayKey = remember {
        when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            Calendar.SATURDAY -> "SAT"
            else -> "SUN"
        }
    }
    val scheduledRoutineId = profile.weeklySchedule[todayKey] ?: "REST"
    val todayRoutine = bundle.routines.firstOrNull { it.id == scheduledRoutineId }
    val nextRoutine = todayRoutine ?: bundle.routines.firstOrNull()
    val lastWorkout = completed.firstOrNull()

    val recentExercises = remember(completed, bundle.allExercises) {
        val seen = LinkedHashSet<String>()
        completed.forEach { w -> w.exercises.forEach { seen.add(it.exerciseId) } }
        seen.take(6).mapNotNull { id -> bundle.allExercises.firstOrNull { it.id == id } }
    }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val latestWeightKg = bundle.measurements.firstOrNull { it.bodyWeightKg != null }?.bodyWeightKg
        ?: profile.bodyWeightKg

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Subtle theme-matched gravity background behind dashboard content
        GravityFieldBackground(
            modifier = Modifier.fillMaxSize(),
            focalOffsetX = 0.82f,
            focalOffsetY = 0.16f,
            intensity = 0.72f
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greeting,",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = profile.username.ifBlank { "Athlete" },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Text(
                        text = profile.username.take(2).uppercase().ifBlank { "FN" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Legacy Demo Data Notice Banner (only for pre-upgrade accounts that had seeded demo docs)
        if (bundle.hasLegacyDemoData) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Preview Mode • Sample Data Loaded",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Starter workouts & routines are tagged as demo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onClearDemoData,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("clear_demo_home_button")
                        ) {
                            Text("Start Fresh", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Resume Active Workout Banner (if unfinished)
        bundle.activeWorkout?.let { active ->
            item {
                FitNodePanel(
                    borderColor = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    contentPadding = 14.dp,
                    onClick = onResumeActiveWorkout,
                    modifier = Modifier.testTag("resume_active_workout_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "WORKOUT IN PROGRESS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = active.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${AnalyticsEngine.formatDuration(activeElapsedSeconds)} • ${active.totalSets} sets logged",
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onResumeActiveWorkout,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Resume")
                        }
                    }
                }
            }
        }

        // Today's Plan Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_gym_1795600340641),
                    contentDescription = "Today's workout banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xF20A0C0B),
                                    Color(0xCC0A0C0B),
                                    Color(0x730A0C0B)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MuscleTagPill(
                        text = if (todayRoutine != null) "TODAY'S PLAN • $todayKey" else "RECOVERY DAY • $todayKey",
                        highlighted = true
                    )
                    Text(
                        text = todayRoutine?.name ?: (nextRoutine?.name?.let { "Up Next: $it" } ?: "Freestyle Training"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = todayRoutine?.let {
                            "${it.exercises.size} exercises • ${it.targetSets} target sets • ~${it.estimatedMinutes} min"
                        } ?: "Scheduled rest day — or jump straight into an open session.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFBDC7C1)
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (todayRoutine != null) onStartRoutine(todayRoutine)
                                else if (nextRoutine != null) onStartRoutine(nextRoutine)
                                else onStartEmptyWorkout()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("home_start_workout_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Workout", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onStartEmptyWorkout,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_quick_start_button")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Quick Start")
                        }
                    }
                }
            }
        }

        if (completed.isEmpty()) {
            // Genuine first-time empty dashboard: clean onboarding next-steps, zero fake metrics
            item {
                FitNodePanel(contentPadding = 16.dp) {
                    Text(
                        text = "GET STARTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Your training log starts clean",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Goal: ${profile.primaryGoalsDisplay().joinToString(" • ")} • Target: ${profile.trainingDaysPerWeek}d/wk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onStartEmptyWorkout,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_empty_start_workout_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start Empty Workout", fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onNavigateToWorkouts,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_empty_create_routine_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Create Routine", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onNavigateToExercises,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_empty_explore_exercises_button")
                            ) {
                                Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Exercises", maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                EmptyStatePanel(
                    icon = Icons.Filled.AccessibilityNew,
                    title = "No workouts logged yet.",
                    description = "Muscle impact data will appear after your first completed workout. Your progress and personal records will be created automatically as you train.",
                    showGravityField = false
                )
            }

            if (!bundle.demoMode) {
                item {
                    FitNodePanel(
                        contentPadding = 14.dp,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Want to preview charts & muscle maps?",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Try an isolated Demo Mode without touching your real account.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            OutlinedButton(
                                onClick = onEnterDemoMode,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("home_explore_demo_button")
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Explore Demo", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        } else {
            // 2x2 Compact Metrics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricKpiTile(
                            label = "This Week",
                            value = "${overview.workoutsThisWeek}/${profile.trainingDaysPerWeek}",
                            subValue = "sessions done",
                            icon = Icons.Filled.FitnessCenter,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToHistory
                        )
                        MetricKpiTile(
                            label = "Weekly Vol",
                            value = AnalyticsEngine.formatVolume(overview.volumeThisWeekKg, unit),
                            subValue = "${overview.totalSets} sets (30d)",
                            icon = Icons.Filled.TrendingUp,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToProgress
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricKpiTile(
                            label = "Streak",
                            value = "${overview.currentStreakWeeks}w",
                            subValue = "${overview.consistencyPercent}% consistency",
                            icon = Icons.Filled.LocalFireDepartment,
                            accentColor = WarmupAmber,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToProgress
                        )
                        MetricKpiTile(
                            label = "Body Weight",
                            value = if (latestWeightKg > 0) AnalyticsEngine.formatWeight(latestWeightKg, unit) else "—",
                            subValue = profile.bmiValue?.let { "BMI ${String.format("%.1f", it)}" } ?: "tap to track",
                            icon = Icons.Filled.MonitorWeight,
                            accentColor = DropsetCyan,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToProgress
                        )
                    }
                }
            }

            // Weekly Activity Chart
            item {
                FitNodePanel {
                    SectionHeader(
                        title = "Weekly Volume",
                        actionLabel = "Analytics",
                        onActionClick = onNavigateToProgress
                    )
                    Spacer(Modifier.height(10.dp))
                    FitNodeBarChart(points = weeklyActivity, height = 135.dp)
                }
            }

            // Smart Rule-Based Coaching Suggestions
            if (recommendations.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = "Smart Training Insights")
                        recommendations.take(3).forEach { rec ->
                            val accent = when (rec.kind) {
                                RecommendationKind.INCREASE_LOAD -> MaterialTheme.colorScheme.primary
                                RecommendationKind.DELOAD -> WarmupAmber
                                RecommendationKind.UNDERTRAINED_MUSCLE -> DropsetCyan
                                else -> MaterialTheme.colorScheme.secondary
                            }
                            FitNodePanel(contentPadding = 14.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rec.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (rec.actionLabel != null && rec.relatedWorkoutId != null) {
                                        val targetW = completed.firstOrNull { it.id == rec.relatedWorkoutId }
                                        if (targetW != null) {
                                            Text(
                                                text = rec.actionLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { onRepeatWorkout(targetW) }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = rec.reasoning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Last Workout Summary + Top Muscles Worked Preview
            if (lastWorkout != null) {
                item {
                    val dateFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }
                    val topMuscles = remember(lastWorkout) {
                        MuscleImpactEngine.resolveWorkoutImpacts(lastWorkout).take(3)
                    }
                    FitNodePanel(onClick = onNavigateToHistory) {
                        SectionHeader(
                            title = "Last Workout",
                            actionLabel = "History",
                            onActionClick = onNavigateToHistory
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lastWorkout.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${dateFmt.format(Date(lastWorkout.completedAtMillis.takeIf { it > 0 } ?: lastWorkout.startedAtMillis))} • ${
                                        AnalyticsEngine.formatDurationShort(lastWorkout.durationSeconds)
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = AnalyticsEngine.formatVolume(lastWorkout.totalVolumeKg, unit),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${lastWorkout.exercises.size} ex • ${lastWorkout.totalSets} sets",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (topMuscles.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                topMuscles.forEach { m ->
                                    MuscleTagPill("${m.muscleName} ${m.score}%", highlighted = m.score >= 70L)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Personal Records
            if (bundle.personalRecords.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(
                            title = "Recent PRs",
                            actionLabel = "All PRs",
                            onActionClick = onNavigateToProgress
                        )
                        bundle.personalRecords.take(3).forEach { pr ->
                            FitNodePanel(contentPadding = 12.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = "PR",
                                            tint = PrGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(pr.exerciseName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                pr.prTypeEnum().label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = AnalyticsEngine.formatWeight(pr.newValue, unit),
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = PrGold
                                        )
                                        if (pr.previousValue > 0.0) {
                                            Text(
                                                text = "prev ${AnalyticsEngine.formatWeight(pr.previousValue, unit)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recently Performed Exercises
            if (recentExercises.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(
                            title = "Recent Exercises",
                            actionLabel = "Library",
                            onActionClick = onNavigateToExercises
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            recentExercises.forEach { ex ->
                                FitNodePanel(
                                    modifier = Modifier.width(168.dp),
                                    contentPadding = 12.dp,
                                    onClick = { onOpenExerciseDetail(ex) }
                                ) {
                                    MuscleTagPill(ex.primaryMuscle, highlighted = true)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = ex.equipment,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

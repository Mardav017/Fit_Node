package com.example.ui.active

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PrType
import com.example.domain.AnalyticsEngine
import com.example.domain.MuscleImpactEngine
import com.example.ui.components.BodyViewMode
import com.example.ui.components.FitNodePanel
import com.example.ui.components.GravityFieldBackground
import com.example.ui.components.InteractiveMuscleImpactPanel
import com.example.ui.components.MetricKpiTile
import com.example.ui.components.MuscleTagPill
import com.example.ui.theme.DropsetCyan
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PrGold
import com.example.ui.theme.WarmupAmber
import com.example.viewmodel.CompletedWorkoutSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorkoutCompletionScreen(
    summary: CompletedWorkoutSummary,
    unit: String,
    onDone: () -> Unit,
    onViewHistory: () -> Unit
) {
    BackHandler(onBack = onDone)

    val workout = summary.workout
    val impacts = remember(workout) { MuscleImpactEngine.resolveWorkoutImpacts(workout) }
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onViewHistory,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("completion_view_history_button")
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View History")
                    }
                    Button(
                        onClick = onDone,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("completion_done_button")
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Subtle theme-matched gravity background behind completion summary
            GravityFieldBackground(
                modifier = Modifier.fillMaxSize(),
                focalOffsetX = 0.50f,
                focalOffsetY = 0.14f,
                intensity = 0.85f
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Celebration Header
                item {
                    FitNodePanel(
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentPadding = 18.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Workout complete",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                MuscleTagPill("WORKOUT COMPLETE", highlighted = true)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = workout.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = dateFmt.format(
                                        Date(workout.completedAtMillis.takeIf { it > 0 } ?: workout.startedAtMillis)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Core Workout Metrics Grid (Duration, Exercises, Sets, Volume, Calories Est., PRs)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricKpiTile(
                                label = "Duration",
                                value = AnalyticsEngine.formatDurationShort(workout.durationSeconds),
                                subValue = "session time",
                                icon = Icons.Filled.Schedule,
                                modifier = Modifier.weight(1f)
                            )
                            val totalCompletedReps = remember(workout) {
                                workout.exercises.sumOf { ex -> ex.sets.filter { it.completed }.sumOf { it.reps } }
                            }
                            MetricKpiTile(
                                label = "Total Volume",
                                value = AnalyticsEngine.formatVolume(workout.totalVolumeKg, unit),
                                subValue = "$totalCompletedReps total reps",
                                icon = Icons.Filled.TrendingUp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricKpiTile(
                                label = "Exercises",
                                value = "${workout.exercises.size}",
                                subValue = "${workout.totalSets} sets logged",
                                icon = Icons.Filled.FitnessCenter,
                                accentColor = DropsetCyan,
                                modifier = Modifier.weight(1f)
                            )
                            MetricKpiTile(
                                label = "Calories (Est.)",
                                value = "~${workout.estimatedCalories} kcal",
                                subValue = "rough estimate",
                                icon = Icons.Filled.LocalFireDepartment,
                                accentColor = WarmupAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Personal Records Achieved
                if (summary.achievedPrs.isNotEmpty()) {
                    item {
                        FitNodePanel(
                            borderColor = PrGold.copy(alpha = 0.65f),
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                            contentPadding = 16.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "Personal Records",
                                    tint = PrGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "PERSONAL RECORDS ACHIEVED (${summary.achievedPrs.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.achievedPrs.forEach { pr ->
                                    val type = pr.prTypeEnum()
                                    val valueStr = when (type) {
                                        PrType.MAX_REPS -> "${pr.newValue.toInt()} reps"
                                        PrType.MAX_SET_VOLUME, PrType.TOTAL_VOLUME ->
                                            AnalyticsEngine.formatVolume(pr.newValue, unit)
                                        else -> AnalyticsEngine.formatWeight(pr.newValue, unit)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pr.exerciseName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = type.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = valueStr,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = PrGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Interactive Post-Workout Muscle Impact Visualization
                item {
                    InteractiveMuscleImpactPanel(
                        impacts = impacts,
                        unit = unit,
                        title = "POST-WORKOUT MUSCLE IMPACT",
                        defaultViewMode = BodyViewMode.BOTH,
                        showRankedList = true,
                        diagramHeight = 270.dp,
                        modifier = Modifier.testTag("completion_muscle_impact_panel")
                    )
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

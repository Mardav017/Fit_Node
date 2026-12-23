package com.example.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.domain.AnalyticsEngine
import com.example.domain.MuscleImpactEngine
import com.example.ui.components.FitNodePanel
import com.example.ui.components.GravityFieldBackground
import com.example.ui.components.MuscleTagPill
import com.example.ui.theme.DropsetCyan
import com.example.ui.theme.FailureCrimson
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarmupAmber

private val ONBOARDING_GOALS = listOf(
    "Build muscle",
    "Increase strength",
    "Lose fat",
    "Improve endurance",
    "Improve general fitness",
    "Maintain current physique"
)

private val EXPERIENCE_LEVELS = listOf("Beginner", "Intermediate", "Advanced")

private val SEX_OPTIONS = listOf("Prefer not to say", "Female", "Male", "Non-binary")

private val EQUIPMENT_OPTIONS = listOf(
    "Full Commercial Gym",
    "Barbell & Rack",
    "Dumbbells",
    "Cables & Machines",
    "Resistance Bands",
    "Bodyweight Only"
)

private val SPLIT_OPTIONS = listOf(
    "No preference yet",
    "Push / Pull / Legs",
    "Upper / Lower",
    "Full Body",
    "Arnold Split",
    "Bro Split"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialName: String,
    initialProfile: UserProfile,
    onComplete: (UserProfile) -> Unit,
    onExploreDemo: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) } // 1..6

    // Step 2: Basic Information
    var name by remember { mutableStateOf(initialProfile.username.ifBlank { initialName.ifBlank { "" } }) }
    var ageStr by remember { mutableStateOf(initialProfile.age?.toString() ?: "") }
    var sex by remember { mutableStateOf(initialProfile.sex ?: "Prefer not to say") }
    var heightUnit by remember { mutableStateOf(initialProfile.heightUnit.ifBlank { "cm" }) }
    var heightCmStr by remember {
        mutableStateOf(if (initialProfile.heightCm > 0.0) initialProfile.heightCm.toInt().toString() else "")
    }
    val initFtIn = remember(initialProfile.heightCm) {
        if (initialProfile.heightCm > 0.0) MuscleImpactEngine.cmToFeetInches(initialProfile.heightCm) else (5 to 9)
    }
    var heightFtStr by remember { mutableStateOf(if (initialProfile.heightCm > 0.0) initFtIn.first.toString() else "") }
    var heightInStr by remember { mutableStateOf(if (initialProfile.heightCm > 0.0) initFtIn.second.toString() else "") }

    var weightUnit by remember { mutableStateOf(initialProfile.weightUnit.ifBlank { "kg" }) }
    var weightStr by remember {
        mutableStateOf(
            if (initialProfile.bodyWeightKg > 0.0) {
                AnalyticsEngine.displayWeight(initialProfile.bodyWeightKg, initialProfile.weightUnit).toString()
            } else ""
        )
    }
    var experienceLevel by remember { mutableStateOf(initialProfile.experienceLevel.ifBlank { "Beginner" }) }
    var stepError by remember { mutableStateOf<String?>(null) }

    // Step 4: Goals (multi-select)
    var selectedGoals by remember {
        mutableStateOf(
            initialProfile.fitnessGoals.takeIf { it.isNotEmpty() }?.toSet()
                ?: setOf("Build muscle")
        )
    }

    // Step 5: Training Setup
    var trainingDays by remember { mutableIntStateOf(initialProfile.trainingDaysPerWeek.toInt().coerceIn(1, 7)) }
    var preferredDuration by remember { mutableIntStateOf(initialProfile.preferredDurationMin.toInt().coerceIn(20, 180)) }
    var selectedEquipment by remember {
        mutableStateOf(
            initialProfile.equipmentAccess.takeIf { it.isNotEmpty() }?.toSet()
                ?: setOf("Full Commercial Gym")
        )
    }
    var preferredSplit by remember { mutableStateOf(initialProfile.preferredSplit?.ifBlank { "No preference yet" } ?: "No preference yet") }
    var defaultRestSec by remember { mutableIntStateOf(initialProfile.defaultRestSeconds.toInt().coerceIn(30, 180)) }

    BackHandler(enabled = step > 1) {
        stepError = null
        step = (step - 1).coerceAtLeast(1)
    }

    fun resolvedHeightCm(): Double {
        return if (heightUnit == "ft_in") {
            val ft = heightFtStr.toIntOrNull() ?: 0
            val inches = heightInStr.toDoubleOrNull() ?: 0.0
            if (ft <= 0 && inches <= 0.0) 0.0 else MuscleImpactEngine.feetInchesToCm(ft, inches)
        } else {
            heightCmStr.toDoubleOrNull() ?: 0.0
        }
    }

    fun resolvedWeightKg(): Double {
        val raw = weightStr.toDoubleOrNull() ?: 0.0
        return if (raw <= 0.0) 0.0 else AnalyticsEngine.toKg(raw, weightUnit)
    }

    fun validateAndAdvanceFromBasicInfo(): Boolean {
        val trimmedName = name.trim()
        val age = ageStr.toIntOrNull()
        val hCm = resolvedHeightCm()
        val wKg = resolvedWeightKg()
        return when {
            trimmedName.length < 2 -> {
                stepError = "Please enter your name (at least 2 characters)."
                false
            }
            age == null || age !in 13..120 -> {
                stepError = "Please enter a valid age between 13 and 120."
                false
            }
            hCm !in 90.0..260.0 -> {
                stepError = if (heightUnit == "ft_in") {
                    "Please enter a realistic height in feet and inches."
                } else {
                    "Please enter a valid height between 90 and 260 cm."
                }
                false
            }
            wKg !in 25.0..350.0 -> {
                stepError = "Please enter a valid current weight."
                false
            }
            else -> {
                stepError = null
                true
            }
        }
    }

    val bmiResult = remember(heightUnit, heightCmStr, heightFtStr, heightInStr, weightStr, weightUnit) {
        MuscleImpactEngine.calculateBmi(resolvedWeightKg(), resolvedHeightCm())
    }

    fun buildFinalProfile(): UserProfile {
        val hCm = resolvedHeightCm()
        val wKg = resolvedWeightKg()
        val bmi = MuscleImpactEngine.calculateBmi(wKg, hCm)
        val goalsList = selectedGoals.toList().ifEmpty { listOf("Improve general fitness") }
        return initialProfile.copy(
            username = name.trim().ifBlank { "Athlete" }.take(60),
            age = ageStr.toLongOrNull(),
            sex = sex.takeUnless { it == "Prefer not to say" },
            fitnessGoal = goalsList.first(),
            fitnessGoals = goalsList,
            experienceLevel = experienceLevel,
            weightUnit = weightUnit,
            heightUnit = heightUnit,
            heightCm = hCm,
            bodyWeightKg = wKg,
            bmiValue = bmi.value.takeIf { it > 0.0 },
            bmiCategory = bmi.category.takeIf { bmi.value > 0.0 },
            trainingDaysPerWeek = trainingDays.toLong(),
            preferredDurationMin = preferredDuration.toLong(),
            equipmentAccess = selectedEquipment.toList(),
            preferredSplit = preferredSplit.takeUnless { it == "No preference yet" },
            defaultRestSeconds = defaultRestSec.toLong(),
            onboardingCompleted = true,
            demoSeeded = false
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            if (step > 1) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                stepError = null
                                step = (step - 1).coerceAtLeast(1)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Back")
                        }
                        Button(
                            onClick = {
                                when (step) {
                                    2 -> if (validateAndAdvanceFromBasicInfo()) step = 3
                                    3 -> {
                                        stepError = null
                                        step = 4
                                    }
                                    4 -> {
                                        if (selectedGoals.isEmpty()) {
                                            stepError = "Select at least one fitness goal."
                                        } else {
                                            stepError = null
                                            step = 5
                                        }
                                    }
                                    5 -> {
                                        stepError = null
                                        step = 6
                                    }
                                    6 -> onComplete(buildFinalProfile())
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag(if (step == 6) "onboarding_enter_fitnode_button" else "onboarding_next_button")
                        ) {
                            Text(
                                text = if (step == 6) "Enter FitNode" else "Continue",
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (step == 6) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
            if (step == 1 || step == 6) {
                GravityFieldBackground(
                    modifier = Modifier.fillMaxSize(),
                    focalOffsetX = if (step == 1) 0.78f else 0.50f,
                    focalOffsetY = 0.22f,
                    intensity = 0.9f
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Step Progress Header (Steps 2..6)
                if (step > 1) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STEP $step OF 6",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (step) {
                                    2 -> "Basic Info"
                                    3 -> "BMI Baseline"
                                    4 -> "Fitness Goals"
                                    5 -> "Training Setup"
                                    else -> "Summary"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { step / 6f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (step) {
                        // STEP 1: WELCOME
                        1 -> {
                            item {
                                Spacer(Modifier.height(12.dp))
                                MuscleTagPill("PERSONAL TRAINING COMPANION", highlighted = true)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Welcome to FitNode",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Build consistency. Track strength. Understand your progress.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OnboardingHighlightRow(
                                        icon = Icons.Filled.FitnessCenter,
                                        title = "Fast Gym Logging",
                                        subtitle = "Track sets, reps, weight, rest timers, and personal records with zero clutter."
                                    )
                                    OnboardingHighlightRow(
                                        icon = Icons.Filled.AccessibilityNew,
                                        title = "Anatomical Muscle Impact",
                                        subtitle = "See exact front & back muscle activation after every workout and across your week."
                                    )
                                    OnboardingHighlightRow(
                                        icon = Icons.Filled.ShowChart,
                                        title = "Honest Performance Analytics",
                                        subtitle = "Start with a clean slate — every chart, PR, and trend comes from your real training."
                                    )
                                }
                            }
                            item {
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { step = 2 },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("onboarding_start_setup_button")
                                ) {
                                    Text("Set Up My Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onExploreDemo,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("onboarding_explore_demo_button")
                                ) {
                                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Explore Demo First (Isolated)")
                                }
                            }
                        }

                        // STEP 2: BASIC INFORMATION
                        2 -> {
                            item {
                                Text("Tell us about you", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Used to personalize your units, BMI baseline, and volume recommendations.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (stepError != null) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = FailureCrimson.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, FailureCrimson.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    ) {
                                        Text(
                                            text = stepError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = FailureCrimson,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                            item {
                                FitNodePanel(contentPadding = 16.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        OutlinedTextField(
                                            value = name,
                                            onValueChange = {
                                                name = it.take(50)
                                                stepError = null
                                            },
                                            label = { Text("Name *") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("onboarding_name_input")
                                        )
                                        OutlinedTextField(
                                            value = ageStr,
                                            onValueChange = {
                                                ageStr = it.filter { c -> c.isDigit() }.take(3)
                                                stepError = null
                                            },
                                            label = { Text("Age (years) *") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("onboarding_age_input")
                                        )

                                        Text("Sex (optional)", style = MaterialTheme.typography.labelLarge)
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SEX_OPTIONS.forEach { opt ->
                                                FilterChip(
                                                    selected = sex == opt,
                                                    onClick = { sex = opt },
                                                    label = { Text(opt) }
                                                )
                                            }
                                        }

                                        // Height with unit switcher
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Height *", style = MaterialTheme.typography.labelLarge)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                FilterChip(
                                                    selected = heightUnit == "cm",
                                                    onClick = {
                                                        if (heightUnit != "cm") {
                                                            val cm = resolvedHeightCm()
                                                            if (cm > 0.0) heightCmStr = cm.toInt().toString()
                                                            heightUnit = "cm"
                                                        }
                                                    },
                                                    label = { Text("cm") }
                                                )
                                                FilterChip(
                                                    selected = heightUnit == "ft_in",
                                                    onClick = {
                                                        if (heightUnit != "ft_in") {
                                                            val cm = resolvedHeightCm()
                                                            if (cm > 0.0) {
                                                                val (ft, inc) = MuscleImpactEngine.cmToFeetInches(cm)
                                                                heightFtStr = ft.toString()
                                                                heightInStr = inc.toString()
                                                            }
                                                            heightUnit = "ft_in"
                                                        }
                                                    },
                                                    label = { Text("ft / in") }
                                                )
                                            }
                                        }
                                        if (heightUnit == "cm") {
                                            OutlinedTextField(
                                                value = heightCmStr,
                                                onValueChange = {
                                                    heightCmStr = it.filter { c -> c.isDigit() || c == '.' }.take(5)
                                                    stepError = null
                                                },
                                                label = { Text("Height (cm)") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("onboarding_height_cm_input")
                                            )
                                        } else {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                OutlinedTextField(
                                                    value = heightFtStr,
                                                    onValueChange = {
                                                        heightFtStr = it.filter { c -> c.isDigit() }.take(1)
                                                        stepError = null
                                                    },
                                                    label = { Text("Feet") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedTextField(
                                                    value = heightInStr,
                                                    onValueChange = {
                                                        heightInStr = it.filter { c -> c.isDigit() || c == '.' }.take(4)
                                                        stepError = null
                                                    },
                                                    label = { Text("Inches") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        // Current weight with unit switcher
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Current Weight *", style = MaterialTheme.typography.labelLarge)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                FilterChip(
                                                    selected = weightUnit == "kg",
                                                    onClick = {
                                                        if (weightUnit != "kg") {
                                                            val kg = resolvedWeightKg()
                                                            if (kg > 0.0) weightStr = AnalyticsEngine.displayWeight(kg, "kg").toString()
                                                            weightUnit = "kg"
                                                        }
                                                    },
                                                    label = { Text("kg") }
                                                )
                                                FilterChip(
                                                    selected = weightUnit == "lbs",
                                                    onClick = {
                                                        if (weightUnit != "lbs") {
                                                            val kg = resolvedWeightKg()
                                                            if (kg > 0.0) weightStr = AnalyticsEngine.displayWeight(kg, "lbs").toString()
                                                            weightUnit = "lbs"
                                                        }
                                                    },
                                                    label = { Text("lbs") }
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = weightStr,
                                            onValueChange = {
                                                weightStr = it.filter { c -> c.isDigit() || c == '.' }.take(6)
                                                stepError = null
                                            },
                                            label = { Text("Weight ($weightUnit)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("onboarding_weight_input")
                                        )

                                        Text("Experience Level *", style = MaterialTheme.typography.labelLarge)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            EXPERIENCE_LEVELS.forEach { lvl ->
                                                FilterChip(
                                                    selected = experienceLevel == lvl,
                                                    onClick = { experienceLevel = lvl },
                                                    label = { Text(lvl) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 3: BMI CALCULATION & EXPLANATION
                        3 -> {
                            item {
                                Text("Your BMI Baseline", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Calculated from your height and weight as a general starting reference.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            item {
                                val badgeColor = when (bmiResult.category) {
                                    "Normal range" -> MaterialTheme.colorScheme.primary
                                    "Underweight" -> DropsetCyan
                                    "Overweight" -> WarmupAmber
                                    else -> FailureCrimson
                                }
                                FitNodePanel(
                                    borderColor = badgeColor.copy(alpha = 0.55f),
                                    contentPadding = 20.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("CALCULATED BMI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = if (bmiResult.value > 0.0) String.format("%.1f", bmiResult.value) else "—",
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 44.sp,
                                                color = badgeColor
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = badgeColor.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = bmiResult.category,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = badgeColor,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(14.dp))
                                    // Visual BMI scale bar (15..38)
                                    val fraction = (((bmiResult.value - 15.0) / 23.0).toFloat()).coerceIn(0.03f, 0.97f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            Box(Modifier.weight(3.5f).fillMaxSize().background(DropsetCyan.copy(alpha = 0.5f)))
                                            Box(Modifier.weight(6.5f).fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)))
                                            Box(Modifier.weight(5.0f).fillMaxSize().background(WarmupAmber.copy(alpha = 0.6f)))
                                            Box(Modifier.weight(8.0f).fillMaxSize().background(FailureCrimson.copy(alpha = 0.55f)))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction)
                                                .height(10.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.onBackground)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("<18.5", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("18.5–24.9", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text("25–29.9", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("30+", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        text = bmiResult.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            item {
                                FitNodePanel(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    contentPadding = 14.dp
                                ) {
                                    Text(
                                        text = "IMPORTANT CONTEXT (NON-DIAGNOSTIC)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "BMI is a general screening ratio based only on height and weight. It is not a medical diagnosis, does not directly measure body fat percentage, and does not distinguish between lean muscle mass and fat mass — especially for strength athletes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // STEP 4: FITNESS GOALS
                        4 -> {
                            item {
                                Text("What are your goals?", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Select one or more goals. FitNode uses these to calibrate weekly volume and muscle balance insights.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (stepError != null) {
                                item {
                                    Text(stepError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = FailureCrimson)
                                }
                            }
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ONBOARDING_GOALS.forEach { goal ->
                                        val selected = goal in selectedGoals
                                        FitNodePanel(
                                            borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
                                            contentPadding = 14.dp,
                                            onClick = {
                                                stepError = null
                                                selectedGoals = if (selected) selectedGoals - goal else selectedGoals + goal
                                            },
                                            modifier = Modifier.testTag("onboarding_goal_${goal.lowercase().replace(" ", "_")}")
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = goal,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (selected) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.surfaceVariant
                                                        )
                                                ) {
                                                    if (selected) {
                                                        Icon(
                                                            Icons.Filled.Check,
                                                            contentDescription = "Selected",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 5: TRAINING SETUP
                        5 -> {
                            item {
                                Text("Training Setup", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Customize your weekly target, session duration, equipment, and rest defaults.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            item {
                                FitNodePanel(contentPadding = 16.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Text("Workout days per week", style = MaterialTheme.typography.titleSmall)
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            (1..7).forEach { d ->
                                                FilterChip(
                                                    selected = trainingDays == d,
                                                    onClick = { trainingDays = d },
                                                    label = { Text("${d}d", fontFamily = MonoFontFamily) }
                                                )
                                            }
                                        }

                                        Text("Preferred workout duration", style = MaterialTheme.typography.titleSmall)
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(30, 45, 60, 75, 90).forEach { min ->
                                                FilterChip(
                                                    selected = preferredDuration == min,
                                                    onClick = { preferredDuration = min },
                                                    label = { Text("${min}m", fontFamily = MonoFontFamily) }
                                                )
                                            }
                                        }

                                        Text("Equipment access", style = MaterialTheme.typography.titleSmall)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            EQUIPMENT_OPTIONS.forEach { eq ->
                                                val active = eq in selectedEquipment
                                                FilterChip(
                                                    selected = active,
                                                    onClick = {
                                                        selectedEquipment = if (active && selectedEquipment.size > 1) {
                                                            selectedEquipment - eq
                                                        } else {
                                                            selectedEquipment + eq
                                                        }
                                                    },
                                                    label = { Text(eq) }
                                                )
                                            }
                                        }

                                        Text("Preferred training split (optional)", style = MaterialTheme.typography.titleSmall)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SPLIT_OPTIONS.forEach { sp ->
                                                FilterChip(
                                                    selected = preferredSplit == sp,
                                                    onClick = { preferredSplit = sp },
                                                    label = { Text(sp) }
                                                )
                                            }
                                        }

                                        Text("Default rest timer", style = MaterialTheme.typography.titleSmall)
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(30, 45, 60, 90, 120, 180).forEach { sec ->
                                                FilterChip(
                                                    selected = defaultRestSec == sec,
                                                    onClick = { defaultRestSec = sec },
                                                    label = { Text("${sec}s", fontFamily = MonoFontFamily) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 6: ORIENTATION SUMMARY
                        6 -> {
                            item {
                                MuscleTagPill("READY TO TRAIN", highlighted = true)
                                Spacer(Modifier.height(6.dp))
                                Text("Your FitNode Profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Review your setup below. You can edit any section now or anytime in Profile.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            item {
                                SummaryEditableCard(
                                    title = "BASIC PROFILE",
                                    onEdit = { step = 2 }
                                ) {
                                    val hCm = resolvedHeightCm()
                                    val heightDisplay = if (heightUnit == "ft_in") {
                                        val (ft, inc) = MuscleImpactEngine.cmToFeetInches(hCm)
                                        "${ft}' ${inc}\" (${hCm.toInt()} cm)"
                                    } else {
                                        "${hCm.toInt()} cm"
                                    }
                                    SummaryKeyValue("Athlete", name.trim())
                                    SummaryKeyValue("Age", "${ageStr} yrs" + if (sex != "Prefer not to say") " • $sex" else "")
                                    SummaryKeyValue("Height & Weight", "$heightDisplay • ${AnalyticsEngine.formatWeight(resolvedWeightKg(), weightUnit)}")
                                    SummaryKeyValue("Experience", experienceLevel)
                                }
                            }

                            item {
                                SummaryEditableCard(
                                    title = "BMI BASELINE",
                                    onEdit = { step = 3 }
                                ) {
                                    SummaryKeyValue(
                                        "BMI",
                                        "${String.format("%.1f", bmiResult.value)} (${bmiResult.category})"
                                    )
                                }
                            }

                            item {
                                SummaryEditableCard(
                                    title = "FITNESS GOALS",
                                    onEdit = { step = 4 }
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        selectedGoals.forEach { g ->
                                            MuscleTagPill(g, highlighted = true)
                                        }
                                    }
                                }
                            }

                            item {
                                SummaryEditableCard(
                                    title = "TRAINING SETUP",
                                    onEdit = { step = 5 }
                                ) {
                                    SummaryKeyValue("Weekly Frequency", "$trainingDays days / week")
                                    SummaryKeyValue("Session Duration", "$preferredDuration min")
                                    SummaryKeyValue("Default Rest", "${defaultRestSec}s • Units: $weightUnit / ${if (heightUnit == "ft_in") "ft/in" else "cm"}")
                                    SummaryKeyValue("Split Preference", preferredSplit)
                                    SummaryKeyValue("Equipment", selectedEquipment.joinToString(", "))
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun OnboardingHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    FitNodePanel(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        contentPadding = 14.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SummaryEditableCard(
    title: String,
    onEdit: () -> Unit,
    content: @Composable () -> Unit
) {
    FitNodePanel(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit $title", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            content()
        }
    }
}

@Composable
private fun SummaryKeyValue(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

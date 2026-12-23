package com.example.ui.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import coil.compose.AsyncImage
import com.example.domain.AnalyticsEngine
import com.example.domain.MuscleImpactEngine
import com.example.ui.components.FitNodePanel
import com.example.ui.components.MuscleTagPill
import com.example.ui.theme.FailureCrimson
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FitNodeDataBundle
import com.example.viewmodel.FitNodeViewModel

private val PROFILE_GOAL_OPTIONS = listOf(
    "Build muscle",
    "Increase strength",
    "Lose fat",
    "Improve endurance",
    "Improve general fitness",
    "Maintain current physique"
)

private val PROFILE_SPLIT_OPTIONS = listOf(
    "No preference",
    "Push / Pull / Legs",
    "Upper / Lower",
    "Full Body",
    "Arnold Split",
    "Bro Split"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    bundle: FitNodeDataBundle,
    userEmail: String?,
    viewModel: FitNodeViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val profile = bundle.profile
    val unit = profile.weightUnit
    val liveBmi = remember(profile.bodyWeightKg, profile.heightCm) {
        MuscleImpactEngine.calculateBmi(profile.bodyWeightKg, profile.heightCm)
    }
    val heightFormatted = remember(profile.heightCm, profile.heightUnit) {
        if (profile.heightCm <= 0.0) "—"
        else if (profile.heightUnit == "ft_in") {
            val (ft, inc) = MuscleImpactEngine.cmToFeetInches(profile.heightCm)
            "${ft}'${inc}\""
        } else "${profile.heightCm.toInt()} cm"
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showClearDemoDialog by remember { mutableStateOf(false) }
    var showResetAllDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var exportedJsonPreview by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            viewModel.updateProfileFields(mapOf("photoUrl" to uri.toString()))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Profile & Settings", style = MaterialTheme.typography.headlineLarge)
        }

        // Athlete Profile Card
        item {
            FitNodePanel(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            if (!profile.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile.photoUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = profile.username.take(2).uppercase().ifBlank { "FN" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    Icons.Filled.CameraAlt,
                                    contentDescription = "Change photo",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(14.dp))

                        Column {
                            Text(profile.username, style = MaterialTheme.typography.titleLarge)
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                profile.primaryGoalsDisplay().take(2).forEach { g ->
                                    MuscleTagPill(g, highlighted = true)
                                }
                                MuscleTagPill(profile.experienceLevel)
                                if (liveBmi.value > 0.0) {
                                    MuscleTagPill("BMI ${String.format("%.1f", liveBmi.value)} • ${liveBmi.category}")
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ProfileStat("HEIGHT", heightFormatted)
                    ProfileStat("WEIGHT", if (profile.bodyWeightKg > 0.0) AnalyticsEngine.formatWeight(profile.bodyWeightKg, unit) else "—")
                    ProfileStat("TARGET", "${profile.trainingDaysPerWeek}d / wk")
                    ProfileStat("SESSION", "${profile.preferredDurationMin}m")
                }
                if (profile.age != null || !profile.preferredSplit.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    val metaParts = buildList {
                        profile.age?.let { add("Age: $it") }
                        profile.sex?.takeIf { it.isNotBlank() }?.let { add(it) }
                        profile.preferredSplit?.takeIf { it.isNotBlank() }?.let { add("Split: $it") }
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(
                            text = metaParts.joinToString("  •  "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Training Preferences & Rest Timer Settings
        item {
            FitNodePanel(contentPadding = 16.dp) {
                Text("TRAINING & INTERFACE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))

                SettingToggleRow(
                    title = "Dark Performance Theme",
                    subtitle = "Obsidian charcoal with electric lime accents",
                    checked = profile.darkTheme,
                    onCheckedChange = { viewModel.updateProfileFields(mapOf("darkTheme" to it)) }
                )

                Spacer(Modifier.height(10.dp))
                Text("Weight Unit", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("kg" to "Kilograms (kg)", "lbs" to "Pounds (lbs)").forEach { (u, label) ->
                        FilterChip(
                            selected = profile.weightUnit == u,
                            onClick = { viewModel.updateProfileFields(mapOf("weightUnit" to u)) },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Height Unit", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("cm" to "Centimeters (cm)", "ft_in" to "Feet & Inches").forEach { (u, label) ->
                        FilterChip(
                            selected = profile.heightUnit == u,
                            onClick = { viewModel.updateProfileFields(mapOf("heightUnit" to u)) },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Default Rest Timer", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30L, 45L, 60L, 90L, 120L, 180L).forEach { sec ->
                        FilterChip(
                            selected = profile.defaultRestSeconds == sec,
                            onClick = { viewModel.updateProfileFields(mapOf("defaultRestSeconds" to sec)) },
                            label = { Text("${sec}s", fontFamily = MonoFontFamily) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Automatic Rest Timer",
                    subtitle = "Start countdown immediately when completing a set",
                    checked = profile.autoRestTimer,
                    onCheckedChange = { viewModel.updateProfileFields(mapOf("autoRestTimer" to it)) }
                )
                SettingToggleRow(
                    title = "Timer Sound Alert",
                    subtitle = "Audible tone when rest countdown reaches zero",
                    checked = profile.soundEnabled,
                    onCheckedChange = { viewModel.updateProfileFields(mapOf("soundEnabled" to it)) }
                )
                SettingToggleRow(
                    title = "Haptic Vibration",
                    subtitle = "Tactile feedback on set checkmarks & timer end",
                    checked = profile.vibrationEnabled,
                    onCheckedChange = { viewModel.updateProfileFields(mapOf("vibrationEnabled" to it)) }
                )
                SettingToggleRow(
                    title = "Workout Reminders",
                    subtitle = "Highlight scheduled training days on dashboard",
                    checked = profile.remindersEnabled,
                    onCheckedChange = { viewModel.updateProfileFields(mapOf("remindersEnabled" to it)) }
                )

                Spacer(Modifier.height(10.dp))
                Text("Week Start Day", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Monday", "Sunday").forEach { day ->
                        FilterChip(
                            selected = profile.weekStartDay == day,
                            onClick = { viewModel.updateProfileFields(mapOf("weekStartDay" to day)) },
                            label = { Text(day) }
                        )
                    }
                }
            }
        }

        // Data Management & Backup
        item {
            FitNodePanel(contentPadding = 16.dp) {
                Text("DATA & BACKUP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { exportedJsonPreview = viewModel.exportDataJson() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }

                    if (bundle.demoMode) {
                        Button(
                            onClick = { viewModel.exitDemoMode() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_exit_demo_button")
                        ) {
                            Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Exit Demo Mode", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { viewModel.enterDemoMode() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_explore_demo_button")
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Explore Demo Mode (Isolated)")
                        }
                    }

                    if (bundle.hasLegacyDemoData) {
                        OutlinedButton(
                            onClick = { showClearDemoDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("remove_demo_data_button")
                        ) {
                            Text("Remove Legacy Demo Starter Data")
                        }
                    }

                    OutlinedButton(
                        onClick = { showResetAllDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FailureCrimson),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset All Workout Data")
                    }
                }
            }
        }

        // Account Sign Out
        item {
            Button(
                onClick = onSignOut,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    // Edit Profile Dialog
    if (showEditProfileDialog) {
        var username by remember { mutableStateOf(profile.username) }
        var ageStr by remember { mutableStateOf(profile.age?.toString() ?: "") }
        var sex by remember { mutableStateOf(profile.sex ?: "Prefer not to say") }
        var selectedGoals by remember {
            mutableStateOf(profile.primaryGoalsDisplay().toSet())
        }
        var level by remember { mutableStateOf(profile.experienceLevel) }
        var split by remember { mutableStateOf(profile.preferredSplit?.ifBlank { "No preference" } ?: "No preference") }
        var heightStr by remember { mutableStateOf(if (profile.heightCm > 0.0) profile.heightCm.toInt().toString() else "") }
        var weightStr by remember {
            mutableStateOf(if (profile.bodyWeightKg > 0.0) AnalyticsEngine.displayWeight(profile.bodyWeightKg, unit).toString() else "")
        }
        var daysStr by remember { mutableStateOf(profile.trainingDaysPerWeek.toString()) }
        var durStr by remember { mutableStateOf(profile.preferredDurationMin.toString()) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Athlete Profile") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(410.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = ageStr,
                            onValueChange = { ageStr = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Age (years)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Sex (optional)", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Prefer not to say", "Female", "Male", "Non-binary").forEach { s ->
                                FilterChip(selected = sex == s, onClick = { sex = s }, label = { Text(s) })
                            }
                        }
                    }
                    item {
                        Text("Fitness Goals (multi-select)", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PROFILE_GOAL_OPTIONS.forEach { g ->
                                val active = g in selectedGoals
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedGoals = if (active && selectedGoals.size > 1) selectedGoals - g else selectedGoals + g
                                    },
                                    label = { Text(g) }
                                )
                            }
                        }
                    }
                    item {
                        Text("Experience Level", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Beginner", "Intermediate", "Advanced").forEach { l ->
                                FilterChip(selected = level == l, onClick = { level = l }, label = { Text(l) })
                            }
                        }
                    }
                    item {
                        Text("Preferred Split", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PROFILE_SPLIT_OPTIONS.forEach { sp ->
                                FilterChip(selected = split == sp, onClick = { split = sp }, label = { Text(sp) })
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = heightStr,
                            onValueChange = { heightStr = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = weightStr,
                            onValueChange = { weightStr = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Body Weight ($unit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = daysStr,
                            onValueChange = { daysStr = it.filter { c -> c.isDigit() }.take(1) },
                            label = { Text("Training Days / Week (1-7)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = durStr,
                            onValueChange = { durStr = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Preferred Session Minutes (15-240)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val weightKg = weightStr.toDoubleOrNull()?.let { AnalyticsEngine.toKg(it, unit) } ?: profile.bodyWeightKg
                    val goalsList = selectedGoals.toList().ifEmpty { listOf("Improve general fitness") }
                    val updateMap = mutableMapOf<String, Any?>(
                        "username" to username.ifBlank { "Athlete" }.take(60),
                        "fitnessGoal" to goalsList.first(),
                        "fitnessGoals" to goalsList,
                        "experienceLevel" to level,
                        "heightCm" to (heightStr.toDoubleOrNull() ?: profile.heightCm).coerceIn(0.0, 300.0),
                        "bodyWeightKg" to weightKg.coerceIn(0.0, 500.0),
                        "trainingDaysPerWeek" to (daysStr.toLongOrNull() ?: profile.trainingDaysPerWeek).coerceIn(1L, 7L),
                        "preferredDurationMin" to (durStr.toLongOrNull() ?: profile.preferredDurationMin).coerceIn(15L, 240L)
                    )
                    ageStr.toLongOrNull()?.takeIf { it in 13L..120L }?.let { updateMap["age"] = it }
                    if (sex != "Prefer not to say") updateMap["sex"] = sex
                    if (split != "No preference") updateMap["preferredSplit"] = split
                    viewModel.updateProfileFields(updateMap)
                    showEditProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Export JSON Preview Dialog
    exportedJsonPreview?.let { json ->
        AlertDialog(
            onDismissRequest = { exportedJsonPreview = null },
            title = { Text("Export FitNode Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Copy your JSON workout backup or share it with another app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = json.take(1200) + if (json.length > 1200) "\n..." else "",
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 8,
                        textStyle = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("FitNode Backup", json))
                    viewModel.showToast("JSON backup copied to clipboard")
                    exportedJsonPreview = null
                }) { Text("Copy All") }
            },
            dismissButton = {
                TextButton(onClick = { exportedJsonPreview = null }) { Text("Close") }
            }
        )
    }

    // Import JSON Dialog
    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import FitNode JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Paste FitNode JSON backup") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.importDataJson(jsonInput)
                        showImportDialog = false
                    },
                    enabled = jsonInput.isNotBlank()
                ) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearDemoDialog) {
        AlertDialog(
            onDismissRequest = { showClearDemoDialog = false },
            title = { Text("Remove Demo Data?") },
            text = { Text("Deletes only starter sample workouts, routines, PRs, and measurements. Your own logged workouts remain untouched.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearDemoData()
                    showClearDemoDialog = false
                }) { Text("Remove Demo") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDemoDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            title = { Text("Reset All Data?") },
            text = { Text("Permanently deletes all workouts, custom routines, exercises, PRs, and body measurements. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllData()
                        showResetAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FailureCrimson)
                ) { Text("Reset Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Exercise
import com.example.data.FitNodeRepository
import com.example.domain.AnalyticsEngine
import com.example.ui.active.ActiveWorkoutScreen
import com.example.ui.active.WorkoutCompletionScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.GravityFieldBackground
import com.example.ui.components.GymFeedbackHelper
import com.example.ui.exercises.ExercisesScreen
import com.example.ui.history.HistoryScreen
import com.example.ui.home.HomeScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.progress.ProgressScreen
import com.example.ui.theme.FitNodeTheme
import com.example.ui.theme.MonoFontFamily
import com.example.ui.workouts.WorkoutsScreen
import com.example.viewmodel.FitNodeDataBundle
import com.example.viewmodel.FitNodeViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class FitNodeSection(
    val mobileLabel: String,
    val railLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TRAIN("Train", "Workouts", Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter),
    EXERCISES("Exercises", "Exercises", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    PROGRESS("Progress", "Progress", Icons.Filled.ShowChart, Icons.Outlined.ShowChart),
    HISTORY("History", "History", Icons.Filled.History, Icons.Outlined.History),
    PROFILE("Profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitNodeRoot()
        }
    }
}

@Composable
private fun FitNodeRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        FitNodeTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    } else {
        key(user.uid) {
            FitNodeAuthenticatedApp(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Athlete",
                userEmail = user.email,
                photoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun FitNodeAuthenticatedApp(
    currentUserId: String,
    displayName: String,
    userEmail: String?,
    photoUrl: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FitNodeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FitNodeViewModel(
                    repository = FitNodeRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialPhotoUrl = photoUrl
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val activeElapsedSeconds by viewModel.activeElapsedSeconds.collectAsStateWithLifecycle()
    val activeWorkoutVisible by viewModel.activeWorkoutVisible.collectAsStateWithLifecycle()
    val completedSummary by viewModel.completedSummary.collectAsStateWithLifecycle()
    val prCelebration by viewModel.prCelebration.collectAsStateWithLifecycle()

    var requestedSection by remember { mutableStateOf<FitNodeSection?>(null) }

    val bundle = (uiState as? UiState.Success)?.data
    val darkTheme = bundle?.profile?.darkTheme ?: true

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Trigger sound + vibration when rest timer finishes
    LaunchedEffect(restTimer.completedEventId) {
        if (restTimer.completedEventId > 0L && bundle != null) {
            GymFeedbackHelper.vibrateRestFinished(context, bundle.profile.vibrationEnabled)
            GymFeedbackHelper.playTimerBeep(bundle.profile.soundEnabled)
            viewModel.showToast("Rest complete — time for your next set!")
        }
    }

    FitNodeTheme(darkTheme = darkTheme) {
        when (val state = uiState) {
            is UiState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    GravityFieldBackground(
                        modifier = Modifier.fillMaxSize(),
                        focalOffsetX = 0.50f,
                        focalOffsetY = 0.50f,
                        intensity = 0.9f
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Syncing FitNode...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Sync Interrupted", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = {
                            signOutUser(credentialManager, scope)
                        }) {
                            Text("Sign Out & Retry")
                        }
                    }
                }
            }

            is UiState.Success -> {
                val data = state.data
                val activeWorkout = data.activeWorkout
                val summary = completedSummary

                when {
                    data.needsOnboarding && !data.demoMode -> {
                        OnboardingScreen(
                            initialName = displayName,
                            initialProfile = data.profile,
                            onComplete = { profile ->
                                viewModel.completeOnboarding(profile)
                            },
                            onExploreDemo = {
                                viewModel.enterDemoMode()
                            }
                        )
                    }

                    activeWorkoutVisible && activeWorkout != null -> {
                        ActiveWorkoutScreen(
                            bundle = data,
                            workout = activeWorkout,
                            elapsedSeconds = activeElapsedSeconds,
                            restTimer = restTimer,
                            prCelebration = prCelebration,
                            viewModel = viewModel,
                            onMinimize = { viewModel.minimizeActiveWorkout() }
                        )
                    }

                    summary != null -> {
                        WorkoutCompletionScreen(
                            summary = summary,
                            unit = data.profile.weightUnit,
                            onDone = { viewModel.dismissCompletedSummary() },
                            onViewHistory = {
                                requestedSection = FitNodeSection.HISTORY
                                viewModel.dismissCompletedSummary()
                            }
                        )
                    }

                    else -> {
                        MainAdaptiveShell(
                            bundle = data,
                            userEmail = userEmail,
                            activeElapsedSeconds = activeElapsedSeconds,
                            snackbarHostState = snackbarHostState,
                            viewModel = viewModel,
                            requestedSection = requestedSection,
                            onConsumeRequestedSection = { requestedSection = null },
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAdaptiveShell(
    bundle: FitNodeDataBundle,
    userEmail: String?,
    activeElapsedSeconds: Long,
    snackbarHostState: SnackbarHostState,
    viewModel: FitNodeViewModel,
    requestedSection: FitNodeSection?,
    onConsumeRequestedSection: () -> Unit,
    onSignOut: () -> Unit
) {
    var currentSection by remember { mutableStateOf(FitNodeSection.HOME) }
    var pendingExerciseDetail by remember { mutableStateOf<Exercise?>(null) }

    LaunchedEffect(requestedSection) {
        if (requestedSection != null) {
            currentSection = requestedSection
            onConsumeRequestedSection()
        }
    }

    // Return to Home on system Back from secondary tabs
    BackHandler(enabled = currentSection != FitNodeSection.HOME) {
        currentSection = if (currentSection == FitNodeSection.EXERCISES) {
            FitNodeSection.TRAIN
        } else {
            FitNodeSection.HOME
        }
    }

    val mobileNavSections = remember {
        listOf(
            FitNodeSection.HOME,
            FitNodeSection.TRAIN,
            FitNodeSection.PROGRESS,
            FitNodeSection.HISTORY,
            FitNodeSection.PROFILE
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideLayout = maxWidth >= 700.dp

        if (isWideLayout) {
            // Desktop / Tablet NavigationRail with all 6 sections
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.padding(top = 12.dp))
                    FitNodeSection.entries.forEach { section ->
                        val selected = currentSection == section
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentSection = section },
                            icon = {
                                Icon(
                                    imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
                                    contentDescription = section.railLabel
                                )
                            },
                            label = { Text(section.railLabel) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("nav_rail_${section.name.lowercase()}")
                        )
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.statusBars
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 900.dp)
                        ) {
                            if (bundle.demoMode) {
                                DemoModeBanner(onExitDemo = { viewModel.exitDemoMode() })
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                SectionContent(
                                    section = currentSection,
                                    bundle = bundle,
                                    userEmail = userEmail,
                                    activeElapsedSeconds = activeElapsedSeconds,
                                    viewModel = viewModel,
                                    isWideLayout = true,
                                    pendingExerciseDetail = pendingExerciseDetail,
                                    onClearPendingExercise = { pendingExerciseDetail = null },
                                    onSelectSection = { currentSection = it },
                                    onOpenExerciseDetail = { ex ->
                                        pendingExerciseDetail = ex
                                        currentSection = FitNodeSection.EXERCISES
                                    },
                                    onSignOut = onSignOut
                                )
                            }
                            bundle.activeWorkout?.let { active ->
                                ActiveWorkoutMiniBar(
                                    name = active.name,
                                    elapsedSeconds = activeElapsedSeconds,
                                    totalSets = active.totalSets,
                                    onResume = { viewModel.openActiveWorkout() }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Mobile-First Bottom Navigation: Home | Train | Progress | History | Profile
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    Column {
                        bundle.activeWorkout?.let { active ->
                            ActiveWorkoutMiniBar(
                                name = active.name,
                                elapsedSeconds = activeElapsedSeconds,
                                totalSets = active.totalSets,
                                onResume = { viewModel.openActiveWorkout() }
                            )
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            mobileNavSections.forEach { section ->
                                val selected = currentSection == section ||
                                    (section == FitNodeSection.TRAIN && currentSection == FitNodeSection.EXERCISES)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentSection = section },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
                                            contentDescription = section.mobileLabel
                                        )
                                    },
                                    label = { Text(section.mobileLabel, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${section.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (bundle.demoMode) {
                        DemoModeBanner(onExitDemo = { viewModel.exitDemoMode() })
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SectionContent(
                            section = currentSection,
                            bundle = bundle,
                            userEmail = userEmail,
                            activeElapsedSeconds = activeElapsedSeconds,
                            viewModel = viewModel,
                            isWideLayout = false,
                            pendingExerciseDetail = pendingExerciseDetail,
                            onClearPendingExercise = { pendingExerciseDetail = null },
                            onSelectSection = { currentSection = it },
                            onOpenExerciseDetail = { ex ->
                                pendingExerciseDetail = ex
                                currentSection = FitNodeSection.EXERCISES
                            },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionContent(
    section: FitNodeSection,
    bundle: FitNodeDataBundle,
    userEmail: String?,
    activeElapsedSeconds: Long,
    viewModel: FitNodeViewModel,
    isWideLayout: Boolean,
    pendingExerciseDetail: Exercise?,
    onClearPendingExercise: () -> Unit,
    onSelectSection: (FitNodeSection) -> Unit,
    onOpenExerciseDetail: (Exercise) -> Unit,
    onSignOut: () -> Unit
) {
    when (section) {
        FitNodeSection.HOME -> HomeScreen(
            bundle = bundle,
            activeElapsedSeconds = activeElapsedSeconds,
            onResumeActiveWorkout = { viewModel.openActiveWorkout() },
            onStartEmptyWorkout = { viewModel.startEmptyWorkout() },
            onStartRoutine = { viewModel.startWorkoutFromRoutine(it) },
            onRepeatWorkout = { viewModel.repeatWorkout(it) },
            onOpenExerciseDetail = onOpenExerciseDetail,
            onNavigateToWorkouts = { onSelectSection(FitNodeSection.TRAIN) },
            onNavigateToExercises = { onSelectSection(FitNodeSection.EXERCISES) },
            onNavigateToProgress = { onSelectSection(FitNodeSection.PROGRESS) },
            onNavigateToHistory = { onSelectSection(FitNodeSection.HISTORY) },
            onClearDemoData = { viewModel.clearDemoData() },
            onEnterDemoMode = { viewModel.enterDemoMode() }
        )

        FitNodeSection.TRAIN -> WorkoutsScreen(
            bundle = bundle,
            viewModel = viewModel,
            onOpenExercisesTab = if (!isWideLayout) {
                { onSelectSection(FitNodeSection.EXERCISES) }
            } else null,
            onOpenExerciseDetail = onOpenExerciseDetail
        )

        FitNodeSection.EXERCISES -> ExercisesScreen(
            bundle = bundle,
            viewModel = viewModel,
            initialSelectedExercise = pendingExerciseDetail,
            onClearInitialExercise = onClearPendingExercise
        )

        FitNodeSection.PROGRESS -> ProgressScreen(
            bundle = bundle,
            viewModel = viewModel
        )

        FitNodeSection.HISTORY -> HistoryScreen(
            bundle = bundle,
            viewModel = viewModel
        )

        FitNodeSection.PROFILE -> ProfileScreen(
            bundle = bundle,
            userEmail = userEmail,
            viewModel = viewModel,
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun ActiveWorkoutMiniBar(
    name: String,
    elapsedSeconds: Long,
    totalSets: Long,
    onResume: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onResume)
            .testTag("active_workout_mini_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Resume workout",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${AnalyticsEngine.formatDuration(elapsedSeconds)} • $totalSets sets • Tap to return",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = "RESUME",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DemoModeBanner(onExitDemo: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("demo_mode_top_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DEMO MODE • ISOLATED SANDBOX",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Sample workouts & charts only — never saved to your account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(onClick = onExitDemo)
                    .testTag("banner_exit_demo_button")
            ) {
                Text(
                    text = "Exit Demo",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

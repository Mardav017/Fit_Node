<div align="center">

![FitNode — Personal Gym & Workout Tracking Companion](docs/assets/fitnode-hero.svg)

<br/>

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024–36)-0A0C0B?style=for-the-badge&logo=android&logoColor=C6FF00)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-0A0C0B?style=for-the-badge&logo=kotlin&logoColor=40C4FF)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Compose%20BOM-2024.09.00-0A0C0B?style=for-the-badge&logo=jetpackcompose&logoColor=C6FF00)](https://developer.android.com/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-0A0C0B?style=for-the-badge&logo=materialdesign&logoColor=FFD54F)](https://m3.material.io)
[![Firebase](https://img.shields.io/badge/Backend-Firebase%20Auth%20%2B%20Firestore-0A0C0B?style=for-the-badge&logo=firebase&logoColor=FFB74D)](https://firebase.google.com)

<p align="center">
  <a href="#-live-preview">Live Preview</a> •
  <a href="#-visual-ui-walkthrough">UI Walkthrough</a> •
  <a href="#-muscle-impact-engine">Muscle Map</a> •
  <a href="#-architecture">Architecture</a> •
  <a href="#-interactive-deep-dives">Deep Dives</a> •
  <a href="#-getting-started">Getting Started</a>
</p>

</div>

---

## ⚡ What is FitNode?

**FitNode** is a dark-first, native Android gym workout tracking companion engineered for **logging speed inside the gym**, **honest progressive overload analytics**, and **anatomical muscle impact visualization**. Built with **Kotlin**, **Jetpack Compose (Material 3)**, **Google Sign-In via Credential Manager**, and **Cloud Firestore** with zero-trust per-user security rules, FitNode replaces cluttered fitness dashboards with crisp typography, electric-lime performance telemetry, and adaptive ergonomics from phones to tablets and foldables.

### Core Highlights

| Capability | What It Does |
| :--- | :--- |
| 🏋️ **High-Speed Active Logger** | Live session timer, Warm-up / Normal / Drop / Failure set types, auto-prefilled previous performance, inline exercise notes, drag/reorder controls, and an auto-starting rest timer with sound + haptic alerts. |
| 🧬 **17-Muscle Anatomy Impact Map** | Interactive **Front / Back / Both** sculpted vector diagrams scoring every completed workout from **0–100** using biomechanical weights, completed sets, and set intensity. |
| 🏆 **Automatic PR Detection** | Detects **Max Weight**, **Max Reps**, **Max Set Volume**, **Estimated 1RM (Epley)**, and **Session Total Volume** records live as you check off sets. |
| 📈 **Honest Progress Analytics** | Weekly frequency, volume over time, sets over time, Push/Pull & Upper/Lower balance bars, body measurements with zero-permission Photo Picker comparison, and goal-aware undertrained detection. |
| 🧭 **Clean 6-Step Onboarding** | New accounts start with a clean slate (zero fake seeded history) and complete a guided setup covering profile info, non-diagnostic BMI baseline, multi-select goals, and training preferences. |
| 🧪 **Isolated Demo Mode** | Try FitNode's charts, history, and muscle maps anytime via an **in-memory sandbox** (`_demoBundle`) with a persistent exit banner — zero writes or leakage into your real Firestore account. |
| 🌌 **Motion-Safe Gravity Field** | Lightweight passive Canvas orbital animation (`GravityFieldBackground`) on Home, Onboarding, Completion, Empty, and Loading states — honors reduced-motion, power-save mode, and low-RAM throttling, and stays **off** active set controls. |
| 🔐 **Zero-Trust Cloud Sync** | Google Sign-In via Jetpack `CredentialManager` + per-user Firestore ACLs (`users/{uid}/*`) validated with local emulator tests (`firestore.test.js`), plus JSON backup export & import. |

---

## 🌐 Live Preview

| Environment | Link |
| :--- | :--- |
| **Development App** | [Open Development Preview](https://ais-dev-uftkiitwqbajbeiu3vm5wn-895713701670.asia-southeast1.run.app) |
| **Shared App** | [Open Shared Preview](https://ais-pre-uftkiitwqbajbeiu3vm5wn-895713701670.asia-southeast1.run.app) |

---

## 📱 Visual UI Walkthrough

The animated flow below illustrates the core workout loop — from checking today's scheduled plan, to logging sets with live PR detection and auto rest countdowns, to reviewing glowing muscle activation immediately after finishing, to tracking long-term training balance.

![FitNode Animated UI Screen Flow](docs/assets/ui-wireframe-showcase.svg)

### Adaptive Layout Architecture (Mobile vs. Tablet / Foldable)

FitNode measures available width via `BoxWithConstraints` and switches seamlessly between a handheld bottom navigation bar and a spacious side `NavigationRail` at `700dp`.

```text
  COMPACT (< 700dp) — Handheld Phone              EXPANDED (≥ 700dp) — Tablet / Foldable / Desktop
  ┌──────────────────────────────────┐            ┌────────────┬────────────────────────────────────────┐
  │ [Optional DEMO MODE Banner]      │            │            │ [Optional DEMO MODE Banner]            │
  │──────────────────────────────────│            │  Navigation│────────────────────────────────────────│
  │                                  │            │    Rail    │                                        │
  │      Active Screen Content       │            │  • Home    │        Centered Content Container      │
  │   (Home / Train / Exercises /    │            │  • Workouts│             (maxWidth: 900dp)          │
  │    Progress / History / Profile) │            │  • Exerc.  │                                        │
  │                                  │            │  • Progress│                                        │
  │──────────────────────────────────│            │  • History │                                        │
  │ [▶ Resume Active Workout MiniBar]│            │  • Profile │                                        │
  │──────────────────────────────────│            │            ├────────────────────────────────────────┤
  │ Home │ Train │ Progr │ Hist │Prof│            │            │ [▶ Resume Active Workout MiniBar]      │
  └──────────────────────────────────┘            └────────────┴────────────────────────────────────────┘
```

### App State & Navigation Flow

```mermaid
flowchart TD
    Launch(["App Launch"]) --> AuthCheck{"Firebase Auth\nCurrent User?"}
    AuthCheck -- "Signed Out" --> AuthScreen["AuthScreen\n(Google Sign-In via CredentialManager)"]
    AuthScreen -- "Success" --> Stream["FitNodeViewModel\nReactive Firestore Stream"]
    AuthCheck -- "Signed In" --> Stream

    Stream --> Loading["UiState.Loading\n(GravityFieldBackground + Spinner)"]
    Stream --> Error["UiState.Error\n(Retry / Sign Out)"]
    Stream --> Ready["UiState.Success"]

    Ready --> OnboardGate{"needsOnboarding\n&& !demoMode?"}
    OnboardGate -- "Yes (new user)" --> Onboarding["6-Step OnboardingScreen\n(Welcome → Info → BMI → Goals → Setup → Summary)"]
    Onboarding -- "Enter FitNode" --> Shell["MainAdaptiveShell"]
    Onboarding -- "Explore Demo First" --> Demo["Isolated In-Memory Demo Mode\n(_demoBundle)"]
    Demo --> Shell

    OnboardGate -- "No (existing user)" --> ActiveGate{"activeWorkoutVisible?"}
    ActiveGate -- "Yes" --> Active["ActiveWorkoutScreen\n(No Gravity Background • Max Focus)"]
    Active -- "Minimize" --> Shell
    Active -- "Finish Workout" --> Summary["WorkoutCompletionScreen\n(KPIs + Est. kcal + PRs + Muscle Map)"]
    Summary -- "View History" --> History["HistoryScreen"]
    Summary -- "Done" --> Shell

    Shell --> Home["Home Dashboard"]
    Shell --> Train["Workouts & Weekly Planner"]
    Shell --> Exercises["Exercise Library (108 + Custom)"]
    Shell --> Progress["Progress & Muscle Analytics"]
    Shell --> History
    Shell --> Profile["Profile, Units & Backup"]

    classDef accent fill:#232E00,stroke:#C6FF00,stroke-width:2px,color:#DFFF6B
    classDef surface fill:#121614,stroke:#2A342F,stroke-width:1px,color:#F3F6F4
    classDef warn fill:#332900,stroke:#FFB74D,stroke-width:1.5px,color:#FFD54F
    class Active,Summary,Shell accent
    class Demo warn
    class Home,Train,Exercises,Progress,History,Profile,AuthScreen,Onboarding surface
```

---

## 🧬 Muscle Impact Engine

Every completed workout automatically computes normalized **0–100 activation scores** across **17 anatomical muscle groups** using biomechanical exercise contribution weights, completed working sets (plus warm-up weighting), and intensity multipliers (`Normal 1.0×`, `Drop set 1.15×`, `Failure 1.20×`). Tapping any muscle region on the diagram highlights it and reveals contributing sets, primary vs. secondary engagement, and the exact exercises performed.

![FitNode Animated Front and Back Muscle Impact Visualization](docs/assets/muscle-impact-animation.svg)

### Real-Time Logging & Post-Workout Pipeline

```mermaid
sequenceDiagram
    actor Lifter
    participant UI as ActiveWorkoutScreen
    participant VM as FitNodeViewModel
    participant ME as MuscleImpactEngine
    participant AE as AnalyticsEngine
    participant DB as Cloud Firestore

    Lifter->>UI: Tap checkmark on working set
    UI->>VM: toggleSetCompletion(exIdx, setIdx)
    VM->>AE: detectSetPrs(weight, reps, history)
    AE-->>VM: New PRs (Max Weight / Reps / Vol / Epley 1RM)
    VM->>DB: Autosave WorkoutRecord + PersonalRecords
    VM-->>UI: Show PR Gold Celebration & Auto-Start Rest Timer
    Lifter->>UI: Tap "Finish Workout"
    UI->>VM: finishActiveWorkout()
    VM->>ME: calculateWorkoutImpact(workout)
    ME-->>VM: 17-Muscle 0–100 Normalized Scores
    VM->>ME: estimateWorkoutCalories(workout, bodyWeightKg)
    ME-->>VM: Rough MET-based kcal estimate
    VM->>DB: Persist final WorkoutRecord (muscleImpacts + est. kcal)
    VM-->>UI: Open WorkoutCompletionScreen with Front/Back Heatmap
```

---

## 🏛️ Architecture

FitNode follows clean **MVVM (Model–View–ViewModel)** with unidirectional reactive state (`StateFlow` + `collectAsStateWithLifecycle`), pure Kotlin domain engines with zero UI dependencies, and constructor-injected repository layers.

![FitNode MVVM Architecture and Firestore Zero-Trust Pipeline](docs/assets/architecture-flow.svg)

---

## 🔍 Interactive Deep Dives

Click any section below to expand technical details, formulas, schemas, and design tokens.

<details>
<summary><b>🧭 6-Step Onboarding Orientation & Non-Diagnostic BMI Scale</b></summary>
<br/>

Brand-new users are guided through a clean 6-step flow before entering the dashboard (existing pre-upgrade accounts with `onboardingCompleted == null` skip directly to their preserved dashboard without losing any data):

1. **Welcome** — Value overview (`"Welcome to FitNode"`), primary CTA **Set Up My Profile**, and optional **Explore Demo First (Isolated)**.
2. **Basic Information** — Name (required), Age `13–120` (required), optional Sex selection, Height (`cm` or `ft / in` with automatic conversion), Current Weight (`kg` or `lbs`), and Experience Level (`Beginner` / `Intermediate` / `Advanced`).
3. **BMI Baseline** — Exact metric formula $\text{BMI} = \frac{\text{weight}_{\text{kg}}}{\text{height}_{\text{m}}^2}$ with visual WHO adult screening scale (`<18.5 Underweight`, `18.5–24.9 Normal range`, `25–29.9 Overweight`, `30+ Obesity range`) and an **explicit non-diagnostic context notice** explaining that BMI does not measure body fat percentage or distinguish muscle mass.
4. **Fitness Goals (Multi-select)** — Choose one or more: *Build muscle*, *Increase strength*, *Lose fat*, *Improve endurance*, *Improve general fitness*, *Maintain current physique*.
5. **Training Setup** — Days/week (`1–7`), preferred session duration (`30–90m`), multi-select equipment access, optional split preference, preferred units, and default rest timer (`30–180s`).
6. **Editable Orientation Summary** — Review every section with inline **Edit** jump buttons, then tap **Enter FitNode**.

</details>

<details>
<summary><b>🧬 17 Tracked Muscles, Scoring Formula & Smart Undertrained Guard</b></summary>
<br/>

| Region Group | Tracked Muscles | Anatomy View(s) |
| :--- | :--- | :--- |
| **Push** | Chest, Front Deltoids, Side Deltoids, Triceps | Front (`Chest`, `Front Delts`), Both (`Side Delts`), Back (`Triceps`) |
| **Pull** | Rear Deltoids, Biceps, Forearms, Upper Back, Traps, Lats, Lower Back | Front (`Biceps`), Both (`Traps`, `Forearms`), Back (`Rear Delts`, `Upper Back`, `Lats`, `Lower Back`) |
| **Core** | Abs, Obliques | Front (`Abs`, `Obliques`) |
| **Lower** | Glutes, Quadriceps, Hamstrings, Calves | Front (`Quads`), Both (`Calves`), Back (`Glutes`, `Hamstrings`) |

- **Blended 0–100 Normalization**: Combines session saturation baseline (`65%` weight against `max(peak, 3.6)` effective units) with relative peak (`35%` weight) so a single light set never falsely displays `100%`.
- **Calorie Estimate Transparency**: Uses a transparent resistance-training MET formula (`3.5` to `6.2` MET scaled by working sets per minute and body weight) and **always** displays `"rough estimate"` alongside `~kcal`.
- **Weekly Undertrained Guard**: Never flags muscles as undertrained from a single workout. Requires at least **2 recent sessions in 14 days** and evaluates core balance muscles against the user's selected goal & weekly schedule; otherwise explicitly displays **"No recent training data"**.
- **Historical Compatibility**: Older completed workouts without saved `muscleImpacts` automatically compute their anatomical breakdown on the fly via `MuscleImpactEngine.resolveWorkoutImpacts()`.

</details>

<details>
<summary><b>📚 Built-In Exercise Catalog (108 Exercises) & 10 Routine Templates</b></summary>
<br/>

Every exercise ships with primary/secondary muscle tags, equipment type, movement classification (`Compound` / `Isolation`), difficulty tier, starting position, step-by-step execution cues, common mistakes, and coaching tips — plus full support for user-created **Custom Exercises** and favorites.

| Muscle Group | Count | | Routine Template | Focus |
| :--- | :---: | :---: | :--- | :--- |
| **Chest** | 10 | | **Push Day** | Chest, Shoulders, Triceps |
| **Back** | 11 | | **Pull Day** | Back, Rear Delts, Biceps |
| **Shoulders** | 10 | | **Leg Day** | Quads, Hamstrings, Glutes, Calves |
| **Biceps** | 9 | | **Upper Body** | Full Upper Push/Pull |
| **Triceps** | 9 | | **Lower Body** | Full Lower Compound/Iso |
| **Forearms** | 6 | | **Chest & Triceps** | Focused Push Split |
| **Quadriceps** | 11 | | **Back & Biceps** | Focused Pull Split |
| **Hamstrings** | 9 | | **Full Body** | 3×/wk Compound Foundation |
| **Glutes** | 8 | | **Arnold Split — Chest & Back** | Antagonist Supersets |
| **Calves** | 6 | | **Bro Split — Shoulders & Arms** | High-Volume Isolation |
| **Abs** | 10 | | **Custom Routines** | Unlimited + Duplicate & Swap Days |
| **Full body** | 9 | | **Total Built-In** | **108 Exercises • 10 Templates** |

</details>

<details>
<summary><b>🔐 Cloud Firestore Zero-Trust Schema & Security Rules</b></summary>
<br/>

All persisted records live strictly under `/users/{userId}/` with server-enforced ownership, field allowlists (`affectedKeys().hasOnly(...)`), type/range checks, immutable `createdAt`, and server timestamps (`FieldValue.serverTimestamp()`).

| Collection Path | Entity | Purpose |
| :--- | :--- | :--- |
| `/users/{userId}` | `UserProfile` | Onboarding info, age/sex, multi-goals, BMI, units, theme, rest defaults, favorites, `MON..SUN` weekly schedule. |
| `/users/{userId}/workouts/{workoutId}` | `WorkoutRecord` | Active, paused, or completed sessions with nested exercises, sets, `estimatedCalories`, and `muscleImpacts`. |
| `/users/{userId}/routines/{routineId}` | `Routine` | Custom & template routines with ordered exercises and set/rep targets. |
| `/users/{userId}/custom_exercises/{exerciseId}` | `CustomExercise` | User-authored exercises extending the 108 built-in catalog entries. |
| `/users/{userId}/measurements/{measurementId}` | `BodyMeasurement` | Private body weight, body fat %, circumference logs, and optional local Photo Picker URI. |
| `/users/{userId}/personal_records/{recordId}` | `PersonalRecord` | Historical PRs (`MAX_WEIGHT`, `MAX_REPS`, `MAX_SET_VOLUME`, `EST_1RM`, `TOTAL_VOLUME`). |

</details>

<details>
<summary><b>🎨 Design System & Color Palette Tokens</b></summary>
<br/>

| Token | Dark Mode (Default) | Light Mode | Role |
| :--- | :--- | :--- | :--- |
| **Background** | `#0A0C0B` Obsidian Black | `#F5F7F6` Crisp Mist | Primary app canvas |
| **Surface** | `#121614` Charcoal | `#FFFFFF` Pure White | Cards, sheets, nav chrome |
| **Elevated Surface** | `#1A201D` Elevated Charcoal | `#E9EEEC` Soft Slate | KPI tiles, input tracks |
| **Primary Accent** | `#C6FF00` Electric Lime | `#4D7C00` Sport Lime | Primary CTAs, peak muscle glow, active tabs |
| **PR Gold** | `#FFD54F` | `#FFD54F` | Personal records & trophy accents |
| **Completed Emerald** | `#00E676` | `#00E676` | Completed sets & high muscle activation |
| **Dropset Cyan** | `#40C4FF` | `#40C4FF` | Drop sets, secondary charts, balance splits |
| **Warm-up Amber** | `#FFB74D` | `#FFB74D` | Warm-up sets, streaks, calories estimate |
| **Failure Crimson** | `#FF5252` | `#FF5252` | Failure sets, validation errors, destructive actions |

</details>

<details>
<summary><b>🌌 GravityFieldBackground Motion Tiers & Accessibility</b></summary>
<br/>

FitNode's ambient orbital particle layer automatically checks Android system flags inside `rememberGravityMotionTier()` and **never** intercepts touch events, scrolling, or accessibility focus:

| Device Condition | Motion Tier | Behavior |
| :--- | :--- | :--- |
| Standard device | `FULL` | 28 smooth orbital particles with subtle focal glow |
| Low-RAM device (`isLowRamDevice`) | `REDUCED` | 14 lightweight particles |
| Reduced motion (`ANIMATOR_DURATION_SCALE == 0f`) or Power Save Mode | `STATIC` | 12 static, non-animating particles (zero frame loop) |
| Inside `ActiveWorkoutScreen` | **Disabled** | Maximum contrast & zero distraction during gym set logging |

All interactive controls reserve minimum `48dp` touch targets, include semantic `contentDescription` labels, and assign `snake_case` Compose `testTag` identifiers for reliable automated testing.

</details>

<details>
<summary><b>🧪 Isolated Demo Mode Architecture</b></summary>
<br/>

Users can tap **Explore Demo First** during onboarding, **Explore Demo** from the empty Home dashboard, or **Explore Demo Mode (Isolated)** in Profile at any time.

- Populates an in-memory `_demoBundle: MutableStateFlow<FitNodeDataBundle?>` inside `FitNodeViewModel`.
- Bypasses **all** Firestore repository reads/writes while active (`isDemoMode() == true`).
- Displays a persistent **`DEMO MODE • ISOLATED SANDBOX`** banner across the top of the shell with a one-tap **Exit Demo** button.
- Exiting clears `_demoBundle` back to `null` and restores the user's real Firestore account cleanly.

</details>

---

## 🛠️ Tech Stack

| Layer | Technology / Library | Version |
| :--- | :--- | :--- |
| **Language** | Kotlin | `2.4.21` |
| **UI Toolkit** | Jetpack Compose + Material 3 | BOM `2024.09.00` |
| **Build System** | Android Gradle Plugin (Kotlin DSL) | `9.1.1` (`minSdk 24`, `targetSdk 36`, `compileSdk 36`) |
| **State & Concurrency** | Kotlin Coroutines + Flow + `ViewModel` + `collectAsStateWithLifecycle` | `1.10.2` / Lifecycle `2.8.7` |
| **Authentication** | Firebase Auth + Jetpack `CredentialManager` + `googleid` | Firebase BOM `35.1.0` / Creds `1.5.0` |
| **Cloud Database** | Cloud Firestore (named DB + zero-trust `firestore.rules`) | Firebase BOM `35.1.0` |
| **Image Loading** | Coil Compose (with zero-permission Android Photo Picker) | `2.7.0` |
| **Permissions** | Install-time only: `INTERNET`, `VIBRATE` | Zero runtime permission prompts |
| **Testing** | JUnit 4, Robolectric, Coroutines Test, Node Firestore Emulator Suite | Robolectric `4.16.1` |

---

## 📂 Project Structure

```text
FitNode/
├── docs/assets/                        # Animated SVG diagrams for README
│   ├── fitnode-hero.svg
│   ├── ui-wireframe-showcase.svg
│   ├── muscle-impact-animation.svg
│   └── architecture-flow.svg
├── app/src/main/java/com/example/
│   ├── MainActivity.kt                 # Edge-to-edge host, Auth gate & Adaptive Shell
│   ├── data/
│   │   ├── ExerciseCatalog.kt          # 108 built-in exercises across 12 groups
│   │   ├── FitNodeModels.kt            # Profile, Workout, Routine, PR, Measurement models
│   │   ├── FitNodeRepository.kt        # Firestore CRUD, snapshot streams, JSON export/import
│   │   ├── FirestoreErrorHandler.kt    # Safe Firestore exception mapping
│   │   └── StarterDataFactory.kt       # 10 split templates + isolated Demo Mode data
│   ├── domain/
│   │   ├── AnalyticsEngine.kt          # Epley 1RM, PR detection, charts & insights
│   │   └── MuscleImpactEngine.kt       # 17-muscle weights, 0–100 scoring, BMI, kcal est.
│   ├── viewmodel/
│   │   └── FitNodeViewModel.kt         # StateFlow hub, tickers, onboarding & demo sandbox
│   └── ui/
│       ├── active/                     # ActiveWorkoutScreen & WorkoutCompletionScreen
│       ├── auth/                       # Google Sign-In screen (CredentialManager)
│       ├── components/                 # Charts, KPI tiles, MuscleBodyMap, GravityFieldBackground
│       ├── exercises/                  # Searchable library, detail guides, custom creator
│       ├── history/                    # Interactive monthly calendar & workout recap sheet
│       ├── home/                       # Personalized dashboard & clean first-time state
│       ├── onboarding/                 # 6-step onboarding orientation flow
│       ├── profile/                    # Profile editor, BMI badge, units, Demo & JSON backup
│       ├── progress/                   # Overview, Lifts, PRs, Body & Weekly Muscle Analytics
│       ├── theme/                      # Material 3 Color, Theme & Typography tokens
│       └── workouts/                   # Routines manager, templates & MON–SUN planner
├── firebase-blueprint.json             # Canonical Firestore entity schema
├── firestore.rules                     # Zero-trust per-user security & validation rules
├── firestore.test.js                   # Local Firestore emulator security test suite
├── metadata.json                       # AI Studio platform identity metadata
└── settings.gradle.kts                 # Root project configuration
```

---

## 🚀 Getting Started

### 1. Prerequisites
- **Android Studio** (supporting AGP `9.1.1` & JDK `11+`)
- A **Firebase project** with **Authentication (Google Sign-In)** and **Cloud Firestore** enabled (configured via AI Studio Firebase provisioning or your project's `google-services.json` and database ID string resource `firestore_database_id`).
- *(Optional)* Any third-party API secrets belong in the **AI Studio Secrets panel** (referenced via `.env.example` / `BuildConfig`). Do not commit keys or use `local.properties` for API keys.

### 2. Build & Test Commands

```bash
# Assemble debug APK
./gradlew :app:assembleDebug

# Run local JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Run Firestore zero-trust security rule tests against the local emulator
firebase emulators:start --only firestore --project demo-no-project
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

<div align="center">

<sub>Built for serious lifters who value speed, clarity, and honest data.</sub><br/>
<strong>FitNode</strong> · <code>com.aistudio.fitnode.kxrvmp</code>

</div>

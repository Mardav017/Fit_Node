const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_fitnode_123";
const BOB_UID = "bob_fitnode_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any FitNode collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Unauthorized",
      weightUnit: "kg",
      darkTheme: true,
      defaultRestSeconds: 90,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("UserProfile: owner can create and partially update; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alex Rivera",
      age: 28,
      sex: "Male",
      fitnessGoal: "Build muscle",
      fitnessGoals: ["Build muscle", "Increase strength"],
      experienceLevel: "Intermediate",
      weightUnit: "kg",
      heightUnit: "cm",
      heightCm: 178,
      bodyWeightKg: 78.5,
      bmiValue: 24.8,
      bmiCategory: "Normal range",
      trainingDaysPerWeek: 4,
      preferredDurationMin: 60,
      equipmentAccess: ["Full Commercial Gym", "Barbell & Rack"],
      preferredSplit: "Push / Pull / Legs",
      onboardingCompleted: true,
      darkTheme: true,
      defaultRestSeconds: 90,
      autoRestTimer: true,
      soundEnabled: true,
      vibrationEnabled: true,
      remindersEnabled: false,
      weekStartDay: "Monday",
      trackedMetrics: ["bodyWeightKg", "bodyFatPercent", "waistCm"],
      favoriteExerciseIds: ["barbell_bench_press"],
      weeklySchedule: { MON: "routine_push", TUE: "routine_pull", WED: "REST" },
      demoSeeded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update succeeds while preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weightUnit: "lbs",
      heightUnit: "ft_in",
      defaultRestSeconds: 120,
      bmiValue: 24.4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "Future User",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field rejected (Shadow Update test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      username: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Workouts: owner can create, list, edit, delete; extra id field and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  const workoutRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("workouts")
    .doc("w_push_1");

  await assertSucceeds(
    workoutRef.set({
      userId: ALICE_UID,
      name: "Push Day",
      routineId: "routine_push",
      startedAtMillis: Date.now() - 3600000,
      completedAtMillis: Date.now() - 1000,
      durationSeconds: 3500,
      status: "COMPLETED",
      totalSets: 12,
      totalVolumeKg: 6450.0,
      prCount: 2,
      estimatedCalories: 340,
      notes: "Strong bench press session",
      demoData: false,
      exercises: [
        {
          exerciseId: "barbell_bench_press",
          name: "Barbell Bench Press",
          primaryMuscle: "Chest",
          equipment: "Barbell",
          order: 0,
          restSeconds: 90,
          notes: "Paused reps",
          sets: [
            {
              setId: "s1",
              type: "NORMAL",
              weightKg: 80.0,
              reps: 8,
              completed: true,
              completedAtMillis: Date.now() - 2000,
              prAchieved: true,
            },
          ],
        },
      ],
      muscleImpacts: [
        {
          muscleId: "CHEST",
          muscleName: "Chest",
          score: 92,
          setsCount: 6,
          primarySets: 6,
          secondarySets: 0,
          exercises: ["Barbell Bench Press"],
          weightedVolumeKg: 3870.0,
        },
      ],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Subcollection list query succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );

  // Edit workout record succeeds
  await assertSucceeds(
    workoutRef.update({
      notes: "Updated notes after recap",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject unexpected @DocumentId 'id' inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workouts")
      .doc("w_bad_id")
      .set({
        id: "w_bad_id",
        userId: ALICE_UID,
        name: "Invalid",
        startedAtMillis: Date.now() - 1000,
        durationSeconds: 100,
        status: "ACTIVE",
        totalSets: 0,
        totalVolumeKg: 0,
        exercises: [],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workouts")
      .doc("w_push_1")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workouts").get()
  );

  // Owner delete succeeds
  await assertSucceeds(workoutRef.delete());
});

test("Routines, Custom Exercises, Measurements & PRs enforce owner isolation and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Routine
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routines")
      .doc("r_push")
      .set({
        userId: ALICE_UID,
        name: "Push Day",
        splitCategory: "Push",
        targetDays: ["MON", "THU"],
        targetSets: 16,
        estimatedMinutes: 55,
        notes: "Focus on progressive overload",
        demoData: true,
        exercises: [
          {
            exerciseId: "barbell_bench_press",
            name: "Barbell Bench Press",
            primaryMuscle: "Chest",
            equipment: "Barbell",
            order: 0,
            targetSets: 4,
            targetReps: 8,
            targetWeightKg: 80.0,
            restSeconds: 120,
            notes: "",
          },
        ],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Custom Exercise
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("custom_exercises")
      .doc("ex_custom_1")
      .set({
        userId: ALICE_UID,
        name: "Weighted Ring Dip",
        primaryMuscle: "Chest",
        secondaryMuscles: ["Triceps", "Shoulders"],
        equipment: "Bodyweight",
        movementType: "Compound",
        difficulty: "Advanced",
        startingPosition: "Support hold on gymnastics rings",
        executionSteps: ["Lower with control", "Press back to lockout"],
        commonMistakes: ["Flaring elbows excessively"],
        tips: ["Turn rings out at top"],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Body Measurement
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("measurements")
      .doc("m_1")
      .set({
        userId: ALICE_UID,
        dateMillis: Date.now() - 10000,
        bodyWeightKg: 78.2,
        bodyFatPercent: 14.5,
        waistCm: 81.0,
        notes: "Morning fasted weigh-in",
        demoData: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Personal Record
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_records")
      .doc("pr_1")
      .set({
        userId: ALICE_UID,
        exerciseId: "barbell_bench_press",
        exerciseName: "Barbell Bench Press",
        recordType: "EST_1RM",
        newValue: 105.0,
        previousValue: 100.0,
        weightKg: 85.0,
        reps: 7,
        achievedAtMillis: Date.now() - 5000,
        workoutId: "w_push_1",
        demoData: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Cross-user list checks all fail
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("routines").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("custom_exercises").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("measurements").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("personal_records").get()
  );
});

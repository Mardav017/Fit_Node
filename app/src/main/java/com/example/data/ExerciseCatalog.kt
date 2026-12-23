package com.example.data

object ExerciseCatalog {

    val muscleGroups = listOf(
        "Chest", "Back", "Shoulders", "Biceps", "Triceps", "Forearms",
        "Quadriceps", "Hamstrings", "Glutes", "Calves", "Abs", "Full body"
    )

    val equipmentTypes = listOf(
        "Barbell", "Dumbbell", "Machine", "Cable", "Bodyweight",
        "Smith machine", "Kettlebell", "Resistance bands"
    )

    val movementTypes = listOf("Compound", "Isolation")

    private fun ex(
        id: String,
        name: String,
        primary: String,
        secondary: List<String>,
        equipment: String,
        movement: String,
        difficulty: String,
        start: String,
        steps: List<String>,
        mistakes: List<String>,
        tips: List<String>
    ) = Exercise(
        id = id,
        name = name,
        primaryMuscle = primary,
        secondaryMuscles = secondary,
        equipment = equipment,
        movementType = movement,
        difficulty = difficulty,
        startingPosition = start,
        executionSteps = steps,
        commonMistakes = mistakes,
        tips = tips,
        custom = false
    )

    private fun quickEx(
        id: String,
        name: String,
        primary: String,
        secondary: List<String>,
        equipment: String,
        movement: String,
        difficulty: String,
        cue: String
    ) = Exercise(
        id = id,
        name = name,
        primaryMuscle = primary,
        secondaryMuscles = secondary,
        equipment = equipment,
        movementType = movement,
        difficulty = difficulty,
        startingPosition = "Set up securely with $equipment, brace your core, and align joints to target $primary.",
        executionSteps = listOf(
            "Initiate the movement smoothly while keeping constant tension on $primary.",
            cue,
            "Pause briefly at peak contraction without losing posture.",
            "Lower back under a controlled 2-3 second eccentric to full stretch."
        ),
        commonMistakes = listOf(
            "Using momentum or swinging the torso to move heavier weight.",
            "Cutting range of motion short at the stretched position."
        ),
        tips = listOf(
            "Control the negative phase and exhale smoothly through the sticking point.",
            "Track load and reps each session to drive steady progressive overload."
        ),
        custom = false
    )

    val builtInExercises: List<Exercise> = listOf(
        // === CHEST (10) ===
        ex(
            "barbell_bench_press", "Barbell Bench Press", "Chest", listOf("Triceps", "Shoulders"),
            "Barbell", "Compound", "Intermediate",
            "Lie flat with eyes under the bar, feet planted firmly, shoulder blades retracted and depressed.",
            listOf(
                "Unrack the bar with locked elbows directly over your upper chest.",
                "Inhale, brace, and lower the bar in a slight arc to your lower sternum.",
                "Keep elbows tucked at roughly 45 degrees as the bar touches lightly.",
                "Drive feet into the floor and press back up toward the shoulder line."
            ),
            listOf("Bouncing the bar off the chest", "Flaring elbows to 90 degrees", "Lifting hips off the bench"),
            listOf("Squeeze the bar hard to stabilize wrists", "Keep glutes and upper back glued to the pad")
        ),
        ex(
            "incline_dumbbell_press", "Incline Dumbbell Press", "Chest", listOf("Shoulders", "Triceps"),
            "Dumbbell", "Compound", "Beginner",
            "Set bench to 30 degrees, kick dumbbells to shoulder height with palms angled slightly inward.",
            listOf(
                "Retract shoulder blades and plant feet flat.",
                "Press dumbbells upward in a slight inward arc without clanking them.",
                "Lower slowly until elbows dip just below chest level for a deep stretch."
            ),
            listOf("Setting bench too steep (>45 deg) shifting work to front delts", "Flaring elbows too wide"),
            listOf("Think about driving your biceps together at the top", "Pause 1 second at the bottom")
        ),
        quickEx("incline_barbell_press", "Incline Barbell Bench Press", "Chest", listOf("Shoulders", "Triceps"), "Barbell", "Compound", "Intermediate", "Lower the bar to your upper chest just below the clavicles and press vertically."),
        quickEx("flat_dumbbell_press", "Flat Dumbbell Bench Press", "Chest", listOf("Triceps", "Shoulders"), "Dumbbell", "Compound", "Beginner", "Press dumbbells smoothly over mid-chest while maintaining stacked wrists over elbows."),
        quickEx("cable_chest_fly", "High-to-Low Cable Fly", "Chest", listOf("Shoulders"), "Cable", "Isolation", "Beginner", "Sweep handles down and across your midline with a slight soft bend in the elbows."),
        quickEx("pec_deck_fly", "Pec Deck Machine Fly", "Chest", listOf("Shoulders"), "Machine", "Isolation", "Beginner", "Bring the arms together by driving your elbows inward while keeping chest proud."),
        quickEx("chest_dips", "Weighted Chest Dip", "Chest", listOf("Triceps", "Shoulders"), "Bodyweight", "Compound", "Advanced", "Lean torso forward ~25 degrees and descend until shoulders drop slightly below elbows."),
        quickEx("push_ups", "Push-Up", "Chest", listOf("Triceps", "Shoulders", "Abs"), "Bodyweight", "Compound", "Beginner", "Maintain a rigid plank line and lower chest to an inch above the floor before pressing."),
        quickEx("smith_incline_press", "Smith Machine Incline Press", "Chest", listOf("Shoulders", "Triceps"), "Smith machine", "Compound", "Beginner", "Control the fixed bar path to your upper chest and drive smoothly to lockout."),
        quickEx("machine_chest_press", "Seated Machine Chest Press", "Chest", listOf("Triceps", "Shoulders"), "Machine", "Compound", "Beginner", "Keep shoulder blades pinned into the back pad and press handles evenly forward."),

        // === BACK (11) ===
        ex(
            "conventional_deadlift", "Conventional Deadlift", "Back", listOf("Hamstrings", "Glutes", "Forearms"),
            "Barbell", "Compound", "Advanced",
            "Stand with mid-foot under the bar, hip-width stance, grip just outside knees, chest tall and lats locked.",
            listOf(
                "Pull the slack out of the barbell until you feel tension through hamstrings and lats.",
                "Push the floor away with your legs while keeping the bar dragging along your shins.",
                "Once the bar passes your knees, drive hips forward forcefully to stand tall.",
                "Hinge hips back first to lower the bar smoothly back to the floor."
            ),
            listOf("Rounding the lower back off the floor", "Letting the bar drift away from shins", "Hyperextending at lockout"),
            listOf("Think 'protect your armpits' to engage lats", "Brace your belly 360 degrees before each rep")
        ),
        ex(
            "pull_ups", "Pull-Up", "Back", listOf("Biceps", "Forearms"),
            "Bodyweight", "Compound", "Intermediate",
            "Grip the bar slightly wider than shoulder width with palms facing away from a dead hang.",
            listOf(
                "Depress shoulder blades first, then drive elbows down toward your ribs.",
                "Pull until your chin clears the bar with chest lifted.",
                "Lower all the way down to a controlled full extension."
            ),
            listOf("Kipping or swinging legs", "Half-repping without reaching full hang"),
            listOf("Imagine bending the bar over your chest", "Add a dip belt once you hit 12+ clean reps")
        ),
        quickEx("barbell_bent_over_row", "Barbell Bent-Over Row", "Back", listOf("Biceps", "Forearms"), "Barbell", "Compound", "Intermediate", "Hinge at 45 degrees and pull the barbell into your lower ribcage/navel."),
        quickEx("lat_pulldown", "Wide-Grip Lat Pulldown", "Back", listOf("Biceps"), "Cable", "Compound", "Beginner", "Pull the bar smoothly to your upper chest while leaning slightly back and driving elbows down."),
        quickEx("seated_cable_row", "Seated Cable Row", "Back", listOf("Biceps", "Forearms"), "Cable", "Compound", "Beginner", "Keep torso tall and row the handle into your stomach, squeezing shoulder blades together."),
        quickEx("single_arm_db_row", "Single-Arm Dumbbell Row", "Back", listOf("Biceps", "Forearms"), "Dumbbell", "Compound", "Beginner", "Row the dumbbell back toward your hip pocket rather than straight up to your shoulder."),
        quickEx("t_bar_row", "Chest-Supported T-Bar Row", "Back", listOf("Biceps", "Shoulders"), "Machine", "Compound", "Intermediate", "Keep chest flush against the pad and drive elbows back for peak mid-back contraction."),
        quickEx("straight_arm_pulldown", "Straight-Arm Cable Pulldown", "Back", listOf("Triceps"), "Cable", "Isolation", "Beginner", "With soft locked elbows, sweep the bar down in an arc to your thighs using pure lat power."),
        quickEx("chin_ups", "Chin-Up", "Back", listOf("Biceps", "Forearms"), "Bodyweight", "Compound", "Intermediate", "Use a shoulder-width supinated grip and pull chest toward the bar smoothly."),
        quickEx("pendlay_row", "Pendlay Row", "Back", listOf("Hamstrings", "Biceps"), "Barbell", "Compound", "Advanced", "Row explosively from a dead stop on the floor with torso parallel to the ground."),
        quickEx("band_pull_apart", "Resistance Band Pull-Apart", "Back", listOf("Shoulders"), "Resistance bands", "Isolation", "Beginner", "Pull the band apart horizontally to chest height, squeezing rhomboids and rear delts."),

        // === SHOULDERS (10) ===
        ex(
            "overhead_barbell_press", "Barbell Overhead Press", "Shoulders", listOf("Triceps", "Abs"),
            "Barbell", "Compound", "Intermediate",
            "Rest bar across front delts with grip just outside shoulders, glutes and core braced tight.",
            listOf(
                "Tuck chin slightly back and press the bar straight vertically past your face.",
                "Push head slightly forward once the bar clears your forehead.",
                "Lock out directly over mid-foot and lower under control to collarbone."
            ),
            listOf("Excessive lower-back arching", "Pressing the bar forward instead of straight up"),
            listOf("Squeeze glutes hard throughout every rep", "Keep elbows slightly in front of the bar at the bottom")
        ),
        quickEx("seated_db_shoulder_press", "Seated Dumbbell Shoulder Press", "Shoulders", listOf("Triceps"), "Dumbbell", "Compound", "Beginner", "Press dumbbells upward in the scapular plane (~30 deg forward) to full overhead control."),
        quickEx("dumbbell_lateral_raise", "Dumbbell Lateral Raise", "Shoulders", listOf("Forearms"), "Dumbbell", "Isolation", "Beginner", "Sweep dumbbells outward to shoulder height leading gently with your elbows."),
        quickEx("cable_lateral_raise", "Single-Arm Cable Lateral Raise", "Shoulders", listOf("Forearms"), "Cable", "Isolation", "Beginner", "Set pulley at wrist height and abduct your arm smoothly out to the side with constant tension."),
        quickEx("face_pull", "Cable Rope Face Pull", "Shoulders", listOf("Back"), "Cable", "Isolation", "Beginner", "Pull the rope toward your forehead while externally rotating fists back at the end."),
        quickEx("rear_delt_pec_deck", "Reverse Pec Deck Fly", "Shoulders", listOf("Back"), "Machine", "Isolation", "Beginner", "Push handles back in a wide arc focusing on rear delts without shrugging traps."),
        quickEx("arnold_press", "Arnold Dumbbell Press", "Shoulders", listOf("Triceps"), "Dumbbell", "Compound", "Intermediate", "Start palms facing you and smoothly rotate outward as you press overhead."),
        quickEx("upright_row_cable", "Cable Upright Row", "Shoulders", listOf("Biceps", "Back"), "Cable", "Compound", "Intermediate", "Lead with elbows up to shoulder height while keeping the bar close to your torso."),
        quickEx("smith_overhead_press", "Smith Machine Shoulder Press", "Shoulders", listOf("Triceps"), "Smith machine", "Compound", "Beginner", "Lower bar smoothly to chin level and drive vertically without flaring ribs."),
        quickEx("kettlebell_overhead_press", "Single-Arm Kettlebell Press", "Shoulders", listOf("Triceps", "Abs"), "Kettlebell", "Compound", "Intermediate", "Press from the rack position to a stacked overhead lockout while resisting side bend."),

        // === BICEPS (9) ===
        quickEx("barbell_curl", "Barbell Bicep Curl", "Biceps", listOf("Forearms"), "Barbell", "Isolation", "Beginner", "Pin elbows slightly forward of your ribs and curl the bar smoothly without swinging hips."),
        quickEx("ez_bar_curl", "EZ-Bar Curl", "Biceps", listOf("Forearms"), "Barbell", "Isolation", "Beginner", "Grip the angled inner cambers and curl through a full stretch and squeeze."),
        quickEx("incline_db_curl", "Incline Dumbbell Curl", "Biceps", listOf("Forearms"), "Dumbbell", "Isolation", "Intermediate", "Sit on a 45-degree bench with arms hanging behind torso to maximize long-head stretch."),
        quickEx("hammer_curl", "Dumbbell Hammer Curl", "Biceps", listOf("Forearms"), "Dumbbell", "Isolation", "Beginner", "Keep neutral thumbs-up wrists throughout the curl to target brachialis and forearms."),
        quickEx("preacher_curl", "Machine Preacher Curl", "Biceps", listOf("Forearms"), "Machine", "Isolation", "Beginner", "Keep triceps firmly on the pad and lower to a controlled stretch without hyperextending."),
        quickEx("cable_bicep_curl", "Bayesian Cable Curl", "Biceps", listOf("Forearms"), "Cable", "Isolation", "Intermediate", "Step slightly ahead of a low pulley so the arm extends behind your torso for constant tension."),
        quickEx("concentration_curl", "Dumbbell Concentration Curl", "Biceps", listOf("Forearms"), "Dumbbell", "Isolation", "Beginner", "Brace your elbow against your inner thigh and curl cleanly with supination at the top."),
        quickEx("spider_curl", "Dumbbell Spider Curl", "Biceps", listOf("Forearms"), "Dumbbell", "Isolation", "Intermediate", "Lie chest-down on an incline bench and curl vertically for intense shortened-range tension."),
        quickEx("band_bicep_curl", "Resistance Band Curl", "Biceps", listOf("Forearms"), "Resistance bands", "Isolation", "Beginner", "Stand securely on the band and curl smoothly against increasing peak resistance."),

        // === TRICEPS (9) ===
        quickEx("tricep_rope_pushdown", "Cable Rope Tricep Pushdown", "Triceps", listOf("Forearms"), "Cable", "Isolation", "Beginner", "Keep elbows locked at your sides and spread the rope ends apart at full lockout."),
        quickEx("overhead_cable_extension", "Overhead Cable Tricep Extension", "Triceps", listOf("Shoulders"), "Cable", "Isolation", "Beginner", "Hinge slightly forward and extend elbows smoothly overhead for deep long-head stretch."),
        quickEx("ez_bar_skullcrusher", "EZ-Bar Skullcrusher", "Triceps", listOf("Forearms"), "Barbell", "Isolation", "Intermediate", "Angle arms slightly back past vertical and bend elbows smoothly toward the crown of your head."),
        quickEx("close_grip_bench", "Close-Grip Barbell Bench Press", "Triceps", listOf("Chest", "Shoulders"), "Barbell", "Compound", "Intermediate", "Grip just inside shoulder width, tuck elbows close to torso, and drive cleanly to lockout."),
        quickEx("dumbbell_overhead_ext", "Seated Dumbbell Overhead Extension", "Triceps", listOf("Shoulders"), "Dumbbell", "Isolation", "Beginner", "Cup one dumbbell overhead with both hands, drop deep behind head, and extend cleanly."),
        quickEx("tricep_bar_pushdown", "V-Bar Cable Pushdown", "Triceps", listOf("Forearms"), "Cable", "Isolation", "Beginner", "Drive the V-bar smoothly downward keeping shoulders depressed and elbows stationary."),
        quickEx("bench_dips", "Tricep Dip Machine", "Triceps", listOf("Chest", "Shoulders"), "Machine", "Compound", "Beginner", "Keep torso upright and drive handles down to full tricep lockout."),
        quickEx("diamond_pushups", "Diamond Push-Up", "Triceps", listOf("Chest", "Abs"), "Bodyweight", "Compound", "Intermediate", "Form a triangle with thumbs and index fingers under your sternum and press cleanly."),
        quickEx("cable_kickback", "Single-Arm Cable Tricep Kickback", "Triceps", listOf("Shoulders"), "Cable", "Isolation", "Beginner", "Hold your upper arm parallel to the floor and extend forearm fully back."),

        // === FOREARMS (6) ===
        quickEx("barbell_wrist_curl", "Seated Barbell Wrist Curl", "Forearms", listOf("Biceps"), "Barbell", "Isolation", "Beginner", "Rest forearms on thighs or bench, let bar roll to fingertips, then curl wrists high."),
        quickEx("reverse_barbell_curl", "Reverse-Grip Barbell Curl", "Forearms", listOf("Biceps"), "Barbell", "Isolation", "Beginner", "Use an overhand pronated grip and curl smoothly to build brachioradialis and extensors."),
        quickEx("farmers_walk", "Dumbbell Farmer's Carry", "Forearms", listOf("Full body", "Abs", "Back"), "Dumbbell", "Compound", "Beginner", "Grip heavy dumbbells tightly, stand tall with packed shoulders, and walk briskly with braced core."),
        quickEx("dead_hang", "Bar Dead Hang", "Forearms", listOf("Back"), "Bodyweight", "Isolation", "Beginner", "Hang from a pull-up bar with active shoulders and full crush grip for time or reps."),
        quickEx("behind_back_wrist_curl", "Behind-the-Back Barbell Wrist Curl", "Forearms", emptyList(), "Barbell", "Isolation", "Intermediate", "Hold bar behind glutes and curl wrists upward cleanly without bending elbows."),
        quickEx("cable_wrist_extension", "Reverse Dumbbell Wrist Curl", "Forearms", emptyList(), "Dumbbell", "Isolation", "Beginner", "Rest forearms palms-down and extend wrists upward slowly to strengthen forearm extensors."),

        // === QUADRICEPS (11) ===
        ex(
            "barbell_back_squat", "Barbell Back Squat", "Quadriceps", listOf("Glutes", "Hamstrings", "Abs"),
            "Barbell", "Compound", "Intermediate",
            "Rest bar securely across upper traps, shoulder-width stance with toes turned out 15-30 degrees.",
            listOf(
                "Take a deep diaphragmatic breath and brace your midsection hard.",
                "Break at hips and knees simultaneously, tracking knees over toes.",
                "Descend until hip crease reaches at least parallel with knees.",
                "Drive upward smoothly keeping chest angle consistent and knees stable."
            ),
            listOf("Knees caving inward (valgus)", "Heels lifting off the floor", "Cutting depth well above parallel"),
            listOf("Grip the floor with tripod feet", "Control the descent so you stay balanced over mid-foot")
        ),
        quickEx("front_squat", "Barbell Front Squat", "Quadriceps", listOf("Glutes", "Abs"), "Barbell", "Compound", "Advanced", "Keep elbows high in front rack and squat vertically to full depth."),
        quickEx("leg_press", "45-Degree Leg Press", "Quadriceps", listOf("Glutes", "Hamstrings"), "Machine", "Compound", "Beginner", "Lower the sled until knees approach chest without lifting your lower back off the pad."),
        quickEx("hack_squat", "Machine Hack Squat", "Quadriceps", listOf("Glutes"), "Machine", "Compound", "Intermediate", "Place feet lower on the platform for maximum knee flexion and drive explosively out of the hole."),
        quickEx("bulgarian_split_squat", "Bulgarian Split Squat", "Quadriceps", listOf("Glutes", "Hamstrings"), "Dumbbell", "Compound", "Intermediate", "Rear foot elevated on bench, drop back knee straight down and drive through front full foot."),
        quickEx("leg_extension", "Seated Leg Extension", "Quadriceps", emptyList(), "Machine", "Isolation", "Beginner", "Extend knees smoothly to full contraction, pause 1 second at top, and lower slowly."),
        quickEx("goblet_squat", "Kettlebell Goblet Squat", "Quadriceps", listOf("Glutes", "Abs"), "Kettlebell", "Compound", "Beginner", "Hold kettlebell tight at chest height and drop elbows inside knees for deep upright depth."),
        quickEx("walking_lunges", "Dumbbell Walking Lunge", "Quadriceps", listOf("Glutes", "Hamstrings"), "Dumbbell", "Compound", "Beginner", "Take controlled strides lowering back knee gently toward the floor before driving forward."),
        quickEx("smith_squat", "Smith Machine Squat", "Quadriceps", listOf("Glutes"), "Smith machine", "Compound", "Beginner", "Set feet slightly forward of the bar and sink deep keeping torso upright."),
        quickEx("sissy_squat", "Bodyweight Sissy Squat", "Quadriceps", listOf("Abs"), "Bodyweight", "Isolation", "Advanced", "Keep hips extended while leaning torso back and driving knees far forward under control."),
        quickEx("step_ups", "Dumbbell Box Step-Up", "Quadriceps", listOf("Glutes"), "Dumbbell", "Compound", "Beginner", "Drive through the elevated heel without pushing off the trailing foot."),

        // === HAMSTRINGS (9) ===
        ex(
            "romanian_deadlift", "Barbell Romanian Deadlift", "Hamstrings", listOf("Glutes", "Back", "Forearms"),
            "Barbell", "Compound", "Intermediate",
            "Stand tall holding bar at hip height, soft unlocked knees, lats engaged pulling bar against thighs.",
            listOf(
                "Push hips straight back like closing a car door behind you.",
                "Keep shins nearly vertical and bar grazing thighs until hamstrings reach peak stretch.",
                "Drive hips forward explosively by squeezing hamstrings and glutes to stand tall."
            ),
            listOf("Turning it into a squat by bending knees too much", "Rounding upper or lower back to go lower"),
            listOf("Stop descending the moment your hips stop moving backward", "Keep neck neutral with spine")
        ),
        quickEx("dumbbell_rdl", "Dumbbell Romanian Deadlift", "Hamstrings", listOf("Glutes", "Back"), "Dumbbell", "Compound", "Beginner", "Slide dumbbells closely along legs while hinging hips back until deep hamstring tension."),
        quickEx("seated_leg_curl", "Seated Leg Curl", "Hamstrings", listOf("Calves"), "Machine", "Isolation", "Beginner", "Lock the thigh pad tight and curl heels far underneath the seat for peak contraction."),
        quickEx("lying_leg_curl", "Lying Leg Curl", "Hamstrings", listOf("Calves"), "Machine", "Isolation", "Beginner", "Press hips firmly into the bench as you curl the roller pad toward your glutes."),
        quickEx("nordic_curl", "Nordic Hamstring Curl", "Hamstrings", listOf("Glutes", "Calves"), "Bodyweight", "Isolation", "Advanced", "Keep hips straight and resist gravity as slowly as possible on the eccentric descent."),
        quickEx("stiff_leg_deadlift", "Stiff-Legged Deadlift", "Hamstrings", listOf("Glutes", "Back"), "Barbell", "Compound", "Intermediate", "Keep knees nearly straight and hinge smoothly to the floor with braced lats."),
        quickEx("good_morning", "Barbell Good Morning", "Hamstrings", listOf("Glutes", "Back"), "Barbell", "Compound", "Advanced", "With bar on upper back, hinge hips far backward while keeping a proud flat spine."),
        quickEx("cable_pull_through", "Cable Pull-Through", "Hamstrings", listOf("Glutes"), "Cable", "Compound", "Beginner", "Hinge deeply letting the rope pull between legs, then snap hips forward."),
        quickEx("kettlebell_swing", "Kettlebell Swing", "Hamstrings", listOf("Glutes", "Back", "Abs"), "Kettlebell", "Compound", "Intermediate", "Hinge crisply at hips and snap glutes explosively to float the bell to chest height."),

        // === GLUTES (8) ===
        ex(
            "barbell_hip_thrust", "Barbell Hip Thrust", "Glutes", listOf("Hamstrings", "Quadriceps"),
            "Barbell", "Compound", "Intermediate",
            "Upper back resting across bench edge, padded barbell over hip crease, shins vertical at top.",
            listOf(
                "Tuck chin slightly forward keeping ribs down and pelvis neutral.",
                "Drive through heels to extend hips until torso is parallel to the floor.",
                "Hold peak glute squeeze for 1 full second before lowering under control."
            ),
            listOf("Overarching the lower back at top", "Feet placed too far forward or too close"),
            listOf("Keep your gaze forward on the horizon throughout the set", "Use a thick barbell pad for comfort")
        ),
        quickEx("cable_glute_kickback", "Cable Glute Kickback", "Glutes", listOf("Hamstrings"), "Cable", "Isolation", "Beginner", "Attach ankle cuff and extend leg smoothly back at a slight 15-degree outward angle."),
        quickEx("hip_abduction_machine", "Seated Hip Abduction Machine", "Glutes", emptyList(), "Machine", "Isolation", "Beginner", "Press knees outward cleanly with a brief pause at peak abduction."),
        quickEx("sumo_deadlift", "Sumo Deadlift", "Glutes", listOf("Quadriceps", "Hamstrings", "Back"), "Barbell", "Compound", "Advanced", "Take a wide stance with toes angled out, wedge hips close to bar, and push floor apart."),
        quickEx("smith_hip_thrust", "Smith Machine Hip Thrust", "Glutes", listOf("Hamstrings"), "Smith machine", "Compound", "Beginner", "Drive hips up cleanly along the guided track and squeeze glutes hard at lockout."),
        quickEx("glute_bridge", "Single-Leg Glute Bridge", "Glutes", listOf("Hamstrings", "Abs"), "Bodyweight", "Isolation", "Beginner", "Drive through one planted heel to lift hips until knee-hip-shoulder align."),
        quickEx("banded_lateral_walk", "Banded Lateral Monster Walk", "Glutes", listOf("Quadriceps"), "Resistance bands", "Isolation", "Beginner", "Loop band around ankles/knees, sit in quarter squat, and step laterally keeping tension."),
        quickEx("reverse_lunge_db", "Dumbbell Reverse Lunge", "Glutes", listOf("Quadriceps", "Hamstrings"), "Dumbbell", "Compound", "Beginner", "Step smoothly backward with a slight forward torso lean to load the front glute."),

        // === CALVES (6) ===
        quickEx("standing_calf_raise", "Standing Machine Calf Raise", "Calves", emptyList(), "Machine", "Isolation", "Beginner", "Pause 2 seconds in the deep bottom stretch, then drive high onto big toes."),
        quickEx("seated_calf_raise", "Seated Calf Raise", "Calves", emptyList(), "Machine", "Isolation", "Beginner", "With knees bent at 90 degrees, target the soleus through full slow dorsiflexion and plantarflexion."),
        quickEx("leg_press_calf_raise", "Leg Press Calf Press", "Calves", emptyList(), "Machine", "Isolation", "Beginner", "Place balls of feet on lower edge of sled with soft knees and press smoothly."),
        quickEx("smith_calf_raise", "Smith Machine Calf Raise", "Calves", emptyList(), "Smith machine", "Isolation", "Beginner", "Stand on a raised block for deep stretch and elevate smoothly to full peak."),
        quickEx("single_leg_db_calf", "Single-Leg Dumbbell Calf Raise", "Calves", emptyList(), "Dumbbell", "Isolation", "Beginner", "Stand on a step edge holding one dumbbell and perform full-range controlled reps."),
        quickEx("donkey_calf_raise", "Bodyweight Stair Calf Raise", "Calves", emptyList(), "Bodyweight", "Isolation", "Beginner", "Sink heels well below the step edge and drive up cleanly with a pause at top."),

        // === ABS (10) ===
        quickEx("hanging_leg_raise", "Hanging Leg Raise", "Abs", listOf("Forearms"), "Bodyweight", "Isolation", "Intermediate", "Curl your pelvis upward toward your ribs rather than just swinging legs at the hips."),
        quickEx("cable_crunch", "Kneeling Cable Rope Crunch", "Abs", emptyList(), "Cable", "Isolation", "Beginner", "Keep hips stationary and flex your thoracic spine downward curling ribs toward pelvis."),
        quickEx("ab_wheel_rollout", "Ab Wheel Rollout", "Abs", listOf("Shoulders", "Back"), "Bodyweight", "Compound", "Advanced", "Maintain posterior pelvic tilt as you roll out as far as control allows without sagging."),
        quickEx("plank", "Weighted Forearm Plank", "Abs", listOf("Shoulders", "Glutes"), "Bodyweight", "Isolation", "Beginner", "Squeeze glutes and pull elbows mentally toward toes to maximize anterior core tension."),
        quickEx("cable_woodchop", "Cable Woodchopper", "Abs", listOf("Shoulders"), "Cable", "Compound", "Beginner", "Rotate powerfully through the torso with straight arms while keeping hips steady."),
        quickEx("pallof_press", "Cable Pallof Press", "Abs", listOf("Shoulders"), "Cable", "Isolation", "Beginner", "Press handle straight out from sternum and resist rotational pull back toward stack."),
        quickEx("decline_situp", "Weighted Decline Crunch", "Abs", emptyList(), "Bodyweight", "Isolation", "Intermediate", "Lower with spinal control and curl ribs smoothly toward hips."),
        quickEx("dead_bug", "Dead Bug", "Abs", emptyList(), "Bodyweight", "Isolation", "Beginner", "Keep lower back pressed flat into the floor while extending opposite arm and leg."),
        quickEx("machine_ab_crunch", "Seated Machine Crunch", "Abs", emptyList(), "Machine", "Isolation", "Beginner", "Exhale fully as you curl torso forward against resistance without pulling with arms."),
        quickEx("russian_twist_kb", "Kettlebell Russian Twist", "Abs", emptyList(), "Kettlebell", "Isolation", "Beginner", "Keep chest tall and rotate shoulders smoothly side to side controlling the bell."),

        // === FULL BODY (9) ===
        quickEx("barbell_clean_press", "Barbell Clean & Press", "Full body", listOf("Shoulders", "Quadriceps", "Back", "Glutes"), "Barbell", "Compound", "Advanced", "Explosively extend hips to rack the bar at shoulders, then drive overhead cleanly."),
        quickEx("kettlebell_turkish_getup", "Kettlebell Turkish Get-Up", "Full body", listOf("Shoulders", "Abs", "Glutes"), "Kettlebell", "Compound", "Advanced", "Keep eyes locked on the overhead bell as you transition step-by-step from floor to standing."),
        quickEx("barbell_thruster", "Barbell Thruster", "Full body", listOf("Quadriceps", "Shoulders", "Triceps"), "Barbell", "Compound", "Intermediate", "Drop into a full front squat and use upward leg drive to seamlessly launch the bar overhead."),
        quickEx("dumbbell_thruster", "Dumbbell Thruster", "Full body", listOf("Quadriceps", "Shoulders", "Glutes"), "Dumbbell", "Compound", "Beginner", "Squat deep with bells at shoulders and drive explosively into an overhead press."),
        quickEx("kettlebell_clean_jerk", "Kettlebell Clean & Press", "Full body", listOf("Shoulders", "Hamstrings", "Glutes"), "Kettlebell", "Compound", "Intermediate", "Hike and zip the bell smoothly to rack, brace core, and press to stacked lockout."),
        quickEx("burpee_pullup", "Burpee", "Full body", listOf("Chest", "Quadriceps", "Abs"), "Bodyweight", "Compound", "Beginner", "Drop swiftly to chest-to-floor push-up, pop feet wide, and jump vertically with control."),
        quickEx("sled_push_sprint", "Resistance Band Thruster", "Full body", listOf("Quadriceps", "Shoulders"), "Resistance bands", "Compound", "Beginner", "Stand on the band, squat full depth, and press overhead in one fluid athletic motion."),
        quickEx("trap_bar_deadlift", "Hex / Trap Bar Deadlift", "Full body", listOf("Quadriceps", "Glutes", "Hamstrings", "Back"), "Barbell", "Compound", "Beginner", "Grip neutral handles, brace hard, and drive straight upward evenly through both legs."),
        quickEx("renegade_row", "Dumbbell Renegade Row", "Full body", listOf("Back", "Abs", "Chest"), "Dumbbell", "Compound", "Intermediate", "Hold a rigid wide-stance push-up plank and alternate rowing one dumbbell to hip without twisting.")
    )

    fun findById(id: String, customExercises: List<Exercise> = emptyList()): Exercise? {
        return builtInExercises.firstOrNull { it.id == id }
            ?: customExercises.firstOrNull { it.id == id }
    }
}

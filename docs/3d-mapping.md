# 3D model mapping

Every FitAtlas exercise was reviewed by hand against the 680 clips of the 3D library. **184 of 264** exercises have a 3D model (145 exact, 39 close variant); **80** keep the FitAtlas animation only.

- **exact** — the clip shows the same movement with the same equipment.
- **variant** — same movement and muscles; the clip uses one of the equipment options FitAtlas lists, or a minor variation. The app says "3D shows: <clip name>".
- **no 3D model** — no clip shows this movement (e.g. interval sessions on mixed machines, circuits, breathing drills, many passive stretches, HYROX simulations). Showing a different movement would be wrong, so these keep the original FitAtlas animation and the app says so.

Source of truth: `tools/three_d/mapping.py`. Regenerate assets with `tools/three_d/sync_assets.py`. A unit test (`ThreeDIndexTest`) checks every strength mapping shares a primary muscle with the FitAtlas exercise.

| Category | With 3D | Total |
|---|---|---|
| Muscle Building | 103 | 115 |
| Cardio | 10 | 18 |
| Mobility | 20 | 37 |
| Warm-up | 25 | 38 |
| Cool-down | 8 | 29 |
| Endurance & Race | 18 | 27 |

| Category | Group | FitAtlas exercise | 3D clip | Match |
|---|---|---|---|---|
| Muscle Building | Chest | Incline dumbbell press | Dumbbell Incline Bench Press | exact |
| Muscle Building | Chest | Low-to-high cable fly | Cable Low-to-High Fly | exact |
| Muscle Building | Chest | Incline barbell press | Barbell Incline Bench Press | exact |
| Muscle Building | Chest | Flat barbell bench press | Barbell Bench Press | exact |
| Muscle Building | Chest | Flat dumbbell press | Dumbbell Bench Press | exact |
| Muscle Building | Chest | Push-up | Push Up | exact |
| Muscle Building | Chest | Pec deck / machine fly | Machine Pec Fly | exact |
| Muscle Building | Chest | Chest dip | Parallel Bar Dips | exact |
| Muscle Building | Chest | High-to-low cable fly | Cable High-to-Low Fly | exact |
| Muscle Building | Chest | Decline bench press | Decline Barbell Bench Press | variant |
| Muscle Building | Back | Pull-up | Pull Ups | exact |
| Muscle Building | Back | Lat pulldown | Lat Pulldown | exact |
| Muscle Building | Back | Single-arm dumbbell row | Dumbbell Single Arm Row | exact |
| Muscle Building | Back | Straight-arm pulldown | Straight-Arm Lat Pulldown | exact |
| Muscle Building | Back | Towel door row | Towel Doorframe Row | exact |
| Muscle Building | Back | Chest-supported row | Chest-Supported Dumbbell Row | exact |
| Muscle Building | Back | Seated cable row (wide grip) | Wide-Grip Seated Cable Row | exact |
| Muscle Building | Back | Barbell bent-over row | Barbell Bent Over Row | exact |
| Muscle Building | Back | 45° back extension | Machine 45 Degree Back Extension | exact |
| Muscle Building | Back | Bird dog | Bird Dog | exact |
| Muscle Building | Back | Conventional deadlift | Barbell Deadlift | exact |
| Muscle Building | Shoulders | Standing overhead press | Barbell Overhead Press | exact |
| Muscle Building | Shoulders | Seated dumbbell shoulder press | Dumbbell Seated Overhead Press | exact |
| Muscle Building | Shoulders | Dumbbell front raise | Dumbbell Front Raise | exact |
| Muscle Building | Shoulders | Pike push-up | Pike Push-Up | exact |
| Muscle Building | Shoulders | Dumbbell lateral raise | Dumbbell Lateral Raise | exact |
| Muscle Building | Shoulders | Cable lateral raise | Cable Low Single Arm Lateral Raise | exact |
| Muscle Building | Shoulders | Machine lateral raise | Machine Lateral Raise | exact |
| Muscle Building | Shoulders | Reverse pec deck | Reverse Pec Deck | exact |
| Muscle Building | Shoulders | Face pull | Cable Rope Face Pulls | exact |
| Muscle Building | Shoulders | Bent-over rear delt raise | Dumbbell Rear Delt Fly | exact |
| Muscle Building | Shoulders | Band external rotation | Band External Rotation | exact |
| Muscle Building | Shoulders | Side-lying external rotation | — | no 3D model |
| Muscle Building | Shoulders | Band internal rotation | Band Internal Rotation Endurance Test | variant |
| Muscle Building | Biceps | Incline dumbbell curl | Dumbbell Incline Curl | exact |
| Muscle Building | Biceps | Bayesian cable curl | Bayesian Curl | exact |
| Muscle Building | Biceps | Barbell drag curl | Barbell Drag Curl | exact |
| Muscle Building | Biceps | Preacher curl | EZ Bar Preacher Curl | exact |
| Muscle Building | Biceps | Spider curl | Spider Curl | exact |
| Muscle Building | Biceps | Concentration curl | Dumbbell Concentration Curl | exact |
| Muscle Building | Biceps | Band curl | Band Curl | exact |
| Muscle Building | Biceps | Hammer curl | Dumbbell Hammer Curl | exact |
| Muscle Building | Biceps | Cross-body hammer curl | Cross-Body Hammer Curl | exact |
| Muscle Building | Biceps | Reverse-grip EZ curl | Reverse Grip Barbell Curl | variant |
| Muscle Building | Triceps | Overhead cable extension | Cable Rope Overhead Tricep Extension | exact |
| Muscle Building | Triceps | Dumbbell overhead extension | Dumbbell Seated Overhead Tricep Extension | variant |
| Muscle Building | Triceps | EZ-bar skull crusher (to behind head) | EZ Bar Skullcrusher | variant |
| Muscle Building | Triceps | Rope pushdown | Cable Rope Pushdown | exact |
| Muscle Building | Triceps | Close-grip bench press | Barbell Close Grip Bench Press | exact |
| Muscle Building | Triceps | Bench / parallel-bar dip (upright) | Parallel Bar Dips | variant |
| Muscle Building | Triceps | Chair dip | Bench Dips | variant |
| Muscle Building | Triceps | Reverse-grip pushdown | Reverse-Grip Tricep Pushdown | exact |
| Muscle Building | Triceps | Diamond push-up | Diamond Push Ups | exact |
| Muscle Building | Forearms | Seated wrist curl | Barbell Wrist Curl | variant |
| Muscle Building | Forearms | Behind-the-back wrist curl | — | no 3D model |
| Muscle Building | Forearms | Reverse wrist curl | Dumbbell Wrist Extension | variant |
| Muscle Building | Forearms | Wrist roller | Wrist Roller | exact |
| Muscle Building | Forearms | Reverse curl | Reverse Grip Barbell Curl | exact |
| Muscle Building | Forearms | Zottman curl | Zottman Curl | exact |
| Muscle Building | Forearms | Farmer's carry | Dumbbell Farmer Carry | exact |
| Muscle Building | Forearms | Dead hang | Dead Hang | exact |
| Muscle Building | Forearms | Plate pinch | Plate Pinch | exact |
| Muscle Building | Traps | Barbell shrug | Barbell Shrug | exact |
| Muscle Building | Traps | Dumbbell shrug | Dumbbell Shrug | exact |
| Muscle Building | Traps | Prone T-raise | — | no 3D model |
| Muscle Building | Traps | Wide-grip seated row (elbows out) | — | no 3D model |
| Muscle Building | Traps | Prone Y-raise | — | no 3D model |
| Muscle Building | Traps | Scapular pull-up | Scapular Pull-Up | exact |
| Muscle Building | Traps | Cable Y-raise | — | no 3D model |
| Muscle Building | Traps | Prone Y-T-W raise | Prone Y T Raises | variant |
| Muscle Building | Core | Cable crunch | Kneeling Cable Crunch | exact |
| Muscle Building | Core | Hanging knee/leg raise | Hanging Knee Raises | exact |
| Muscle Building | Core | Ab wheel rollout | — | no 3D model |
| Muscle Building | Core | Side plank | Elbow Side Plank | exact |
| Muscle Building | Core | Cable woodchop | Cable Wood Chopper | exact |
| Muscle Building | Core | Pallof press | Cable Pallof Press | exact |
| Muscle Building | Core | Dead bug | Dead Bug | exact |
| Muscle Building | Core | Front plank | Front Plank on Elbows | exact |
| Muscle Building | Core | Stomach vacuum | — | no 3D model |
| Muscle Building | Glutes | Barbell hip thrust | Barbell Hip Thrust | exact |
| Muscle Building | Glutes | Romanian deadlift | Barbell Romanian Deadlift | exact |
| Muscle Building | Glutes | Bulgarian split squat (glute bias) | Dumbbell Bulgarian Split Squat | exact |
| Muscle Building | Glutes | Glute bridge | Glute Bridge | exact |
| Muscle Building | Glutes | Single-leg glute bridge | Single Leg Glute Bridge | exact |
| Muscle Building | Glutes | Side-lying hip abduction | Bodyweight Hip Abduction | variant |
| Muscle Building | Glutes | Banded lateral walk | Banded Monster Walk | variant |
| Muscle Building | Glutes | Cable hip abduction | Standing Cable Hip Abduction | exact |
| Muscle Building | Quads | Leg extension | Machine Leg Extension | exact |
| Muscle Building | Quads | Reverse Nordic | — | no 3D model |
| Muscle Building | Quads | Sissy squat | Sissy Squat | exact |
| Muscle Building | Quads | Back squat | Barbell Squat | exact |
| Muscle Building | Quads | Leg press | Machine Leg Press | exact |
| Muscle Building | Quads | Hack squat | Machine Hack Squat | exact |
| Muscle Building | Quads | Tempo bodyweight squat | Bodyweight Squat | exact |
| Muscle Building | Quads | Heel-elevated goblet squat | Heel Elevated Dumbbell Front Squat | variant |
| Muscle Building | Quads | Spanish squat | — | no 3D model |
| Muscle Building | Quads | Terminal knee extension | — | no 3D model |
| Muscle Building | Quads | Reverse lunge | Bodyweight Reverse Lunge | exact |
| Muscle Building | Hamstrings | Seated leg curl | Seated Leg Curl | exact |
| Muscle Building | Hamstrings | Single-leg Romanian deadlift | Single-Leg Dumbbell Romanian Deadlift | exact |
| Muscle Building | Hamstrings | Lying leg curl | Lying Leg Curl | exact |
| Muscle Building | Hamstrings | Nordic hamstring curl | Nordic Hamstring Curl | exact |
| Muscle Building | Hamstrings | Stability ball leg curl | Stability Ball Leg Curl | exact |
| Muscle Building | Hamstrings | Sliding leg curl (towel) | Towel Slide Leg Curl | exact |
| Muscle Building | Calves & shins | Standing calf raise | Standing Calf Raise (Machine) | exact |
| Muscle Building | Calves & shins | Single-leg dumbbell calf raise | Dumbbell Single Leg Calf Raise | exact |
| Muscle Building | Calves & shins | Seated calf raise | Machine Seated Calf Raise | exact |
| Muscle Building | Calves & shins | Bent-knee wall calf raise | Bent Knee Soleus Raise | variant |
| Muscle Building | Calves & shins | Tibialis raise | Tibialis Raise | exact |
| Muscle Building | Calves & shins | Heel walk | Heel and Toe Walks | variant |
| Muscle Building | Adductors & hip flexors | Copenhagen plank | Copenhagen Plank | exact |
| Muscle Building | Adductors & hip flexors | Cossack squat | Cossack Squat | exact |
| Muscle Building | Adductors & hip flexors | Machine hip adduction | Machine Hip Adduction | exact |
| Muscle Building | Adductors & hip flexors | Hanging knee raise (hip-flexor focus) | Hanging Knee Raises | exact |
| Muscle Building | Adductors & hip flexors | Standing banded march | — | no 3D model |
| Cardio | Improve VO2 max | Norwegian 4×4 intervals | — | no 3D model |
| Cardio | Improve VO2 max | 30/30 intervals | — | no 3D model |
| Cardio | Improve VO2 max | 3-minute hill intervals | Hill Climb Repeats | exact |
| Cardio | Aerobic base (Zone 2) | Zone 2 run or jog | Treadmill Run | variant |
| Cardio | Aerobic base (Zone 2) | Zone 2 cycling | Steady State Ride | exact |
| Cardio | Aerobic base (Zone 2) | Incline treadmill walk | Incline Treadmill Walk | exact |
| Cardio | Aerobic base (Zone 2) | Steady rowing | Steady-State Rowing Machine | exact |
| Cardio | Recovery cardio | Easy walk | — | no 3D model |
| Cardio | Recovery cardio | Easy spin | Cycling Cooldown | exact |
| Cardio | Recovery cardio | Easy swim | Freestyle Swim | variant |
| Cardio | Fat loss | Incline walk (LISS) | Incline Treadmill Walk | exact |
| Cardio | Fat loss | Sprint intervals (HIIT) | — | no 3D model |
| Cardio | Fat loss | Bodyweight conditioning circuit | — | no 3D model |
| Cardio | Endurance & tempo | Tempo run | Tempo Run | exact |
| Cardio | Endurance & tempo | Threshold intervals | — | no 3D model |
| Cardio | Endurance & tempo | Long slow distance | — | no 3D model |
| Cardio | Speed & power | Hill sprints | — | no 3D model |
| Cardio | Speed & power | Bike sprints | Cycling Sprint | exact |
| Mobility | Neck | Neck CARs (controlled circles) | — | no 3D model |
| Mobility | Neck | Chin tucks | Seated Chin Tuck Neck Retraction | exact |
| Mobility | Neck | Upper trap stretch | Seated Lateral Neck Flexion Hold | variant |
| Mobility | Shoulders & shoulder blades | Shoulder CARs | — | no 3D model |
| Mobility | Shoulders & shoulder blades | Wall slides | — | no 3D model |
| Mobility | Shoulders & shoulder blades | Band dislocates | Band Shoulder Dislocates | exact |
| Mobility | Shoulders & shoulder blades | Scapular push-ups | Push-Up Plus | variant |
| Mobility | Thoracic spine (upper back) | Open book | Open Book Rotation | exact |
| Mobility | Thoracic spine (upper back) | Thread the needle | Quadruped Thoracic Rotation | variant |
| Mobility | Thoracic spine (upper back) | Foam roller thoracic extension | Thoracic Extension over Foam Roller | exact |
| Mobility | Thoracic spine (upper back) | Cat–cow | Cat Camel | exact |
| Mobility | Elbows & wrists | Wrist circles & CARs | — | no 3D model |
| Mobility | Elbows & wrists | Kneeling wrist rocks | — | no 3D model |
| Mobility | Elbows & wrists | Prayer & reverse prayer stretch | Seated Wrist Flexor Stretch | variant |
| Mobility | Lower back & core | Pelvic tilts | Seated Pelvic Tilt Anterior Posterior | variant |
| Mobility | Lower back & core | Supine knee-to-chest | — | no 3D model |
| Mobility | Lower back & core | Child's pose with side reach | — | no 3D model |
| Mobility | Hips | 90/90 hip switches | 90/90 Hip Switches | exact |
| Mobility | Hips | Hip CARs | — | no 3D model |
| Mobility | Hips | World's greatest stretch | World’s Greatest Stretch | exact |
| Mobility | Hips | Half-kneeling hip flexor stretch | Half Kneeling Hip Flexor Rock | variant |
| Mobility | Hips | Deep squat hold | — | no 3D model |
| Mobility | Knees | Heel slides | — | no 3D model |
| Mobility | Knees | Couch stretch | — | no 3D model |
| Mobility | Knees | Spanish squat hold | — | no 3D model |
| Mobility | Ankles & feet | Knee-to-wall ankle mobilisation | Knee to Wall Ankle Dorsiflexion Test | exact |
| Mobility | Ankles & feet | Ankle CARs | Seated Ankle Circles | variant |
| Mobility | Ankles & feet | Toe yoga & big-toe stretch | — | no 3D model |
| Mobility | Daily 10-minute flow | Cat–cow | Cat Camel | exact |
| Mobility | Daily 10-minute flow | Thread the needle | Quadruped Thoracic Rotation | variant |
| Mobility | Daily 10-minute flow | World's greatest stretch | World’s Greatest Stretch | exact |
| Mobility | Daily 10-minute flow | 90/90 hip switches | 90/90 Hip Switches | exact |
| Mobility | Daily 10-minute flow | Deep squat hold | — | no 3D model |
| Mobility | Daily 10-minute flow | Knee-to-wall ankle mobilisation | Knee to Wall Ankle Dorsiflexion Test | exact |
| Mobility | Daily 10-minute flow | Wall slides | — | no 3D model |
| Mobility | Daily 10-minute flow | Neck CARs | — | no 3D model |
| Mobility | Daily 10-minute flow | Child's pose breathing | — | no 3D model |
| Warm-up | Upper body day | Light row or bike | — | no 3D model |
| Warm-up | Upper body day | Arm circles | Arm Circles Front / Back | exact |
| Warm-up | Upper body day | Band dislocates | Band Shoulder Dislocates | exact |
| Warm-up | Upper body day | Thread the needle | Quadruped Thoracic Rotation | variant |
| Warm-up | Upper body day | Band pull-aparts | — | no 3D model |
| Warm-up | Upper body day | Scapular push-ups | Push-Up Plus | variant |
| Warm-up | Upper body day | Band external rotation | Band External Rotation | exact |
| Warm-up | Upper body day | Ramp-up sets of first lift | — | no 3D model |
| Warm-up | Lower body day | Easy bike | Steady State Ride | exact |
| Warm-up | Lower body day | Leg swings (front/back) | Leg Swings (Front to Back) | exact |
| Warm-up | Lower body day | Leg swings (side to side) | — | no 3D model |
| Warm-up | Lower body day | World's greatest stretch | World’s Greatest Stretch | exact |
| Warm-up | Lower body day | Knee-to-wall ankle mobilisation | Knee to Wall Ankle Dorsiflexion Test | exact |
| Warm-up | Lower body day | Glute bridges | Glute Bridge | exact |
| Warm-up | Lower body day | Banded lateral walk | Banded Monster Walk | variant |
| Warm-up | Lower body day | Bodyweight squats | Bodyweight Squat | exact |
| Warm-up | Lower body day | Ramp-up sets of first lift | — | no 3D model |
| Warm-up | Full body | Jumping jacks | Jumping Jack | exact |
| Warm-up | Full body | Inchworms | — | no 3D model |
| Warm-up | Full body | World's greatest stretch | World’s Greatest Stretch | exact |
| Warm-up | Full body | Arm circles | Arm Circles Front / Back | exact |
| Warm-up | Full body | Glute bridges | Glute Bridge | exact |
| Warm-up | Full body | Bodyweight squats | Bodyweight Squat | exact |
| Warm-up | Full body | Push-ups (easy) | Push Up | exact |
| Warm-up | Running & cardio | Brisk walk / easy jog | — | no 3D model |
| Warm-up | Running & cardio | Leg swings (front/back) | Leg Swings (Front to Back) | exact |
| Warm-up | Running & cardio | Walking lunges with reach | — | no 3D model |
| Warm-up | Running & cardio | A-skips | — | no 3D model |
| Warm-up | Running & cardio | High knees | High Knees Running | exact |
| Warm-up | Running & cardio | Butt kicks | — | no 3D model |
| Warm-up | Running & cardio | Ankle hops | — | no 3D model |
| Warm-up | Running & cardio | Strides | — | no 3D model |
| Warm-up | Quick 5-minute warm-up | Jumping jacks | Jumping Jack | exact |
| Warm-up | Quick 5-minute warm-up | Arm circles | Arm Circles Front / Back | exact |
| Warm-up | Quick 5-minute warm-up | Leg swings | Leg Swings (Front to Back) | exact |
| Warm-up | Quick 5-minute warm-up | Inchworms | — | no 3D model |
| Warm-up | Quick 5-minute warm-up | Bodyweight squats | Bodyweight Squat | exact |
| Warm-up | Quick 5-minute warm-up | Glute bridges | Glute Bridge | exact |
| Cool-down | After upper body | Easy walk | — | no 3D model |
| Cool-down | After upper body | Doorway pec stretch | Standing Wall Shoulder Opening Stretch | variant |
| Cool-down | After upper body | Cross-body shoulder stretch | — | no 3D model |
| Cool-down | After upper body | Overhead triceps stretch | — | no 3D model |
| Cool-down | After upper body | Biceps wall stretch | — | no 3D model |
| Cool-down | After upper body | Child's pose | — | no 3D model |
| Cool-down | After upper body | Wrist flexor & extensor stretch | Seated Wrist Flexor Stretch | variant |
| Cool-down | After upper body | Box breathing | — | no 3D model |
| Cool-down | After lower body | Easy walk or spin | Cycling Cooldown | variant |
| Cool-down | After lower body | Half-kneeling hip flexor stretch | Half Kneeling Hip Flexor Rock | variant |
| Cool-down | After lower body | Standing quad stretch | — | no 3D model |
| Cool-down | After lower body | Seated hamstring stretch | — | no 3D model |
| Cool-down | After lower body | Figure-4 stretch | — | no 3D model |
| Cool-down | After lower body | Butterfly stretch | Adductor Groin Stretch | variant |
| Cool-down | After lower body | Wall calf stretch | — | no 3D model |
| Cool-down | After lower body | Diaphragmatic breathing | — | no 3D model |
| Cool-down | After running & cardio | Walk | Running Cooldown | variant |
| Cool-down | After running & cardio | Standing quad stretch | — | no 3D model |
| Cool-down | After running & cardio | Wall calf stretch | — | no 3D model |
| Cool-down | After running & cardio | Standing hamstring stretch | — | no 3D model |
| Cool-down | After running & cardio | Half-kneeling hip flexor stretch | Half Kneeling Hip Flexor Rock | variant |
| Cool-down | After running & cardio | Figure-4 stretch | — | no 3D model |
| Cool-down | Full-body recovery & relax | Foam roll quads & IT band area | — | no 3D model |
| Cool-down | Full-body recovery & relax | Foam roll upper back | Thoracic Extension over Foam Roller | variant |
| Cool-down | Full-body recovery & relax | Foam roll lats | — | no 3D model |
| Cool-down | Full-body recovery & relax | Supine twist | — | no 3D model |
| Cool-down | Full-body recovery & relax | Happy baby | — | no 3D model |
| Cool-down | Full-body recovery & relax | Legs up the wall | — | no 3D model |
| Cool-down | Full-body recovery & relax | Box breathing | — | no 3D model |
| Endurance & Race | Running | Easy run | Treadmill Run | variant |
| Endurance & Race | Running | Long run | Long Run | exact |
| Endurance & Race | Running | Run intervals (6 × 3 min) | Running Intervals | exact |
| Endurance & Race | Running | Brick run (off the bike) | — | no 3D model |
| Endurance & Race | Cycling | Endurance ride | Steady State Ride | exact |
| Endurance & Race | Cycling | Sweet-spot intervals (3 × 12 min) | Cycling Intervals | exact |
| Endurance & Race | Cycling | Bike VO2 intervals (5 × 4 min) | Cycling Intervals | exact |
| Endurance & Race | Cycling | Recovery spin | Cycling Cooldown | exact |
| Endurance & Race | Swimming | Technique swim | Swim Pull Drill | variant |
| Endurance & Race | Swimming | Endurance swim | Freestyle Swim | exact |
| Endurance & Race | Swimming | Threshold swim (10 × 2 min) | Swim Sprint Intervals | exact |
| Endurance & Race | Brick & race-pace sessions | Bike → run brick | — | no 3D model |
| Endurance & Race | Brick & race-pace sessions | Race-pace brick | — | no 3D model |
| Endurance & Race | Brick & race-pace sessions | Long brick | — | no 3D model |
| Endurance & Race | HYROX stations | SkiErg (1,000 m) | Ski Erg | exact |
| Endurance & Race | HYROX stations | Sled push (50 m) | Sled Push/Pull | exact |
| Endurance & Race | HYROX stations | Sled pull (50 m) | Sled Pull | exact |
| Endurance & Race | HYROX stations | Burpee broad jumps (80 m) | — | no 3D model |
| Endurance & Race | HYROX stations | HYROX row (1,000 m) | Steady-State Rowing Machine | exact |
| Endurance & Race | HYROX stations | Farmers carry (200 m) | Kettlebell Farmers Carry | exact |
| Endurance & Race | HYROX stations | Sandbag lunges (100 m) | Walking Lunge | variant |
| Endurance & Race | HYROX stations | Wall balls (100 reps) | Wall Ball | exact |
| Endurance & Race | HYROX workouts | HYROX run intervals | Running Intervals | exact |
| Endurance & Race | HYROX workouts | Compromised running | — | no 3D model |
| Endurance & Race | HYROX workouts | Station circuit | — | no 3D model |
| Endurance & Race | HYROX workouts | Half HYROX simulation | — | no 3D model |
| Endurance & Race | HYROX workouts | Full HYROX simulation | — | no 3D model |

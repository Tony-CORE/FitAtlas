"""v2 content: home/bodyweight strength additions, Endurance & Race category (run, bike, swim, brick, HYROX)."""
from common import A, R, G, plan, step

Z1 = "Zone 1 · 50–60% HRmax"
Z2 = "Zone 2 · 60–70% HRmax"
Z3 = "Zone 3 · 70–80% HRmax"
Z4 = "Zone 4 · 80–90% HRmax"
Z5 = "Zone 5 · 90–100% HRmax"
RACE = "HYROX race pace"
RUN = "glute_max hams_bf gastrocnemius soleus hip_flexors vastus_lateralis j_hip j_knee j_ankle"
BIKE = "vastus_lateralis vastus_medialis glute_max hams_bf gastrocnemius j_knee j_hip"
SWIM = "lats front_delt rear_delt rotator_cuff triceps_long tva j_shoulder"

# (group id, sub-group id) -> extra exercises, mostly equipment-free so home plans work
EXTRA_STRENGTH = {
    ("back", "lats"): [
        A("Towel door row", "Bodyweight (towel + sturdy door)", "B", "3 × 10–15",
          "Loop a towel around a door handle, door closed | Lean back with arms straight, feet near the door | Row your chest toward your hands",
          "Squeeze shoulder blades | Walk feet closer to make it harder",
          "Door not secured | Shrugging",
          "lats rhomboids", "biceps_short rear_delt grip j_shoulder j_elbow"),
    ],
    ("traps", "lower_traps"): [
        A("Prone Y-T-W raise", "Bodyweight", "B", "2–3 × 8 of each letter",
          "Lie face down, forehead on a towel | Lift arms into a Y, then T, then W shape | Hold each 2 s",
          "Thumbs up | Blades down and back",
          "Arching the neck | Shrugging",
          "lower_traps mid_traps", "rear_delt rotator_cuff j_scapula j_shoulder"),
    ],
    ("shoulders", "front_delts"): [
        A("Pike push-up", "Bodyweight", "I", "3 × 6–12",
          "Hips high in an inverted V | Lower the top of your head toward the floor | Press back up",
          "Elbows ~45° | Feet on a step to progress",
          "Flaring elbows | Turning it into a regular push-up",
          "front_delt", "triceps_lateral upper_chest serratus j_shoulder j_elbow j_wrist"),
    ],
    ("quads", "vastus_lateralis"): [
        A("Tempo bodyweight squat", "Bodyweight", "B", "3 × 15–20 (3 s down)",
          "Feet shoulder width | Squat down over 3 seconds | Stand up smoothly",
          "Heels down, chest up | Full depth you can control",
          "Knees caving | Rushing",
          "vastus_lateralis vastus_medialis", "glute_max adductors j_knee j_hip j_ankle"),
    ],
    ("quads", "vastus_medialis"): [
        A("Reverse lunge", "Bodyweight or dumbbells", "B", "3 × 10 / side",
          "Stand tall | Step back and lower the back knee | Drive through the front heel to return",
          "Front shin near vertical | Tall torso",
          "Front knee caving | Short steps",
          "vastus_medialis glute_max", "vastus_lateralis adductors glute_med j_knee j_hip"),
    ],
    ("glutes", "glute_max"): [
        A("Single-leg glute bridge", "Bodyweight", "B", "3 × 12 / side",
          "Lie on back, one foot planted, other leg up | Drive hips up through the planted heel | Lower slowly",
          "Hips level | Squeeze at the top",
          "Hips rotating | Pushing through toes",
          "glute_max", "hams_bf glute_med j_hip"),
    ],
    ("hamstrings", "hams_medial"): [
        A("Sliding leg curl (towel)", "Bodyweight (towel on smooth floor)", "I", "3 × 8–12",
          "Lie on back, heels on a towel, hips up | Slide heels toward glutes | Slide back out slowly",
          "Hips stay high | Slow lowering",
          "Hips dropping | Rushing",
          "hams_medial hams_bf", "glute_max j_knee"),
    ],
    ("biceps", "biceps_short"): [
        A("Band curl", "Resistance band", "B", "3 × 15–20",
          "Stand on the band, handles at sides | Curl up keeping elbows still | Lower slowly",
          "Squeeze at top | Constant tension",
          "Swinging | Elbows drifting",
          "biceps_short biceps_long", "brachialis j_elbow"),
    ],
    ("triceps", "triceps_lateral"): [
        A("Chair dip", "Bodyweight (sturdy chair or bench)", "B", "3 × 8–15",
          "Hands on the chair edge behind you, legs out | Lower until elbows reach ~90° | Press back up",
          "Shoulders down | Keep hips close to the chair",
          "Going too deep | Shrugging",
          "triceps_lateral triceps_medial", "front_delt lower_chest j_elbow j_shoulder"),
    ],
}

RACE_GROUPS = [
  G("run", "Running", "Run sessions for triathlon, HYROX and general endurance.", activities=[
    A("Easy run", "Outdoors or treadmill", "B", "30–60 min in Zone 2",
      "Start slowly | Hold a conversational pace | Finish feeling you could do more",
      "Short, quick steps | Relaxed shoulders", "Running easy days too hard",
      "cardio_system", RUN, seconds=2400),
    A("Long run", "Outdoors or treadmill", "I", "60–150 min in Zone 2",
      "Easy start for 10 min | Settle into Zone 2 | Fuel every 30–45 min after the first hour",
      "Practise race nutrition | Walk breaks are fine", "Pace creeping into Zone 3",
      "cardio_system", RUN, seconds=4500),
    A("Run intervals (6 × 3 min)", "Track or treadmill", "I", "6 × 3 min hard / 2 min jog",
      "Warm up 10 min | 3 min at Zone 4 | 2 min easy jog | Repeat 6 times",
      "Even splits | Relaxed form when tired", "First rep too fast",
      "cardio_system", RUN,
      plan=plan((600, Z2), 6, [("Hard", 180, Z4), ("Jog", 120, Z1)], (300, Z1))),
    A("Brick run (off the bike)", "Outdoors or treadmill", "I", "10–20 min straight after a ride",
      "Change shoes quickly after the ride | Run the first 5 min easy as legs adapt | Settle into target pace",
      "Quick cadence | Short steps first", "Starting too fast on heavy legs",
      "cardio_system", RUN, seconds=900),
  ]),
  G("bike", "Cycling", "Ride sessions for triathlon and aerobic fitness.", activities=[
    A("Endurance ride", "Bike or trainer", "B", "60–180 min in Zone 2",
      "Spin easy 10 min | Hold steady Zone 2 | Cadence 80–95 rpm",
      "Eat and drink every 20–30 min on long rides", "Surging on hills",
      "cardio_system", BIKE, seconds=3600),
    A("Sweet-spot intervals (3 × 12 min)", "Bike or trainer", "I", "3 × 12 min upper Zone 3 / 4 min easy",
      "Warm up 10 min | 12 min at a strong, sustainable effort | 4 min easy | Repeat 3 times",
      "Steady power | Seated, smooth pedalling", "Going into Zone 5",
      "cardio_system", BIKE,
      plan=plan((600, Z2), 3, [("Sweet spot", 720, "Zone 3–4 · 78–85% HRmax"), ("Easy", 240, Z1)], (300, Z1))),
    A("Bike VO2 intervals (5 × 4 min)", "Bike or trainer", "A", "5 × 4 min hard / 3 min easy",
      "Warm up 12 min | 4 min hard | 3 min easy spin | Repeat 5 times",
      "Hard but even | Breathe deeply", "Too little recovery",
      "cardio_system", BIKE,
      plan=plan((720, Z2), 5, [("Hard", 240, "85–95% HRmax"), ("Easy", 180, Z1)], (300, Z1))),
    A("Recovery spin", "Bike or trainer", "B", "20–40 min Zone 1",
      "Very light gear | High cadence | Keep it easy",
      "Should feel refreshing", "Adding intensity",
      "cardio_system", BIKE, seconds=1800),
  ]),
  G("swim", "Swimming", "Pool sessions: technique, endurance and threshold.", activities=[
    A("Technique swim", "Pool", "B", "30–40 min drills + easy swimming",
      "Warm up 200 m easy | Drills: catch-up, fingertip drag, side kick (4 × 50 m each) | Finish 200 m easy",
      "Long body line | Exhale underwater", "Lifting the head to breathe",
      "cardio_system", SWIM, seconds=2100),
    A("Endurance swim", "Pool or open water", "I", "1,500–3,000 m steady",
      "Warm up 300 m | Swim continuously at a steady, relaxed pace | Cool down 200 m",
      "Bilateral breathing | Sight every 6–8 strokes in open water", "Starting too fast",
      "cardio_system", SWIM, seconds=2700),
    A("Threshold swim (10 × 2 min)", "Pool", "I", "10 × 2 min strong / 20 s rest",
      "Warm up 300 m | Swim 2 min at strong, steady pace | Rest 20 s | Repeat 10 times",
      "Hold the same pace every rep", "Fading after rep 4",
      "cardio_system", SWIM,
      plan=plan((420, Z2), 10, [("Strong", 120, Z4), ("Rest", 20, "")], (240, Z1))),
  ]),
  G("brick", "Brick & race-pace sessions", "Back-to-back bike → run sessions that teach your legs to run off the bike.", activities=[
    A("Bike → run brick", "Bike + running shoes", "I", "60 min ride + 15 min run",
      "Ride 60 min in Zone 2 | Transition quickly | Run 15 min, first 5 min easy",
      "Rack your run kit before you start", "Long transition",
      "cardio_system", BIKE + " " + RUN,
      plan=[step("Ride", 3600, Z2), step("Transition", 120, ""), step("Run", 900, "Zone 2–3 · 65–78% HRmax")]),
    A("Race-pace brick", "Bike + running shoes", "A", "2 × (20 min ride + 10 min run) at race effort",
      "Warm up | 20 min ride at race effort | 10 min run at race pace | Repeat twice",
      "Practise race fuel and drink", "Going faster than race pace",
      "cardio_system", BIKE + " " + RUN,
      plan=[step("Warm-up ride", 600, Z2)] + [s for r in (1, 2) for s in (step(f"Race ride {r}/2", 1200, Z3), step(f"Race run {r}/2", 600, Z3))] + [step("Cool-down", 300, Z1)]),
    A("Long brick", "Bike + running shoes", "A", "2–4 h ride + 20–40 min run",
      "Long Zone 2 ride with race nutrition | Quick transition | Steady Zone 2 run",
      "Eat 60–90 g carbs per hour on the bike", "Under-fuelling",
      "cardio_system", BIKE + " " + RUN, seconds=12000),
  ]),
  G("hyrox_stations", "HYROX stations", "The 8 HYROX workout stations, in race order. Each is done after a 1 km run.", activities=[
    A("SkiErg (1,000 m)", "SkiErg", "I", "Race: 1,000 m · Train: 4 × 250 m",
      "Hinge slightly, arms overhead | Pull down by bending at the hips and driving arms to thighs | Rise and repeat",
      "Power from the hips, not just arms | Steady rhythm", "Arms-only pulling",
      "lats triceps_long cardio_system", "rectus_abdominis glute_max j_shoulder j_hip"),
    A("Sled push (50 m)", "Sled", "I", "Race: 4 × 12.5 m · Train: 6 × 12.5 m heavy",
      "Hands high on the poles, body at 45° | Drive with short, powerful steps | Keep arms locked",
      "Push through the balls of your feet | Low body angle", "Standing too upright",
      "vastus_lateralis glute_max", "gastrocnemius front_delt triceps_lateral tva j_knee j_hip j_ankle"),
    A("Sled pull (50 m)", "Sled with rope", "I", "Race: 4 × 12.5 m · Train: 6 × 12.5 m",
      "Stand behind the line, sit into a half squat | Pull the rope hand over hand | Reset feet and keep pulling",
      "Use legs and back, not just arms | Keep tension", "Leaning back with straight legs",
      "lats rhomboids biceps_short", "grip erectors glute_max j_shoulder j_elbow"),
    A("Burpee broad jumps (80 m)", "Bodyweight", "I", "Race: 80 m · Train: 4 × 20 m",
      "Drop chest to the floor | Jump feet in | Jump forward as far as you can and repeat",
      "Steady pace over max jumps | Land softly", "Going all-out in the first 20 m",
      "quads glute_max cardio_system", "mid_chest triceps_lateral gastrocnemius j_hip j_knee j_shoulder"),
    A("HYROX row (1,000 m)", "Rowing machine", "B", "Race: 1,000 m · Train: 4 × 250 m",
      "Legs → body → arms | Arms → body → legs on the return | Damper 5–7",
      "Long strokes, 26–30 spm", "Arms first",
      "lats quads cardio_system", "glute_max hams_bf erectors rhomboids j_hip j_knee"),
    A("Farmers carry (200 m)", "Kettlebells (2 × 24 kg / 2 × 16 kg)", "B", "Race: 200 m · Train: 4 × 50 m",
      "Pick up the weights with a flat back | Walk tall with quick steps | Put down with control only if needed",
      "Crush the handles | Shoulders down", "Leaning or shrugging",
      "grip forearm_flexors upper_traps", "obliques tva gastrocnemius j_shoulder j_wrist"),
    A("Sandbag lunges (100 m)", "Sandbag (20 kg / 10 kg)", "I", "Race: 100 m · Train: 4 × 25 m",
      "Sandbag across upper back | Walking lunge, back knee touches the floor | Stay tall",
      "Even steps | Breathe every step", "Short steps that burn quads early",
      "vastus_medialis glute_max", "vastus_lateralis adductors tva j_knee j_hip"),
    A("Wall balls (100 reps)", "Wall ball (6 kg / 4 kg) + target", "I", "Race: 100 reps · Train: 5 × 20",
      "Hold the ball at chest | Squat below parallel | Drive up and throw to the target, catch into the next squat",
      "Use the legs to throw | Break sets early (e.g. 25 × 4)", "Throwing with arms only",
      "quads glute_max front_delt", "triceps_lateral cardio_system j_knee j_hip j_shoulder"),
  ]),
  G("hyrox_workouts", "HYROX workouts", "Race-specific sessions combining running and stations.", activities=[
    A("HYROX run intervals", "Track or treadmill", "I", "6–8 × 1 km at race pace / 90 s rest",
      "Warm up 10 min | 1 km at target race pace | 90 s walk | Repeat 6–8 times",
      "Even pace every km — this is your race rhythm", "Racing the first rep",
      "cardio_system", RUN,
      plan=plan((600, Z2), 6, [("1 km race pace", 300, RACE), ("Rest", 90, Z1)], (300, Z1))),
    A("Compromised running", "Run + stations", "I", "4 rounds: 1 km run + 1 station",
      "1 km run at race pace | Straight into a station (e.g. wall balls 25, lunges 25 m) | Back onto the run immediately | 4 rounds",
      "Practise running on tired legs", "Long rests between run and station",
      "cardio_system quads glute_max", RUN,
      plan=plan((600, Z2), 4, [("Run 1 km", 300, RACE), ("Station", 180, Z4)], (300, Z1))),
    A("Station circuit", "HYROX equipment or substitutes", "I", "3 rounds of all 8 stations at half distance",
      "SkiErg 500 m → sled push 25 m → sled pull 25 m → burpee broad jumps 40 m → row 500 m → farmers 100 m → lunges 50 m → 50 wall balls",
      "Steady, controlled pace | Note your weakest station", "Skipping your weak stations",
      "cardio_system quads glute_max lats", "grip front_delt j_hip j_knee j_shoulder"),
    A("Half HYROX simulation", "Run + stations", "A", "4 × (1 km run + station) at race effort",
      "Do the first or last 4 stations in race order | Each preceded by a 1 km run | Time the whole session",
      "Race nutrition and pacing practice", "Starting too fast",
      "cardio_system quads glute_max", RUN, seconds=2700),
    A("Full HYROX simulation", "Run + stations", "A", "8 × (1 km run + station) — every 4–6 weeks",
      "Full race order with 1 km runs between stations | Time each split | Recover well the next day",
      "Pacing: run the first km slower than you think", "Doing this too often",
      "cardio_system quads glute_max lats", RUN, seconds=5400),
  ]),
]

# ----- Tags used by the plan engine and the animations -----

EQUIP_KEYWORDS = [
    ("barbell", ["barbell", "ez bar", "smith", "trap bar"]),
    ("dumbbell", ["dumbbell"]),
    ("kettlebell", ["kettlebell"]),
    ("cable", ["cable"]),
    ("machine", ["machine", "leg press", "pec deck", "hack"]),
    ("band", ["band"]),
    ("bar", ["pull-up bar", "dip bar", "dip station", "pull-up bar or dip"]),
    ("bench", ["bench", "chair"]),
    ("roller", ["foam roller"]),
    ("ball", ["stability ball", "ab wheel", "wrist roller"]),
    ("plates", ["plates", "weight plates", "wedge"]),
    ("gym", ["sled", "skierg", "rowing machine", "rower", "wall ball", "sandbag", "treadmill", "stationary bike",
             "tib bar", "preacher", "back extension", "rack"]),
    ("pool", ["pool", "open water"]),
    ("bike", ["bike", "trainer"]),
    ("bodyweight", ["bodyweight", "none", "wall", "floor", "partner", "towel", "doorway", "outdoors", "track", "hill", "any cardio", "run, ride", "hike"]),
]


def equip_tags(equipment: str):
    e = equipment.lower()
    tags = []
    for tag, words in EQUIP_KEYWORDS:
        if any(w in e for w in words):
            tags.append(tag)
    if not tags:
        tags.append("gym")
    # "Bodyweight or dumbbells", "Barbell or dumbbells": the cheapest option counts
    if " or " in e:
        if "bodyweight" in tags:
            return ["bodyweight"]
        if "dumbbell" in tags:
            return ["dumbbell"]
    return tags


COMPOUND_WORDS = ["press", "squat", "deadlift", "row", "pull-up", "pulldown", "dip", "lunge", "split squat",
                  "hip thrust", "push-up", "romanian", "nordic", "carry", "good morning", "step-up", "thrust", "clean"]
ISOLATION_WORDS = ["raise", "curl", "extension", "fly", "pushdown", "kickback", "shrug", "rotation", "crunch",
                   "plank", "bridge", "abduction", "adduction", "march", "walk", "hold", "vacuum", "bug", "bird dog"]


def is_compound(name: str) -> bool:
    n = name.lower()
    if any(w in n for w in ["leg curl", "leg extension", "calf raise", "lateral raise", "pallof", "reverse nordic"]):
        return False
    return any(w in n for w in COMPOUND_WORDS)


# Animation pattern per exercise (ordered keyword rules, first match wins)
ANIM_RULES = [
    ("floor_stretch", ["butterfly"]),
    ("squat", ["ramp-up"]),
    ("carry", ["pinch"]),
    ("walk", ["march"]),
    ("leg_swing", ["hip cars"]),
    ("calf_raise", ["ankle cars"]),
    ("jumping_jack", ["jumping jack"]),
    ("rear_delt", ["reverse pec", "rear delt"]),
    ("leg_extension", ["reverse nordic"]),
    ("hang", ["dead hang"]),
    ("leg_raise", ["hanging knee", "hanging leg", "knee/leg raise"]),
    ("pullup", ["pull-up", "chin-up", "scapular pull"]),
    ("pulldown", ["pulldown", "straight-arm"]),
    ("sled_push", ["sled push"]),
    ("row", ["sled pull", "door row", "towel door"]),
    ("skierg", ["skierg"]),
    ("erg", ["rowing", "hyrox row", "light row"]),
    ("row", [" row", "row "]),
    ("hinge", ["deadlift", "romanian", "back extension", "good morning", "inchworm"]),
    ("squat_hold", ["deep squat hold", "spanish squat hold"]),
    ("wall_ball", ["wall ball"]),
    ("jump", ["burpee", "jump", "ankle hop", "conditioning circuit", "circuit"]),
    ("lunge", ["lunge", "split squat", "step-up", "cossack", "world's greatest"]),
    ("squat", ["squat", "leg press", "hack"]),
    ("bridge", ["hip thrust", "bridge"]),
    ("push_up", ["push-up", "push-ups"]),
    ("dip", ["dip"]),
    ("bench_press", ["bench press", "dumbbell press", "barbell press", "floor press"]),
    ("fly", ["fly", "pec deck", "doorway pec", "crossover"]),
    ("press_overhead", ["overhead press", "shoulder press", "arnold"]),
    ("lateral_raise", ["lateral raise", "y-raise", "t-raise", "y-t-w", "wall slide"]),
    ("front_raise", ["front raise"]),
    ("rear_delt", ["rear delt", "reverse pec", "face pull", "pull-apart", "reverse fly"]),
    ("rotation", ["external rotation", "internal rotation"]),
    ("leg_curl", ["leg curl", "nordic", "ball leg curl"]),
    ("leg_extension", ["leg extension", "reverse nordic", "sissy", "terminal knee"]),
    ("overhead_ext", ["overhead extension", "overhead cable", "skull", "triceps stretch", "overhead triceps"]),
    ("pushdown", ["pushdown", "kickback"]),
    ("curl", ["curl", "wrist roller"]),
    ("shrug", ["shrug"]),
    ("carry", ["carry", "farmer"]),
    ("calf_raise", ["calf raise", "tibialis", "heel walk", "toe yoga"]),
    ("plank", ["plank", "pallof", "copenhagen"]),
    ("dead_bug", ["dead bug"]),
    ("bird_dog", ["bird dog"]),
    ("crunch", ["crunch", "rollout", "sit-up"]),
    ("twist", ["woodchop", "twist", "thread the needle", "open book", "rotation stretch"]),
    ("abduction", ["abduction", "lateral walk", "adduction", "monster walk", "leg swings (side"]),
    ("leg_swing", ["leg swing"]),
    ("cat_cow", ["cat–cow", "cat-cow", "pelvic tilt"]),
    ("neck", ["neck", "chin tuck", "upper trap stretch"]),
    ("arm_circle", ["circle", "cars", "dislocate"]),
    ("child_pose", ["child"]),
    ("lunge_stretch", ["hip flexor stretch", "couch stretch", "calf stretch", "standing hamstring"]),
    ("quad_stretch", ["quad stretch"]),
    ("hinge_stretch", ["hamstring stretch", "fold"]),
    ("floor_stretch", ["figure-4", "90/90", "butterfly", "happy baby", "knee-to-chest", "supine", "heel slide",
                       "legs up", "foam roll", "knee-to-wall"]),
    ("arm_stretch", ["cross-body", "biceps wall", "wrist", "prayer", "stretch"]),
    ("breathing", ["breathing", "vacuum"]),
    ("swim", ["swim"]),
    ("bike", ["cycling", "bike", "spin", "ride", "brick"]),
    ("walk", ["walk"]),
    ("run", ["run", "jog", "sprint", "stride", "skip", "high knees", "butt kick", "interval", "30/30", "tempo",
             "threshold", "distance", "hill"]),
    ("jumping_jack", ["jumping jack"]),
]

CATEGORY_DEFAULT_ANIM = {"strength": "squat", "cardio": "run", "mobility": "breathing", "warmup": "jumping_jack",
                         "cooldown": "breathing", "race": "run"}


import re


def _has(n, w):
    return re.search(r"(?<![a-z])" + re.escape(w.strip()), n) is not None


def anim_for(name: str, category: str, equip=()) -> str:
    n = name.lower()
    # cardio-type categories: modality wins over strength words
    if category in ("cardio", "race"):
        if _has(n, "swim") or "pool" in equip:
            return "swim"
        if _has(n, "brick run"):
            return "run"
        if _has(n, "ride") or _has(n, "bike") or _has(n, "cycling") or _has(n, "spin") or _has(n, "brick") \
                or ("bike" in equip and not _has(n, "run")):
            return "bike"
        if _has(n, "rowing") or _has(n, "hyrox row"):
            return "erg"
        if _has(n, "walk") and "carry" not in n:
            return "walk"
    for pat, words in ANIM_RULES:
        if any(_has(n, w) for w in words):
            return pat
    return CATEGORY_DEFAULT_ANIM.get(category, "breathing")

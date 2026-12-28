# FitAtlas — engineering specification

> **Retrospective specification.** It turns [intent.md](intent.md) into testable requirements and describes
> FitAtlas v2.1 *as built* (December 2026). It was written after implementation by reading the code. Where
> the code and this document disagree, the code is what shipped, and the difference is a defect in one of
> them that should be raised. The machine-readable source of truth for IDs, status, files and tests is
> [requirements.yaml](requirements.yaml). The generated matrix is [traceability.md](traceability.md).

Status legend: **implemented** (code and evidence in the repository) · **partial** (some of it is built, the rest is said explicitly) · **planned** (not built).

## Functional requirements

| ID | Requirement | Status | Priority |
|---|---|---|---|
| FR-001 | Exercise library browsing (category → group → sub-muscle → exercise) | implemented | MUST |
| FR-002 | Exercise search and reverse muscle lookup | implemented | MUST |
| FR-003 | Exercise detail with muscles, joints, technique and mistakes | implemented | MUST |
| FR-004 | Stylised exercise animations (54 patterns) | implemented | SHOULD |
| FR-005 | Guided timer for timed routines | implemented | SHOULD |
| FR-006 | Favourites and workout history | implemented | SHOULD |
| FR-007 | Profile wizard with a chosen Day 1 | implemented | MUST |
| FR-008 | Personalised workout plan generation (6 goals) | implemented | MUST |
| FR-009 | Equipment and level constraints | implemented | MUST |
| FR-010 | Joint protection | implemented | MUST |
| FR-011 | Endurance and race planning (Ironman, HYROX) | implemented | SHOULD |
| FR-012 | Calorie, macro and micronutrient targets | implemented | MUST |
| FR-013 | Indian sample meal days | implemented | SHOULD |
| FR-014 | Session tracking | implemented | MUST |
| FR-015 | Weight log and trend | implemented | COULD |
| FR-016 | Heart-rate zones | implemented | COULD |
| FR-017 | 3D exercise visualisation | implemented | SHOULD |
| FR-018 | Muscle highlighting and selection | implemented | SHOULD |
| FR-019 | Form check (mistake vs correct form) | implemented | SHOULD |
| FR-020 | Reviewed exercise-to-3D mapping with fallback | implemented | MUST |
| FR-021 | 3D exercise library and availability indicators | implemented | SHOULD |
| FR-022 | Open-source licences screen | implemented | MUST |
| FR-023 | Progress charts | planned | COULD |
| FR-024 | Backup and restore of history | planned | COULD |

## Non-functional requirements

| ID | Requirement | Status | Priority |
|---|---|---|---|
| NFR-001 | Offline availability (no INTERNET permission) | implemented | MUST |
| NFR-002 | Rendering performance | partial — mechanisms built, never measured | SHOULD |
| NFR-003 | Memory management for 3D assets | partial — bounded cache built, never profiled | SHOULD |
| NFR-004 | Data privacy | implemented | MUST |
| NFR-005 | Device compatibility (Android 8+, optional GLES 3) | implemented | MUST |
| NFR-006 | Footprint budgets (APK ≤ 60 MB, 3D ≤ 90 MB) | implemented (ADLC control) | SHOULD |
| NFR-007 | Licence compliance | implemented | MUST |
| NFR-008 | Content integrity and reproducible generation | implemented (ADLC control) | MUST |
| NFR-009 | Accessibility | partial — no audit yet | SHOULD |
| NFR-010 | Deterministic plan generation | implemented (ADLC control) | MUST |
| NFR-011 | CI and supply-chain hygiene | implemented (ADLC control) | MUST |

## Architecture

See [architecture.md](architecture.md) for diagrams. In short: one Android module, MVVM with a manual
`AppContainer`, a single `AppViewModel` exposing `StateFlow`s, Compose screens behind Navigation Compose,
pure-Kotlin engines (`PlanEngine`, `NutritionEngine`), Room for logs, SharedPreferences for the profile, and a
vendored OpenGL ES 3 player for 3D.

### Component responsibilities

| Component | Responsibility | Must not |
|---|---|---|
| `ContentRepository` | Parse `fitness_content.json`; index categories, groups, sub-muscles, exercises; search; reverse lookup | Write data; depend on Android UI |
| `PlanEngine` | Deterministic plan from a `Profile`: weeks, sessions, items, schemes, deloads, phases | Use randomness, the clock (except explicit `today` parameters) or I/O |
| `NutritionEngine` | BMR, burn, targets, macros, micros, sample meal days | Recommend below the calorie floors |
| `ProfileStore` | Persist the `Profile` (SharedPreferences) | Store anything off-device |
| `local.Database` | Favourites, set logs, weights (Room, version 2) | Drop data on upgrade (migrations only) |
| `ThreeDRepository` / `ThreeDIndex` | Device support check; read map and catalogue; give the player its library | Guess clips by name; download anything |
| Vendored player | Load clips, rigs, skins, equipment; GPU skinning; gestures; muscle and mistake display | Be edited without a `FitAtlas:` marker and a THIRD_PARTY_NOTICES entry |
| `AppViewModel` | Expose state flows; coordinate repositories; background work on `Dispatchers.IO` | Hold Android views or contexts beyond the application |
| Compose screens | Render state; send user events to the view model | Contain business rules (plan or nutrition logic) |

## Data models

| Model | Kind | Key fields |
|---|---|---|
| `FitnessContent` → `Category` → `Group` → `SubGroup` → `Exercise` | JSON (kotlinx.serialization) | `Exercise`: id, name, equipment, level, prescription, steps, cues, mistakes, primary, secondary, equip, compound, anim, seconds?, plan? |
| `BodyPart` | JSON | id, name, type (MUSCLE · JOINT · SYSTEM) |
| `Profile` | SharedPreferences | age, gender, height, weight, goal, level, daysPerWeek, minutesPerSession, equipment, cardio, diet, injuries, raceWeeks, planStartEpochDay |
| `PlanWeek` / `PlanSession` / `PlanItem` | In memory (derived) | item: exerciseId, detail ("N × lo–hi" or timed), restSec, repsHigh, strength, caution |
| `FavoriteEntity`, `LogEntity`, `WeightEntity` | Room tables (schema v2) | logs: exercise, sets, reps, weight, time; weights: date, kg |
| `ThreeDMapFile`, `ClipInfo` | JSON in `assets/3d` | map: exercise id → {clip, match}; clip: id, name, muscles[share], mistakes, frames, fps |

## User workflows

1. **First launch.** Onboarding wizard (7 steps) → choose Day 1 → Plan summary → Today (countdown until Day 1).
2. **Train today.** Today → Start session → warm-up routine (timer) → exercises (log sets, open 3D, back) → mark complete.
3. **Learn an exercise.** Library → category → group → sub-muscle → exercise → 3D model / animation, targets, technique.
4. **Find by muscle.** Search or body-part screen → exercises that work it as primary or secondary.
5. **Nutrition.** Nutrition tab → targets, how they're calculated, sample day A/B for the chosen diet.
6. **Progress.** Me → weight log and trend, history, favourites, settings, open-source licences.

## Navigation

String routes in `ui/AppRoot.kt`. Tabs: `today` (start destination), `plan`, `library`, `nutrition`, `me`.
Other routes: `onboarding`, `search`, `favorites`, `history`, `settings`, `session/{week}/{day}`,
`category/{id}`, `group/{id}`, `sub/{id}`, `exercise/{id}`, `bodypart/{id}`, `timer/{mode}/{id}`, `library3d`, `viewer3d/{target}`,
`licenses`. Tab switches go through `Nav.tab()`. Today is reached with `popBackStack(TODAY)` so it can always be
reached from any tab (fix from v2.0).

## Exercise library

264 exercises in 6 categories (Muscle Building 115, Cardio 18, Mobility 37, Warm-up 38, Cool-down 29,
Endurance & Race 27) referencing 54 body parts. Every exercise has steps, cues, mistakes, at least one primary
target, equipment tags from the generator vocabulary and an animation pattern. The content is generated: edit
`tools/content/*.py` and regenerate; never hand-edit the JSON (NFR-008).

## Personalised workout plans

- Program length: 12 weeks; Ironman: `raceWeeks` clamped to 8–40 and never past race week (FR-011).
- Every week has 7 days, of which exactly `daysPerWeek` are training sessions (FR-008).
- Strength sessions take 4–9 exercises depending on minutes per session. Compound lifts come first.
- Schemes by goal and level (for example muscle/compound 4 × 6–10, 120 s rest; beginners get one set fewer, minimum 2).
- Every fifth week is a deload with about 60% of the sets (except Ironman, which uses its own phases and taper).
- Equipment: gym = everything; dumbbells = dumbbell, bodyweight, band, bench, bar, kettlebell, ball, roller, plates;
  bodyweight = bodyweight, bench, roller. Beginners never get Advanced exercises (FR-009).
- Joints to protect: prefer a safe alternative from the same sub-muscle; otherwise flag the item `caution` (FR-010).
- Plans are deterministic (NFR-010).

## Nutrition calculations

BMR by Mifflin-St Jeor; activity factor 1.2 + 0.06 × weekly training hours (max 1.9); goal adjustment
(fat loss about −20%, muscle about +10%). Calorie floors are 1500 kcal for men and 1200 for women, and never
below BMR for fat loss. Protein in g/kg (a reference weight is used when BMI > 30). Fat is at least 0.8 g/kg and
at least 25% of kcal; carbohydrates fill the rest. There are 14 micronutrient targets (NIH DRI) with Indian food
sources, and two scaled sample days of four meals for each diet (FR-012, FR-013).

## Cardio and endurance planning

Cardio sessions are chosen by goal and cardio access (run, bike, pool, gym machines): Zone 2, tempo, intervals,
VO2 max, HIIT capped by level. Ironman phases are Base → Build → Peak → Taper toward race week. HYROX mixes
running with station work and adds full simulations from week 4 for non-beginners.

## Workout tracking

Sessions show each item's sets × reps and rest. Users log sets (reps, weight) to Room, see a suggested load,
and mark the session complete. Logs are keyed by session so leaving and returning keeps them (FR-014).

## 3D exercise rendering

- Player: vendored OpenGL ES 3.0 code (`GLSurfaceView`, render when dirty, GPU skinning with a texture
  fallback). It loads one clip at a time on a background thread and releases the previous clip's buffers.
- Controls (FitAtlas UI): play/pause, speed 0.25×/0.5×/0.75×/1×, male/female, full screen, muscle chips,
  form-check chips (mistake → correct form → off). Drag rotates the model 360° and pinch zooms; there is no
  free panning (FR-017–FR-019).
- Theme follows the app (dark/light), and the accent colour follows the exercise category.

## Exercise mapping

`tools/three_d/mapping.py` is the reviewed source of truth: FitAtlas id → (clip id, "exact" | "variant").
`sync_assets.py` writes `assets/3d/fitatlas_map.json`, a trimmed `catalog.json`, and only the clips, rigs,
skins and equipment those clips need. Rules (FR-020):

- A clip is mapped only if it shows the same movement. "variant" means the same movement with one of the listed
  equipment options. Name similarity alone never counts.
- Strength mappings must share a primary muscle with the clip (checked by `ThreeDIndexTest` and `MAP-11`).
- The app map must equal `mapping.py` (`MAP-04`). Coverage must not drop below 69% (gate `G-COVERAGE-3D`).
- Unmapped exercises show the 2D animation with the note "No 3D model for this exercise yet".

## Offline functionality

All content, animations and 3D assets are bundled. There are no network APIs, no INTERNET permission, and no
downloads (NFR-001). Builds can include all 680 clips with `sync_assets.py --all`. This is a build-time
choice, not a runtime download.

## Error handling

| Situation | Behaviour |
|---|---|
| 3D assets missing or JSON malformed | `ThreeDRepository.load()` returns an empty index; the app behaves as if no exercise has 3D |
| Clip fails to load | Viewer shows "3D model couldn't load" with "Show animation instead" |
| Device without OpenGL ES 3.0 | 3D entry points show an explanation; 2D animations are used |
| Unknown route target (for example a removed exercise id) | `NotFound` screen with back navigation |
| Content generator finds an unknown body part | Generator exits with code 1 and writes nothing |
| Database upgrade 1 → 2 | `MIGRATION_1_2` creates the weights table; existing logs are kept |

## Device compatibility

minSdk 26 (Android 8.0), targetSdk 35. `uses-feature glEsVersion 0x00030000 required=false`.
`Surface.setFrameRate` (API 30) is only called behind `SDK_INT >= 30` (NFR-005).

## Acceptance

Acceptance criteria per requirement are in [requirements.yaml](requirements.yaml) and rendered in
[traceability.md](traceability.md). A change is accepted when:

1. the requirements it touches still validate (`python tools/adlc/requirements.py`);
2. their listed tests pass (Gradle JUnit and pytest);
3. the quality gate passes (`python tools/adlc/run_adlc.py`);
4. an independent review ([reviewer.md](reviewer.md)) reports no unresolved CRITICAL or HIGH finding;
5. manual checks listed for "manual" or "mixed" requirements have been done on a device for UI changes.

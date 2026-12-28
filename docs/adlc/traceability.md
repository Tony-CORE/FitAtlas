# Requirements traceability matrix

> **Generated file** from `docs/adlc/requirements.yaml` by `python tools/adlc/requirements.py --matrix`. Do not edit by hand.
> Requirements marked *retrospective* were reconstructed from the existing code in December 2026; *adlc* rows are controls added with the ADLC framework.

| ID | Requirement | Priority | Status | Origin | Verification | Source files | Tests |
|---|---|---|---|---|---|---|---|
| FR-001 | Exercise library browsing | MUST | implemented | retrospective | automated | `ContentRepository.kt`<br>`Models.kt`<br>`HomeScreen.kt`<br>`BrowseScreens.kt`<br>`fitness_content.json`<br>`build_content.py` | `EnginesTest::contentIsConsistent`<br>`ContentRepositoryTest::everyExerciseIsReachableFromItsGroup`<br>`test_content::test_real_content_passes_evaluation` |
| FR-002 | Exercise search and reverse muscle lookup | MUST | implemented | retrospective | automated | `ContentRepository.kt`<br>`SearchScreens.kt` | `ContentRepositoryTest::searchRanksNameMatchesFirst`<br>`ContentRepositoryTest::searchIsCaseAndWhitespaceInsensitive`<br>`ContentRepositoryTest::blankOrUnknownQueriesReturnNothing`<br>`ContentRepositoryTest::reverseLookupSeparatesPrimaryAndSecondary` |
| FR-003 | Exercise detail with muscles, joints and technique | MUST | implemented | retrospective | mixed | `ExerciseDetailScreen.kt` | `test_content::test_missing_field_is_detected` |
| FR-004 | Stylised exercise animations | SHOULD | implemented | retrospective | mixed | `ExerciseAnimation.kt`<br>`AnimationPatterns.kt`<br>`patterns.py`<br>`gen_kotlin.py` | `EnginesTest::contentIsConsistent`<br>`test_content::test_animation_without_pattern_is_detected` |
| FR-005 | Guided timer for timed routines | SHOULD | implemented | retrospective | mixed | `TimerScreen.kt` | `test_content::test_plan_seconds_mismatch_is_detected` |
| FR-006 | Favourites and workout history | SHOULD | implemented | retrospective | manual | `Database.kt`<br>`UserScreens.kt` | — |
| FR-007 | Profile wizard with a chosen Day 1 | MUST | implemented | retrospective | mixed | `OnboardingScreen.kt`<br>`ProfileStore.kt`<br>`PlanEngine.kt` | `EnginesTest::currentWeekAndDates` |
| FR-008 | Personalised workout plan generation | MUST | implemented | retrospective | automated | `PlanEngine.kt`<br>`PlanScreens.kt` | `EnginesTest::everyPlanCombinationIsValid`<br>`PlanExportTest::exportPlansAndCheckDeterminism`<br>`test_plans_eval::test_real_export_passes` |
| FR-009 | Equipment and level constraints | MUST | implemented | retrospective | automated | `PlanEngine.kt` | `test_plans_eval::test_equipment_violation_detected`<br>`test_plans_eval::test_beginner_advanced_detected`<br>`PlanExportTest::exportPlansAndCheckDeterminism` |
| FR-010 | Joint protection | MUST | implemented | retrospective | automated | `PlanEngine.kt` | `EnginesTest::injuredJointsAreAvoidedWhenPossible`<br>`test_plans_eval::test_unflagged_injury_detected`<br>`test_plans_eval::test_needless_caution_detected` |
| FR-011 | Endurance and race planning | SHOULD | implemented | retrospective | automated | `PlanEngine.kt` | `EnginesTest::currentWeekAndDates`<br>`EnginesTest::everyPlanCombinationIsValid` |
| FR-012 | Calorie, macro and micronutrient targets | MUST | implemented | retrospective | automated | `NutritionEngine.kt`<br>`NutritionScreen.kt` | `EnginesTest::nutritionTargetsAreSafeAndConsistent`<br>`EnginesTest::mifflinStJeorMatchesReference` |
| FR-013 | Indian sample meal days | SHOULD | implemented | retrospective | automated | `NutritionEngine.kt` | `EnginesTest::nutritionTargetsAreSafeAndConsistent` |
| FR-014 | Session tracking | MUST | implemented | retrospective | mixed | `PlanScreens.kt`<br>`Database.kt` | `test_plans_eval::test_bad_prescription_detected` |
| FR-015 | Weight log and trend | COULD | implemented | retrospective | manual | `MeScreen.kt`<br>`Database.kt` | — |
| FR-016 | Heart-rate zones | COULD | implemented | retrospective | manual | `ProfileStore.kt`<br>`UserScreens.kt` | — |
| FR-017 | 3D exercise visualisation | SHOULD | implemented | retrospective | mixed | `Exercise3DViewer.kt`<br>`ThreeDScreens.kt`<br>`ExercisePlayer.kt`<br>`ThreeDRepository.kt` | `ThreeDIndexTest::everyClipHasBothModelsTheirRigAndEquipment`<br>`test_3d_assets::test_minimal_world_passes` |
| FR-018 | Muscle highlighting and selection | SHOULD | implemented | retrospective | mixed | `Exercise3DViewer.kt`<br>`Skin.kt` | `ThreeDIndexTest::catalogueHasMusclesAndMistakesForEveryClip` |
| FR-019 | Form check (mistake vs correct form) | SHOULD | implemented | retrospective | mixed | `Exercise3DViewer.kt` | `ThreeDIndexTest::catalogueHasMusclesAndMistakesForEveryClip` |
| FR-020 | Reviewed exercise-to-3D mapping with fallback | MUST | implemented | retrospective | automated | `mapping.py`<br>`sync_assets.py`<br>`ThreeDIndex.kt`<br>`ExerciseDetailScreen.kt` | `ThreeDIndexTest::strengthClipsWorkTheExercisesPrimaryMuscles`<br>`ThreeDIndexTest::unknownOrUnbundledExercisesHaveNoModel`<br>`test_3d_mapping::test_real_mapping_passes_evaluation`<br>`test_3d_mapping::test_duplicate_key_is_detected`<br>`test_3d_mapping::test_muscle_mismatch_is_detected` |
| FR-021 | 3D exercise library and availability indicators | SHOULD | implemented | retrospective | mixed | `ThreeDScreens.kt`<br>`Components.kt`<br>`PlanScreens.kt` | `Filter3DTest::muscleFilterOnlyKeepsClipsWorkingThatMuscle`<br>`Filter3DTest::equipmentAndCategoryFiltersCombine`<br>`Filter3DTest::searchMatchesNameAndMuscle` |
| FR-022 | Open-source licences screen | MUST | implemented | retrospective | automated | `ThreeDScreens.kt`<br>`THIRD_PARTY_NOTICES.md` | `ThreeDIndexTest::licencesShipWithTheAssets`<br>`test_3d_assets::test_missing_gym_licence_is_detected` |
| FR-023 | Progress charts | COULD | planned | retrospective | manual | — | — |
| FR-024 | Backup and restore of history | COULD | planned | retrospective | manual | — | — |
| NFR-001 | Offline availability | MUST | implemented | retrospective | automated | `AndroidManifest.xml`<br>`ThreeDRepository.kt` | `test_repo_policies::test_manifest_has_no_internet_permission`<br>`test_repo_policies::test_app_code_has_no_network_calls` |
| NFR-002 | Rendering performance | SHOULD | partial | retrospective | manual | `ExercisePlayerView.kt`<br>`Stage.kt` | — |
| NFR-003 | Memory management for 3D assets | SHOULD | partial | retrospective | manual | `ExerciseLibrary.kt`<br>`Stage.kt` | — |
| NFR-004 | Data privacy | MUST | implemented | retrospective | automated | `Database.kt`<br>`ProfileStore.kt`<br>`SECURITY.md` | `test_repo_policies::test_manifest_has_no_internet_permission`<br>`test_repo_policies::test_no_analytics_or_tracking_dependencies` |
| NFR-005 | Device compatibility | MUST | implemented | retrospective | mixed | `build.gradle.kts`<br>`AndroidManifest.xml`<br>`ThreeDRepository.kt`<br>`ExercisePlayerView.kt` | `test_repo_policies::test_gles_feature_optional_and_min_sdk` |
| NFR-006 | Footprint budgets | SHOULD | implemented | adlc | automated | `performance_monitor.py`<br>`quality_gates.yaml`<br>`asset-manifest.json` | `test_monitoring::test_integrity_detects_changed_asset`<br>`test_monitoring::test_quality_gate_fails_on_failed_checks` |
| NFR-007 | Licence compliance | MUST | implemented | retrospective | automated | `THIRD_PARTY_NOTICES.md`<br>`LICENSE.txt` | `ThreeDIndexTest::licencesShipWithTheAssets`<br>`test_repo_policies::test_no_talktofit_branding_in_ui_strings` |
| NFR-008 | Content integrity and reproducible generation | MUST | implemented | adlc | automated | `build_content.py`<br>`evaluate_content.py` | `test_content_generation::test_generator_reproduces_bundled_content`<br>`test_content_generation::test_generator_rejects_unknown_body_part`<br>`test_content::test_duplicate_id_is_detected` |
| NFR-009 | Accessibility | SHOULD | partial | retrospective | manual | `Exercise3DViewer.kt` | — |
| NFR-010 | Deterministic plan generation | MUST | implemented | adlc | automated | `PlanEngine.kt` | `PlanExportTest::exportPlansAndCheckDeterminism` |
| NFR-011 | CI and supply-chain hygiene | MUST | implemented | adlc | automated | `build-apk.yml`<br>`adlc-validation.yml`<br>`dependabot.yml` | `test_repo_policies::test_workflows_least_privilege_and_pinned`<br>`test_repo_policies::test_no_secrets_in_repository` |

## Acceptance criteria

**FR-001 Exercise library browsing**
- Every exercise is reachable from exactly one category/group (and target where the group has targets).
- Exercise ids are unique and every exercise has at least one primary target.

**FR-002 Exercise search and reverse muscle lookup**
- Name matches rank above group, muscle or equipment matches.
- Blank queries return no results; matching is case- and whitespace-insensitive.

**FR-003 Exercise detail with muscles, joints and technique** — manual check: Open any exercise; confirm targets, steps, cues and mistakes are shown.
- Required fields (steps, cues, mistakes, primary, secondary, equipment, level) are present for every exercise.

**FR-004 Stylised exercise animations** — manual check: Open exercises of each category and watch the animation loop.
- Every exercise's anim value names an existing pattern.

**FR-005 Guided timer for timed routines** — manual check: Start "Quick warm-up"; confirm steps advance and the total time matches.
- A routine's total seconds equal the sum of its steps.

**FR-006 Favourites and workout history** — manual check: Favourite an exercise and log a set; reopen the app and check Favourites and History.
- Favourites and logs survive an app restart.

**FR-007 Profile wizard with a chosen Day 1** — manual check: Complete the wizard choosing "Tomorrow"; Today shows a countdown, then Day 1.
- Week and day numbers are counted from the chosen Day 1, not from the calendar week.

**FR-008 Personalised workout plan generation**
- Every week has 7 days with exactly daysPerWeek training sessions.
- Every plan item references a real exercise; warm-up and cool-down routines exist.
- The same profile always produces the same plan.

**FR-009 Equipment and level constraints**
- Plan evaluation checks PLAN-03 and PLAN-04 pass for all exported profiles.

**FR-010 Joint protection**
- No strength item loads a protected joint without the caution flag.
- A caution item is only chosen when no safe, allowed alternative remains in its sub-muscle.

**FR-011 Endurance and race planning**
- The current week of an Ironman plan never exceeds the race week.

**FR-012 Calorie, macro and micronutrient targets**
- Calories never fall below 1500 (male) / 1200 (female); macros add up to the calorie target within 10%.
- BMR matches the Mifflin-St Jeor reference values.

**FR-013 Indian sample meal days**
- Each sample day has 4 meals and stays within 60–160% of the calorie target.

**FR-014 Session tracking** — manual check: Open today's session, log two sets, leave and return; the sets are still there.
- Prescriptions are "N × lo–hi" (or timed) with 1–6 sets, reps ≤ 30 and rest 30–180 s.
- Logged sets persist in the local database.

**FR-015 Weight log and trend** — manual check: Add two weights on different days; the trend updates.
- Database migration 1→2 adds the weights table without losing existing logs.

**FR-016 Heart-rate zones** — manual check: Set age 30 in Settings; max HR shows 187 BPM.
- Estimated max HR = round(208 − 0.7 × age) unless overridden.

**FR-017 3D exercise visualisation** — manual check: Open "Incline dumbbell press"; rotate, zoom, change speed and model.
- Every bundled clip has male and female files with their rig and equipment.
- Rendering, gestures and speed control are verified manually on a device (no instrumented UI test).

**FR-018 Muscle highlighting and selection** — manual check: Tap "Chest" on the incline press; only the chest stays highlighted.
- Every bundled clip lists its muscles.

**FR-019 Form check (mistake vs correct form)** — manual check: Tap a mistake chip, tap again; the label switches to "Correct form".
- Every bundled clip lists at least one mistake.

**FR-020 Reviewed exercise-to-3D mapping with fallback**
- Every strength mapping shares at least one primary muscle with its clip.
- The app's fitatlas_map.json equals tools/three_d/mapping.py.
- 3D coverage does not fall below 69%.

**FR-021 3D exercise library and availability indicators** — manual check: From a plan session open 3D and press back; logged sets are unchanged.
- Filters combine (AND) and search matches names and clip muscles.

**FR-022 Open-source licences screen**
- The licence texts ship inside assets/3d, with gym3d-LICENSE.txt next to the gym meshes.

**FR-023 Progress charts** — manual check: Not implemented (README roadmap).
- Charts read from the existing local workout logs; no network.

**FR-024 Backup and restore of history** — manual check: Not implemented (README roadmap).
- Backup is a user-chosen local file; no cloud service.

**NFR-001 Offline availability**
- The merged manifest has no android.permission.INTERNET.
- App source contains no HTTP client or URL connection.

**NFR-002 Rendering performance** — manual check: Play a clip at 1× on a mid-range phone; motion is smooth. No benchmark exists yet.
- Planned: a Macrobenchmark frame-timing run (see test-strategy.md) before claiming a frame-time target.

**NFR-003 Memory management for 3D assets** — manual check: Open ten 3D exercises in a row; the app does not slow down or crash. Memory not profiled.
- The cache is bounded (24 MB) and never caches clips.

**NFR-004 Data privacy**
- No analytics, crash-reporting or tracking dependency in Gradle files.

**NFR-005 Device compatibility** — manual check: Install on an Android 8–10 device; 3D works or shows the unsupported message.
- uses-feature glEsVersion 0x00030000 has required="false"; minSdk is 26.
- Surface.setFrameRate (API 30) is only called behind an SDK check.

**NFR-006 Footprint budgets**
- Gates G-APK-BUDGET, G-ASSET-BUDGET and G-ASSET-INTEGRITY pass in CI.

**NFR-007 Licence compliance**
- The licence texts are present; UI strings never show the TalktoFit name.

**NFR-008 Content integrity and reproducible generation**
- Regenerating the content gives a byte-identical file.

**NFR-009 Accessibility** — manual check: Use TalkBack on the 3D viewer; play, speed and model buttons are announced.
- Planned: TalkBack pass over every screen and Compose semantics tests.

**NFR-010 Deterministic plan generation**
- Generating every exported week twice gives identical JSON.

**NFR-011 CI and supply-chain hygiene**
- Every workflow declares top-level permissions with contents read; new workflows pin actions to commit SHAs.

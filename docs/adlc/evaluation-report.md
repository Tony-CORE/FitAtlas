# FitAtlas evaluation report (snapshot)

> **Generated file.** Snapshot produced by `python tools/adlc/run_adlc.py --snapshot` on the commit below.
> CI regenerates the live version on every run (artifact `adlc-reports`). Do not edit by hand.

- Generated: 2026-12-28T19:54:21+00:00
- Commit: `c53dbb3417e9`
- **Overall score: 100.0** (weighted over measured domains: content 35%, 3d_mapping 35%, plans 30%)

## Summary

| Domain | Score | Checks | Passed | Failed | Warnings |
|---|---|---|---|---|---|
| content | 100.0 | 15 | 15 | 0 | 0 |
| 3d_mapping | 100.0 | 13 | 12 | 0 | 1 |
| plans | 100.0 | 11 | 11 | 0 | 0 |
| **total** | **100.0** | 39 | 38 | 0 | 1 |

## Tests

| Suite | Tests | Passed | Failed | Skipped | Time |
|---|---|---|---|---|---|
| Pytest (Python tooling) | 89 | 89 | 0 | 0 | 2.85s |
| Gradle JUnit (Kotlin) | 26 | 26 | 0 | 0 | 1.99s |

## Requirements

- 35 requirements: implemented 30, partial 3, planned 2
- Validation: passed (0 error(s), 3 warning(s))

## Footprint

- APK: 41.48 MB (budget 60 MB)
- 3D assets: 72.59 MB in 686 files (budget 90 MB)
- Runtime rendering / memory: not measured

## content

Coverage: `{"exercises": 264, "body_parts": 54, "by_category": {"strength": 115, "cardio": 18, "mobility": 37, "warmup": 38, "cooldown": 29, "race": 27}}`

| Check | Category | Status | Items | Findings |
|---|---|---|---|---|
| CONTENT-01 Every exercise has all required fields with the right types | required_fields | PASS | 264 | 0 |
| CONTENT-02 Exercise level is Beginner, Intermediate or Advanced | required_fields | PASS | 264 | 0 |
| CONTENT-03 Steps and cues are non-empty | required_fields | PASS | 264 | 0 |
| CONTENT-04 Identifiers are lower-case slugs with category/group prefixes | identifiers | PASS | 264 | 0 |
| CONTENT-05 Body-part entries have an id, a name and a known type | identifiers | PASS | 54 | 0 |
| CONTENT-06 Every exercise has at least one primary target | muscle_references | PASS | 264 | 0 |
| CONTENT-07 Primary and secondary targets reference known body parts | muscle_references | PASS | 264 | 0 |
| CONTENT-08 Equipment tags come from the generator's vocabulary | equipment_references | PASS | 264 | 0 |
| CONTENT-09 Equipment tags match the equipment text (generator rule) | equipment_references | PASS | 264 | 0 |
| CONTENT-10 Exercise ids are unique | duplicates | PASS | 264 | 0 |
| CONTENT-11 Category, group and target ids are unique | duplicates | PASS | 87 | 0 |
| CONTENT-12 Exercise ids start with their parent target/group id | category_relationships | PASS | 264 | 0 |
| CONTENT-13 Group ids start with their category id | category_relationships | PASS | 43 | 0 |
| CONTENT-14 Animation names exist in tools/anim/patterns.py | category_relationships | PASS | 264 | 0 |
| CONTENT-15 Timed routines: seconds equals the sum of their plan steps | category_relationships | PASS | 17 | 0 |

## 3d_mapping

Coverage: `{"mapped": 184, "total": 264, "percent": 69.7, "exact": 145, "variant": 39, "unsupported": 80, "distinct_clips": 142, "bundled_clips": 142, "asset_files": 686, "by_category": {"cardio": {"mapped": 10, "total": 18}, "cooldown": {"mapped": 8, "total": 29}, "mobility": {"mapped": 20, "total": 37}, "race": {"mapped": 18, "total": 27}, "strength": {"mapped": 103, "total": 115}, "warmup": {"mapped": 25, "total": 38}}}`

| Check | Category | Status | Items | Findings |
|---|---|---|---|---|
| MAP-01 Every mapped id is a real FitAtlas exercise | references | PASS | 184 | 0 |
| MAP-02 Every mapped clip exists in the bundled catalogue | references | PASS | 184 | 0 |
| MAP-03 Match quality is 'exact' or 'variant' | references | PASS | 184 | 0 |
| MAP-04 assets/3d/fitatlas_map.json equals tools/three_d/mapping.py | references | PASS | 184 | 0 |
| MAP-05 Each clip has male and female files, its rig and its equipment | assets | PASS | 284 | 0 |
| MAP-06 Clip headers are valid TTF1 and use the rig of their own model (male/female) | assets | PASS | 284 | 0 |
| MAP-07 Skins and licence files ship with the assets | assets | PASS | 4 | 0 |
| MAP-08 No unreferenced asset files (APK size) | assets | PASS | 686 | 0 |
| MAP-09 No duplicate keys in mapping.py (Python would silently drop one) | duplicates | PASS | 184 | 0 |
| MAP-10 Exercises that share a clip work the same muscles | duplicates | WARN | 29 | 2 |
| MAP-11 Strength clips work at least one primary muscle of the exercise | muscle_compatibility | PASS | 103 | 0 |
| MAP-12 Unmapped exercises have no entry in the app map | unsupported_handling | PASS | 80 | 0 |
| MAP-13 Catalogue contains only bundled clips with muscles and mistakes | unsupported_handling | PASS | 142 | 0 |

Findings:

- **MAP-10** (warn): clip 'parallel-bar-dips' is shared by exercises with different muscles: ['strength__chest__lower_chest__chest_dip', 'strength__triceps__triceps_lateral__bench_parallel_bar_dip_upright']
- **MAP-10** (warn): clip 'hanging-knee-raises' is shared by exercises with different muscles: ['strength__core__rectus_abdominis__hanging_knee_leg_raise', 'strength__hips_adductors__hip_flexors__hanging_knee_raise_hip_flexor_focus']

## plans

Coverage: `{"profiles": 216, "weeks": 648, "strength_items": 6372, "flagged_caution": 1950, "by_goal": {"FAT_LOSS": 36, "MUSCLE": 36, "FITNESS": 36, "AEROBIC": 36, "IRONMAN": 36, "HYROX": 36}}`

| Check | Category | Status | Items | Findings |
|---|---|---|---|---|
| PLAN-01 Every plan item references a real exercise | references | PASS | 8226 | 0 |
| PLAN-02 Warm-up and cool-down routines exist | references | PASS | 5184 | 0 |
| PLAN-03 Strength items only use equipment the profile has | equipment | PASS | 6372 | 0 |
| PLAN-04 Beginners never get Advanced strength exercises | difficulty | PASS | 6372 | 0 |
| PLAN-05 Strength items loading a protected joint are flagged 'caution' | joint_restrictions | PASS | 3186 | 0 |
| PLAN-06 A 'caution' item is only used when its sub-muscle has no safe, allowed alternative left in the session | joint_restrictions | PASS | 1950 | 0 |
| PLAN-07 Strength prescriptions parse as 'N × lo–hi' (or timed) within safe ranges | sets_reps | PASS | 6372 | 0 |
| PLAN-08 Rest periods are between 30 and 180 seconds | sets_reps | PASS | 6372 | 0 |
| PLAN-09 Every week has 7 days and exactly daysPerWeek training sessions | consistency | PASS | 648 | 0 |
| PLAN-10 Training sessions are not empty and have no repeated exercise | consistency | PASS | 2592 | 0 |
| PLAN-11 Week 5 (deload) never prescribes more sets than week 1 | consistency | PASS | 216 | 0 |

## Scoring method

Each domain score is a weighted pass rate over its check categories (weights in each evaluator; a warning
counts as passing but is listed). The overall score is the weighted mean of measured domains only. Runtime
rendering performance and memory are not scored because no on-device benchmark runs in this pipeline.

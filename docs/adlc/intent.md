# FitAtlas — product intent

> **Retrospective document.** Reconstructed in December 2026 from the README, the feature requests
> that drove v1.0–v2.1, and the shipped code. It explains why FitAtlas exists and what it optimises for.
> It was not written before the app was built. Requirement IDs refer to [spec.md](spec.md) and
> [requirements.yaml](requirements.yaml).

## Problem statement

Most workout apps fall into two groups. Some are trackers that assume you already know what to train.
The others are coaching services that need an account, a subscription and a network connection, and they
collect your body and health data. Neither explains *which part* of a muscle an exercise trains. Neither
lets a home or bodyweight trainee get a plan that respects their equipment and their sore knee. And
neither works on a phone with no signal in the gym basement.

## Product vision

A personal, offline fitness atlas. You pick a muscle down to the sub-muscle (upper chest, long head of the
triceps, brachioradialis) or a cardio goal, and get exercises that train exactly that, each with technique,
the muscles and joints it loads, and a visual demonstration. It then turns your goal, schedule, equipment
and injuries into a structured plan with matching nutrition targets. Everything runs on the phone.

## Target users

- **The owner first**, as a self-directed trainee who wants to understand what each exercise does.
- Gym and home trainees (dumbbells or bodyweight only) who want a structured plan without a subscription.
- Endurance athletes preparing for an Ironman or HYROX who also want strength and mobility.
- Indian users who want meal ideas from familiar foods, vegetarian or not.

## User pain points

| Pain point | How FitAtlas responds |
|---|---|
| "I don't know which exercise hits the upper chest vs the lower chest." | Muscle → sub-muscle → exercise drill-down; primary/secondary muscles and joints on every exercise (FR-001, FR-003). |
| "I can't see the movement from the text." | Stylised animation for every exercise; realistic 3D model for 184 of them, with slow motion and muscle focus (FR-004, FR-017, FR-018). |
| "I do it wrong without noticing." | Common mistakes listed per exercise; 3D form check shows the mistake and then the correct form (FR-019). |
| "Plans assume a full gym and healthy joints." | Plans respect equipment, level and joints to protect (FR-009, FR-010). |
| "Apps want an account and my data." | No account, no network, data stays on the phone (NFR-001, NFR-004). |
| "Calorie apps ignore Indian food." | Indian sample meal days for veg/egg/non-veg/vegan (FR-013). |

## Core product objectives

1. Explain every exercise at the sub-muscle level, with muscles, joints, technique and mistakes.
2. Generate a safe, structured plan from a short profile, starting on a day the user chooses.
3. Give calorie, macro and micronutrient targets with practical food examples.
4. Track sessions, sets and body weight locally.
5. Show movements visually: 2D for everything, 3D where a correct model exists.

## Business and technical goals

- A portfolio-quality, open-source Android project (MIT) that the owner can explain end to end.
- Modern Android stack (Kotlin, Compose, Material 3, Room, MVVM) with logic that can be tested without a device.
- Reproducible content: data is generated from Python sources, not edited by hand.
- Free to run: no servers, no paid APIs, no keys.

## Functional scope

In scope (implemented in v2.1): exercise library and search, exercise detail, 2D animations, guided timer,
favourites and history, profile wizard with Day 1, plan generation for six goals, equipment/level/joint rules,
Ironman and HYROX periodisation, nutrition targets and Indian meals, session tracking, weight log, heart-rate
zones, 3D viewer with muscle focus and form check, 3D library, open-source licences screen. See the
functional requirements FR-001 to FR-022.

## Non-functional objectives

- **Offline-first.** Everything works in flight mode. The app asks for no INTERNET permission (NFR-001).
- **Privacy.** No account, no analytics, no crash reporting, no cloud backup service. Data lives in Room and
  SharedPreferences on the device (NFR-004).
- **Accessibility.** Readable Material typography; controls have content descriptions. A full TalkBack audit is
  still planned (NFR-009, partial).
- **Performance.** Smooth UI on mid-range phones. The 3D player renders on demand and loads off the main thread.
  Frame time hasn't been measured yet (NFR-002, partial). The memory cache is bounded (NFR-003, partial).
- **Compatibility.** Android 8.0+. 3D needs OpenGL ES 3.0 and is optional (NFR-005).
- **Footprint.** APK ≤ 60 MB, 3D assets ≤ 90 MB (NFR-006).
- **Trustworthy content.** Generated, validated, reproducible (NFR-008). Plans are deterministic (NFR-010).
- **Licence compliance** for every third-party asset (NFR-007).

## Offline-first philosophy

The phone is the product. Content, animations and 3D assets are bundled. Calculations (plans, nutrition) are
pure functions that run locally. Not having a network is a feature: nothing to sign into, nothing that stops working
when a server goes away, and nothing that can leak. The cost is APK size (41.5 MB with 3D), which is accepted
and budgeted. On-demand downloads were rejected for v2.1 because they would need the INTERNET permission.

## Privacy requirements

- No personal data leaves the device. There are no network calls in app code (enforced by a test).
- No third-party SDKs that collect data (enforced by a test on the Gradle files).
- Health-related inputs (weight, injuries) are used only for local calculations.
- Android backup is allowed (`allowBackup="true"`). That's a documented trade-off in [SECURITY.md](../../SECURITY.md).

## Accessibility

Material 3 components and typography; content descriptions and selected state on the 3D controls; colour is
never the only signal (labels accompany colour chips). Planned: a TalkBack pass over every screen and Compose
semantics tests (NFR-009).

## Performance objectives

- Main thread: content, map and catalogue parsing happen off the main thread or once at start-up.
- 3D: render when dirty, 60 Hz request on Android 11+, one clip loaded at a time, 24 MB cache for shared files.
- Budgets: APK ≤ 60 MB and 3D assets ≤ 90 MB, checked by the quality gate.
- No frame-time target is claimed until it has been measured (see [test-strategy.md](test-strategy.md)).

## Technical constraints

- Single developer; personal sideloaded APK (debug-key signed release).
- Kotlin 2.0.21 / AGP 8.13.2 / compileSdk 35 / minSdk 26. Newer toolchains need a coordinated upgrade.
- 3D player and assets come from an MIT project and are vendored. The TalktoFit name and logo are not licensed and are not used.
- No backend, no paid APIs, no secrets.

## Assumptions

- Users can read English. Exercise names follow common gym usage.
- The plan rules (sets, reps, rest, deloads, calorie floors) follow mainstream training and nutrition guidance;
  FitAtlas is not medical advice (README disclaimer).
- A user with an injury is responsible for medical clearance. FitAtlas only reduces load on the joints they mark.

## Out of scope

- Accounts, sync, social features, leaderboards.
- Wearable or heart-rate sensor integration.
- Medical diagnosis or rehabilitation programmes.
- Cloud storage or any server component.
- Units other than kg and cm (owner's decision for v2).
- Progress charts and backup/restore are **planned**, not built (FR-023, FR-024).

## Success metrics

Measured from the repository and CI, not from users (there's no telemetry):

| Metric | Current value | Source |
|---|---|---|
| Exercises with complete metadata | 264 / 264 | `evaluate_content.py` |
| Exercises with a reviewed 3D model | 184 / 264 (69.7%) | `evaluate_3d_mapping.py` |
| Plan profiles evaluated without a failed rule | 216 / 216 | `evaluate_plans.py` on `PlanExportTest` output |
| Automated tests | 26 Kotlin JVM + 89 pytest | Gradle, pytest |
| Requirements verified automatically | 17 automated, 10 automated + manual check, 8 manual only (of 35) | `requirements.py` |
| APK size | 41.5 MB (budget 60 MB) | `performance_monitor.py` |
| Works fully offline | yes — no INTERNET permission | `test_repo_policies.py` |

# CLAUDE.md — instructions for AI coding agents

These are permanent working instructions for Claude Code (and any other agent) in this repository.
Read them before changing anything. Specification: [docs/adlc/spec.md](docs/adlc/spec.md) ·
requirements: [docs/adlc/requirements.yaml](docs/adlc/requirements.yaml) · review policy:
[docs/adlc/reviewer.md](docs/adlc/reviewer.md).

## Project overview

FitAtlas is a personal, **offline** Android fitness app: an exercise atlas (264 exercises, muscle → sub-muscle),
personalised plans for six goals, nutrition targets with Indian meals, session tracking, 2D animations for
every exercise and realistic 3D models for 184 of them. No account, no network, no telemetry.

## Technology stack

Kotlin 2.0.21 · Jetpack Compose (BOM 2024.12.01) + Material 3 · Navigation Compose 2.8.5 · Room 2.6.1 (KSP) ·
kotlinx.serialization 1.7.3 · AGP 8.13.2 · Gradle 8.13 · compileSdk/targetSdk 35 · minSdk 26 · JDK 17.
3D: vendored OpenGL ES 3.0 player (MIT). Tooling: Python 3.12+ (content generator, 3D sync, ADLC tools), pytest.

## Architecture

Single module `:app`, MVVM with a manual `AppContainer` (`FitAtlasApp.kt`) and one `AppViewModel`.
Data layer (`data/`) is plain Kotlin: `ContentRepository`, `PlanEngine` (pure, deterministic),
`NutritionEngine` (pure), `ProfileStore`, Room `local/Database.kt`, `three/ThreeDRepository`. UI in `ui/`
(Compose screens, `ui/anim`, `ui/three`). Details: [docs/adlc/architecture.md](docs/adlc/architecture.md).

## Important directories

| Path | What it is |
|---|---|
| `app/src/main/java/com/fitatlas/app/` | FitAtlas code (`data/`, `ui/`) |
| `app/src/main/java/app/talktofit/exerciseplayer/` | Vendored 3D player (third-party, MIT) |
| `app/src/main/assets/fitness_content.json` | Generated exercise content: do not edit by hand |
| `app/src/main/assets/3d/` | Generated 3D assets subset: do not edit by hand |
| `app/src/test/` | JVM unit tests (JUnit 4) |
| `tools/content/` | Content source and generator |
| `tools/anim/` | Animation patterns → `AnimationPatterns.kt` |
| `tools/three_d/` | Reviewed 3D mapping and asset sync |
| `tools/evaluation/`, `tools/monitoring/`, `tools/adlc/` | ADLC evaluation, monitoring and orchestration |
| `tests/pytest/` | Python tooling tests |
| `docs/adlc/` | Intent, spec, requirements, reviews, strategy, risks |

## Agent rules

1. **Never rewrite the existing architecture unnecessarily.** Extend the current patterns.
2. **Never break existing features.** Plans, nutrition, navigation (Today must stay reachable from every tab), Day 1 logic, 3D fallback.
3. **Inspect before modifying.** Read the files you change and their callers first.
4. **Follow the specification.** Map every change to requirement IDs; update `requirements.yaml` and run
   `python tools/adlc/requirements.py --matrix` to regenerate `docs/adlc/traceability.md`.
5. **Write tests for new functionality.** JVM tests for Kotlin logic, pytest for tooling. Show that a new check can fail.
6. **Run the relevant tests after every modification** (commands below).
7. **Never fabricate test results.** Report only what you ran and saw. If you couldn't run something (for example, no Android SDK), say so.
8. **Never introduce internet connectivity.** No INTERNET permission, HTTP clients, remote WebViews, analytics or download features.
9. **Never commit secrets.** No keystores, tokens, `local.properties`, `.env` files.
10. **Require independent review before merging substantial changes.** Use the `reviewer` agent
    (`.claude/agents/reviewer.md`) or a human reviewer; never self-approve.

## Build and test commands

| Task | Command |
|---|---|
| Kotlin unit tests | `./gradlew testDebugUnitTest` (Windows: `.\gradlew.bat testDebugUnitTest`) |
| Plan export only | `./gradlew testDebugUnitTest --tests "*PlanExportTest"` |
| Debug / release APK | `./gradlew assembleDebug` / `./gradlew assembleRelease` |
| Python setup | `pip install -r requirements-dev.txt` |
| Python tests | `python -m pytest` |
| Everything local (no SDK) | `python tools/adlc/run_adlc.py` |
| Everything incl. Gradle | `python tools/adlc/run_adlc.py --gradle` |
| CI-equivalent gate | `python tools/adlc/run_adlc.py --gradle --profile ci` |

Windows tip: if Gradle says "Unable to delete directory", run `.\gradlew.bat --stop`, close Android Studio,
delete `app\build\test-results`, and retry with `--no-daemon`.

## Coding conventions

- Kotlin official style, 4-space indent; trailing commas in multi-line parameter lists.
- Engines stay pure: no clock (pass `today`), no randomness, no I/O, no Android types.
- Compose: hoist state; `rememberSaveable` (with a `Saver`) for state that must survive recreation;
  side effects in `LaunchedEffect`; collect flows with `collectAsStateWithLifecycle`.
- I/O on `Dispatchers.IO` from `viewModelScope`.
- Comments explain *why*. Mark any change to vendored code with `// FitAtlas:`.

## Naming conventions

- Screens: `XxxScreen`; composable helpers in PascalCase; state holders `XxxState`.
- Exercise ids: `<category>__<group>__<target>__<slug>` (generated; never hand-written).
- Requirement ids: `FR-###` / `NFR-###`; evaluation checks: `CONTENT-##`, `MAP-##`, `PLAN-##`; gates: `G-XXX`.
- Python: snake_case modules and functions; tests `test_<behaviour>`.

## Security requirements

- Manifest permissions: VIBRATE only. `uses-feature` GLES 3 stays `required="false"`.
- Never add analytics, crash reporting, ads or tracking SDKs.
- Workflows: top-level `permissions: contents: read`; checkout with `persist-credentials: false`;
  pin new actions to commit SHAs; never echo secrets.
- See [SECURITY.md](SECURITY.md).

## Performance requirements

- No heavy work in composition; lists are lazy with stable keys.
- APK ≤ 60 MB, 3D assets ≤ 90 MB (gates). The 3D cache stays bounded (24 MB).
- Do not claim frame-time or memory numbers without an on-device measurement.

## Git workflow

- Never commit to `main` directly. Branch: `feature/<topic>` or `fix/<topic>`.
- Conventional commits: `feat:`, `fix:`, `test:`, `docs:`, `ci:`, `chore:`, `refactor:`.
- Open a PR; CI (`build-apk.yml`, `adlc-validation.yml`) must be green; review required (rule 10).
- Never force-push shared branches; never merge your own PR automatically.

## Dependency management

- Gradle dependencies in `app/build.gradle.kts`; plugin versions in the root `build.gradle.kts`.
- Kotlin, the Compose compiler plugin, serialization and KSP versions must move together (Dependabot groups them).
- Major AGP or Kotlin upgrades are manual, coordinated changes; close Dependabot PRs that only bump one of them.
- Python tooling dependencies live in `requirements-dev.txt` only.

## 3D integration rules

- `tools/three_d/mapping.py` is the reviewed source of truth. Map an exercise only if the clip shows the
  **same movement**; use `"variant"` when equipment differs; never map by name similarity.
- After changing the mapping: `python tools/three_d/sync_assets.py --source <clone>/data`, then
  `python tools/monitoring/performance_monitor.py --write-manifest`, then run all checks.
- Keep `MAP-11` (primary-muscle overlap) green; do not lower the coverage gate without the owner's decision.
- Licences: keep `assets/3d/LICENSE.txt` and `equipment/gym3d-LICENSE.txt`; never show the TalktoFit name or logo in the UI.
- Vendored player edits: minimal, `// FitAtlas:` marker, listed in THIRD_PARTY_NOTICES.md.

## Content validation rules

- Edit `tools/content/*.py`, then `python tools/content/build_content.py app/src/main/assets/fitness_content.json`.
- The generated JSON must be byte-identical to the generator output (`test_content_generation.py`).
- Every exercise needs steps, cues, mistakes, at least one primary target, valid body parts, equipment
  tags from the generator vocabulary and an existing animation pattern (`evaluate_content.py`).

## Documentation requirements

- Update `docs/adlc/requirements.yaml` with every feature change; regenerate `traceability.md`.
- Keep the retrospective labels on reconstructed documents; label new decisions with their date.
- `python tools/adlc/validate_docs.py` must pass (required sections, links, requirement ids).
- User-facing changes also update `README.md` (features, screenshots) and, if relevant, `SECURITY.md`.

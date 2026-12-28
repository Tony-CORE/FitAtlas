# Test strategy

The Kotlin JVM tests marked "existing" were written with v2.0/v2.1. Everything else here was added by
the ADLC framework in December 2026.

## Test layers

| Layer | Tool | Location | What it proves | Runs in |
|---|---|---|---|---|
| Domain unit tests (existing) | JUnit 4 on the JVM | `EnginesTest`, `ThreeDIndexTest`, `Filter3DTest` | Content consistency; 5,832 plan combinations; injuries; Day 1 dates; nutrition safety; BMR reference; 3D assets, mapping, licences; 3D library filters | `build-apk.yml` |
| Library unit tests (new) | JUnit 4 | `ContentRepositoryTest` | Search ranking, case/whitespace handling, reverse muscle lookup, reachability | `build-apk.yml` |
| Plan export (new) | JUnit 4 | `PlanExportTest` | `PlanEngine` is deterministic for 216 profiles; writes `app/build/adlc/plan-export.json` | both workflows |
| Evaluation (new) | Python | `tools/evaluation/*.py` | 39 data-quality rules over content, 3D mapping/assets and real plans | `adlc-validation.yml` |
| Tooling tests (new) | pytest | `tests/pytest/` | Every evaluator rule fails on crafted bad input and passes on the real data; generators, monitoring, gates, requirement and doc validators; repository policies | `adlc-validation.yml` |
| Static policies (new) | pytest | `test_repo_policies.py` | No INTERNET permission, no HTTP clients, no tracking SDKs, optional GLES 3, API-30 guard, no TalktoFit branding, least-privilege pinned workflows, no secrets in tracked files | `adlc-validation.yml` |
| Manual device checks | Owner on a phone | `manual_check` fields in `requirements.yaml` | UI flows, gestures, 3D rendering, TalkBack | Before each release |

Python tests never imitate Android tests. They test the Python tooling and read repository files.
Anything about app behaviour at runtime is tested in Kotlin or listed as a manual check.

## Principles

- **Every check must be able to fail.** For each evaluator rule there's a pytest case that breaks the input
  (missing field, wrong clip, unflagged injury…) and asserts the rule reports `fail`.
- **Real data first, synthetic data for failure paths.** Tests on the shipped content, mapping and assets
  catch real regressions; tiny synthetic fixtures (`conftest.py`) keep failure tests fast and exact.
- **Independent restatement.** `evaluate_plans.py` re-states the plan rules from the spec instead of calling
  `PlanEngine`, so a wrong change in the engine *and* its own tests is still caught.
- **No invented numbers.** If an input is missing (no plan export, no APK, no benchmark), the result is
  "not measured" or "skipped", never a guessed value.

## Commands

```bash
pip install -r requirements-dev.txt
python -m pytest                                   # Python tooling tests
./gradlew testDebugUnitTest                        # Kotlin JVM tests (+ plan export)
python tools/adlc/run_adlc.py                      # all local checks without the Android SDK
python tools/adlc/run_adlc.py --gradle --profile ci  # same as CI
```

## Coverage by requirement

`docs/adlc/traceability.md` lists the tests for each requirement. Of 35 requirements, 17 are verified
automatically, 10 combine tests with a manual device check, and 8 are manual only (favourites/history,
weight log, heart-rate zones, rendering performance, memory, accessibility, and the two planned features).

## Runtime performance

Not measured yet. These are the options that were assessed:

| Option | Fits now? | Reason |
|---|---|---|
| Jetpack Macrobenchmark (`FrameTimingMetric` on the 3D viewer) | **Not yet** | Needs a new `:benchmark` test module, a `benchmark` build type, and a physical device or an emulator with working OpenGL ES 3 rendering. GitHub-hosted emulators render GLES through software (SwiftShader), so their frame times wouldn't represent phones. |
| Android Studio Profiler session on the owner's phone | Yes, manually | Gives memory and frame data for the 3D viewer. The result is recorded by hand. |
| `adb shell dumpsys gfxinfo com.fitatlas.app framestats` | Yes, manually | Quick jank percentage while playing a clip. |

`performance_monitor.py --benchmark <file>` already reads Macrobenchmark JSON, so once a benchmark module
runs on a device its numbers go into the report and the quality gate without further changes. Until then,
NFR-002 and NFR-003 stay **partial**.

## What is not tested

- Compose UI and navigation (no instrumented or Robolectric tests). Covered by manual checks.
- Room DAOs and `MIGRATION_1_2` (needs `exportSchema = true` and `MigrationTestHelper`; see risk R-04).
- The vendored 3D renderer on real GPUs (manual).
- Accessibility (TalkBack) — planned (NFR-009).
- Visual correctness of each 3D clip against its exercise. The reviewed mapping and the muscle-overlap rule
  reduce the risk, but a person still watches the clip.

## Flaky-test policy

Tests are deterministic: no clock (plans use a fixed Day 1), no network, no randomness. A flaky test is a bug.
Fix it or quarantine it with a linked issue; never retry it until it passes.

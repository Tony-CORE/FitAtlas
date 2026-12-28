# Implementation plan

Two parts: the retrospective history of how FitAtlas was built (reconstructed from Git, the README and the
original feature requests), and the plan for the ADLC framework and the work after it.

## Phases

### History (retrospective, from commits)

| Version | Date | Commit | Scope | Verification at the time |
|---|---|---|---|---|
| v1.0 | 15 Dec 2026 | `a77cffc` | Exercise library (muscle → sub-muscle), cardio by goal, mobility, warm-up, cool-down, muscles/joints per exercise, timer, logs, favourites, HR zones | Owner built and used the APK; no automated tests |
| v2.0 | 19 Dec 2026 | `9a2f14b` | Profile wizard with Day 1, PlanEngine (6 goals), NutritionEngine with Indian meals, 2D animations, Endurance & Race, weight log, 5 tabs, CI workflow, Dependabot, SECURITY.md | `EnginesTest` (6 tests), CI build, owner testing |
| v2.1 | 28 Dec 2026 | `bf215fb` | Vendored 3D player, 184 reviewed mappings, 3D viewer, muscle focus, form check, 3D library, licences screen | `ThreeDIndexTest`, `Filter3DTest`, compile check, owner testing on a phone |

All three were built with AI help from natural-language requests. The acceptance criteria were the owner's
requests plus testing on a device. They were not written down as a specification.

### ADLC framework (this branch, December 2026)

| Step | Deliverable | Status |
|---|---|---|
| 1 | Repository audit | done — [audit-report.md](audit-report.md) |
| 2 | Intent | done — [intent.md](intent.md) |
| 3 | Specification + requirements + traceability | done — [spec.md](spec.md), [requirements.yaml](requirements.yaml), [traceability.md](traceability.md) |
| 4 | Agent instructions | done — [CLAUDE.md](../../CLAUDE.md) |
| 5 | Review policy + reviewer agent | done — [reviewer.md](reviewer.md), `.claude/agents/reviewer.md` |
| 6 | Tests: pytest suite, `PlanExportTest`, `ContentRepositoryTest` | done |
| 7 | Evaluation framework | done — `tools/evaluation/` |
| 8 | CI: `adlc-validation.yml`, monitoring in `build-apk.yml` | done, running on GitHub after the branch is pushed |
| 9 | Monitoring scripts | done — `tools/monitoring/` (scripts and CI artifacts; no dashboard) |
| 10 | Documentation set | done |
| 11 | Orchestrator | done — `tools/adlc/run_adlc.py` |

## Status

Next work, in priority order (see [risk-register.md](risk-register.md)):

1. **Room schema export and migration tests** (R-04) before the next database change.
2. **Compose UI tests** for tab navigation, Day 1 countdown and session → 3D → back (R-13).
3. **On-device performance baseline** for the 3D viewer: profiler or Macrobenchmark on a physical phone (R-05, NFR-002/003).
4. **Accessibility pass** with TalkBack and semantics tests (NFR-009).
5. **Progress charts** (FR-023) and **backup/restore** (FR-024), each starting with requirement updates and tests.

Each item follows the workflow in [adlc-workflow.md](adlc-workflow.md).

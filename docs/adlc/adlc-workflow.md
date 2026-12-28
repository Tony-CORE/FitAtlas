# ADLC workflow

How changes to FitAtlas are made from December 2026 on. This workflow is new. Earlier versions were built
from requests and device testing, without these gates (see [audit-report.md](audit-report.md)).

## Workflow

```mermaid
flowchart LR
  I["1 Intent<br/>update intent.md if the why changes"] --> S["2 Spec<br/>requirements.yaml: add/modify IDs,<br/>acceptance criteria"]
  S --> P["3 Plan<br/>agent reads CLAUDE.md,<br/>inspects code, proposes changes"]
  P --> B["4 Build<br/>branch feature/*, small commits,<br/>tests with the code"]
  B --> V["5 Verify locally<br/>run_adlc.py (--gradle)"]
  V --> R["6 Independent review<br/>reviewer agent or human,<br/>findings by severity"]
  R --> C["7 CI<br/>build-apk.yml + adlc-validation.yml"]
  C --> M["8 Merge<br/>owner merges; no CRITICAL/HIGH open"]
  M --> T["9 Release<br/>tag v*, APK attached,<br/>manual device checks"]
  T --> O["10 Monitor<br/>CI artifacts: tests, scores,<br/>footprint, regressions"]
  O -.feeds.-> S
```

1. **Intent.** If the reason or the scope of the product changes, update [intent.md](intent.md) first.
2. **Specification.** Add or change requirements in [requirements.yaml](requirements.yaml) with acceptance
   criteria. New work starts as `status: planned`.
3. **Plan.** The agent (or developer) reads [CLAUDE.md](../../CLAUDE.md), inspects the files involved and states
   which requirements the change touches.
4. **Build.** On a `feature/*` branch. Tests are written with the code; checks are shown to fail on bad input.
   Update `sources`, `tests` and `status` in `requirements.yaml`; regenerate `traceability.md`.
5. **Verify locally.** `python tools/adlc/run_adlc.py --gradle` (or without `--gradle` if there's no Android SDK,
   stating that). Read `build/adlc/quality-gate.md`.
6. **Independent review.** Run the `reviewer` agent (Claude Code: "use the reviewer agent to review this branch
   against main") or ask a person. The reviewer follows [reviewer.md](reviewer.md) and edits nothing.
7. **CI.** Push the branch, open a PR. Both workflows must be green.
8. **Merge.** The owner merges. AI agents never merge their own work.
9. **Release.** Tag `vX.Y.Z`; `build-apk.yml` attaches the APK. Do the manual checks listed for affected requirements on a phone.
10. **Monitor.** Compare the new `adlc-reports` artifact with the previous one (`--previous`).

## AI-assisted implementation

| Concern | Control |
|---|---|
| Context | `CLAUDE.md` (stack, structure, commands, rules) and the ADLC documents give every session the same ground truth |
| Scope creep / rewrites | Rules 1–3: extend existing patterns, inspect first |
| Hallucinated results | Rule 7; CI recomputes every result from scratch; reports carry the commit id |
| Wrong 3D mapping | Reviewed `mapping.py`, `MAP-*` checks, manual viewing |
| Self-approval | Separate read-only reviewer agent; owner merges |

## Release gates

A release (tag) requires all of:

| Gate | Source | Mandatory |
|---|---|---|
| Gradle unit tests pass | `build-apk.yml` | yes |
| Release APK builds | `build-apk.yml` | yes |
| Pytest passes (`G-PYTEST`) | `adlc-validation.yml` | yes |
| Content, 3D mapping and plan evaluations have no failed check (`G-CONTENT`, `G-MAPPING`, `G-PLANS`) | `adlc-validation.yml` | yes |
| Requirements and docs validate (`G-REQUIREMENTS`, `G-DOCS`) | `adlc-validation.yml` | yes |
| 3D coverage ≥ 69% (`G-COVERAGE-3D`) | `adlc-validation.yml` | yes |
| Asset integrity and budgets (`G-ASSET-INTEGRITY`, `G-ASSET-BUDGET`, `G-APK-BUDGET`) | both workflows | yes |
| Warnings ≤ baseline, score ≥ 95 (`G-WARNINGS`, `G-SCORE`) | `adlc-validation.yml` | advisory |
| No open CRITICAL/HIGH review finding | review report on the PR | yes |
| Manual device checks for touched "manual"/"mixed" requirements | owner | yes |

Gate definitions live in `tools/monitoring/quality_gates.yaml`.

## Monitoring

What exists and what it is:

| Signal | Produced by | Where to see it | Status |
|---|---|---|---|
| Build/test step result and duration | `build_monitor.py run` | `build-history.jsonl` in the `build-metrics` / `adlc-reports` artifacts; job summary | Runs in CI on every push and PR once the branch is merged |
| Gradle test totals and failed test names | `build_monitor.py collect-tests` | `gradle-tests.json` | Runs in `build-apk.yml` |
| APK size, 3D footprint, asset integrity | `performance_monitor.py` | `performance.json` | Runs in both workflows |
| Evaluation scores, coverage, findings | `evaluate_*.py`, `generate_report.py` | `adlc-report.md/json` | Runs in `adlc-validation.yml` |
| Gate results and regressions | `quality_gate.py` | `quality-gate.md` (also on the job page) | Runs in `adlc-validation.yml`; regressions need `--previous <old report>` |
| Frame time, memory on device | — | — | **Not monitored** (see [test-strategy.md](test-strategy.md#runtime-performance)) |

There's no dashboard or cloud service, and nothing collects data from users. Trends come from comparing CI
artifacts (kept 90 days by GitHub) or the local `build/adlc/build-history.jsonl`.

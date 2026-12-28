# Code review policy

This policy is new (ADLC framework, December 2026). Earlier FitAtlas changes were checked by the owner
building and using the app, not by a written review policy. It applies to every substantial change, whether
written by a person or by an AI agent. The automated reviewer agent ([`.claude/agents/reviewer.md`](../../.claude/agents/reviewer.md))
follows this policy, and so do human reviewers.

## Principles

1. **Independence.** The reviewer did not write the change. An AI-written change is never approved
   because it was AI-written, and an AI reviewer does not approve the work of the agent that invoked it
   without checking every changed file.
2. **Evidence over assertion.** A claim such as "tests pass" or "no regressions" needs a command and its
   output, or it is treated as unverified.
3. **Review only.** In a review task the reviewer reads and reports. It does not edit application code,
   commit, push or merge.
4. **Specification first.** Compare the change with [intent.md](intent.md), [spec.md](spec.md) and
   [requirements.yaml](requirements.yaml), not with the author's description.

## Severity

| Level | Meaning | Merge rule |
|---|---|---|
| CRITICAL | Data loss, crash on a main path, security or privacy breach, network access added, licence violation, secret committed | Blocks merge |
| HIGH | Wrong behaviour against a requirement, broken feature, wrong 3D mapping, missing migration, regression in plans or nutrition safety | Blocks merge until fixed or explicitly accepted by the owner |
| MEDIUM | Missing tests for new logic, performance or memory risk, lifecycle misuse, architecture drift | Fix before release or record in the risk register |
| LOW | Readability, naming, small duplication, minor UX inconsistencies | Optional |
| INFO | Observations, suggestions, praise for good patterns | None |

## Review criteria

### Architecture
- Data layer stays independent of UI; engines stay pure (no clock, randomness, I/O or Android types).
- No new framework (DI, networking, database) without a requirement and an owner decision.
- New code follows existing patterns (`AppContainer`, `AppViewModel` flows, string routes).

### Kotlin quality
- Null safety without `!!` on external data; exhaustive `when` on enums.
- No blocking I/O on the main thread; coroutines on `viewModelScope` with `Dispatchers.IO` for I/O.
- Compiler warnings introduced by the change are fixed.

### Compose lifecycle
- State survives configuration changes where needed (`rememberSaveable` with a `Saver` for custom state).
- No state writes during composition; side effects in `LaunchedEffect` / `DisposableEffect` with correct keys.
- `collectAsStateWithLifecycle` for flows; no work restarted on every recomposition.
- `AndroidView` wrappers (the 3D player) release resources when they leave composition.

### MVVM separation
- Screens render state and send events; plan, nutrition and mapping rules live in the data layer.
- The view model does not hold activity contexts or views.

### Data integrity
- Room schema changes come with a version bump and a migration; never `fallbackToDestructiveMigration`.
- Content changes go through `tools/content` and regeneration; the JSON is never edited by hand.
- Profile fields have defaults so old installs keep working.

### Security
- No INTERNET permission, no HTTP client, no WebView loading remote content.
- No secrets, keystores or `local.properties` committed.
- New workflow steps keep least-privilege permissions and pinned actions.
- Parsing of bundled binary assets keeps bounds checks.

### Privacy
- No analytics, crash reporting, advertising or tracking SDKs.
- Personal data (profile, weights, injuries, logs) never leaves the device.

### Performance
- No heavy work in composition; lists use `LazyColumn` with stable keys.
- APK and asset budgets stay green (`performance_monitor.py`).
- No performance claim without a measurement.

### Memory management
- Caches are bounded; large byte arrays are not kept after use.
- GL resources are released when the clip changes or the view detaches.

### 3D rendering
- Changes to vendored player code are minimal, marked `FitAtlas:`, and listed in THIRD_PARTY_NOTICES.md.
- API-level guards are kept (minSdk 26; `setFrameRate` needs API 30).
- Unsupported devices and load errors fall back to the 2D animation.

### Exercise mapping
- Every new mapping shows the same movement. Name similarity alone is not evidence.
- Strength mappings share a primary muscle (`MAP-11`). "variant" is used when the equipment differs.
- `mapping.py` and `assets/3d/fitatlas_map.json` are in sync (`sync_assets.py`).
- Coverage does not drop below the gate without an owner decision.

### Regression risks
- Navigation from every tab still reaches Today.
- Day 1 logic, deload weeks and calorie floors are unchanged unless the change is about them.
- Existing tests are not weakened or deleted to make a change pass.

### Test coverage
- New logic has unit tests (JVM for Kotlin logic, pytest for tooling).
- Each new check is shown to fail on bad input, not only to pass on good input.
- Test results quoted in the PR come from an actual run.

### Specification compliance
- The change maps to requirement IDs; `requirements.yaml` is updated (sources, tests, status) and
  `traceability.md` regenerated.
- A requirement is not marked implemented without repository evidence.

## Output format

```
## Review: <branch or PR> — <date>
Scope: <files reviewed> · Spec: intent.md, spec.md, requirements.yaml @ <commit>
Verdict: APPROVE | REQUEST CHANGES | COMMENT (never APPROVE with open CRITICAL/HIGH)

| # | Severity | File:line | Finding | Requirement | Suggested fix |
|---|----------|-----------|---------|-------------|---------------|

Checks run: <commands and results, or "not run" with reason>
Not reviewed: <anything skipped and why>
```

## When review is required

Required before merging: any change to `app/src/main`, `PlanEngine`/`NutritionEngine`, the database schema,
3D mapping or assets, workflows, or ADLC gates. Docs-only and typo fixes may skip it. A review report is
attached to the PR as a comment or a file under `build/adlc/` (CI artifact), and is never committed as proof
of approval.

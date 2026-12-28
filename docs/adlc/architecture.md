# FitAtlas architecture

> **Retrospective document** describing the architecture of v2.1 as it was built. The ADLC tooling added in
> December 2026 is described in its own section at the end and marked as new.

## Layers

```mermaid
flowchart TB
  subgraph UI["UI layer (Jetpack Compose, Material 3)"]
    Root["AppRoot.kt<br/>NavHost · 5 tabs · Nav.tab()"]
    Screens["Screens<br/>Today · Plan · Session · Library · Exercise · Nutrition · Me · Timer"]
    Three["ui/three<br/>Exercise3DViewer · Viewer3DScreen · Library3DScreen · LicensesScreen"]
    Anim["ui/anim<br/>ExerciseAnimation (Canvas) + AnimationPatterns"]
  end
  VM["AppViewModel<br/>StateFlows · Dispatchers.IO work"]
  subgraph Data["Data layer (plain Kotlin)"]
    CR["ContentRepository"]
    PE["PlanEngine (pure, deterministic)"]
    NE["NutritionEngine (pure)"]
    PS["ProfileStore (SharedPreferences)"]
    DB["Room AppDatabase v2<br/>favorites · logs · weights"]
    TD["ThreeDRepository / ThreeDIndex"]
  end
  Player["Vendored 3D player (MIT)<br/>ExercisePlayer · GLSurfaceView · OpenGL ES 3"]
  subgraph Assets["Bundled assets (read-only)"]
    JSON["fitness_content.json"]
    A3D["assets/3d<br/>clips · rigs · skins · equipment · catalog · map"]
  end
  Root --> Screens
  Screens --> VM
  Three --> VM
  Three --> Player
  VM --> CR & PE & NE & PS & DB & TD
  PE --> CR
  CR --> JSON
  TD --> A3D
  Player --> A3D
```

Rules the code follows: the data layer has no dependency on UI; engines are pure functions of their inputs; the
UI never contains plan or nutrition rules; all I/O happens off the main thread or once at start-up.

## Composition root

`FitAtlasApp` creates an `AppContainer` with lazily created singletons: `ContentRepository(context)`,
`AppDatabase`, `ProfileStore`, `PlanEngine(content)`, `ThreeDRepository(context)`. `AppViewModel` receives the
container. This is a manual service locator rather than Hilt, because the app has one module and one view model.

## Data flow

```mermaid
sequenceDiagram
  participant U as User
  participant S as SessionScreen
  participant VM as AppViewModel
  participant PE as PlanEngine
  participant DB as Room
  participant V as Viewer3DScreen
  U->>S: open today's session
  S->>VM: profile + week/day
  VM->>PE: week(profile, n)
  PE-->>S: PlanSession (items, sets × reps, rest)
  U->>S: log a set
  S->>VM: log(exercise, reps, kg)
  VM->>DB: insert LogEntity (IO dispatcher)
  U->>S: tap 3D on an item
  S->>V: navigate viewer3d/{id}
  U->>V: back
  V-->>S: session recomposes; logs re-read from Room (nothing lost)
```

## 3D rendering

```mermaid
flowchart LR
  Map["tools/three_d/mapping.py<br/>(reviewed)"] -- sync_assets.py --> Assets["assets/3d"]
  Assets --> Index["ThreeDIndex<br/>(map ∩ catalogue)"]
  Index --> Detail["ExerciseDetail / Session / 3D library"]
  Detail --> Viewer["Exercise3DViewer<br/>controls"]
  Viewer --> Player["ExercisePlayer → ExercisePlayerView (GLSurfaceView)"]
  Player --> Lib["ExerciseLibrary.cached()<br/>24 MB LRU: rigs · equipment · skins"]
  Lib --> Assets
```

- **Device gate:** `ThreeDRepository.deviceSupported` checks `reqGlEsVersion ≥ 0x30000`; otherwise the 2D animation is used.
- **Loading:** the player loads a clip on its own thread, then uploads it on the GL thread and releases the previous clip's buffers.
- **Rendering:** `RENDERMODE_WHEN_DIRTY`; frames are requested only while playing or during gestures. `Surface.setFrameRate(60)` on Android 11+.
- **Lifecycle:** leaving the screen detaches the `GLSurfaceView`, which stops its GL thread and frees the EGL context.
- **Vendored changes:** two, marked `FitAtlas:` in the code: the API-30 guard and `ExerciseLibrary.cached()`.

## Navigation

A single `NavHost` with string routes (see [spec.md](spec.md#navigation)). Detail screens are pushed on top of
tabs, so going back returns to the exact previous screen. Session progress is persisted in Room rather than in
screen state, so a detour to the 3D viewer is safe.

## Persistence

| Store | Contents | Notes |
|---|---|---|
| Room `fitatlas.db` (v2) | favourites, set logs, weights | `MIGRATION_1_2` adds `weights`; `exportSchema = false` (technical debt) |
| SharedPreferences | `Profile` | Includes the chosen Day 1 (`planStartEpochDay`) |
| Assets | content JSON, 3D files | Read-only, bundled |

## Build and delivery

One Gradle module; release builds use R8 (minify and shrink resources) and the debug signing key (personal
sideloading). `build-apk.yml` runs unit tests and builds the APK on every push and PR; a `v*` tag attaches
`FitAtlas.apk` to a GitHub Release.

## ADLC tooling (new, December 2026)

```mermaid
flowchart LR
  Req["docs/adlc/requirements.yaml"] --> RV["tools/adlc/requirements.py"] --> TM["traceability.md"]
  Docs["docs/adlc/*.md · CLAUDE.md"] --> DV["tools/adlc/validate_docs.py"]
  Content["fitness_content.json"] --> EC["evaluate_content.py"]
  Map3["mapping.py + assets/3d"] --> EM["evaluate_3d_mapping.py"]
  Gradle["PlanExportTest (Gradle)"] --> Export["plan-export.json"] --> EP["evaluate_plans.py"]
  EC & EM & EP --> GR["generate_report.py"]
  Perf["performance_monitor.py"] --> GR
  Py["pytest tests/pytest"] --> GR
  GR --> QG["quality_gate.py"]
  RV --> QG
  DV --> QG
  QG --> CI["adlc-validation.yml"]
  Run["tools/adlc/run_adlc.py"] -.orchestrates.-> RV & DV & Py & EC & EM & EP & Perf & GR & QG
```

The tooling reads the repository and build outputs only. It adds no runtime code to the app and no network access.

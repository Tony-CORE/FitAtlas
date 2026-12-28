<p align="center">
  <img src="docs/banner.svg" alt="FitAtlas — offline fitness library for Android" width="100%"/>
</p>

<p align="center">
  <a href="https://github.com/Tony-CORE/FitAtlas/actions/workflows/build-apk.yml"><img src="https://github.com/Tony-CORE/FitAtlas/actions/workflows/build-apk.yml/badge.svg" alt="Build"/></a>
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"/>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white" alt="Android 8.0+"/>
  <img src="https://img.shields.io/badge/Offline-100%25-C6F432" alt="Offline"/>
  <img src="https://img.shields.io/badge/License-MIT-blue" alt="MIT License"/>
</p>

<p align="center">
  <b>Pick a goal → pick a muscle → pick the exact sub-muscle → get the right exercises.</b><br/>
  A native Android training app with personalised plans for fat loss, muscle, fitness, endurance, Ironman and HYROX, plus calorie, macro and micronutrient targets with Indian meal ideas. It includes 260+ exercises with animated guides, **184 of them with a rotatable 3D model**, and every one tells you which muscles and joints it works.
</p>

<p align="center">
  <a href="https://github.com/Tony-CORE/FitAtlas/releases/latest"><b>⬇️ Download the latest APK</b></a>
</p>

<p align="center">
  <img src="docs/showcase-v2.1.png" alt="FitAtlas 2.1 app screens with 3D exercise models" width="100%"/>
</p>

---

## 📱 Screenshots

### v2.1: 3D exercise models

| 3D viewer · strength | 3D viewer · cardio | 3D exercise library | 3D library in the Library tab |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/v2.1/3d-viewer-strength.png" width="200"/> | <img src="docs/screenshots/v2.1/3d-viewer-cardio.png" width="200"/> | <img src="docs/screenshots/v2.1/3d-library.png" width="200"/> | <img src="docs/screenshots/v2.1/library-3d-card.png" width="200"/> |

### v2.0: personal plans & nutrition

| Today | Choose your goal | Schedule & Day 1 | Your plan |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/v2.0/today.png" width="200"/> | <img src="docs/screenshots/v2.0/wizard-goal.png" width="200"/> | <img src="docs/screenshots/v2.0/wizard-schedule.png" width="200"/> | <img src="docs/screenshots/v2.0/plan-summary.png" width="200"/> |

| Weekly plan | Session with animated guides | Calories & macros | Me & weight trend |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/v2.0/plan.png" width="200"/> | <img src="docs/screenshots/v2.0/session.png" width="200"/> | <img src="docs/screenshots/v2.0/nutrition.png" width="200"/> | <img src="docs/screenshots/v2.0/me.png" width="200"/> |

<details>
<summary><b>Exercise library (v1 screens)</b></summary>

| Library | Muscle groups | Sub-muscles (Biceps) | Exercises (Long head) |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01-home.png" width="200"/> | <img src="docs/screenshots/02-muscle-groups.png" width="200"/> | <img src="docs/screenshots/03-sub-muscles.png" width="200"/> | <img src="docs/screenshots/04-exercises.png" width="200"/> |

| Cardio by goal | Guided timer | Browse by joint & muscle | Heart-rate zones |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/05-cardio.png" width="200"/> | <img src="docs/screenshots/06-timer.png" width="200"/> | <img src="docs/screenshots/07-explore.png" width="200"/> | <img src="docs/screenshots/08-profile-zones.png" width="200"/> |

</details>

---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01-home.png" width="200"/> | <img src="docs/screenshots/02-muscle-groups.png" width="200"/> | <img src="docs/screenshots/03-sub-muscles.png" width="200"/> | <img src="docs/screenshots/04-exercises.png" width="200"/> |

| Cardio by goal | Guided timer | Browse by joint & muscle | Heart-rate zones |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/05-cardio.png" width="200"/> | <img src="docs/screenshots/06-timer.png" width="200"/> | <img src="docs/screenshots/07-explore.png" width="200"/> | <img src="docs/screenshots/08-profile-zones.png" width="200"/> |

---

## 🧊 New in v2.1: 3D exercise models

- **184 FitAtlas exercises now have a realistic 3D model** (male and female) built into the app. There's no separate app and no web page, and it works offline.
- **Drag to rotate 360°, pinch to zoom,** play / pause, and slow motion at **0.25× · 0.5× · 0.75× · 1×**.
- **Muscle focus:** the primary and secondary muscles are highlighted. Tap a muscle (on the body or as a chip) to show only that one.
- **Form check:** see each common mistake on the model, tap again to see the correct form from the same angle.
- **Where to find it:** the exercise detail screen (3D model / Animation toggle plus a full-screen viewer), a **3D exercise library** in the Library tab (search, plus filters for muscle, equipment and category), a 3D button on each exercise in your plan sessions (back returns you to the session and your logged sets stay as they were), and "3D" badges in every exercise list.
- **Honest mapping:** each exercise was matched to a 3D clip by hand and never guessed from its name. The 80 exercises without a correct clip keep the FitAtlas animation and say so. See [docs/3d-mapping.md](docs/3d-mapping.md).
- **Devices without OpenGL ES 3.0** keep the 2D animations, and everything else works the same.
- The 3D models and player come from an open-source MIT-licensed library. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## 🆕 What's new in v2.0

- **Personal plans for 6 goals:** fat loss, muscle, overall fitness, aerobic endurance, **Ironman** (Base → Build → Peak → Taper, counted back from race day) and **HYROX**.
- **Setup wizard:** gender, age, height, weight, level, days per week, minutes per session, equipment, cardio access, diet and joints to protect.
- **Smart sessions:** exercises are picked from the library to fit your equipment and level, and to avoid joints you've marked as injured. Week 1 is a calibration week, every 5th week is a deload, and weight suggestions come from your logged sets.
- **Nutrition:** calories (Mifflin-St Jeor), protein / carbs / fat, fibre, water and 14 micronutrients, plus **Indian sample meal days** for veg, egg, non-veg and vegan diets, scaled to your target.
- **Animated exercise guides:** 54 stylised motion patterns with the trained muscles highlighted, covering every exercise.
- **Endurance & Race section:** run, bike, swim, brick sessions, the 8 HYROX stations and HYROX workouts.
- **Weight log:** a weekly trend that tells you when to adjust calories.
- **New layout:** Today · Plan · Library · Nutrition · Me.

## ✨ Why FitAtlas?

Most fitness apps stop at "biceps" or "legs". FitAtlas goes one level deeper. It shows you **which head of the muscle** an exercise emphasises, and **which joints** it moves. Everything runs **fully offline**, with no account, no ads and no tracking.

## 🚀 Features

**🏋️ Muscle Building: train down to the sub-muscle**
- 13 muscle groups (chest, back, shoulders, biceps, triceps, forearms, traps, core, glutes, quads, hamstrings, calves, adductors)
- Each group is split into sub-muscles. For example, **Biceps → long head · short head · brachialis**
- Every exercise has steps, coaching cues, common mistakes, level, equipment and sets × reps

**❤️ Cardio: by goal**
- **VO2 max** (Norwegian 4×4, 30/30s, hill repeats), **Zone 2**, **Recovery**, **Fat loss**, **Endurance & tempo**, **Speed & power**
- Every session comes with a timed interval plan, and heart-rate zones are shown in **your own BPM**

**🧘 Mobility, 🔥 Warm-up, ❄️ Cool-down**
- Joint-by-joint mobility drills (neck, shoulders, thoracic spine, wrists, lower back, hips, knees, ankles) plus a daily 10-minute flow
- Warm-up routines (raise → mobilise → activate → ramp-up) and cool-down routines for upper day, lower day and running

**🎯 Muscle & joint targeting everywhere**
- Each exercise lists its **primary muscles**, **secondary muscles** and **joints**
- Tap any muscle or joint to see **everything in the app that trains it**, e.g. "what works my hips?"

**⏱️ Guided timer**
- Auto-advancing steps with a large progress ring, a 3-2-1 beep countdown, vibration on step changes, and the screen kept awake
- Finished sessions are saved to your history automatically

**📊 Your data, on your phone**
- Log sets, reps and weight; see history and 7-day stats; save favourites
- Personal heart-rate zones calculated from your age (Tanaka formula), or from a max heart rate you measured yourself
- Dark, light and system themes

## 📚 Content at a glance

| Category | Sections | Items |
|---|---:|---:|
| Muscle Building | 13 muscle groups · 37 sub-muscles | 115 exercises |
| Cardio | 6 training goals | 18 sessions |
| Mobility | 8 joints + daily flow | 37 drills |
| Warm-up | 5 routines | 38 drills |
| Cool-down | 4 routines | 29 drills |
| Endurance & Race | 6 sections (run, bike, swim, brick, HYROX) | 27 sessions |
| **Total** | | **264** |

## 🏗️ Architecture

```mermaid
flowchart TD
    UI["Jetpack Compose screens<br/>(Material 3)"] --> VM["ViewModels (MVVM)"]
    VM --> CR["ContentRepository<br/>read-only library"]
    VM --> DB[("Room database<br/>logs · favourites")]
    VM --> PS["ProfileStore<br/>age · max HR · theme"]
    CR --> JSON["assets/fitness_content.json<br/>bundled in the APK"]
    VM --> TD["ThreeDRepository<br/>map + catalogue index"]
    TD --> A3D["assets/3d<br/>clips · rigs · skins · equipment"]
    UI --> PL["Vendored 3D player<br/>OpenGL ES 3 · GLSurfaceView"]
    PL --> A3D
```

**3D models:** `tools/three_d/mapping.py` is the reviewed list of FitAtlas exercise → 3D clip. `sync_assets.py` copies only the clips in that list, plus the rigs and equipment their headers name, into `assets/3d` (682 of the library's 3,135 files, 73 MB raw, about 41 MB compressed in the APK). At runtime `ThreeDRepository` reads the small map and catalogue off the main thread. The player loads one clip at a time on a background thread, keeps shared rigs, equipment and skins in a 24 MB LRU cache, frees GPU buffers when you switch exercise, and stops rendering when it leaves the screen.

- **Offline by design:** the content ships inside the APK as JSON and is parsed with `kotlinx.serialization`. The app doesn't request the `INTERNET` permission at all.
- **Single-activity MVVM** with Navigation Compose and a 5-tab bottom bar (Home, Explore, Saved, History, Profile).
- **Content-driven UI:** one generic tree (Category → Group → Sub-group → Exercise) powers strength, cardio, mobility and routines alike.

## 🧰 Tech stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.0 |
| UI | Jetpack Compose · Material 3 · Material Icons Extended |
| Navigation | Navigation Compose |
| Local storage | Room (logs, favourites) · SharedPreferences (profile) |
| Content | Bundled JSON + kotlinx.serialization |
| Build | Gradle (Kotlin DSL) · KSP · GitHub Actions CI |
| 3D | Vendored open-source OpenGL ES 3 player (no 3D engine, no network) |
| Min / Target SDK | 26 (Android 8.0) / 35 |

## 📂 Project structure

```
app/src/main/
 ├─ assets/fitness_content.json     # the whole workout library
 ├─ assets/3d/                      # bundled 3D clips, rigs, skins, equipment, catalogue, licences
 ├─ java/app/talktofit/exerciseplayer/   # vendored open-source 3D player (MIT)
 └─ java/com/fitatlas/app/
     ├─ data/                        # models, ContentRepository, ProfileStore, Room DB
     ├─ ui/theme/                    # colours, typography, category accents
     ├─ ui/components/               # cards, chips, headers
     ├─ ui/screens/                  # home, browse, detail, timer, explore, saved, history, profile
     ├─ ui/AppRoot.kt                # navigation + bottom bar
     └─ ui/AppViewModel.kt           # favourites, logs, profile state
tools/content/                       # Python generator + validator for the content JSON
tools/three_d/                       # 3D mapping (mapping.py) and asset sync (sync_assets.py)
.github/workflows/build-apk.yml      # CI: builds the APK on every push
```

## ⚙️ Getting started

### Install the app
1. Download `FitAtlas.apk` from the [latest release](https://github.com/Tony-CORE/FitAtlas/releases/latest).
2. Open it on your phone and allow **Install unknown apps** when asked.

### Build from source
```bash
git clone https://github.com/Tony-CORE/FitAtlas.git
cd FitAtlas
./gradlew assembleDebug          # Windows PowerShell: .\gradlew.bat assembleDebug
```
The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Run the unit tests (content checks, 5,800+ plan combinations, nutrition maths) with `./gradlew test`. You can also open the folder in **Android Studio** and press ▶ Run.

### Updating the 3D models

```bash
git clone --depth 1 https://github.com/cihataykas/talktofit-3d-exercises
python3 tools/three_d/sync_assets.py --source talktofit-3d-exercises/data          # mapped exercises only (default)
python3 tools/three_d/sync_assets.py --source talktofit-3d-exercises/data --all    # all 680 clips (~300 MB APK)
```

To give another exercise a 3D model, add a reviewed line to `tools/three_d/mapping.py` and run the sync. `ThreeDIndexTest` fails if a clip or one of its files is missing, or if a strength clip doesn't work the exercise's primary muscles.

## ✏️ Adding or editing exercises

All content lives in `app/src/main/assets/fitness_content.json`. To regenerate it from the Python sources, run:

```bash
cd tools/content
python3 build_content.py ../../app/src/main/assets/fitness_content.json
```

The script checks that every muscle and joint tag exists before it writes the file.

## 🧪 Engineering process (ADLC)

FitAtlas now has an AI-assisted development lifecycle (ADLC) framework around the app. It was added in December 2026, after v2.1. The intent and specification documents are **retrospective**: they were reconstructed from the code that already existed.

| Piece | Where |
|---|---|
| Intent, specification, 35 requirements with traceability | [`docs/adlc/`](docs/adlc/) · [`requirements.yaml`](docs/adlc/requirements.yaml) · [`traceability.md`](docs/adlc/traceability.md) |
| Instructions for AI coding agents | [`CLAUDE.md`](CLAUDE.md) |
| Independent, read-only reviewer agent and review policy | [`.claude/agents/reviewer.md`](.claude/agents/reviewer.md) · [`docs/adlc/reviewer.md`](docs/adlc/reviewer.md) |
| Evaluation of content, 3D mapping and real generated plans (39 rules, transparent scoring) | [`tools/evaluation/`](tools/evaluation/) · [latest snapshot](docs/adlc/evaluation-report.md) |
| Footprint, asset integrity, build history, quality gates (offline, no telemetry) | [`tools/monitoring/`](tools/monitoring/) |
| Python tooling tests + Kotlin JVM tests | [`tests/pytest/`](tests/pytest/) · `app/src/test/` |
| CI | [`adlc-validation.yml`](.github/workflows/adlc-validation.yml) · [`build-apk.yml`](.github/workflows/build-apk.yml) |

```bash
pip install -r requirements-dev.txt
python tools/adlc/run_adlc.py            # docs, requirements, pytest, evaluations, footprint, report, quality gate
python tools/adlc/run_adlc.py --gradle   # also the Kotlin unit tests and the plan export (needs the Android SDK)
```

Reports are written to `build/adlc/`. See [`docs/adlc/adlc-workflow.md`](docs/adlc/adlc-workflow.md) for the full workflow and release gates.

## 🗺️ Roadmap

- [x] Goal-based weekly plans (v2.0)
- [ ] Progress charts (volume and personal bests per exercise)
- [x] Animated exercise guides (v2.0)
- [x] 3D exercise models with muscle focus and form check (v2.1)
- [ ] Interactive body map for muscle selection
- [ ] Backup and restore of history

## ⚠️ Disclaimer

FitAtlas offers general fitness information. It is not medical advice. Stop any exercise that causes pain, and talk to a professional if you have an injury or a health condition.

## 👤 Author

**Vigneshwaran** · [@Tony-CORE](https://github.com/Tony-CORE)

If you find FitAtlas useful, please ⭐ star the repo. It helps others discover it.

## 📄 License

Released under the [MIT License](LICENSE).

<p align="center">Built with ❤️ using Kotlin & Jetpack Compose</p>

# Risk register

Created December 2026 with the ADLC framework. Likelihood and impact are rated 1 (low) to 3 (high);
score = L × I. Review this table before each release.

## Risks

| ID | Risk | L | I | Score | Mitigation in place | Next action | Owner |
|---|---|---|---|---|---|---|---|
| R-01 | 3D clip shows a different movement than the exercise (wrong guidance) | 2 | 3 | 6 | Hand-reviewed mapping; "variant" label; `MAP-11` muscle overlap; `MAP-10` warns on shared clips with unrelated muscles | Watch every new mapping on a device before merging | Owner |
| R-02 | Plan rule regression (equipment, level, joints, sets) goes unnoticed | 2 | 3 | 6 | `EnginesTest` (5,832 combos), `PlanExportTest` + 11 independent `PLAN-*` rules, gate `G-PLANS` | Add profiles to the export when new goals are added | Owner |
| R-03 | Nutrition targets unsafe (too few calories) | 1 | 3 | 3 | Floors and BMR rule tested in `EnginesTest`; README disclaimer | — | Owner |
| R-04 | Room schema change loses user logs | 2 | 3 | 6 | Migrations only (no destructive fallback); reviewer criterion | Enable `exportSchema` and add `MigrationTestHelper` tests before the next schema change | Owner |
| R-05 | 3D renderer is slow or crashes on some GPUs | 2 | 2 | 4 | GLES 3 check, 2D fallback, load-error fallback, render-when-dirty, bounded cache | Profile on 2–3 devices; add Macrobenchmark when a device lab is available | Owner |
| R-06 | APK size keeps growing with assets | 2 | 2 | 4 | Budgets `G-APK-BUDGET` (60 MB) and `G-ASSET-BUDGET` (90 MB); only mapped clips bundled | Consider Play Asset Delivery if published to a store | Owner |
| R-07 | Network access or tracking added by a dependency or a change | 1 | 3 | 3 | Manifest/HTTP/SDK policy tests; reviewer CRITICAL rule | — | Reviewer |
| R-08 | Licence non-compliance for vendored 3D code and assets | 1 | 3 | 3 | Licences shipped and tested; no-branding test; THIRD_PARTY_NOTICES.md | Re-check upstream licence when syncing a new commit | Owner |
| R-09 | Vendored player falls behind upstream fixes | 2 | 1 | 2 | Pinned upstream commit recorded | Check upstream every quarter | Owner |
| R-10 | Toolchain upgrade (Kotlin/AGP) breaks the build | 2 | 2 | 4 | Dependabot groups; AGP majors ignored; CI on every PR | Upgrade Kotlin + Compose plugin + KSP + AGP together on a branch | Owner |
| R-11 | AI agent fabricates results or makes broad unreviewed changes | 2 | 3 | 6 | `CLAUDE.md` rules 3, 6, 7, 10; read-only reviewer agent; CI recomputes every result | Keep review mandatory for `app/src/main` changes | Owner |
| R-12 | ADLC docs drift from the code | 2 | 2 | 4 | `validate_docs.py`, `requirements.py` (file and test references), generated matrix, gate `G-DOCS` | Update `requirements.yaml` in the same PR as code | Author |
| R-13 | UI regressions (navigation, Today reachability, session state) | 2 | 2 | 4 | Manual checks; session state stored in Room | Add Compose UI tests for tab navigation and the session → 3D → back flow | Owner |
| R-14 | Debug-key release signing if the app is ever published | 1 | 2 | 2 | Documented in SECURITY.md | Create a release keystore (kept out of Git) before any store release | Owner |

## Accepted risks

- `allowBackup="true"` (R-15, score 2): users may want their logs restored on a new phone. Documented in SECURITY.md.
- No runtime telemetry: crashes in the field are invisible by design (offline-first). Users report issues on GitHub.

## Closed by the ADLC framework

| Former gap | Closed by |
|---|---|
| No tests for search and reverse lookup | `ContentRepositoryTest` |
| Generated content could drift from its source | `test_generator_reproduces_bundled_content` |
| `mapping.py` and the app's map could drift | `MAP-04`, `test_app_map_drift_is_detected` |
| Duplicate keys in `mapping.py` silently overwritten | AST parser + `MAP-09` |
| Bundled 3D files could change unnoticed | `asset-manifest.json` + `G-ASSET-INTEGRITY` |

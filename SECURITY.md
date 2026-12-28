# Security

FitAtlas is an offline app. It has no network access, accounts, ads or analytics.

## Review summary (v2.1)

| Area | Status |
|---|---|
| Network | No `INTERNET` permission — the app cannot send or receive data |
| Permissions | Only `VIBRATE` (timer cues) |
| Exported components | Only the launcher activity; no deep links, services, receivers or content providers |
| Local data | Room database and SharedPreferences in app-private storage (`MODE_PRIVATE`) |
| SQL | Room queries with bound parameters; the only raw SQL is a static schema migration |
| Input | Numeric fields are filtered and range-checked (age 16–80, height 120–220 cm, weight 30–250 kg) |
| WebView / dynamic code / file sharing | Not used |
| Release build | R8 minification and resource shrinking on; not debuggable |
| Secrets in repo | None — keystores, `local.properties` and APKs are git-ignored |
| CI | Read-only token by default; write access only in the tag-release job; Gradle wrapper validated |
| Dependencies | Dependabot opens weekly update PRs |
| 3D models (v2.1) | Bundled read-only assets, parsed with bounds checks (`Asset.section` rejects bad offsets and sizes, and the rig hash is verified per clip). No downloads, no new permissions, still no `INTERNET`. `uses-feature glEsVersion` is optional, so devices without GLES 3 can still install the app |

## Known trade-offs

- **Backup:** `allowBackup="true"` lets Android's encrypted Google backup restore your history on a new phone. Set it to `false` in `AndroidManifest.xml` if you prefer no backups.
- **Signing:** release builds are signed with the local debug key for easy personal installs. Before distributing widely, create a release keystore (Build → Generate Signed App Bundle / APK) and keep it out of git.

## Reporting

Open a private security advisory on the GitHub repository.

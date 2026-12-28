"""Repository policies that back non-functional requirements (offline, privacy, compatibility, CI hygiene).
These read the real project files; they are static checks, not Android tests."""
import re

import pytest
import yaml


def _app_sources(repo):
    return list((repo / "app/src/main/java").rglob("*.kt"))


def test_manifest_has_no_internet_permission(repo):
    manifest = (repo / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
    perms = re.findall(r'<uses-permission[^>]*android:name="([^"]+)"', manifest)
    assert "android.permission.INTERNET" not in perms
    assert "android.permission.ACCESS_NETWORK_STATE" not in perms


def test_app_code_has_no_network_calls(repo):
    banned = re.compile(r"\b(HttpURLConnection|URLConnection|OkHttp|Retrofit|java\.net\.URL\(|java\.net\.Socket|ktor)\b")
    hits = [f"{p.name}: {m.group(0)}" for p in _app_sources(repo) for m in banned.finditer(p.read_text(encoding="utf-8"))]
    assert not hits, hits


def test_no_analytics_or_tracking_dependencies(repo):
    gradle = (repo / "app/build.gradle.kts").read_text(encoding="utf-8") + (repo / "build.gradle.kts").read_text(encoding="utf-8")
    for bad in ("firebase", "crashlytics", "analytics", "sentry", "appcenter", "mixpanel", "amplitude", "play-services-ads"):
        assert bad not in gradle.lower(), bad


def test_gles_feature_optional_and_min_sdk(repo):
    manifest = (repo / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
    m = re.search(r'<uses-feature[^>]*glEsVersion="0x00030000"[^>]*>', manifest)
    assert m and 'android:required="false"' in m.group(0)
    gradle = (repo / "app/build.gradle.kts").read_text(encoding="utf-8")
    assert re.search(r"minSdk\s*=\s*26\b", gradle)
    view = (repo / "app/src/main/java/app/talktofit/exerciseplayer/ExercisePlayerView.kt").read_text(encoding="utf-8")
    line = next(l for l in view.splitlines() if "setFrameRate(" in l)
    assert "SDK_INT >= 30" in line, "Surface.setFrameRate needs API 30 and must stay behind a version check"


def test_no_talktofit_branding_in_ui_strings(repo):
    ui = list((repo / "app/src/main/java/com/fitatlas").rglob("*.kt"))
    hits = []
    for p in ui:
        for s in re.findall(r'"([^"\n]*)"', p.read_text(encoding="utf-8")):
            if "talktofit" in s.lower() and "github.com/cihataykas/talktofit-3d-exercises" not in s:
                hits.append(f"{p.name}: {s}")
    res = repo / "app/src/main/res"
    for p in res.rglob("*.xml"):
        if "talktofit" in p.read_text(encoding="utf-8").lower():
            hits.append(p.name)
    assert not hits, hits


WORKFLOWS = ["build-apk.yml", "adlc-validation.yml"]


@pytest.mark.parametrize("name", WORKFLOWS)
def test_workflows_least_privilege_and_pinned(repo, name):
    path = repo / ".github/workflows" / name
    wf = yaml.safe_load(path.read_text(encoding="utf-8"))
    assert wf.get("permissions") == {"contents": "read"}, f"{name}: top-level permissions must be contents: read"
    for job_name, job in wf["jobs"].items():
        extra = job.get("permissions", {})
        assert set(extra.values()) <= {"read", "write"}
        if "write" in extra.values():
            assert name == "build-apk.yml" and job_name == "release", f"only the release job may write ({name}/{job_name})"
        for step in job.get("steps", []):
            uses = step.get("uses")
            if uses and name == "adlc-validation.yml":
                assert re.match(r"^[\w.-]+/[\w./-]+@[0-9a-f]{40}$", uses), f"{name}: pin {uses} to a commit SHA"
            if uses and uses.startswith("actions/checkout"):
                assert step.get("with", {}).get("persist-credentials") is False, f"{name}: checkout must not persist credentials"


SECRET_PATTERNS = [r"-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----", r"\bghp_[A-Za-z0-9]{36}\b", r"\bAKIA[0-9A-Z]{16}\b",
                   r"\bAIza[0-9A-Za-z_-]{35}\b", r"storePassword\s*=\s*\"[^\"]+\""]


def _tracked_files(repo):
    """Files git tracks (ignored files such as local.properties are never committed, so they are not checked)."""
    import shutil
    import subprocess
    if not shutil.which("git") or not (repo / ".git").exists():
        pytest.skip("git or .git not available — cannot list tracked files")
    out = subprocess.run(["git", "ls-files", "-z"], cwd=repo, capture_output=True, check=True).stdout
    return [repo / f for f in out.decode("utf-8").split("\0") if f]


def test_no_secrets_in_repository(repo):
    hits = []
    for p in _tracked_files(repo):
        rel = p.relative_to(repo).as_posix()
        if p.name == "local.properties" or p.suffix in {".jks", ".keystore", ".p12"} or p.name.startswith(".env"):
            hits.append(f"{rel} must not be committed")
            continue
        if not p.is_file() or p.suffix in {".png", ".jpg", ".jpeg", ".bin", ".jar"} or p.name == "test_repo_policies.py":
            continue
        try:
            text = p.read_text(encoding="utf-8")
        except (UnicodeDecodeError, OSError):
            continue
        for pat in SECRET_PATTERNS:
            if re.search(pat, text):
                hits.append(f"{rel}: matches {pat}")
    assert not hits, hits

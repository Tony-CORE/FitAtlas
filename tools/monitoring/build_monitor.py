"""Records build and test outcomes locally and in CI. No network calls, no telemetry.

Sub-commands:
  run --name NAME -- COMMAND...   run a command, record exit code and duration, return its exit code
  collect-tests [--results DIR]   summarise Gradle JUnit XML (default app/build/test-results/testDebugUnitTest)
  summary                         print the recorded history as a table

Every record is appended to build/adlc/build-history.jsonl. In GitHub Actions the run id, workflow,
job and ref come from the standard environment variables and a summary is added to the job page.
Artifacts of earlier runs give the trend; nothing leaves the runner.
"""
from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(REPO / "tools/evaluation"))
from evalcore import REPORT_DIR, git_commit, now_iso, rel  # noqa: E402

HISTORY = REPORT_DIR / "build-history.jsonl"
GRADLE_RESULTS = REPO / "app/build/test-results/testDebugUnitTest"


def ci_context() -> dict:
    keys = {"GITHUB_RUN_ID": "run_id", "GITHUB_WORKFLOW": "workflow", "GITHUB_JOB": "job", "GITHUB_REF_NAME": "ref",
            "GITHUB_EVENT_NAME": "event", "RUNNER_OS": "runner_os"}
    return {v: os.environ[k] for k, v in keys.items() if os.environ.get(k)}


def append(record: dict, history: Path = HISTORY):
    history.parent.mkdir(parents=True, exist_ok=True)
    with open(history, "a", encoding="utf-8") as f:
        f.write(json.dumps(record) + "\n")


def step_summary(text: str):
    path = os.environ.get("GITHUB_STEP_SUMMARY")
    if path:
        with open(path, "a", encoding="utf-8") as f:
            f.write(text + "\n")


def cmd_run(name: str, command: list[str], history: Path = HISTORY) -> int:
    if not command:
        print("nothing to run (use: run --name NAME -- COMMAND ...)", file=sys.stderr)
        return 2
    start = time.monotonic()
    try:
        code = subprocess.call(command, cwd=REPO)
    except OSError as e:
        print(f"could not start {command[0]}: {e}", file=sys.stderr)
        code = 127
    dur = round(time.monotonic() - start, 1)
    rec = {"type": "step", "name": name, "command": " ".join(command), "exit_code": code,
           "status": "success" if code == 0 else "failure", "duration_s": dur,
           "at": now_iso(), "commit": git_commit(), **ci_context()}
    append(rec, history)
    print(f"[build-monitor] {name}: {rec['status']} in {dur}s (exit {code})")
    step_summary(f"- **{name}**: {rec['status']} in {dur}s")
    return code


def fresh_results(results: Path, since: float | None) -> list[Path]:
    """JUnit files written at or after `since` (epoch seconds). Older files are left over from an earlier
    Gradle run (for example when the new run failed before testing) and must not be reported as current."""
    files = sorted(results.glob("TEST-*.xml")) if results.is_dir() else []
    if since is None:
        return files
    return [f for f in files if f.stat().st_mtime >= since - 2]  # 2 s tolerance for coarse file-system clocks


def parse_junit_dir(results: Path, files: list[Path] | None = None) -> dict:
    files = sorted(results.glob("TEST-*.xml")) if files is None else files
    t = {"suites": len(files), "tests": 0, "failures": 0, "errors": 0, "skipped": 0, "time": 0.0, "failed_tests": []}
    for f in files:
        s = ET.parse(f).getroot()
        for k in ("tests", "failures", "errors", "skipped"):
            t[k] += int(s.get(k, 0))
        t["time"] += float(s.get("time", 0) or 0)
        for case in s.findall("testcase"):
            if case.find("failure") is not None or case.find("error") is not None:
                t["failed_tests"].append(f"{case.get('classname')}.{case.get('name')}")
    t["time"] = round(t["time"], 2)
    t["passed"] = t["tests"] - t["failures"] - t["errors"] - t["skipped"]
    return t


def cmd_collect(results: Path, out: Path, history: Path = HISTORY, since: float | None = None) -> int:
    files = fresh_results(results, since)
    if not files:
        if out.exists():
            out.unlink()  # never leave an older summary behind as if it were this run's
        stale = " (only results older than this run were found)" if since is not None and results.is_dir() and any(results.glob("TEST-*.xml")) else ""
        print(f"no Gradle test results in {rel(results)}{stale} — run ./gradlew testDebugUnitTest first", file=sys.stderr)
        return 3
    t = parse_junit_dir(results, files)
    t.update({"source": rel(results), "at": now_iso(), "commit": git_commit()})
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(t, indent=2), encoding="utf-8")
    append({"type": "tests", "suite": "gradle", **{k: t[k] for k in ("tests", "passed", "failures", "errors", "skipped", "time")},
            "at": t["at"], "commit": t["commit"], **ci_context()}, history)
    print(f"[build-monitor] Gradle tests: {t['tests']} run, {t['passed']} passed, {t['failures'] + t['errors']} failed, "
          f"{t['skipped']} skipped in {t['time']}s")
    for name in t["failed_tests"]:
        print(f"  FAILED {name}")
    step_summary(f"- **Gradle unit tests**: {t['passed']}/{t['tests']} passed in {t['time']}s")
    return 0 if t["failures"] + t["errors"] == 0 else 1


def cmd_summary(history: Path = HISTORY) -> int:
    if not history.is_file():
        print("no build history yet")
        return 0
    rows = [json.loads(line) for line in history.read_text(encoding="utf-8").splitlines() if line.strip()]
    print(f"{'when':25} {'type':6} {'name':28} {'result':10} {'duration':>9}")
    for r in rows[-30:]:
        if r["type"] == "step":
            print(f"{r['at']:25} step   {r['name'][:28]:28} {r['status']:10} {r['duration_s']:>8}s")
        else:
            print(f"{r['at']:25} tests  {r['suite']:28} {r['passed']}/{r['tests']:<7} {r['time']:>8}s")
    return 0


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Local build and test monitoring")
    sub = ap.add_subparsers(dest="cmd", required=True)
    r = sub.add_parser("run")
    r.add_argument("--name", required=True)
    r.add_argument("command", nargs=argparse.REMAINDER)
    c = sub.add_parser("collect-tests")
    c.add_argument("--results", type=Path, default=GRADLE_RESULTS)
    c.add_argument("--out", type=Path, default=REPORT_DIR / "gradle-tests.json")
    c.add_argument("--since", type=float, help="ignore result files older than this epoch time (start of the Gradle run)")
    sub.add_parser("summary")
    a = ap.parse_args(argv)
    if a.cmd == "run":
        cmd = a.command[1:] if a.command[:1] == ["--"] else a.command
        return cmd_run(a.name, cmd)
    if a.cmd == "collect-tests":
        return cmd_collect(a.results, a.out, since=a.since)
    return cmd_summary()


if __name__ == "__main__":
    sys.exit(main())

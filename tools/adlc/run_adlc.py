"""Runs the FitAtlas ADLC checks in order and stops nothing silently.

Stages (default order):
  1. docs           tools/adlc/validate_docs.py
  2. requirements   tools/adlc/requirements.py
  3. pytest         python -m pytest tests/pytest (JUnit XML to build/adlc/pytest-junit.xml)
  4. content        tools/evaluation/evaluate_content.py
  5. mapping        tools/evaluation/evaluate_3d_mapping.py
  6. plans          tools/evaluation/evaluate_plans.py (needs app/build/adlc/plan-export.json)
  7. performance    tools/monitoring/performance_monitor.py
  8. report         tools/evaluation/generate_report.py
  9. gate           tools/monitoring/quality_gate.py

Optional stage `gradle` (--gradle) runs ./gradlew testDebugUnitTest first; it needs the Android SDK
and produces the plan export plus the Kotlin test results (collected into the report).

Usage:
    python tools/adlc/run_adlc.py [--gradle] [--profile local|ci] [--skip STAGE ...] [--only STAGE ...] [--snapshot]

Exit codes:
    0  every stage that ran succeeded and the quality gate passed
    1  the quality gate failed or a stage reported failures
    2  a stage could not run (missing tool, bad input)
"""
from __future__ import annotations

import argparse
import os
import shutil
import subprocess
import sys
import time
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
PY = sys.executable
OUT = REPO / "build/adlc"

# Child scripts print non-ASCII (×, –, ≥); force UTF-8 so Windows consoles never raise UnicodeEncodeError.
ENV = {**os.environ, "PYTHONIOENCODING": "utf-8", "PYTHONUTF8": "1"}

STAGES = ["gradle", "docs", "requirements", "pytest", "content", "mapping", "plans", "performance", "report", "gate"]


def commands(args) -> dict[str, list[str]]:
    gradlew = REPO / ("gradlew.bat" if os.name == "nt" else "gradlew")
    report = [PY, "tools/evaluation/generate_report.py"] + (["--snapshot"] if args.snapshot else [])
    gate = [PY, "tools/monitoring/quality_gate.py", "--profile", args.profile] + (["--previous", str(args.previous)] if args.previous else [])
    return {
        "gradle": [str(gradlew), "testDebugUnitTest", "--no-daemon"],
        "docs": [PY, "tools/adlc/validate_docs.py"],
        "requirements": [PY, "tools/adlc/requirements.py"],
        "pytest": [PY, "-m", "pytest", "tests/pytest", "-q", f"--junitxml={OUT / 'pytest-junit.xml'}"],
        "content": [PY, "tools/evaluation/evaluate_content.py"],
        "mapping": [PY, "tools/evaluation/evaluate_3d_mapping.py"],
        "plans": [PY, "tools/evaluation/evaluate_plans.py"],
        "performance": [PY, "tools/monitoring/performance_monitor.py"],
        "report": report,
        "gate": gate,
    }


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Run the FitAtlas ADLC pipeline")
    ap.add_argument("--gradle", action="store_true", help="also run Gradle unit tests (needs Android SDK)")
    ap.add_argument("--profile", choices=["local", "ci"], default="local")
    ap.add_argument("--skip", nargs="*", default=[], choices=STAGES)
    ap.add_argument("--only", nargs="*", choices=STAGES)
    ap.add_argument("--snapshot", action="store_true", help="also update docs/adlc/evaluation-report.md")
    ap.add_argument("--previous", type=Path, help="earlier adlc-report.json for regression comparison")
    args = ap.parse_args(argv)

    OUT.mkdir(parents=True, exist_ok=True)
    cmds = commands(args)
    selected = args.only or [s for s in STAGES if s != "gradle" or args.gradle]
    selected = [s for s in selected if s not in args.skip]
    if "gradle" in selected and not (REPO / "gradlew").exists():
        print("gradle stage requested but gradlew is missing", file=sys.stderr)
        return 2

    results = []
    worst = 0
    for stage in STAGES:
        if stage not in selected:
            results.append((stage, "skipped", None, 0.0))
            continue
        if stage == "pytest" and shutil.which(PY) and subprocess.call([PY, "-c", "import pytest"], cwd=REPO,
                                                                      stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL) != 0:
            print("pytest is not installed: pip install -r requirements-dev.txt", file=sys.stderr)
            results.append((stage, "error", 2, 0.0))
            worst = 2
            continue
        print(f"\n=== {stage} ===", flush=True)
        if stage == "gradle":
            # results of an earlier run must not be mistaken for this one
            for stale in (OUT / "gradle-tests.json", REPO / "app/build/adlc/plan-export.json"):
                if stale.exists():
                    stale.unlink()
        started = time.time()
        t0 = time.monotonic()
        code = subprocess.call(cmds[stage], cwd=REPO, env=ENV)
        dur = round(time.monotonic() - t0, 1)
        if stage == "gradle":
            subprocess.call([PY, "tools/monitoring/build_monitor.py", "collect-tests", "--since", str(started)], cwd=REPO, env=ENV)
            if code != 0:
                print("Gradle failed: Kotlin test results and the plan export of this run are missing; "
                      "the plan gate will fail in the ci profile.", file=sys.stderr)
        # evaluate_plans returns 3 when the export is missing: reported as "not measured"; the gate decides.
        if stage == "plans" and code == 3:
            status = "not measured"
        elif code == 0:
            status = "ok"
        elif code == 1:
            status = "failed"
            worst = max(worst, 1)
        else:
            status = "error"
            worst = 2
        results.append((stage, status, code, dur))

    print("\n=== ADLC summary ===")
    for stage, status, code, dur in results:
        print(f"  {stage:12} {status:13} {'' if code is None else f'exit {code}':8} {dur:>6}s")
    gate = next((r for r in results if r[0] == "gate"), None)
    if gate and gate[1] == "failed":
        print("Quality gate FAILED — see build/adlc/quality-gate.md")
    elif worst == 0:
        print("All stages passed. Reports: build/adlc/")
    return worst


if __name__ == "__main__":
    sys.exit(main())

"""Combines the evaluation results into one JSON and one Markdown report.

Reads (whichever exist) from build/adlc/:
  eval-content.json, eval-3d_mapping.json, eval-plans.json   (evaluate_*.py)
  pytest-junit.xml                                            (pytest --junitxml)
  requirements-report.json                                    (tools/adlc/requirements.py)
  performance.json                                            (tools/monitoring/performance_monitor.py)
  gradle-tests.json                                           (tools/monitoring/build_monitor.py collect-tests)

Writes build/adlc/adlc-report.json and build/adlc/adlc-report.md.
With --snapshot, also writes docs/adlc/evaluation-report.md (a committed, dated snapshot).

The overall score is a weighted mean of the *measured* domains only. Missing inputs are listed
as NOT MEASURED and do not contribute.
"""
from __future__ import annotations

import argparse
import json
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from evalcore import REPO, REPORT_DIR, git_commit, now_iso, rel  # noqa: E402

DOMAIN_WEIGHTS = {"content": 35, "3d_mapping": 35, "plans": 30}
SNAPSHOT = REPO / "docs/adlc/evaluation-report.md"


def junit_summary(path: Path) -> dict | None:
    if not path.is_file():
        return None
    root = ET.parse(path).getroot()
    suites = [root] if root.tag == "testsuite" else root.findall("testsuite")
    t = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0, "time": 0.0}
    for s in suites:
        for k in ("tests", "failures", "errors", "skipped"):
            t[k] += int(s.get(k, 0))
        t["time"] += float(s.get("time", 0) or 0)
    t["time"] = round(t["time"], 2)
    t["passed"] = t["tests"] - t["failures"] - t["errors"] - t["skipped"]
    return t


def read(path: Path):
    return json.loads(path.read_text(encoding="utf-8")) if path.is_file() else None


def build(report_dir: Path = REPORT_DIR) -> dict:
    domains = {}
    for d in DOMAIN_WEIGHTS:
        data = read(report_dir / f"eval-{d}.json")
        domains[d] = data or {"domain": d, "measured": False, "reason": f"eval-{d}.json not found", "score": None}
    measured = {d: v for d, v in domains.items() if v.get("measured") and v.get("score") is not None}
    w = sum(DOMAIN_WEIGHTS[d] for d in measured)
    overall = round(sum(DOMAIN_WEIGHTS[d] * v["score"] for d, v in measured.items()) / w, 1) if w else None
    totals = {"checks": 0, "passed": 0, "failed": 0, "warnings": 0}
    for v in measured.values():
        for k in totals:
            totals[k] += v["totals"][k]
    return {
        "generated_at": now_iso(),
        "commit": git_commit(),
        "overall_score": overall,
        "overall_score_basis": {d: DOMAIN_WEIGHTS[d] for d in measured},
        "not_measured": {d: v.get("reason", "") for d, v in domains.items() if d not in measured},
        "totals": totals,
        "domains": domains,
        "pytest": junit_summary(report_dir / "pytest-junit.xml"),
        "gradle_tests": read(report_dir / "gradle-tests.json"),
        "requirements": read(report_dir / "requirements-report.json"),
        "performance": read(report_dir / "performance.json"),
    }


def _fmt(v):
    return "—" if v is None else (f"{v:.1f}" if isinstance(v, float) else str(v))


def markdown(r: dict, snapshot: bool = False) -> str:
    L = []
    title = "# FitAtlas evaluation report" + (" (snapshot)" if snapshot else "")
    L += [title, ""]
    if snapshot:
        L += ["> **Generated file.** Snapshot produced by `python tools/adlc/run_adlc.py --snapshot` on the commit below.",
              "> CI regenerates the live version on every run (artifact `adlc-reports`). Do not edit by hand.", ""]
    L += [f"- Generated: {r['generated_at']}", f"- Commit: `{r['commit'] or 'unknown'}`",
          f"- **Overall score: {_fmt(r['overall_score'])}** "
          f"(weighted over measured domains: {', '.join(f'{d} {w}%' for d, w in r['overall_score_basis'].items()) or 'none'})", ""]
    if r["not_measured"]:
        L += ["**Not measured:**", ""] + [f"- {d}: {why}" for d, why in r["not_measured"].items()] + [""]
    t = r["totals"]
    L += ["## Summary", "", "| Domain | Score | Checks | Passed | Failed | Warnings |", "|---|---|---|---|---|---|"]
    for d, v in r["domains"].items():
        tt = v.get("totals", {})
        L.append(f"| {d} | {_fmt(v.get('score')) if v.get('measured') else 'not measured'} | {_fmt(tt.get('checks'))} | "
                 f"{_fmt(tt.get('passed'))} | {_fmt(tt.get('failed'))} | {_fmt(tt.get('warnings'))} |")
    L.append(f"| **total** | **{_fmt(r['overall_score'])}** | {t['checks']} | {t['passed']} | {t['failed']} | {t['warnings']} |")
    L.append("")
    tests = []
    if r["pytest"]:
        p = r["pytest"]
        tests.append(f"| Pytest (Python tooling) | {p['tests']} | {p['passed']} | {p['failures'] + p['errors']} | {p['skipped']} | {p['time']}s |")
    if r["gradle_tests"]:
        g = r["gradle_tests"]
        tests.append(f"| Gradle JUnit (Kotlin) | {g['tests']} | {g['passed']} | {g['failures'] + g['errors']} | {g['skipped']} | {g['time']}s |")
    if tests:
        L += ["## Tests", "", "| Suite | Tests | Passed | Failed | Skipped | Time |", "|---|---|---|---|---|---|", *tests, ""]
    if r["requirements"]:
        q = r["requirements"]
        L += ["## Requirements", "", f"- {q['total']} requirements: " +
              ", ".join(f"{k} {v}" for k, v in q["by_status"].items()),
              f"- Validation: {'passed' if q['valid'] else 'FAILED'} ({len(q['errors'])} error(s), {len(q['warnings'])} warning(s))", ""]
    if r["performance"]:
        pf = r["performance"]
        L += ["## Footprint", ""]
        if pf.get("apk"):
            L.append(f"- APK: {pf['apk']['mb']} MB (budget {pf['apk']['budget_mb']} MB)")
        else:
            L.append("- APK: not measured (no APK built in this run)")
        a = pf.get("assets_3d", {})
        L.append(f"- 3D assets: {a.get('mb')} MB in {a.get('files')} files (budget {a.get('budget_mb')} MB)")
        L.append(f"- Runtime rendering / memory: {pf.get('runtime', {}).get('status', 'not measured')}")
        L.append("")
    for d, v in r["domains"].items():
        if not v.get("measured"):
            continue
        L += [f"## {d}", ""]
        if v.get("coverage"):
            L += ["Coverage: `" + json.dumps(v["coverage"], ensure_ascii=False) + "`", ""]
        L += ["| Check | Category | Status | Items | Findings |", "|---|---|---|---|---|"]
        for c in v["checks"]:
            L.append(f"| {c['id']} {c['description']} | {c['category']} | {c['status'].upper()} | {c['checked']} | {len(c['findings'])} |")
        L.append("")
        bad = [c for c in v["checks"] if c["findings"]]
        if bad:
            L += ["Findings:", ""]
            for c in bad:
                for f in c["findings"][:10]:
                    L.append(f"- **{c['id']}** ({c['status']}): {f}")
                if len(c["findings"]) > 10:
                    L.append(f"- **{c['id']}**: … {len(c['findings']) - 10} more in the JSON report")
            L.append("")
    L += ["## Scoring method", "",
          "Each domain score is a weighted pass rate over its check categories (weights in each evaluator; a warning",
          "counts as passing but is listed). The overall score is the weighted mean of measured domains only. Runtime",
          "rendering performance and memory are not scored because no on-device benchmark runs in this pipeline.", ""]
    return "\n".join(L)


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Generate the combined ADLC evaluation report")
    ap.add_argument("--dir", type=Path, default=REPORT_DIR)
    ap.add_argument("--snapshot", action="store_true", help=f"also write {rel(SNAPSHOT)}")
    a = ap.parse_args(argv)
    r = build(a.dir)
    a.dir.mkdir(parents=True, exist_ok=True)
    (a.dir / "adlc-report.json").write_text(json.dumps(r, indent=2), encoding="utf-8")
    (a.dir / "adlc-report.md").write_text(markdown(r), encoding="utf-8")
    if a.snapshot:
        SNAPSHOT.write_text(markdown(r, snapshot=True), encoding="utf-8")
    print(f"overall score: {_fmt(r['overall_score'])}; not measured: {list(r['not_measured']) or 'none'}")
    print(f"report: {rel(a.dir / 'adlc-report.md')}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

"""Applies the quality gates in tools/monitoring/quality_gates.yaml to the reports in build/adlc/.

Usage:
    python tools/monitoring/quality_gate.py [--profile local|ci] [--dir build/adlc] [--previous OLD_adlc-report.json]

Writes build/adlc/quality-gate.json and .md. Exit codes:
    0  all mandatory gates passed
    1  a mandatory gate failed (or a required input is missing)
    2  configuration or input error

--previous compares with an earlier adlc-report.json (for example the artifact of the last main
build) and lists regressions: lower score, lower 3D coverage, fewer tests, more warnings.
Regressions are advisory unless they also break a mandatory gate.
"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

import yaml

REPO = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(REPO / "tools/evaluation"))
from evalcore import REPORT_DIR, git_commit, now_iso  # noqa: E402
from generate_report import junit_summary  # noqa: E402

CONFIG = Path(__file__).with_name("quality_gates.yaml")


def _read(path: Path):
    return json.loads(path.read_text(encoding="utf-8")) if path.is_file() else None


def collect_metrics(d: Path) -> dict[str, dict | None]:
    """Turns each report into a flat metrics dict, or None when the report is absent / not measured."""
    m: dict[str, dict | None] = {}
    for dom in ("content", "3d_mapping", "plans"):
        r = _read(d / f"eval-{dom}.json")
        if r and r.get("measured"):
            t = r["totals"]
            m[dom] = {"failed": t["failed"], "warnings": t["warnings"], "score": r["score"]}
            if dom == "3d_mapping" and r.get("coverage"):
                m[dom]["coverage_percent"] = r["coverage"]["percent"]
        else:
            m[dom] = None
    j = junit_summary(d / "pytest-junit.xml")
    m["pytest"] = {"failed": j["failures"] + j["errors"], "tests": j["tests"]} if j else None
    g = _read(d / "gradle-tests.json")
    m["gradle"] = {"failed": g["failures"] + g["errors"], "tests": g["tests"]} if g else None
    q = _read(d / "requirements-report.json")
    m["requirements"] = {"errors": len(q["errors"])} if q else None
    dc = _read(d / "docs-report.json")
    m["docs"] = {"errors": len(dc["errors"])} if dc else None
    p = _read(d / "performance.json")
    if p:
        m["performance"] = {"assets_mb": p["assets_3d"]["mb"],
                            "integrity_mismatches": p["integrity"]["mismatches"] if p["integrity"]["checked"] else None,
                            "apk_mb": p["apk"]["mb"] if p.get("apk") else None}
    else:
        m["performance"] = None
    rep = _read(d / "adlc-report.json")
    m["evaluation"] = {"overall_score": rep["overall_score"], "warnings": rep["totals"]["warnings"]} if rep else None
    return m


def evaluate_gates(config: dict, metrics: dict, profile: str) -> list[dict]:
    required = set(config["profiles"][profile]["required_inputs"])
    out = []
    for g in config["gates"]:
        src = metrics.get(g["input"])
        value = None if src is None else src.get(g["metric"])
        res = {"id": g["id"], "description": g["description"], "level": g["level"], "value": value,
               "limit": f"<= {g['max']}" if "max" in g else f">= {g['min']}"}
        if value is None:
            if src is None and g["input"] in required:
                res["status"] = "fail"
                res["note"] = f"required input '{g['input']}' was not produced"
            else:
                res["status"] = "skipped"
                res["note"] = f"'{g['input']}.{g['metric']}' not available in this run"
        elif ("max" in g and value > g["max"]) or ("min" in g and value < g["min"]):
            res["status"] = "fail" if g["level"] == "mandatory" else "warn"
        else:
            res["status"] = "pass"
        out.append(res)
    return out


def regressions(metrics: dict, previous: dict) -> list[str]:
    found = []
    cur = metrics.get("evaluation") or {}
    if previous.get("overall_score") is not None and cur.get("overall_score") is not None \
            and cur["overall_score"] < previous["overall_score"]:
        found.append(f"overall score {previous['overall_score']} -> {cur['overall_score']}")
    if cur.get("warnings") is not None and cur["warnings"] > previous.get("totals", {}).get("warnings", 0):
        found.append(f"warnings {previous['totals']['warnings']} -> {cur['warnings']}")
    pm = (previous.get("domains", {}).get("3d_mapping") or {}).get("coverage") or {}
    cm = metrics.get("3d_mapping") or {}
    if pm.get("percent") is not None and cm.get("coverage_percent") is not None and cm["coverage_percent"] < pm["percent"]:
        found.append(f"3D coverage {pm['percent']}% -> {cm['coverage_percent']}%")
    for key, name in (("pytest", "pytest"), ("gradle_tests", "gradle")):
        old = previous.get(key) or {}
        new = metrics.get(name) or {}
        if old.get("tests") and new.get("tests") is not None and new["tests"] < old["tests"]:
            found.append(f"{name} test count {old['tests']} -> {new['tests']}")
    return found


def to_markdown(r: dict) -> str:
    icon = {"pass": "PASS", "fail": "FAIL", "warn": "WARN", "skipped": "SKIP"}
    L = [f"# Quality gate: {'PASSED' if r['passed'] else 'FAILED'}", "",
         f"- Profile: `{r['profile']}`  ·  Commit: `{r['commit'] or 'unknown'}`  ·  {r['generated_at']}", "",
         "| Gate | Level | Status | Value | Limit | Note |", "|---|---|---|---|---|---|"]
    for g in r["gates"]:
        L.append(f"| {g['id']} {g['description']} | {g['level']} | {icon[g['status']]} | {g['value']} | {g['limit']} | {g.get('note', '')} |")
    if r["regressions"] is not None:
        L += ["", "## Regressions vs previous report", ""]
        L += [f"- {x}" for x in r["regressions"]] or ["- none"]
    return "\n".join(L) + "\n"


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Apply ADLC quality gates")
    ap.add_argument("--profile", choices=["local", "ci"], default="local")
    ap.add_argument("--dir", type=Path, default=REPORT_DIR)
    ap.add_argument("--config", type=Path, default=CONFIG)
    ap.add_argument("--previous", type=Path, help="earlier adlc-report.json to compare against")
    a = ap.parse_args(argv)
    try:
        config = yaml.safe_load(a.config.read_text(encoding="utf-8"))
        metrics = collect_metrics(a.dir)
        gates = evaluate_gates(config, metrics, a.profile)
        prev = _read(a.previous) if a.previous else None
    except (OSError, ValueError, KeyError, yaml.YAMLError) as e:
        print(f"quality gate could not run: {e}", file=sys.stderr)
        return 2
    passed = not any(g["status"] == "fail" for g in gates)
    r = {"generated_at": now_iso(), "commit": git_commit(), "profile": a.profile, "passed": passed,
         "gates": gates, "metrics": metrics, "regressions": regressions(metrics, prev) if prev else None}
    a.dir.mkdir(parents=True, exist_ok=True)
    (a.dir / "quality-gate.json").write_text(json.dumps(r, indent=2), encoding="utf-8")
    md = to_markdown(r)
    (a.dir / "quality-gate.md").write_text(md, encoding="utf-8")
    print(md)
    return 0 if passed else 1


if __name__ == "__main__":
    sys.exit(main())

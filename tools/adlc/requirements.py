"""Validates docs/adlc/requirements.yaml and renders the traceability matrix.

Checks:
  - structure: required fields, id format (FR-001 / NFR-001), unique ids, allowed enum values
  - references: every source file exists; every test "path::name" points to an existing file
    that defines `fun name` (Kotlin) or `def name` (Python)
  - evidence: "implemented" needs at least one source file AND (a test, or verification manual
    with a manual_check); "partial" needs a source; "planned" must not claim tests
  - verification consistency: "automated" needs tests; "manual"/"mixed" need manual_check

Usage:
    python tools/adlc/requirements.py [--file docs/adlc/requirements.yaml] [--matrix] [--out build/adlc/requirements-report.json]
Exit codes: 0 valid, 1 invalid, 2 file unreadable.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from collections import Counter
from pathlib import Path

import yaml

REPO = Path(__file__).resolve().parents[2]
DEFAULT = REPO / "docs/adlc/requirements.yaml"
MATRIX = REPO / "docs/adlc/traceability.md"
REPORT = REPO / "build/adlc/requirements-report.json"

ID_RE = re.compile(r"^(FR|NFR)-\d{3}$")
STATUS = {"implemented", "partial", "planned"}
PRIORITY = {"MUST", "SHOULD", "COULD"}
VERIFICATION = {"automated", "manual", "mixed"}
ORIGIN = {"retrospective", "adlc"}
REQUIRED = ("id", "title", "description", "priority", "status", "origin", "sources", "tests", "verification", "acceptance")


def test_exists(ref: str, root: Path) -> str | None:
    """Returns an error message, or None if the test reference resolves."""
    if "::" not in ref:
        return f"test reference '{ref}' must be 'path::name'"
    path, name = ref.split("::", 1)
    f = root / path
    if not f.is_file():
        return f"test file not found: {path}"
    text = f.read_text(encoding="utf-8")
    pattern = rf"\bfun\s+`?{re.escape(name)}`?\s*\(" if path.endswith(".kt") else rf"^\s*def\s+{re.escape(name)}\s*\("
    if not re.search(pattern, text, re.MULTILINE):
        return f"{path} has no test named '{name}'"
    return None


def validate(data: dict, root: Path = REPO) -> dict:
    errors: list[str] = []
    warnings: list[str] = []
    reqs = data.get("requirements") if isinstance(data, dict) else None
    if not isinstance(reqs, list) or not reqs:
        return {"valid": False, "errors": ["no 'requirements' list"], "warnings": [], "total": 0, "by_status": {}, "requirements": []}
    ids = Counter(r.get("id") for r in reqs if isinstance(r, dict))
    for k, n in ids.items():
        if n > 1:
            errors.append(f"{k}: duplicate id ({n} times)")
    for r in reqs:
        if not isinstance(r, dict):
            errors.append(f"entry is not a mapping: {r!r}")
            continue
        rid = r.get("id", "<no id>")
        for f in REQUIRED:
            if f not in r:
                errors.append(f"{rid}: missing field '{f}'")
        if not ID_RE.match(str(rid)):
            errors.append(f"{rid}: id must look like FR-001 or NFR-001")
        for field, allowed in (("status", STATUS), ("priority", PRIORITY), ("verification", VERIFICATION), ("origin", ORIGIN)):
            if field in r and r[field] not in allowed:
                errors.append(f"{rid}: {field} '{r[field]}' not in {sorted(allowed)}")
        sources = r.get("sources") or []
        tests = r.get("tests") or []
        if not isinstance(sources, list) or not isinstance(tests, list):
            errors.append(f"{rid}: sources and tests must be lists")
            continue
        for s in sources:
            if not (root / s).exists():
                errors.append(f"{rid}: source not found: {s}")
        for t in tests:
            msg = test_exists(t, root)
            if msg:
                errors.append(f"{rid}: {msg}")
        if not r.get("acceptance"):
            errors.append(f"{rid}: no acceptance criteria")
        status, ver = r.get("status"), r.get("verification")
        if status == "implemented":
            if not sources:
                errors.append(f"{rid}: implemented but no source files (no repository evidence)")
            if not tests and ver != "manual":
                errors.append(f"{rid}: implemented without tests must use verification 'manual'")
            if not tests:
                warnings.append(f"{rid}: implemented without an automated test")
        if status == "partial" and not sources:
            errors.append(f"{rid}: partial but no source files")
        if status == "planned" and tests:
            errors.append(f"{rid}: planned requirements cannot list passing tests")
        if ver == "automated" and not tests:
            errors.append(f"{rid}: verification 'automated' but no tests")
        if ver in ("manual", "mixed") and not r.get("manual_check"):
            errors.append(f"{rid}: verification '{ver}' needs a manual_check")
    by_status = Counter(r.get("status") for r in reqs if isinstance(r, dict))
    return {"valid": not errors, "errors": errors, "warnings": warnings, "total": len(reqs),
            "by_status": dict(sorted(by_status.items())),
            "automated_tests": sum(len(r.get("tests") or []) for r in reqs if isinstance(r, dict)),
            "requirements": [{k: r.get(k) for k in ("id", "title", "status", "priority", "verification")} for r in reqs if isinstance(r, dict)]}


def matrix(data: dict) -> str:
    L = ["# Requirements traceability matrix", "",
         "> **Generated file** from `docs/adlc/requirements.yaml` by `python tools/adlc/requirements.py --matrix`. Do not edit by hand.",
         "> Requirements marked *retrospective* were reconstructed from the existing code in December 2026; *adlc* rows are controls added with the ADLC framework.",
         "", "| ID | Requirement | Priority | Status | Origin | Verification | Source files | Tests |", "|---|---|---|---|---|---|---|---|"]
    for r in data["requirements"]:
        src = "<br>".join(f"`{Path(s).name}`" for s in r.get("sources") or []) or "—"
        tests = "<br>".join(f"`{Path(t.split('::')[0]).stem}::{t.split('::')[1]}`" for t in r.get("tests") or []) or "—"
        L.append(f"| {r['id']} | {r['title']} | {r['priority']} | {r['status']} | {r['origin']} | {r['verification']} | {src} | {tests} |")
    L += ["", "## Acceptance criteria", ""]
    for r in data["requirements"]:
        L.append(f"**{r['id']} {r['title']}**" + (f" — manual check: {r['manual_check']}" if r.get("manual_check") else ""))
        L += [f"- {a}" for a in r["acceptance"]] + [""]
    return "\n".join(L)


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Validate requirements.yaml")
    ap.add_argument("--file", type=Path, default=DEFAULT)
    ap.add_argument("--root", type=Path, default=REPO)
    ap.add_argument("--matrix", action="store_true", help=f"write {MATRIX.relative_to(REPO)}")
    ap.add_argument("--out", type=Path, default=REPORT)
    a = ap.parse_args(argv)
    try:
        data = yaml.safe_load(a.file.read_text(encoding="utf-8"))
    except (OSError, yaml.YAMLError) as e:
        print(f"cannot read {a.file}: {e}", file=sys.stderr)
        return 2
    rep = validate(data, a.root)
    a.out.parent.mkdir(parents=True, exist_ok=True)
    a.out.write_text(json.dumps(rep, indent=2), encoding="utf-8")
    if a.matrix and rep["valid"]:
        MATRIX.write_text(matrix(data), encoding="utf-8")
        print(f"wrote {MATRIX.relative_to(REPO)}")
    print(f"requirements: {rep['total']} ({', '.join(f'{k} {v}' for k, v in rep['by_status'].items())}); "
          f"{len(rep['errors'])} error(s), {len(rep['warnings'])} warning(s)")
    for e in rep["errors"]:
        print(f"  ERROR {e}")
    for w in rep["warnings"]:
        print(f"  warn  {w}")
    return 0 if rep["valid"] else 1


if __name__ == "__main__":
    sys.exit(main())

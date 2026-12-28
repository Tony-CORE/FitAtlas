"""Validates the ADLC documentation set.

Checks:
  - every required document exists and is not a stub (minimum length)
  - each document has its required section headings
  - retrospective documents carry the retrospective label
  - every relative Markdown link in the checked documents resolves to a file
  - every requirement id mentioned (FR-xxx / NFR-xxx) exists in requirements.yaml
  - the generated traceability matrix is up to date with requirements.yaml

Usage:
    python tools/adlc/validate_docs.py [--root .] [--out build/adlc/docs-report.json]
Exit codes: 0 valid, 1 invalid.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

import yaml

REPO = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(Path(__file__).resolve().parent))
from requirements import matrix  # noqa: E402

RETRO = "Retrospective"
DOCS: dict[str, dict] = {
    "CLAUDE.md": {"headings": ["Project overview", "Agent rules", "Build and test commands", "3D integration rules", "Security"]},
    "docs/adlc/audit-report.md": {"headings": ["Existing controls", "New controls", "Technical debt"], "retro": True},
    "docs/adlc/intent.md": {"headings": ["Problem statement", "Target users", "Non-functional objectives", "Out of scope", "Success metrics"], "retro": True},
    "docs/adlc/spec.md": {"headings": ["Functional requirements", "Non-functional requirements", "Architecture", "Data models", "Acceptance"], "retro": True},
    "docs/adlc/architecture.md": {"headings": ["Layers", "3D rendering", "Data flow"], "retro": True},
    "docs/adlc/reviewer.md": {"headings": ["Severity", "Review criteria", "Output format"]},
    "docs/adlc/test-strategy.md": {"headings": ["Test layers", "Runtime performance", "What is not tested"]},
    "docs/adlc/implementation-plan.md": {"headings": ["Phases", "Status"]},
    "docs/adlc/risk-register.md": {"headings": ["Risks"]},
    "docs/adlc/adlc-workflow.md": {"headings": ["Workflow", "Release gates", "Monitoring"]},
    "docs/adlc/evaluation-report.md": {"headings": ["Summary", "Scoring method"]},
    "docs/adlc/traceability.md": {"headings": ["Acceptance criteria"]},
    ".claude/agents/reviewer.md": {"headings": ["Procedure", "Report format"]},
}
MIN_CHARS = 600
LINK_RE = re.compile(r"\[[^\]]*\]\(([^)\s]+)\)")
REQ_RE = re.compile(r"\b(N?FR-\d{3})\b")


def validate(root: Path = REPO) -> dict:
    errors, warnings = [], []
    req_file = root / "docs/adlc/requirements.yaml"
    try:
        req_data = yaml.safe_load(req_file.read_text(encoding="utf-8"))
        known = {r["id"] for r in req_data["requirements"]}
    except (OSError, yaml.YAMLError, KeyError, TypeError) as e:
        errors.append(f"cannot read requirements.yaml: {e}")
        req_data, known = None, set()
    for rel, rules in DOCS.items():
        p = root / rel
        if not p.is_file():
            errors.append(f"{rel}: missing")
            continue
        text = p.read_text(encoding="utf-8")
        if len(text) < MIN_CHARS:
            errors.append(f"{rel}: only {len(text)} characters — looks like a stub")
        heads = [h.strip().lower() for h in re.findall(r"^#{1,6}\s+(.+)$", text, re.MULTILINE)]
        for h in rules["headings"]:
            if not any(h.lower() in x for x in heads):
                errors.append(f"{rel}: missing section '{h}'")
        if rules.get("retro") and RETRO.lower() not in text.lower():
            errors.append(f"{rel}: must be labelled '{RETRO}'")
        for link in LINK_RE.findall(text):
            if re.match(r"^[a-z]+:", link) or link.startswith("#"):
                continue
            target = (p.parent / link.split("#")[0]).resolve()
            if not target.exists():
                errors.append(f"{rel}: broken link '{link}'")
        for rid in sorted(set(REQ_RE.findall(text))):
            if known and rid not in known:
                errors.append(f"{rel}: mentions unknown requirement {rid}")
    if req_data is not None and (root / "docs/adlc/traceability.md").is_file():
        if (root / "docs/adlc/traceability.md").read_text(encoding="utf-8") != matrix(req_data):
            errors.append("docs/adlc/traceability.md is out of date — run tools/adlc/requirements.py --matrix")
    return {"valid": not errors, "errors": errors, "warnings": warnings, "documents": len(DOCS)}


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Validate ADLC documentation")
    ap.add_argument("--root", type=Path, default=REPO)
    ap.add_argument("--out", type=Path, default=REPO / "build/adlc/docs-report.json")
    a = ap.parse_args(argv)
    rep = validate(a.root)
    a.out.parent.mkdir(parents=True, exist_ok=True)
    a.out.write_text(json.dumps(rep, indent=2), encoding="utf-8")
    print(f"docs: {rep['documents']} documents checked, {len(rep['errors'])} error(s)")
    for e in rep["errors"]:
        print(f"  ERROR {e}")
    return 0 if rep["valid"] else 1


if __name__ == "__main__":
    sys.exit(main())

"""Evaluates the bundled exercise content (app/src/main/assets/fitness_content.json).

Usage:
    python tools/evaluation/evaluate_content.py [--content PATH] [--out PATH] [--strict]

Exit code 0 when no check failed, 1 when a check failed, 2 when the input cannot be read.
"""
from __future__ import annotations

import argparse
import re
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from evalcore import (CONTENT_JSON, Check, DomainResult, add_tool_paths, exit_code, load_json,  # noqa: E402
                    print_summary, rel, walk_exercises, write_result)

# Weights are percentages of the content score. They are fixed and documented in
# docs/adlc/evaluation-report.md; a category with no checks is left out of the score.
WEIGHTS = {
    "required_fields": 20,
    "identifiers": 15,
    "muscle_references": 20,
    "equipment_references": 15,
    "duplicates": 15,
    "category_relationships": 15,
}

REQUIRED = {"id": str, "name": str, "equipment": str, "level": str, "prescription": str, "steps": list,
            "cues": list, "mistakes": list, "primary": list, "secondary": list, "equip": list,
            "compound": bool, "anim": str}
LEVELS = {"Beginner", "Intermediate", "Advanced"}
BODY_TYPES = {"MUSCLE", "JOINT", "SYSTEM"}
ID_RE = re.compile(r"^[a-z0-9]+(__[a-z0-9_]+)+$")


def known_equipment_tags() -> set[str]:
    add_tool_paths()
    from content_v2 import EQUIP_KEYWORDS  # the generator's own vocabulary
    return {tag for tag, _ in EQUIP_KEYWORDS} | {"gym"}


def known_animations() -> set[str]:
    add_tool_paths()
    from patterns import PATTERNS
    return set(PATTERNS)


def evaluate(content_path: Path = CONTENT_JSON) -> DomainResult:
    content = load_json(content_path)
    exercises = list(walk_exercises(content))
    body = {b["id"]: b for b in content.get("bodyParts", [])}

    add_tool_paths()
    from content_v2 import equip_tags

    req = Check("CONTENT-01", "required_fields", "Every exercise has all required fields with the right types")
    lvl = Check("CONTENT-02", "required_fields", "Exercise level is Beginner, Intermediate or Advanced")
    txt = Check("CONTENT-03", "required_fields", "Steps and cues are non-empty")
    ids = Check("CONTENT-04", "identifiers", "Identifiers are lower-case slugs with category/group prefixes")
    bpid = Check("CONTENT-05", "identifiers", "Body-part entries have an id, a name and a known type")
    prim = Check("CONTENT-06", "muscle_references", "Every exercise has at least one primary target")
    refs = Check("CONTENT-07", "muscle_references", "Primary and secondary targets reference known body parts")
    eqv = Check("CONTENT-08", "equipment_references", "Equipment tags come from the generator's vocabulary")
    eqs = Check("CONTENT-09", "equipment_references", "Equipment tags match the equipment text (generator rule)")
    dup = Check("CONTENT-10", "duplicates", "Exercise ids are unique")
    dupg = Check("CONTENT-11", "duplicates", "Category, group and target ids are unique")
    rel_ = Check("CONTENT-12", "category_relationships", "Exercise ids start with their parent target/group id")
    grp = Check("CONTENT-13", "category_relationships", "Group ids start with their category id")
    anim = Check("CONTENT-14", "category_relationships", "Animation names exist in tools/anim/patterns.py")
    plan = Check("CONTENT-15", "category_relationships", "Timed routines: seconds equals the sum of their plan steps")

    vocab = known_equipment_tags()
    anims = known_animations()

    for b in body.values():
        bpid.checked += 1
        if not b.get("id") or not b.get("name") or b.get("type") not in BODY_TYPES:
            bpid.fail(f"body part {b!r} is incomplete or has an unknown type")

    for cat, g, t, a in exercises:
        aid = a.get("id", "<missing id>")
        req.checked += 1
        for key, typ in REQUIRED.items():
            if key not in a:
                req.fail(f"{aid}: missing '{key}'")
            elif not isinstance(a[key], typ):
                req.fail(f"{aid}: '{key}' should be {typ.__name__}")
        lvl.checked += 1
        if a.get("level") not in LEVELS:
            lvl.fail(f"{aid}: level {a.get('level')!r}")
        txt.checked += 1
        if not a.get("steps") or not a.get("cues"):
            txt.fail(f"{aid}: empty steps or cues")
        ids.checked += 1
        if not ID_RE.match(aid) or not aid.startswith(cat["id"] + "__"):
            ids.fail(f"{aid}: not a valid slug for category '{cat['id']}'")
        prim.checked += 1
        if not a.get("primary"):
            prim.fail(f"{aid}: no primary target")
        refs.checked += 1
        for b in a.get("primary", []) + a.get("secondary", []):
            if b not in body:
                refs.fail(f"{aid}: unknown body part '{b}'")
        eqv.checked += 1
        for tag in a.get("equip", []):
            if tag not in vocab:
                eqv.fail(f"{aid}: unknown equipment tag '{tag}'")
        if not a.get("equip"):
            eqv.fail(f"{aid}: no equipment tags")
        eqs.checked += 1
        expected = equip_tags(a.get("equipment", ""))
        if sorted(expected) != sorted(a.get("equip", [])):
            eqs.fail(f"{aid}: tags {a.get('equip')} but '{a.get('equipment')}' gives {expected}")
        parent = (t or g)["id"]
        rel_.checked += 1
        if not aid.startswith(parent + "__"):
            rel_.fail(f"{aid}: parent is '{parent}'")
        anim.checked += 1
        if a.get("anim") not in anims:
            anim.fail(f"{aid}: animation '{a.get('anim')}' has no pattern")
        if a.get("plan"):
            plan.checked += 1
            total = sum(s.get("seconds", 0) for s in a["plan"])
            if total != a.get("seconds") or any(s.get("seconds", 0) <= 0 for s in a["plan"]):
                plan.fail(f"{aid}: seconds {a.get('seconds')} vs plan total {total}")

    counts = Counter(a.get("id") for *_, a in exercises)
    dup.checked = len(counts)
    for k, n in counts.items():
        if n > 1:
            dup.fail(f"{k} appears {n} times")

    container_ids = []
    for cat in content["categories"]:
        container_ids.append(cat["id"])
        for g in cat["groups"]:
            container_ids.append(g["id"])
            grp.checked += 1
            if not g["id"].startswith(cat["id"] + "__"):
                grp.fail(f"group {g['id']} is not under {cat['id']}")
            for t in g.get("targets", []):
                container_ids.append(t["id"])
                if not t["id"].startswith(g["id"] + "__"):
                    grp.fail(f"target {t['id']} is not under {g['id']}")
    dupg.checked = len(container_ids)
    for k, n in Counter(container_ids).items():
        if n > 1:
            dupg.fail(f"{k} appears {n} times")

    checks = [req, lvl, txt, ids, bpid, prim, refs, eqv, eqs, dup, dupg, rel_, grp, anim, plan]
    by_cat = Counter(c["id"] for c, *_ in exercises)
    return DomainResult(
        domain="content", weights=WEIGHTS, checks=checks,
        coverage={"exercises": len(exercises), "body_parts": len(body), "by_category": dict(by_cat)},
        inputs={"content": rel(content_path), "content_version": content.get("version")},
    )


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--content", type=Path, default=CONTENT_JSON)
    ap.add_argument("--out", type=Path)
    ap.add_argument("--strict", action="store_true", help="treat warnings as failures")
    a = ap.parse_args(argv)
    try:
        result = evaluate(a.content)
    except (OSError, ValueError, KeyError) as e:
        print(f"content evaluation could not run: {e}", file=sys.stderr)
        return 2
    path = write_result(result, a.out)
    print_summary(result)
    print(f"report: {rel(path)}")
    return exit_code(result, a.strict)


if __name__ == "__main__":
    sys.exit(main())

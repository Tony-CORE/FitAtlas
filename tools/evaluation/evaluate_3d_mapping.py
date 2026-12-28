"""Evaluates the hand-reviewed 3D mapping and the bundled 3D assets.

Sources checked against each other:
  tools/three_d/mapping.py             reviewed FitAtlas id -> clip id (source of truth)
  app/src/main/assets/3d/fitatlas_map.json   the copy the app reads (must match mapping.py)
  app/src/main/assets/3d/catalog.json  catalogue of the bundled clips
  app/src/main/assets/3d/{clips,rigs,skins,equipment}/   the asset files
  app/src/main/assets/fitness_content.json               FitAtlas exercises

Usage:
    python tools/evaluation/evaluate_3d_mapping.py [--assets DIR] [--mapping FILE] [--content FILE] [--out PATH] [--strict]
"""
from __future__ import annotations

import argparse
import ast
import json
import struct
import sys
from collections import defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from evalcore import (ASSETS_3D, CONTENT_JSON, MUSCLES_3D, REPO, Check, DomainResult, exit_code,  # noqa: E402
                      load_json, print_summary, rel, walk_exercises, write_result)

MAPPING_PY = REPO / "tools/three_d/mapping.py"

WEIGHTS = {
    "references": 25,
    "assets": 25,
    "duplicates": 15,
    "muscle_compatibility": 20,
    "unsupported_handling": 15,
}
MATCHES = {"exact", "variant"}


def parse_mapping(path: Path) -> tuple[dict[str, tuple[str, str]], list[str]]:
    """Reads MAP from mapping.py without importing it, so duplicate dict keys (which Python would
    silently overwrite) are detected. Returns (mapping, duplicate_keys)."""
    tree = ast.parse(path.read_text(encoding="utf-8"))
    consts: dict[str, str] = {}
    mapping: dict[str, tuple[str, str]] = {}
    dups: list[str] = []
    for node in tree.body:
        if isinstance(node, ast.Assign) and len(node.targets) == 1 and isinstance(node.targets[0], ast.Name):
            name = node.targets[0].id
            if isinstance(node.value, ast.Constant) and isinstance(node.value.value, str):
                consts[name] = node.value.value
            elif name == "MAP" and isinstance(node.value, ast.Dict):
                for k, v in zip(node.value.keys, node.value.values):
                    key = _str(k, consts)
                    if key is None:
                        continue
                    if isinstance(v, ast.Constant) and v.value is None:
                        continue  # explicitly reviewed: no correct clip
                    if not (isinstance(v, ast.Tuple) and len(v.elts) == 2):
                        raise ValueError(f"mapping for {key} is not a (clip, match) tuple")
                    clip, match = (_str(e, consts) for e in v.elts)
                    if key in mapping:
                        dups.append(key)
                    mapping[key] = (clip, match)
    return mapping, dups


def _str(node, consts) -> str | None:
    if isinstance(node, ast.Constant) and isinstance(node.value, str):
        return node.value
    if isinstance(node, ast.Name):
        return consts.get(node.id)
    if isinstance(node, ast.BinOp) and isinstance(node.op, ast.Add):
        a, b = _str(node.left, consts), _str(node.right, consts)
        return a + b if a is not None and b is not None else None
    return None


def clip_header(path: Path) -> dict:
    data = path.read_bytes()
    if data[:4] != b"TTF1":
        raise ValueError("not a TTF1 clip")
    start = struct.unpack("<I", data[4:8])[0]
    if not 8 < start <= len(data):
        raise ValueError(f"header end {start} outside file of {len(data)} bytes")
    return json.loads(data[8:start].decode("utf-8"))


def files_for_header(h: dict) -> list[str]:
    files = [f"rigs/{h['rig']}.json", f"rigs/{h['rig']}.bin"]
    names = [h.get("stationary"), h.get("prop")] + [p[0] for p in h.get("pieces", [])] + list(h.get("rigid", []))
    for n in sorted({n for n in names if n}):
        files += [f"equipment/{n}.json", f"equipment/{n}.bin"]
    return files


def evaluate(assets: Path = ASSETS_3D, mapping_py: Path = MAPPING_PY, content_path: Path = CONTENT_JSON) -> DomainResult:
    content = load_json(content_path)
    exercises = {a["id"]: (cat, a) for cat, _g, _t, a in walk_exercises(content)}
    mapping, dup_keys = parse_mapping(mapping_py)
    app_map = load_json(assets / "fitatlas_map.json").get("exercises", {})
    catalog = {c["id"]: c for c in load_json(assets / "catalog.json")}

    ref = Check("MAP-01", "references", "Every mapped id is a real FitAtlas exercise")
    clip = Check("MAP-02", "references", "Every mapped clip exists in the bundled catalogue")
    kind = Check("MAP-03", "references", "Match quality is 'exact' or 'variant'")
    sync = Check("MAP-04", "references", "assets/3d/fitatlas_map.json equals tools/three_d/mapping.py")
    files = Check("MAP-05", "assets", "Each clip has male and female files, its rig and its equipment")
    hdr = Check("MAP-06", "assets", "Clip headers are valid TTF1 and use the rig of their own model (male/female)")
    skins = Check("MAP-07", "assets", "Skins and licence files ship with the assets")
    orphan = Check("MAP-08", "assets", "No unreferenced asset files (APK size)")
    dupk = Check("MAP-09", "duplicates", "No duplicate keys in mapping.py (Python would silently drop one)")
    share = Check("MAP-10", "duplicates", "Exercises that share a clip work the same muscles")
    musc = Check("MAP-11", "muscle_compatibility", "Strength clips work at least one primary muscle of the exercise")
    unsup = Check("MAP-12", "unsupported_handling", "Unmapped exercises have no entry in the app map")
    cat_only = Check("MAP-13", "unsupported_handling", "Catalogue contains only bundled clips with muscles and mistakes")

    for fid, (clip_id, match) in mapping.items():
        ref.checked += 1
        if fid not in exercises:
            ref.fail(f"{fid}: not in fitness_content.json")
        clip.checked += 1
        if clip_id not in catalog:
            clip.fail(f"{fid}: clip '{clip_id}' is not bundled")
        kind.checked += 1
        if match not in MATCHES:
            kind.fail(f"{fid}: match '{match}'")

    expected = {k: {"clip": c, "match": m} for k, (c, m) in mapping.items()}
    sync.checked = len(expected)
    if app_map != expected:
        missing = sorted(set(expected) - set(app_map))
        extra = sorted(set(app_map) - set(expected))
        changed = sorted(k for k in set(expected) & set(app_map) if expected[k] != app_map[k])
        sync.fail(f"run tools/three_d/sync_assets.py: missing {missing[:5]}, extra {extra[:5]}, changed {changed[:5]}")

    referenced = {"catalog.json", "fitatlas_map.json", "LICENSE.txt", "skins/male.jpg", "skins/female.jpg",
                  "equipment/gym3d-LICENSE.txt"}
    for cid in catalog:
        for sex in ("male", "female"):
            files.checked += 1
            p = assets / f"clips/{cid}-{sex}.bin"
            referenced.add(f"clips/{cid}-{sex}.bin")
            if not p.is_file():
                files.fail(f"missing clips/{cid}-{sex}.bin")
                continue
            hdr.checked += 1
            try:
                h = clip_header(p)
            except (ValueError, json.JSONDecodeError, struct.error) as e:
                hdr.fail(f"clips/{cid}-{sex}.bin: {e}")
                continue
            if not h.get("rig"):
                hdr.fail(f"clips/{cid}-{sex}.bin header has no rig")
                continue
            if not h["rig"].endswith(sex):
                hdr.fail(f"clips/{cid}-{sex}.bin uses rig '{h['rig']}' of the other model")
            for f in files_for_header(h):
                referenced.add(f)
                if not (assets / f).is_file():
                    files.fail(f"{cid}-{sex} needs {f}")

    skins.checked = 3
    for f in ("skins/male.jpg", "skins/female.jpg", "LICENSE.txt"):
        if not (assets / f).is_file():
            skins.fail(f"missing {f}")
    if any(p.name.startswith("gym-") for p in (assets / "equipment").glob("*")):
        skins.checked += 1
        if not (assets / "equipment/gym3d-LICENSE.txt").is_file():
            skins.fail("gym machine meshes ship without equipment/gym3d-LICENSE.txt")

    all_files = {p.relative_to(assets).as_posix() for p in assets.rglob("*") if p.is_file()}
    orphan.checked = len(all_files)
    for f in sorted(all_files - referenced):
        orphan.warn(f"unreferenced: {f}")

    dupk.checked = len(mapping) + len(dup_keys)
    for k in dup_keys:
        dupk.fail(f"{k} is mapped more than once")

    by_clip = defaultdict(list)
    for fid, (clip_id, _m) in mapping.items():
        by_clip[clip_id].append(fid)
    for clip_id, fids in by_clip.items():
        if len(fids) < 2:
            continue
        share.checked += 1
        prims = {tuple(sorted(exercises[f][1]["primary"])) for f in fids if f in exercises}
        groups = [{m for p in pr for m in MUSCLES_3D.get(p, [])} for pr in prims]
        if len(groups) > 1 and not set.intersection(*groups) and all(groups):
            share.warn(f"clip '{clip_id}' is shared by exercises with different muscles: {fids}")

    for fid, (clip_id, _m) in mapping.items():
        if fid not in exercises or clip_id not in catalog:
            continue
        cat, ex = exercises[fid]
        wanted = {m for p in ex["primary"] for m in MUSCLES_3D.get(p, [])}
        if cat["id"] != "strength" or not wanted:
            continue
        musc.checked += 1
        worked = {m["name"] for m in catalog[clip_id].get("muscles", [])}
        if not wanted & worked:
            musc.fail(f"{fid} -> {clip_id}: clip works {sorted(worked)}, exercise targets {ex['primary']}")

    unmapped = [fid for fid in exercises if fid not in mapping]
    unsup.checked = len(unmapped)
    for fid in unmapped:
        if fid in app_map:
            unsup.fail(f"{fid} is not reviewed in mapping.py but has a 3D entry")

    used_clips = {c for c, _ in mapping.values()}
    cat_only.checked = len(catalog)
    for cid, c in catalog.items():
        if not c.get("muscles") or not c.get("mistakes"):
            cat_only.fail(f"{cid}: no muscles or no mistakes")
        if cid not in used_clips:
            cat_only.warn(f"{cid}: bundled but not used by any FitAtlas exercise (expected only in --all builds)")

    checks = [ref, clip, kind, sync, files, hdr, skins, orphan, dupk, share, musc, unsup, cat_only]
    by_cat = defaultdict(lambda: [0, 0])
    for fid, (cat, _ex) in exercises.items():
        by_cat[cat["id"]][1] += 1
        if fid in mapping:
            by_cat[cat["id"]][0] += 1
    exact = sum(1 for _c, m in mapping.values() if m == "exact")
    return DomainResult(
        domain="3d_mapping", weights=WEIGHTS, checks=checks,
        coverage={
            "mapped": len(mapping), "total": len(exercises),
            "percent": round(100 * len(mapping) / len(exercises), 1) if exercises else 0.0,
            "exact": exact, "variant": len(mapping) - exact, "unsupported": len(unmapped),
            "distinct_clips": len(used_clips), "bundled_clips": len(catalog), "asset_files": len(all_files),
            "by_category": {k: {"mapped": v[0], "total": v[1]} for k, v in sorted(by_cat.items())},
        },
        inputs={"assets": rel(assets), "mapping": rel(mapping_py), "content": rel(content_path)},
    )


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Evaluate the 3D mapping and assets")
    ap.add_argument("--assets", type=Path, default=ASSETS_3D)
    ap.add_argument("--mapping", type=Path, default=MAPPING_PY)
    ap.add_argument("--content", type=Path, default=CONTENT_JSON)
    ap.add_argument("--out", type=Path)
    ap.add_argument("--strict", action="store_true")
    a = ap.parse_args(argv)
    try:
        result = evaluate(a.assets, a.mapping, a.content)
    except (OSError, ValueError, KeyError, SyntaxError) as e:
        print(f"3D mapping evaluation could not run: {e}", file=sys.stderr)
        return 2
    path = write_result(result, a.out)
    print_summary(result)
    cov = result.coverage
    print(f"coverage: {cov['mapped']}/{cov['total']} exercises ({cov['percent']}%), "
          f"{cov['exact']} exact, {cov['variant']} variant")
    print(f"report: {rel(path)}")
    return exit_code(result, a.strict)


if __name__ == "__main__":
    sys.exit(main())

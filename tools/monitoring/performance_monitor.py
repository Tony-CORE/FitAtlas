"""Measures FitAtlas's footprint and checks 3D asset integrity. Offline: reads local files only.

What it measures (static, reproducible):
  - Release APK size, if an APK exists (app/build/outputs/apk/release/app-release.apk or --apk).
  - Size and file count of app/src/main/assets/3d, by folder.
  - Integrity: SHA-256 of every 3D asset compared with tools/monitoring/asset-manifest.json.

What it does NOT measure: on-device frame rate, frame time or memory. Those need an instrumented
run on a phone or emulator (see docs/adlc/test-strategy.md, "Runtime performance"). If a benchmark
JSON is supplied with --benchmark (Jetpack Macrobenchmark output format), its metrics are copied in;
otherwise the report says "not measured" — no numbers are invented.

Usage:
    python tools/monitoring/performance_monitor.py [--apk PATH] [--benchmark FILE] [--write-manifest]
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
from collections import defaultdict
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(REPO / "tools/evaluation"))
from evalcore import ASSETS_3D, REPORT_DIR, git_commit, now_iso, rel  # noqa: E402

MANIFEST = Path(__file__).with_name("asset-manifest.json")
DEFAULT_APK = REPO / "app/build/outputs/apk/release/app-release.apk"
APK_BUDGET_MB, ASSETS_BUDGET_MB = 60, 90  # also enforced by quality_gates.yaml


def sha256(p: Path) -> str:
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def asset_inventory(assets: Path) -> dict[str, dict]:
    return {p.relative_to(assets).as_posix(): {"bytes": p.stat().st_size, "sha256": sha256(p)}
            for p in sorted(assets.rglob("*")) if p.is_file()}


def integrity(inv: dict, manifest_path: Path) -> dict:
    if not manifest_path.is_file():
        return {"checked": False, "reason": f"{rel(manifest_path)} missing (run with --write-manifest)", "mismatches": None}
    base = json.loads(manifest_path.read_text(encoding="utf-8"))["files"]
    changed = sorted(k for k in set(base) & set(inv) if base[k]["sha256"] != inv[k]["sha256"])
    missing = sorted(set(base) - set(inv))
    added = sorted(set(inv) - set(base))
    return {"checked": True, "files": len(inv), "changed": changed, "missing": missing, "added": added,
            "mismatches": len(changed) + len(missing) + len(added)}


def benchmark_metrics(path: Path | None) -> dict:
    if path is None:
        return {"status": "not measured",
                "reason": "no on-device benchmark in this run; frame time and memory need a phone or emulator"}
    data = json.loads(path.read_text(encoding="utf-8"))
    out = {}
    for b in data.get("benchmarks", []):  # Jetpack Macrobenchmark JSON
        for name, m in b.get("metrics", {}).items():
            out[f"{b.get('name')}.{name}"] = {k: m.get(k) for k in ("minimum", "median", "maximum") if k in m}
    return {"status": "measured", "source": rel(path), "metrics": out}


def measure(apk: Path | None, assets: Path, manifest: Path, bench: Path | None) -> dict:
    inv = asset_inventory(assets) if assets.is_dir() else {}
    by_folder = defaultdict(lambda: {"files": 0, "bytes": 0})
    for k, v in inv.items():
        top = k.split("/")[0] if "/" in k else "(root)"
        by_folder[top]["files"] += 1
        by_folder[top]["bytes"] += v["bytes"]
    total = sum(v["bytes"] for v in inv.values())
    apk_info = None
    if apk and apk.is_file():
        size = apk.stat().st_size
        apk_info = {"path": rel(apk), "bytes": size, "mb": round(size / 1e6, 2), "budget_mb": APK_BUDGET_MB}
    return {
        "generated_at": now_iso(),
        "commit": git_commit(),
        "apk": apk_info,
        "assets_3d": {"path": rel(assets), "files": len(inv), "bytes": total, "mb": round(total / 1e6, 2),
                      "budget_mb": ASSETS_BUDGET_MB,
                      "by_folder": {k: {"files": v["files"], "mb": round(v["bytes"] / 1e6, 2)} for k, v in sorted(by_folder.items())}},
        "integrity": integrity(inv, manifest),
        "runtime": benchmark_metrics(bench),
    }


def main(argv=None) -> int:
    ap = argparse.ArgumentParser(description="Footprint and asset integrity report")
    ap.add_argument("--apk", type=Path, default=DEFAULT_APK)
    ap.add_argument("--assets", type=Path, default=ASSETS_3D)
    ap.add_argument("--manifest", type=Path, default=MANIFEST)
    ap.add_argument("--benchmark", type=Path)
    ap.add_argument("--write-manifest", action="store_true", help="record the current assets as the new baseline")
    ap.add_argument("--out", type=Path, default=REPORT_DIR / "performance.json")
    a = ap.parse_args(argv)
    if a.write_manifest:
        inv = asset_inventory(a.assets)
        a.manifest.write_text(json.dumps({"generated_at": now_iso(), "files": inv}, indent=1, sort_keys=True), encoding="utf-8")
        print(f"wrote {rel(a.manifest)} ({len(inv)} files)")
    try:
        r = measure(a.apk, a.assets, a.manifest, a.benchmark)
    except (OSError, ValueError) as e:
        print(f"performance monitor could not run: {e}", file=sys.stderr)
        return 2
    a.out.parent.mkdir(parents=True, exist_ok=True)
    a.out.write_text(json.dumps(r, indent=2), encoding="utf-8")
    apk = f"{r['apk']['mb']} MB" if r["apk"] else "not built"
    i = r["integrity"]
    print(f"APK: {apk} · 3D assets: {r['assets_3d']['mb']} MB / {r['assets_3d']['files']} files · "
          f"integrity: {'%d mismatch(es)' % i['mismatches'] if i['checked'] else i['reason']} · runtime: {r['runtime']['status']}")
    if i["checked"] and i["mismatches"]:
        for k in ("changed", "missing", "added"):
            for f in i[k][:10]:
                print(f"  {k}: {f}")
    print(f"report: {rel(a.out)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

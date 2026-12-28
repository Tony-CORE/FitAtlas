"""Copies the 3D exercise assets FitAtlas needs into app/src/main/assets/3d.

Source: a checkout of the open-source 3D exercise library (MIT), pinned commit in
UPSTREAM_COMMIT below. Only the files that the mapped exercises need are copied:
each clip names its rig and its equipment in its header, so nothing else is pulled
in. With --all every clip of the library is bundled instead (about 300 MB).

    git clone --depth 1 https://github.com/cihataykas/talktofit-3d-exercises
    python tools/three_d/sync_assets.py --source talktofit-3d-exercises/data [--all]

Writes:
    3d/catalog.json         catalogue entries of the bundled clips only
    3d/fitatlas_map.json    FitAtlas exercise id -> clip id + match quality
    3d/clips, rigs, skins, equipment   the asset files
    3d/LICENSE.txt          MIT licence of the 3D library
    3d/equipment/gym3d-LICENSE.txt     MIT licence of the gym machine meshes (must ship with them)
"""
import argparse
import json
import os
import shutil
import struct
import sys

sys.path.insert(0, os.path.dirname(__file__))
from mapping import MAP  # noqa: E402

UPSTREAM = "https://github.com/cihataykas/talktofit-3d-exercises"
UPSTREAM_COMMIT = "bb23e63eb1ffb52d192842584e12abadb783ffe4"
SEXES = ("male", "female")


def clip_header(path):
    data = open(path, "rb").read(64 * 1024)
    if data[:4] != b"TTF1":
        raise ValueError(f"{path} is not a TTF1 clip")
    start = struct.unpack("<I", data[4:8])[0]
    if start > len(data):
        data = open(path, "rb").read(start)
    return json.loads(data[8:start].decode("utf-8"))


def needed_files(source, clip_ids):
    files = {"skins/male.jpg", "skins/female.jpg"}
    for cid in sorted(clip_ids):
        for sex in SEXES:
            rel = f"clips/{cid}-{sex}.bin"
            files.add(rel)
            h = clip_header(os.path.join(source, rel))
            files |= {f"rigs/{h['rig']}.json", f"rigs/{h['rig']}.bin"}
            names = [h.get("stationary"), h.get("prop")] + [p[0] for p in h.get("pieces", [])] + h.get("rigid", [])
            for n in filter(None, set(names)):
                files |= {f"equipment/{n}.json", f"equipment/{n}.bin"}
    return files


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--source", required=True, help="the data folder of the 3D library checkout")
    ap.add_argument("--out", default=os.path.join(os.path.dirname(__file__), "..", "..", "app", "src", "main", "assets", "3d"))
    ap.add_argument("--all", action="store_true", help="bundle every clip, not only the mapped ones")
    a = ap.parse_args()
    src, out = os.path.abspath(a.source), os.path.abspath(a.out)

    catalog = json.load(open(os.path.join(src, "catalog.json"), encoding="utf-8"))
    by_id = {e["id"]: e for e in catalog}
    missing = sorted({clip for clip, _ in MAP.values() if clip not in by_id})
    if missing:
        sys.exit(f"mapping names clips that the library does not have: {missing}")

    clip_ids = set(by_id) if a.all else {clip for clip, _ in MAP.values()}
    files = needed_files(src, clip_ids)

    if os.path.isdir(out):
        shutil.rmtree(out)
    for rel in sorted(files):
        dst = os.path.join(out, rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copyfile(os.path.join(src, rel), dst)

    root = os.path.dirname(src.rstrip("/\\"))
    shutil.copyfile(os.path.join(root, "LICENSE"), os.path.join(out, "LICENSE.txt"))
    if any(f.startswith("equipment/gym-") for f in files):
        shutil.copyfile(os.path.join(src, "equipment", "gym3d-LICENSE.txt"), os.path.join(out, "equipment", "gym3d-LICENSE.txt"))

    trimmed = [e for e in catalog if e["id"] in clip_ids]
    with open(os.path.join(out, "catalog.json"), "w", encoding="utf-8") as f:
        json.dump(trimmed, f, ensure_ascii=False, separators=(",", ":"))
    mapping = {
        "source": UPSTREAM,
        "commit": UPSTREAM_COMMIT,
        "exercises": {k: {"clip": c, "match": m} for k, (c, m) in sorted(MAP.items())},
    }
    with open(os.path.join(out, "fitatlas_map.json"), "w", encoding="utf-8") as f:
        json.dump(mapping, f, ensure_ascii=False, indent=1)

    size = sum(os.path.getsize(os.path.join(dp, n)) for dp, _, ns in os.walk(out) for n in ns)
    print(f"{len(trimmed)} clips ({len(MAP)} FitAtlas exercises mapped), {len(files)} asset files, {size / 1e6:.1f} MB -> {out}")


if __name__ == "__main__":
    main()

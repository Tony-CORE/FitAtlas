"""Shared fixtures for the FitAtlas Python tooling tests.

The tests never touch the network. Real repository data is used where the test checks the repository
itself; small synthetic data (built in tmp_path) is used to prove that each check can fail.
"""
from __future__ import annotations

import copy
import json
import struct
import sys
from pathlib import Path

import pytest

REPO = Path(__file__).resolve().parents[2]
for sub in ("tools/evaluation", "tools/monitoring", "tools/adlc"):
    p = str(REPO / sub)
    if p not in sys.path:
        sys.path.insert(0, p)


@pytest.fixture(scope="session")
def repo() -> Path:
    return REPO


@pytest.fixture(scope="session")
def real_content() -> dict:
    return json.loads((REPO / "app/src/main/assets/fitness_content.json").read_text(encoding="utf-8"))


@pytest.fixture
def content_copy(real_content, tmp_path):
    """Returns (data, write) — a deep copy of the real content and a function writing it to tmp."""
    data = copy.deepcopy(real_content)

    def write(d=None) -> Path:
        p = tmp_path / "fitness_content.json"
        p.write_text(json.dumps(d if d is not None else data), encoding="utf-8")
        return p

    return data, write


def first_exercise(content: dict, category: str = "strength") -> dict:
    cat = next(c for c in content["categories"] if c["id"] == category)
    for g in cat["groups"]:
        for t in g.get("targets", []):
            if t["activities"]:
                return t["activities"][0]
        if g.get("activities"):
            return g["activities"][0]
    raise LookupError(category)


# ------------------------------------------------------------------ minimal 3D world
def clip_bytes(rig: str, extra: dict | None = None, magic: bytes = b"TTF1") -> bytes:
    header = {"rig": rig, **(extra or {})}
    body = json.dumps(header).encode()
    start = 8 + len(body)
    return magic + struct.pack("<I", start) + body + b"\x00" * 16


MINI_CONTENT = {
    "version": 2,
    "bodyParts": [
        {"id": "mid_chest", "name": "Mid chest", "type": "MUSCLE"},
        {"id": "quads", "name": "Quadriceps", "type": "MUSCLE"},
        {"id": "j_knee", "name": "Knee", "type": "JOINT"},
    ],
    "categories": [{
        "id": "strength", "name": "Muscle Building", "groups": [{
            "id": "strength__chest", "name": "Chest", "targets": [{
                "id": "strength__chest__mid_chest", "name": "Mid chest", "activities": [
                    {"id": "strength__chest__mid_chest__push_up", "name": "Push-up", "primary": ["mid_chest"], "secondary": [],
                     "equip": ["bodyweight"], "level": "Beginner"},
                    {"id": "strength__chest__mid_chest__squat_like", "name": "Wall sit", "primary": ["quads"], "secondary": ["j_knee"],
                     "equip": ["bodyweight"], "level": "Beginner"},
                ]}]}]}],
}


@pytest.fixture
def mini_3d(tmp_path):
    """A tiny, valid 3D world: one clip used by one FitAtlas exercise. Returns a dict of paths."""
    assets = tmp_path / "3d"
    for d in ("clips", "rigs", "skins", "equipment"):
        (assets / d).mkdir(parents=True)
    for sex in ("male", "female"):
        (assets / f"clips/push-up-{sex}.bin").write_bytes(clip_bytes(f"body-palm-{sex}", {"stationary": "gym-mat"}))
        (assets / f"rigs/body-palm-{sex}.json").write_text("{}")
        (assets / f"rigs/body-palm-{sex}.bin").write_bytes(b"\x00")
        (assets / f"skins/{sex}.jpg").write_bytes(b"\xff\xd8")
    (assets / "equipment/gym-mat.json").write_text("{}")
    (assets / "equipment/gym-mat.bin").write_bytes(b"\x00")
    (assets / "equipment/gym3d-LICENSE.txt").write_text("MIT License Copyright (c) 2026 devteamdrew")
    (assets / "LICENSE.txt").write_text("MIT License Copyright (c) 2026 Mustafa Cihat Aykaş")
    catalog = [{"id": "push-up", "name": "Push-Up", "muscles": [{"name": "Chest", "share": 1.0}],
                "mistakes": [{"id": "sag", "region": "hips", "label": "Hips sag"}], "frames": 60, "fps": 30}]
    (assets / "catalog.json").write_text(json.dumps(catalog))
    fid = "strength__chest__mid_chest__push_up"
    (assets / "fitatlas_map.json").write_text(json.dumps({"exercises": {fid: {"clip": "push-up", "match": "exact"}}}))
    mapping = tmp_path / "mapping.py"
    mapping.write_text(f'S = "strength__"\nMAP = {{\n    S+"chest__mid_chest__push_up": ("push-up", "exact"),\n}}\n')
    content = tmp_path / "content.json"
    content.write_text(json.dumps(MINI_CONTENT))
    return {"assets": assets, "mapping": mapping, "content": content, "root": tmp_path}


def statuses(result) -> dict[str, str]:
    return {c.id: c.status for c in result.checks}

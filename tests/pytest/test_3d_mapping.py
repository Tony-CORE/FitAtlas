"""3D exercise mapping and exercise-muscle compatibility (tools/evaluation/evaluate_3d_mapping.py)."""
import json
import re

from conftest import statuses

import evaluate_3d_mapping as m3d
from evalcore import MUSCLES_3D


def test_real_mapping_passes_evaluation():
    r = m3d.evaluate()
    failed = [(c.id, c.findings[:3]) for c in r.checks if c.status == "fail"]
    assert not failed, failed
    assert r.coverage["mapped"] == r.coverage["exact"] + r.coverage["variant"]
    assert r.coverage["percent"] >= 69.0


def test_parser_reads_every_reviewed_entry(repo):
    mapping, dups = m3d.parse_mapping(repo / "tools/three_d/mapping.py")
    assert not dups
    # the AST reader must agree with what Python itself builds from the file
    ns = {}
    exec((repo / "tools/three_d/mapping.py").read_text(encoding="utf-8"), ns)
    assert mapping == ns["MAP"]


def test_duplicate_key_is_detected(mini_3d):
    p = mini_3d["mapping"]
    p.write_text(p.read_text().replace("}\n", '    S+"chest__mid_chest__push_up": ("push-up", "variant"),\n}\n'))
    r = m3d.evaluate(mini_3d["assets"], p, mini_3d["content"])
    assert statuses(r)["MAP-09"] == "fail"


def test_unknown_exercise_and_clip_are_detected(mini_3d):
    p = mini_3d["mapping"]
    p.write_text(p.read_text().replace("}\n", '    S+"chest__mid_chest__ghost": ("no-such-clip", "exact"),\n}\n'))
    st = statuses(m3d.evaluate(mini_3d["assets"], p, mini_3d["content"]))
    assert st["MAP-01"] == "fail" and st["MAP-02"] == "fail"


def test_invalid_match_kind_is_detected(mini_3d):
    p = mini_3d["mapping"]
    p.write_text(p.read_text().replace('"exact"', '"close-enough"'))
    assert statuses(m3d.evaluate(mini_3d["assets"], p, mini_3d["content"]))["MAP-03"] == "fail"


def test_app_map_drift_is_detected(mini_3d):
    (mini_3d["assets"] / "fitatlas_map.json").write_text(json.dumps({"exercises": {}}))
    st = statuses(m3d.evaluate(mini_3d["assets"], mini_3d["mapping"], mini_3d["content"]))
    assert st["MAP-04"] == "fail"


def test_muscle_mismatch_is_detected(mini_3d):
    # map the quads exercise to the chest clip: a wrong animation must be caught
    p = mini_3d["mapping"]
    p.write_text(p.read_text().replace("}\n", '    S+"chest__mid_chest__squat_like": ("push-up", "exact"),\n}\n'))
    amap = json.loads((mini_3d["assets"] / "fitatlas_map.json").read_text())
    amap["exercises"]["strength__chest__mid_chest__squat_like"] = {"clip": "push-up", "match": "exact"}
    (mini_3d["assets"] / "fitatlas_map.json").write_text(json.dumps(amap))
    r = m3d.evaluate(mini_3d["assets"], p, mini_3d["content"])
    st = statuses(r)
    assert st["MAP-11"] == "fail"
    assert st["MAP-10"] == "warn"   # two exercises with unrelated muscles share one clip


def test_unreviewed_exercise_with_3d_entry_is_detected(mini_3d):
    amap = json.loads((mini_3d["assets"] / "fitatlas_map.json").read_text())
    amap["exercises"]["strength__chest__mid_chest__squat_like"] = {"clip": "push-up", "match": "exact"}
    (mini_3d["assets"] / "fitatlas_map.json").write_text(json.dumps(amap))
    st = statuses(m3d.evaluate(mini_3d["assets"], mini_3d["mapping"], mini_3d["content"]))
    assert st["MAP-12"] == "fail"


def test_muscle_tables_in_sync_with_kotlin(repo):
    """The Python and Kotlin copies of the muscle table must not drift apart."""
    kt = (repo / "app/src/test/java/com/fitatlas/app/data/three/ThreeDIndexTest.kt").read_text(encoding="utf-8")
    pairs = re.findall(r'"([a-z_]+)" to listOf\(([^)]*)\)', kt)
    kotlin = {k: re.findall(r'"([^"]+)"', v) for k, v in pairs}
    assert kotlin == MUSCLES_3D

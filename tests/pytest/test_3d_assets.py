"""3D asset integrity: every clip has its files, headers are valid, licences ship with the meshes."""
from conftest import clip_bytes, statuses

import evaluate_3d_mapping as m3d


def _eval(w):
    return m3d.evaluate(w["assets"], w["mapping"], w["content"])


def test_minimal_world_passes(mini_3d):
    r = _eval(mini_3d)
    assert all(c.status == "pass" for c in r.checks), [(c.id, c.findings) for c in r.checks if c.status != "pass"]
    assert r.coverage["mapped"] == 1 and r.coverage["unsupported"] == 1


def test_missing_female_clip_is_detected(mini_3d):
    (mini_3d["assets"] / "clips/push-up-female.bin").unlink()
    assert statuses(_eval(mini_3d))["MAP-05"] == "fail"


def test_missing_rig_is_detected(mini_3d):
    (mini_3d["assets"] / "rigs/body-palm-male.bin").unlink()
    assert statuses(_eval(mini_3d))["MAP-05"] == "fail"


def test_missing_equipment_is_detected(mini_3d):
    (mini_3d["assets"] / "equipment/gym-mat.bin").unlink()
    assert statuses(_eval(mini_3d))["MAP-05"] == "fail"


def test_corrupt_header_is_detected(mini_3d):
    (mini_3d["assets"] / "clips/push-up-male.bin").write_bytes(clip_bytes("body-palm-male", magic=b"XXXX"))
    assert statuses(_eval(mini_3d))["MAP-06"] == "fail"


def test_wrong_model_rig_is_detected(mini_3d):
    (mini_3d["assets"] / "clips/push-up-female.bin").write_bytes(clip_bytes("body-palm-male"))
    assert statuses(_eval(mini_3d))["MAP-06"] == "fail"


def test_missing_gym_licence_is_detected(mini_3d):
    (mini_3d["assets"] / "equipment/gym3d-LICENSE.txt").unlink()
    assert statuses(_eval(mini_3d))["MAP-07"] == "fail"


def test_orphan_file_is_warned(mini_3d):
    (mini_3d["assets"] / "equipment/unused-thing.bin").write_bytes(b"\x00" * 10)
    r = _eval(mini_3d)
    assert statuses(r)["MAP-08"] == "warn"
    assert r.score == 100.0  # a warning is listed but does not lower the score


def test_catalogue_entry_without_mistakes_is_detected(mini_3d):
    import json
    cat = json.loads((mini_3d["assets"] / "catalog.json").read_text())
    cat[0]["mistakes"] = []
    (mini_3d["assets"] / "catalog.json").write_text(json.dumps(cat))
    assert statuses(_eval(mini_3d))["MAP-13"] == "fail"

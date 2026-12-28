"""Content JSON validation and exercise metadata integrity (tools/evaluation/evaluate_content.py)."""
from conftest import first_exercise, statuses

import evaluate_content


def test_real_content_passes_evaluation():
    r = evaluate_content.evaluate()
    failed = [(c.id, c.findings[:3]) for c in r.checks if c.status == "fail"]
    assert not failed, failed
    assert r.coverage["exercises"] >= 260
    assert r.score == 100.0


def test_missing_field_is_detected(content_copy):
    data, write = content_copy
    del first_exercise(data)["steps"]
    assert statuses(evaluate_content.evaluate(write()))["CONTENT-01"] == "fail"


def test_unknown_body_part_is_detected(content_copy):
    data, write = content_copy
    first_exercise(data)["secondary"].append("not_a_muscle")
    r = evaluate_content.evaluate(write())
    assert statuses(r)["CONTENT-07"] == "fail"
    assert r.score < 100


def test_empty_primary_is_detected(content_copy):
    data, write = content_copy
    first_exercise(data)["primary"] = []
    assert statuses(evaluate_content.evaluate(write()))["CONTENT-06"] == "fail"


def test_duplicate_id_is_detected(content_copy):
    data, write = content_copy
    a = first_exercise(data, "strength")
    b = first_exercise(data, "cardio")
    b["id"] = a["id"]
    st = statuses(evaluate_content.evaluate(write()))
    assert st["CONTENT-10"] == "fail"
    assert st["CONTENT-12"] == "fail"  # the copied id no longer starts with its parent


def test_bad_equipment_tag_is_detected(content_copy):
    data, write = content_copy
    first_exercise(data)["equip"] = ["spaceship"]
    st = statuses(evaluate_content.evaluate(write()))
    assert st["CONTENT-08"] == "fail"
    assert st["CONTENT-09"] == "fail"


def test_equipment_tags_must_match_text(content_copy):
    data, write = content_copy
    ex = first_exercise(data)            # "Incline dumbbell press", Dumbbells, bench
    ex["equip"] = ["bodyweight"]         # a valid tag, but wrong for this equipment text
    st = statuses(evaluate_content.evaluate(write()))
    assert st["CONTENT-08"] == "pass" and st["CONTENT-09"] == "fail"


def test_animation_without_pattern_is_detected(content_copy):
    data, write = content_copy
    first_exercise(data)["anim"] = "moonwalk"
    assert statuses(evaluate_content.evaluate(write()))["CONTENT-14"] == "fail"


def test_plan_seconds_mismatch_is_detected(content_copy):
    data, write = content_copy
    timed = next(a for c in data["categories"] for g in c["groups"] for a in g.get("activities", []) if a.get("plan"))
    timed["seconds"] += 30
    assert statuses(evaluate_content.evaluate(write()))["CONTENT-15"] == "fail"


def test_invalid_level_is_detected(content_copy):
    data, write = content_copy
    first_exercise(data)["level"] = "Expert"
    assert statuses(evaluate_content.evaluate(write()))["CONTENT-02"] == "fail"


def test_cli_exit_codes(content_copy, tmp_path):
    data, write = content_copy
    assert evaluate_content.main(["--content", str(write()), "--out", str(tmp_path / "ok.json")]) == 0
    first_exercise(data)["primary"] = []
    assert evaluate_content.main(["--content", str(write()), "--out", str(tmp_path / "bad.json")]) == 1
    assert evaluate_content.main(["--content", str(tmp_path / "missing.json"), "--out", str(tmp_path / "x.json")]) == 2

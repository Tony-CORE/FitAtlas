"""Workout plan evaluation (tools/evaluation/evaluate_plans.py) on synthetic exports and on the real
export written by the Kotlin PlanExportTest. These tests check the evaluator; the plans themselves come
from Kotlin — no plan generation is re-implemented in Python."""
import copy
import json

import pytest
from conftest import statuses

import evaluate_plans

CONTENT = {
    "version": 2,
    "bodyParts": [{"id": "mid_chest", "name": "Mid chest", "type": "MUSCLE"},
                  {"id": "j_shoulder", "name": "Shoulder", "type": "JOINT"}],
    "categories": [
        {"id": "strength", "groups": [{"id": "strength__chest", "targets": [{"id": "strength__chest__mid", "activities": [
            {"id": "s__push_up", "primary": ["mid_chest"], "secondary": ["j_shoulder"], "equip": ["bodyweight"], "level": "Beginner"},
            {"id": "s__bench", "primary": ["mid_chest"], "secondary": [], "equip": ["barbell", "bench"], "level": "Intermediate"},
            {"id": "s__ring_fly", "primary": ["mid_chest"], "secondary": [], "equip": ["bodyweight"], "level": "Advanced"},
            {"id": "s__floor_press", "primary": ["mid_chest"], "secondary": [], "equip": ["bodyweight"], "level": "Beginner"},
        ]}]}]},
        {"id": "warmup", "groups": [{"id": "warmup__wu_full", "activities": []}]},
    ],
}


def _item(eid, detail="3 × 8–12", reps=12, rest=90, strength=True, caution=False):
    return {"exerciseId": eid, "detail": detail, "restSec": rest, "repsHigh": reps, "strength": strength, "caution": caution}


def _week(n, items, sessions=3):
    days = []
    for d in range(7):
        if d < sessions:
            days.append({"day": d, "type": "STRENGTH", "title": f"S{d}", "minutes": 60, "warmup": "warmup__wu_full",
                         "cooldown": None, "items": copy.deepcopy(items)})
        else:
            days.append({"day": d, "type": "REST", "title": "Rest", "minutes": 0, "warmup": None, "cooldown": None, "items": []})
    return {"week": n, "phase": "Base", "days": days}


def _export(tmp_path, items, equipment="GYM", level="INTERMEDIATE", injuries=(), week5_items=None, sessions=3, days_per_week=3):
    plan = {"profile": {"goal": "MUSCLE", "level": level, "equipment": equipment, "daysPerWeek": days_per_week,
                        "minutesPerSession": 60, "injuries": list(injuries), "cardio": []},
            "programWeeks": 12, "weeks": [_week(1, items, sessions), _week(5, week5_items or items, sessions)]}
    ex = tmp_path / "plan-export.json"
    ex.write_text(json.dumps({"generator": "test", "plans": [plan]}))
    c = tmp_path / "content.json"
    c.write_text(json.dumps(CONTENT))
    return ex, c


def _eval(ex, c):
    return evaluate_plans.evaluate(ex, c)


def test_valid_synthetic_plan_passes(tmp_path):
    r = _eval(*_export(tmp_path, [_item("s__bench"), _item("s__floor_press")]))
    assert all(c.status == "pass" for c in r.checks), [(c.id, c.findings) for c in r.checks if c.status != "pass"]


def test_missing_export_is_not_measured(tmp_path):
    r = evaluate_plans.evaluate(tmp_path / "nope.json")
    assert not r.measured and r.score is None
    assert evaluate_plans.main(["--export", str(tmp_path / "nope.json"), "--out", str(tmp_path / "o.json")]) == 3


def test_unknown_exercise_is_detected(tmp_path):
    assert statuses(_eval(*_export(tmp_path, [_item("s__ghost")])))["PLAN-01"] == "fail"


def test_equipment_violation_detected(tmp_path):
    st = statuses(_eval(*_export(tmp_path, [_item("s__bench")], equipment="BODYWEIGHT")))
    assert st["PLAN-03"] == "fail"


def test_beginner_advanced_detected(tmp_path):
    st = statuses(_eval(*_export(tmp_path, [_item("s__ring_fly")], level="BEGINNER")))
    assert st["PLAN-04"] == "fail"


def test_unflagged_injury_detected(tmp_path):
    st = statuses(_eval(*_export(tmp_path, [_item("s__push_up")], injuries=["j_shoulder"])))
    assert st["PLAN-05"] == "fail"


def test_needless_caution_detected(tmp_path):
    # push-up flagged although floor press (same sub-muscle, safe, allowed) is not in the session
    st = statuses(_eval(*_export(tmp_path, [_item("s__push_up", caution=True)], injuries=["j_shoulder"], equipment="BODYWEIGHT")))
    assert st["PLAN-06"] == "fail"


def test_justified_caution_passes(tmp_path):
    items = [_item("s__floor_press"), _item("s__push_up", caution=True)]
    st = statuses(_eval(*_export(tmp_path, items, injuries=["j_shoulder"], equipment="BODYWEIGHT", level="BEGINNER")))
    assert st["PLAN-05"] == "pass" and st["PLAN-06"] == "pass"


@pytest.mark.parametrize("detail,reps,rest", [("9 × 8–12", 12, 90), ("3 × 12–8", 8, 90), ("three sets", 0, 90), ("3 × 8–12", 12, 600)])
def test_bad_prescription_detected(tmp_path, detail, reps, rest):
    st = statuses(_eval(*_export(tmp_path, [_item("s__bench", detail=detail, reps=reps, rest=rest)])))
    assert st["PLAN-07"] == "fail" or st["PLAN-08"] == "fail"


def test_wrong_session_count_detected(tmp_path):
    st = statuses(_eval(*_export(tmp_path, [_item("s__bench")], sessions=2, days_per_week=3)))
    assert st["PLAN-09"] == "fail"


def test_repeated_exercise_in_session_detected(tmp_path):
    st = statuses(_eval(*_export(tmp_path, [_item("s__bench"), _item("s__bench")])))
    assert st["PLAN-10"] == "fail"


def test_deload_more_sets_detected(tmp_path):
    heavy = [_item("s__bench", detail="5 × 8–12")]
    st = statuses(_eval(*_export(tmp_path, [_item("s__bench")], week5_items=heavy)))
    assert st["PLAN-11"] == "fail"


def test_real_export_passes(repo):
    export = repo / "app/build/adlc/plan-export.json"
    if not export.is_file():
        pytest.skip("app/build/adlc/plan-export.json not generated — run ./gradlew testDebugUnitTest --tests \"*PlanExportTest\"")
    r = evaluate_plans.evaluate(export)
    failed = [(c.id, c.findings[:3]) for c in r.checks if c.status == "fail"]
    assert not failed, failed
    assert r.coverage["profiles"] >= 200

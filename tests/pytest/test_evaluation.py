"""Evaluation utilities: scoring rules and the combined report."""
import json

import generate_report
from evalcore import FAIL, WARN, Check, DomainResult, write_result


def _dr(checks, weights=None, measured=True):
    return DomainResult("content", weights or {"a": 50, "b": 50}, checks, measured=measured)


def test_score_is_weighted_pass_rate():
    c1, c2, c3 = Check("1", "a", "x"), Check("2", "a", "y"), Check("3", "b", "z")
    c2.status = FAIL
    # a: 1/2 pass -> 0.5 * 50, b: 1/1 -> 50  => 75
    assert _dr([c1, c2, c3]).score == 75.0


def test_score_excludes_unmeasured_categories():
    c1 = Check("1", "a", "x")
    c1.status = FAIL
    # category b has no checks, so only a (0%) counts — the missing category is not treated as 100%
    assert _dr([c1]).score == 0.0


def test_warning_counts_as_pass_but_listed():
    c = Check("1", "a", "x")
    c.warn("something odd")
    d = _dr([c], {"a": 100}).to_dict()
    assert d["score"] == 100.0 and d["totals"]["warnings"] == 1 and c.status == WARN


def test_fail_overrides_warn():
    c = Check("1", "a", "x")
    c.fail("bad")
    c.warn("odd")
    assert c.status == FAIL


def test_unmeasured_domain_has_no_score():
    assert _dr([], measured=False).score is None


def test_overall_score_uses_only_measured_domains(tmp_path):
    good = Check("1", "a", "x")
    bad = Check("2", "a", "y")
    bad.status = FAIL
    write_result(DomainResult("content", {"a": 100}, [good]), tmp_path / "eval-content.json")
    write_result(DomainResult("3d_mapping", {"a": 100}, [good, bad]), tmp_path / "eval-3d_mapping.json")
    write_result(DomainResult("plans", {"a": 100}, [], measured=False, reason="no export"), tmp_path / "eval-plans.json")
    r = generate_report.build(tmp_path)
    # (35*100 + 35*50) / 70 = 75 ; plans excluded
    assert r["overall_score"] == 75.0
    assert r["not_measured"] == {"plans": "no export"}
    md = generate_report.markdown(r)
    assert "Not measured" in md and "no export" in md


def test_report_with_no_inputs_has_no_score(tmp_path):
    r = generate_report.build(tmp_path)
    assert r["overall_score"] is None
    assert set(r["not_measured"]) == {"content", "3d_mapping", "plans"}


def test_junit_summary(tmp_path):
    x = tmp_path / "j.xml"
    x.write_text('<testsuites><testsuite tests="5" failures="1" errors="0" skipped="1" time="1.5"/></testsuites>')
    s = generate_report.junit_summary(x)
    assert s == {"tests": 5, "failures": 1, "errors": 0, "skipped": 1, "time": 1.5, "passed": 3}


def test_write_result_records_commit_and_time(tmp_path):
    p = write_result(_dr([Check("1", "a", "x")], {"a": 1}), tmp_path / "r.json")
    d = json.loads(p.read_text())
    assert "generated_at" in d and "commit" in d

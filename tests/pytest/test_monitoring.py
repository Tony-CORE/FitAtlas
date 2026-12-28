"""Monitoring scripts: quality gate, performance/integrity monitor and build monitor."""
import json
import sys

import pytest
import yaml

import build_monitor
import performance_monitor
import quality_gate
from evalcore import FAIL, Check, DomainResult, write_result


@pytest.fixture
def config(repo):
    return yaml.safe_load((repo / "tools/monitoring/quality_gates.yaml").read_text(encoding="utf-8"))


def _write_evals(d, mapping_fail=False, coverage=69.7):
    ok = Check("1", "a", "x")
    write_result(DomainResult("content", {"a": 1}, [ok]), d / "eval-content.json")
    c = Check("2", "a", "y")
    if mapping_fail:
        c.status = FAIL
    write_result(DomainResult("3d_mapping", {"a": 1}, [c], coverage={"percent": coverage}), d / "eval-3d_mapping.json")


def _gates(config, d, profile="local"):
    return {g["id"]: g["status"] for g in quality_gate.evaluate_gates(config, quality_gate.collect_metrics(d), profile)}


def test_quality_gate_passes_on_clean_inputs(config, tmp_path):
    _write_evals(tmp_path)
    st = _gates(config, tmp_path)
    assert st["G-CONTENT"] == "pass" and st["G-MAPPING"] == "pass" and st["G-COVERAGE-3D"] == "pass"
    assert "fail" not in st.values()


def test_quality_gate_fails_on_failed_checks(config, tmp_path):
    _write_evals(tmp_path, mapping_fail=True)
    assert _gates(config, tmp_path)["G-MAPPING"] == "fail"
    assert quality_gate.main(["--dir", str(tmp_path)]) == 1


def test_coverage_drop_fails(config, tmp_path):
    _write_evals(tmp_path, coverage=50.0)
    assert _gates(config, tmp_path)["G-COVERAGE-3D"] == "fail"


def test_required_input_missing_fails_in_ci(config, tmp_path):
    _write_evals(tmp_path)
    st = _gates(config, tmp_path, profile="ci")
    assert st["G-PLANS"] == "fail" and st["G-PYTEST"] == "fail"   # not produced, but required in CI
    assert _gates(config, tmp_path, profile="local")["G-PLANS"] == "skipped"


def test_regressions_detected(tmp_path):
    previous = {"overall_score": 100.0, "totals": {"warnings": 0},
                "domains": {"3d_mapping": {"coverage": {"percent": 70.0}}}, "pytest": {"tests": 80}}
    metrics = {"evaluation": {"overall_score": 96.0, "warnings": 2}, "3d_mapping": {"coverage_percent": 69.7},
               "pytest": {"tests": 70}}
    found = quality_gate.regressions(metrics, previous)
    assert len(found) == 4


def test_integrity_detects_changed_asset(tmp_path):
    assets = tmp_path / "3d"
    (assets / "clips").mkdir(parents=True)
    (assets / "clips/a.bin").write_bytes(b"one")
    (assets / "b.json").write_text("{}")
    manifest = tmp_path / "m.json"
    manifest.write_text(json.dumps({"files": performance_monitor.asset_inventory(assets)}))
    assert performance_monitor.integrity(performance_monitor.asset_inventory(assets), manifest)["mismatches"] == 0
    (assets / "clips/a.bin").write_bytes(b"two")
    (assets / "c.bin").write_bytes(b"new")
    (assets / "b.json").unlink()
    res = performance_monitor.integrity(performance_monitor.asset_inventory(assets), manifest)
    assert res["changed"] == ["clips/a.bin"] and res["added"] == ["c.bin"] and res["missing"] == ["b.json"]


def test_repository_assets_match_manifest(repo):
    inv = performance_monitor.asset_inventory(repo / "app/src/main/assets/3d")
    res = performance_monitor.integrity(inv, repo / "tools/monitoring/asset-manifest.json")
    assert res["checked"] and res["mismatches"] == 0, res


def test_runtime_is_not_invented_without_benchmark(repo, tmp_path):
    r = performance_monitor.measure(None, repo / "app/src/main/assets/3d", repo / "tools/monitoring/asset-manifest.json", None)
    assert r["runtime"]["status"] == "not measured" and r["apk"] is None


def test_macrobenchmark_json_is_parsed(tmp_path):
    b = tmp_path / "bench.json"
    b.write_text(json.dumps({"benchmarks": [{"name": "open3d", "metrics": {"frameDurationCpuMs": {"minimum": 3, "median": 6, "maximum": 20}}}]}))
    r = performance_monitor.benchmark_metrics(b)
    assert r["status"] == "measured" and r["metrics"]["open3d.frameDurationCpuMs"]["median"] == 6


def test_build_monitor_records_failure_exit_code(tmp_path):
    hist = tmp_path / "h.jsonl"
    code = build_monitor.cmd_run("boom", [sys.executable, "-c", "import sys; sys.exit(3)"], hist)
    rec = json.loads(hist.read_text().splitlines()[-1])
    assert code == 3 and rec["status"] == "failure" and rec["exit_code"] == 3 and rec["duration_s"] >= 0


def test_collect_tests_parses_junit(tmp_path):
    res = tmp_path / "results"
    res.mkdir()
    (res / "TEST-a.xml").write_text('<testsuite name="A" tests="3" failures="1" errors="0" skipped="0" time="0.5">'
                                    '<testcase classname="A" name="ok"/><testcase classname="A" name="bad"><failure/></testcase>'
                                    '<testcase classname="A" name="ok2"/></testsuite>')
    out = tmp_path / "g.json"
    assert build_monitor.cmd_collect(res, out, tmp_path / "h.jsonl") == 1
    d = json.loads(out.read_text())
    assert d["tests"] == 3 and d["passed"] == 2 and d["failed_tests"] == ["A.bad"]


def test_collect_tests_without_results_is_reported(tmp_path):
    assert build_monitor.cmd_collect(tmp_path / "none", tmp_path / "g.json", tmp_path / "h.jsonl") == 3


def test_collect_tests_ignores_results_from_an_earlier_run(tmp_path):
    """Regression: a failed Gradle run left old XML behind, which was reported as this run's results."""
    import os
    import time
    res = tmp_path / "results"
    res.mkdir()
    old = res / "TEST-old.xml"
    old.write_text('<testsuite name="Old" tests="19" failures="0" errors="0" skipped="0" time="1"/>')
    past = time.time() - 3600
    os.utime(old, (past, past))
    out = tmp_path / "g.json"
    out.write_text("{}")  # summary from an earlier run
    assert build_monitor.cmd_collect(res, out, tmp_path / "h.jsonl", since=time.time()) == 3
    assert not out.exists()
    (res / "TEST-new.xml").write_text('<testsuite name="New" tests="2" failures="0" errors="0" skipped="0" time="1"/>')
    assert build_monitor.cmd_collect(res, out, tmp_path / "h.jsonl", since=time.time() - 10) == 0
    assert json.loads(out.read_text())["tests"] == 2

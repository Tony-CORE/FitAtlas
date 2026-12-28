"""Requirements traceability (tools/adlc/requirements.py) and documentation validation (validate_docs.py)."""
import copy
import shutil

import pytest
import yaml

import requirements as reqs
import validate_docs


@pytest.fixture(scope="module")
def data(repo):
    return yaml.safe_load((repo / "docs/adlc/requirements.yaml").read_text(encoding="utf-8"))


def test_repository_requirements_are_valid(data, repo):
    rep = reqs.validate(data, repo)
    assert rep["valid"], rep["errors"]
    assert rep["total"] >= 30


def test_every_implemented_requirement_has_evidence(data, repo):
    for r in data["requirements"]:
        if r["status"] == "implemented":
            assert r["sources"], r["id"]
            assert r["tests"] or r["verification"] == "manual", r["id"]


def test_missing_source_file_detected(data, repo):
    d = copy.deepcopy(data)
    d["requirements"][0]["sources"].append("app/src/main/java/DoesNotExist.kt")
    assert any("source not found" in e for e in reqs.validate(d, repo)["errors"])


def test_unknown_test_reference_detected(data, repo):
    d = copy.deepcopy(data)
    d["requirements"][0]["tests"].append("tests/pytest/test_content.py::test_that_does_not_exist")
    assert any("has no test named" in e for e in reqs.validate(d, repo)["errors"])


def test_implemented_without_evidence_rejected(data, repo):
    d = copy.deepcopy(data)
    d["requirements"][0].update(sources=[], tests=[], verification="automated")
    errs = reqs.validate(d, repo)["errors"]
    assert any("no repository evidence" in e for e in errs)
    assert any("verification 'automated' but no tests" in e for e in errs)


def test_planned_cannot_claim_tests(data, repo):
    d = copy.deepcopy(data)
    planned = next(r for r in d["requirements"] if r["status"] == "planned")
    planned["tests"] = ["tests/pytest/test_content.py::test_real_content_passes_evaluation"]
    assert any("planned requirements cannot list passing tests" in e for e in reqs.validate(d, repo)["errors"])


def test_duplicate_and_malformed_ids_detected(data, repo):
    d = copy.deepcopy(data)
    d["requirements"][1]["id"] = d["requirements"][0]["id"]
    d["requirements"][2]["id"] = "REQ-7"
    errs = reqs.validate(d, repo)["errors"]
    assert any("duplicate id" in e for e in errs) and any("must look like" in e for e in errs)


def test_traceability_matrix_is_current(data, repo):
    assert (repo / "docs/adlc/traceability.md").read_text(encoding="utf-8") == reqs.matrix(data)


def test_repository_docs_are_valid(repo):
    rep = validate_docs.validate(repo)
    assert rep["valid"], rep["errors"]


def _docs_copy(repo, tmp_path):
    root = tmp_path / "r"
    shutil.copytree(repo / "docs", root / "docs", ignore=shutil.ignore_patterns("screenshots", "*.png", "*.svg"))
    shutil.copytree(repo / ".claude", root / ".claude")
    shutil.copy(repo / "CLAUDE.md", root / "CLAUDE.md")
    # links in CLAUDE.md and docs point at real repository files; copy those too
    for f in ("README.md", "SECURITY.md", "THIRD_PARTY_NOTICES.md", "requirements-dev.txt"):
        if (repo / f).exists():
            shutil.copy(repo / f, root / f)
    for d in ("tools", "tests", ".github", "app/src/main/java", "app/src/test"):
        shutil.copytree(repo / d, root / d, ignore=shutil.ignore_patterns("__pycache__"))
    for f in ("app/build.gradle.kts", "app/src/main/AndroidManifest.xml"):
        (root / f).parent.mkdir(parents=True, exist_ok=True)
        shutil.copy(repo / f, root / f)
    return root


def test_broken_link_detected(repo, tmp_path):
    root = _docs_copy(repo, tmp_path)
    p = root / "docs/adlc/intent.md"
    p.write_text(p.read_text(encoding="utf-8") + "\n[gone](./nowhere.md)\n", encoding="utf-8")
    assert any("broken link" in e for e in validate_docs.validate(root)["errors"])


def test_unknown_requirement_id_detected(repo, tmp_path):
    root = _docs_copy(repo, tmp_path)
    p = root / "docs/adlc/spec.md"
    p.write_text(p.read_text(encoding="utf-8") + "\nSee FR-999.\n", encoding="utf-8")
    assert any("FR-999" in e for e in validate_docs.validate(root)["errors"])


def test_missing_retrospective_label_detected(repo, tmp_path):
    root = _docs_copy(repo, tmp_path)
    p = root / "docs/adlc/intent.md"
    p.write_text(p.read_text(encoding="utf-8").replace("Retrospective", "Document").replace("retrospective", "document"), encoding="utf-8")
    assert any("labelled 'Retrospective'" in e for e in validate_docs.validate(root)["errors"])

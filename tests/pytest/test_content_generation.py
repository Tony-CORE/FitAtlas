"""Content generation: tools/content/build_content.py must reproduce the bundled JSON exactly."""
import shutil
import subprocess
import sys


def _run_generator(src_dir, out):
    return subprocess.run([sys.executable, "build_content.py", str(out)], cwd=src_dir, capture_output=True, text=True)


def test_generator_reproduces_bundled_content(repo, tmp_path):
    work = tmp_path / "content"
    shutil.copytree(repo / "tools/content", work, ignore=shutil.ignore_patterns("__pycache__"))
    out = tmp_path / "out.json"
    r = _run_generator(work, out)
    assert r.returncode == 0, r.stdout + r.stderr
    # compare with normalised line endings: on Windows the generator writes CRLF
    norm = lambda b: b.replace(b"\r\n", b"\n")  # noqa: E731
    assert norm(out.read_bytes()) == norm((repo / "app/src/main/assets/fitness_content.json").read_bytes()), \
        "bundled content is out of date: run python tools/content/build_content.py app/src/main/assets/fitness_content.json"


def test_generator_rejects_unknown_body_part(repo, tmp_path):
    work = tmp_path / "content"
    shutil.copytree(repo / "tools/content", work, ignore=shutil.ignore_patterns("__pycache__"))
    src = work / "content_strength.py"
    text = src.read_text(encoding="utf-8")
    marker = '"upper_chest", "front_delt triceps_lateral j_shoulder j_elbow"'
    assert marker in text
    src.write_text(text.replace(marker, '"not_a_muscle", "front_delt triceps_lateral j_shoulder j_elbow"', 1), encoding="utf-8")
    out = tmp_path / "out.json"
    r = _run_generator(work, out)
    assert r.returncode == 1
    assert "unknown body part 'not_a_muscle'" in r.stdout
    assert not out.exists()

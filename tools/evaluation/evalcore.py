"""Shared helpers for the FitAtlas evaluation scripts.

Every evaluator produces a list of *checks*. A check is one rule applied to the whole data set,
with the individual violations recorded as findings. Scores are computed only from checks that
actually ran ("measured"); a domain with no input (for example plans before the Gradle export
exists) is reported as NOT MEASURED instead of getting an invented score.
"""
from __future__ import annotations

import json
import os
import sys
from dataclasses import asdict, dataclass, field
from datetime import datetime, timezone
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
CONTENT_JSON = REPO / "app/src/main/assets/fitness_content.json"
ASSETS_3D = REPO / "app/src/main/assets/3d"
REPORT_DIR = REPO / "build/adlc"

PASS, FAIL, WARN = "pass", "fail", "warn"

# FitAtlas muscle ids -> muscle names used by the 3D catalogue. Kept identical to the copy in
# app/src/test/.../ThreeDIndexTest.kt; tests/pytest/test_3d_mapping.py checks the two stay in sync.
MUSCLES_3D = {
    "neck": ["Neck", "Traps"], "upper_traps": ["Traps"], "mid_traps": ["Traps", "Upper Back"],
    "lower_traps": ["Traps", "Upper Back"], "rhomboids": ["Upper Back", "Traps"], "lats": ["Lats"],
    "teres_major": ["Lats", "Upper Back"], "erectors": ["Lower Back"], "front_delt": ["Front Delts"],
    "side_delt": ["Side Delts"], "rear_delt": ["Rear Delts"],
    "rotator_cuff": ["Rear Delts", "Front Delts", "Upper Back", "Side Delts"],
    "serratus": ["Chest", "Front Delts", "Core"], "upper_chest": ["Chest"], "mid_chest": ["Chest"],
    "lower_chest": ["Chest"], "biceps_long": ["Biceps"], "biceps_short": ["Biceps"],
    "brachialis": ["Biceps", "Forearms"], "brachioradialis": ["Forearms", "Biceps"],
    "triceps_long": ["Triceps"], "triceps_lateral": ["Triceps"], "triceps_medial": ["Triceps"],
    "forearm_flexors": ["Forearms"], "forearm_extensors": ["Forearms"], "grip": ["Forearms"],
    "rectus_abdominis": ["Core"], "obliques": ["Obliques", "Core"], "tva": ["Core"],
    "hip_flexors": ["Hip Flexors"], "glute_max": ["Glutes"], "glute_med": ["Abductors", "Glutes"],
    "hip_rotators": ["Glutes", "Abductors", "Adductors"], "adductors": ["Adductors"], "quads": ["Quads"],
    "rectus_femoris": ["Quads", "Hip Flexors"], "vastus_lateralis": ["Quads"], "vastus_medialis": ["Quads"],
    "hams_bf": ["Hamstrings"], "hams_medial": ["Hamstrings"], "gastrocnemius": ["Calves"],
    "soleus": ["Calves"], "tibialis": ["Tibialis", "Calves"],
}


@dataclass
class Check:
    id: str
    category: str
    description: str
    status: str = PASS
    checked: int = 0           # how many items the rule was applied to
    findings: list[str] = field(default_factory=list)

    def fail(self, msg: str):
        self.findings.append(msg)
        self.status = FAIL

    def warn(self, msg: str):
        self.findings.append(msg)
        if self.status != FAIL:
            self.status = WARN


@dataclass
class DomainResult:
    domain: str
    weights: dict[str, float]
    checks: list[Check]
    measured: bool = True
    reason: str = ""
    coverage: dict | None = None
    inputs: dict = field(default_factory=dict)

    def category_pass_rate(self, cat: str) -> float | None:
        cs = [c for c in self.checks if c.category == cat]
        if not cs:
            return None
        # A warning counts as passing for the score; it is still listed and can be gated separately.
        return sum(1 for c in cs if c.status != FAIL) / len(cs)

    @property
    def score(self) -> float | None:
        if not self.measured:
            return None
        total_w = got = 0.0
        for cat, w in self.weights.items():
            rate = self.category_pass_rate(cat)
            if rate is None:
                continue
            total_w += w
            got += w * rate
        return round(100 * got / total_w, 1) if total_w else None

    def to_dict(self) -> dict:
        return {
            "domain": self.domain,
            "measured": self.measured,
            "reason": self.reason,
            "score": self.score,
            "weights": self.weights,
            "category_pass_rates": {c: self.category_pass_rate(c) for c in self.weights},
            "totals": {
                "checks": len(self.checks),
                "passed": sum(c.status == PASS for c in self.checks),
                "failed": sum(c.status == FAIL for c in self.checks),
                "warnings": sum(c.status == WARN for c in self.checks),
            },
            "coverage": self.coverage,
            "inputs": self.inputs,
            "checks": [asdict(c) for c in self.checks],
        }


def load_json(path: Path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def walk_exercises(content: dict):
    """Yields (category, group, target_or_None, exercise) for every exercise in the content file."""
    for cat in content["categories"]:
        for g in cat["groups"]:
            for t in g.get("targets", []):
                for a in t["activities"]:
                    yield cat, g, t, a
            for a in g.get("activities", []):
                yield cat, g, None, a


def git_commit() -> str | None:
    head = REPO / ".git/HEAD"
    try:
        ref = head.read_text().strip()
        if ref.startswith("ref: "):
            p = REPO / ".git" / ref[5:]
            if p.exists():
                return p.read_text().strip()[:12]
            packed = REPO / ".git/packed-refs"
            for line in packed.read_text().splitlines() if packed.exists() else []:
                if line.endswith(ref[5:]):
                    return line.split()[0][:12]
            return None
        return ref[:12]
    except OSError:
        return None


def now_iso() -> str:
    return datetime.now(timezone.utc).replace(microsecond=0).isoformat()


def write_result(result: DomainResult, out: Path | None) -> Path:
    out = out or REPORT_DIR / f"eval-{result.domain}.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    data = result.to_dict()
    data["generated_at"] = now_iso()
    data["commit"] = git_commit()
    out.write_text(json.dumps(data, indent=2), encoding="utf-8")
    return out


def print_summary(result: DomainResult):
    d = result.to_dict()
    t = d["totals"]
    if not result.measured:
        print(f"[{result.domain}] NOT MEASURED: {result.reason}")
        return
    print(f"[{result.domain}] score {d['score']}  checks {t['checks']}  passed {t['passed']}  "
          f"failed {t['failed']}  warnings {t['warnings']}")
    for c in result.checks:
        if c.status != PASS:
            print(f"  {c.status.upper():4} {c.id}: {c.description} ({len(c.findings)} finding(s))")
            for f in c.findings[:5]:
                print(f"        - {f}")
            if len(c.findings) > 5:
                print(f"        ... {len(c.findings) - 5} more")


def exit_code(result: DomainResult, strict: bool) -> int:
    """0 = no failed checks; 1 = at least one failed check (or a warning with --strict)."""
    if any(c.status == FAIL for c in result.checks):
        return 1
    if strict and any(c.status == WARN for c in result.checks):
        return 1
    return 0


def add_tool_paths():
    for p in (REPO / "tools/content", REPO / "tools/three_d", REPO / "tools/anim"):
        if str(p) not in sys.path:
            sys.path.insert(0, str(p))


def rel(p: Path) -> str:
    try:
        return os.path.relpath(p, REPO).replace(os.sep, "/")
    except ValueError:
        return str(p)

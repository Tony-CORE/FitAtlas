LEVELS = {"B": "Beginner", "I": "Intermediate", "A": "Advanced"}


def S(s):
    return [x.strip() for x in s.split("|") if x.strip()] if s else []


def A(name, equip, level, rx, steps, cues, mistakes, primary, secondary="", seconds=None, plan=None):
    d = dict(name=name, equipment=equip, level=LEVELS[level], prescription=rx,
             steps=S(steps), cues=S(cues), mistakes=S(mistakes),
             primary=primary.split(), secondary=secondary.split())
    if seconds:
        d["seconds"] = seconds
    if plan:
        d["plan"] = plan
    return d


def R(name, seconds, rx, steps, cues, primary, secondary="", equip="Bodyweight", level="B", mistakes=""):
    """Timed drill used in mobility, warm-up and cool-down routines."""
    return A(name, equip, level, rx, steps, cues, mistakes, primary, secondary, seconds=seconds)


def T(id_, name, summary, activities):
    return dict(id=id_, name=name, summary=summary, activities=activities)


def G(id_, name, summary, targets=None, activities=None, routine=False):
    d = dict(id=id_, name=name, summary=summary, routine=routine)
    if targets:
        d["targets"] = targets
    if activities:
        d["activities"] = activities
    return d


def step(label, seconds, zone=""):
    return dict(label=label, seconds=seconds, zone=zone)


def plan(warm, rounds, work, cool):
    """warm/cool: (seconds, zone) or None; work: list of (label, seconds, zone)."""
    out = []
    if warm:
        out.append(step("Warm-up", warm[0], warm[1]))
    for r in range(1, rounds + 1):
        for label, sec, zone in work:
            lbl = f"{label} {r}/{rounds}" if rounds > 1 else label
            out.append(step(lbl, sec, zone))
    if cool:
        out.append(step("Cool-down", cool[0], cool[1]))
    return out

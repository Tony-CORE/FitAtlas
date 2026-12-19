"""Animated figure patterns for FitAtlas.

Single source of truth: preview.py renders these for checking, gen_kotlin.py turns them into
AnimationPatterns.kt. Angles are degrees measured from straight down; positive rotates toward the
figure's front (+x, facing right); 180 = straight up.
"""
import math

T, NECK, HEAD_R, UA, FA, TH, SH, FOOT = 0.30, 0.035, 0.055, 0.165, 0.15, 0.24, 0.23, 0.07
SHOULDER_AT = 0.93          # shoulder sits slightly below the top of the torso line
FRONT_SHOULDER_W, FRONT_HIP_W = 0.085, 0.055

DEFAULT = dict(torso=180, head=0, uaN=0, faN=0, uaF=0, faF=0, thN=0, shN=0, thF=0, shF=0,
               footN=90, footF=90, lift=0.0, shrug=0.0, bend=0.0)


def P(**kw):
    d = dict(DEFAULT)
    d.update(kw)
    return d


def stand(**kw):
    return P(**kw)


def legs_both(th, sh, d=0):
    return dict(thN=th, shN=sh, thF=th - d, shF=sh - d)


def arms_both(ua, fa, d=0):
    return dict(uaN=ua, faN=fa, uaF=ua - d, faF=fa - d)


# ---------- bike pedalling via 2-bone IK ----------
def _ik(hip, target, l1=TH, l2=SH, knee_forward=True):
    dx, dy = target[0] - hip[0], target[1] - hip[1]
    dist = min(math.hypot(dx, dy), l1 + l2 - 1e-4)
    a = math.atan2(dx, dy)                      # angle from down
    cos_k = (l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist)
    k = math.acos(max(-1, min(1, cos_k)))
    th = a + k if knee_forward else a - k
    kx, ky = hip[0] + l1 * math.sin(th), hip[1] + l1 * math.cos(th)
    sh = math.atan2(target[0] - kx, target[1] - ky)
    return math.degrees(th), math.degrees(sh)


def bike_poses(n=8):
    poses = []
    c, r = (0.06, 0.37), 0.085
    for i in range(n):
        a = 2 * math.pi * i / n
        pn = (c[0] + r * math.sin(a), c[1] - r * math.cos(a))
        pf = (c[0] - r * math.sin(a), c[1] + r * math.cos(a))
        thN, shN = _ik((0, 0), pn)
        thF, shF = _ik((0, 0), pf)
        poses.append(P(torso=128, head=-25, uaN=78, faN=55, uaF=74, faF=52,
                       thN=round(thN, 1), shN=round(shN, 1), thF=round(thF, 1), shF=round(shF, 1),
                       footN=round(100 + 10 * math.sin(a), 1), footF=round(100 - 10 * math.sin(a), 1)))
    return poses


RUN_A = P(torso=168, head=-8, thN=55, shN=-10, thF=-30, shF=-100, uaN=-45, faN=55, uaF=40, faF=130,
          footN=100, footF=20, lift=0.02)
RUN_B = P(torso=168, head=-8, thN=-30, shN=-100, thF=55, shF=-10, uaN=40, faN=130, uaF=-45, faF=55,
          footN=20, footF=100, lift=0.02)
WALK_A = P(thN=25, shN=8, thF=-18, shF=-30, uaN=-22, faN=-12, uaF=22, faF=30, footF=60)
WALK_B = P(thN=-18, shN=-30, thF=25, shF=8, uaN=22, faN=30, uaF=-22, faF=-12, footN=60)
SQUAT_A = P(**arms_both(80, 80, 6))
SQUAT_B = P(torso=142, head=-10, **arms_both(95, 95, 6), thN=96, shN=-27, thF=93, shF=-29)

# Each pattern: poses, cycle(False=ping-pong with holds), ms, view, anchor, props, weighted
PATTERNS = {
    # ---------------- strength ----------------
    "squat": dict(poses=[SQUAT_A, SQUAT_B], ms=2600, weighted=True),
    "squat_hold": dict(poses=[P(torso=142, head=-10, **arms_both(90, 90, 6), thN=90, shN=-25, thF=88, shF=-27),
                              P(torso=146, head=-10, **arms_both(92, 92, 6), thN=99, shN=-29, thF=96, shF=-31)], ms=3200),
    "hinge": dict(poses=[P(), P(torso=100, head=-8, thN=14, shN=-4, thF=14, shF=-4)], ms=3000, weighted=True),
    "hinge_stretch": dict(poses=[P(torso=150, thN=90, shN=90, thF=90, shF=90, **arms_both(110, 100, 4), footN=180, footF=180),
                                 P(torso=118, head=-10, thN=90, shN=90, thF=90, shF=90, **arms_both(98, 92, 4), footN=180, footF=180)],
                          ms=3600, anchor="FIXED"),
    "lunge": dict(poses=[P(), P(thN=86, shN=0, thF=-16, shF=-82, footF=40)], ms=2800, weighted=True),
    "lunge_stretch": dict(poses=[P(thN=80, shN=4, thF=-22, shF=-84, footF=40, uaN=175, faN=178, uaF=172, faF=176),
                                 P(torso=186, thN=88, shN=10, thF=-34, shF=-80, footF=40, uaN=178, faN=182, uaF=175, faF=180)],
                          ms=3600),
    "quad_stretch": dict(poses=[P(thN=-6, shN=-168, uaN=-18, faN=-4, footN=-150), P(thN=-10, shN=-178, uaN=-22, faN=-6, footN=-160)], ms=3400),
    "bench_press": dict(poses=[P(torso=-90, head=0, uaN=180, faN=180, uaF=178, faF=178, thN=75, shN=0, thF=72, shF=-4),
                               P(torso=-90, head=0, uaN=97, faN=178, uaF=95, faF=176, thN=75, shN=0, thF=72, shF=-4)],
                        ms=2600, anchor="FIXED", props=["BENCH"], weighted=True),
    "push_up": dict(poses=[P(torso=108, head=0, uaN=0, faN=0, uaF=-2, faF=-2, thN=-70, shN=-70, thF=-70, shF=-70, footN=0, footF=0),
                           P(torso=97, head=0, uaN=-52, faN=22, uaF=-54, faF=20, thN=-82, shN=-82, thF=-82, shF=-82, footN=0, footF=0)],
                    ms=2400),
    "dip": dict(poses=[P(torso=176, uaN=0, faN=0, uaF=0, faF=0, thN=10, shN=-25, thF=8, shF=-28),
                       P(torso=160, uaN=-62, faN=2, uaF=-62, faF=2, thN=20, shN=-20, thF=18, shF=-24)],
                ms=2400, anchor="HANDS", props=["DIP_BARS"]),
    "pullup": dict(poses=[P(**arms_both(180, 180, 3), thN=6, shN=-15, thF=4, shF=-18),
                          P(uaN=24, faN=174, uaF=22, faF=172, thN=10, shN=-25, thF=8, shF=-28)],
                   ms=2600, anchor="HANDS", props=["BAR_OVERHEAD"]),
    "hang": dict(poses=[P(torso=178, **arms_both(180, 180, 2), thN=4, shN=-8), P(torso=182, **arms_both(180, 180, 2), thN=8, shN=-4)],
                 ms=3000, anchor="HANDS", props=["BAR_OVERHEAD"]),
    "leg_raise": dict(poses=[P(**arms_both(180, 180, 2), thN=4, shN=-6, thF=2, shF=-8),
                             P(**arms_both(180, 180, 2), thN=100, shN=8, thF=98, shF=6)],
                      ms=2600, anchor="HANDS", props=["BAR_OVERHEAD"]),
    "pulldown": dict(poses=[P(torso=176, **arms_both(170, 172, 3), **legs_both(90, 0, 2)),
                            P(torso=170, uaN=22, faN=168, uaF=20, faF=166, **legs_both(90, 0, 2))],
                     ms=2600, anchor="FIXED", props=["SEAT", "CABLE_TOP"]),
    "row": dict(poses=[P(torso=122, head=-15, thN=16, shN=-6, thF=16, shF=-6),
                       P(torso=122, head=-15, uaN=-60, faN=4, uaF=-58, faF=6, thN=16, shN=-6, thF=16, shF=-6)],
                ms=2400, weighted=True),
    "erg": dict(poses=[P(torso=158, head=-10, **arms_both(95, 95, 3), thN=135, shN=40, thF=133, shF=38, footN=170, footF=170),
                       P(torso=200, head=-10, uaN=-40, faN=75, uaF=-42, faF=72, thN=93, shN=92, thF=92, shF=91, footN=175, footF=175)],
                ms=2200, anchor="FIXED", props=["RAIL"]),
    "skierg": dict(poses=[P(**arms_both(170, 172, 3)), P(torso=128, head=-10, **arms_both(-8, -6, 3), **legs_both(22, -16))],
                   ms=2000, props=["CABLE_TOP"]),
    "sled_push": dict(poses=[P(torso=118, head=-10, **arms_both(98, 98, 2), thN=45, shN=-35, thF=-35, shF=-70, footF=30),
                             P(torso=118, head=-10, **arms_both(98, 98, 2), thN=-35, shN=-70, thF=45, shF=-35, footN=30)],
                      ms=1300, cycle=True, props=["SLED"]),
    "press_overhead": dict(poses=[P(uaN=32, faN=172, uaF=28, faF=170), P(uaN=176, faN=180, uaF=174, faF=178)], ms=2400, weighted=True),
    "lateral_raise": dict(poses=[P(uaN=12, faN=12, thN=5, shN=5), P(uaN=88, faN=86, thN=5, shN=5)], ms=2400, view="FRONT", weighted=True),
    "front_raise": dict(poses=[P(**arms_both(6, 6, 4)), P(**arms_both(90, 90, 6))], ms=2400, weighted=True),
    "rear_delt": dict(poses=[P(torso=110, head=-12, thN=14, shN=-5, thF=14, shF=-5),
                             P(torso=110, head=-12, uaN=-75, faN=-80, uaF=-72, faF=-78, thN=14, shN=-5, thF=14, shF=-5)],
                      ms=2400, weighted=True),
    "rotation": dict(poses=[P(uaN=6, faN=-75, thN=5, shN=5), P(uaN=6, faN=70, thN=5, shN=5)], ms=2400, view="FRONT"),
    "curl": dict(poses=[P(uaN=4, faN=6, uaF=2, faF=4), P(uaN=8, faN=150, uaF=6, faF=146)], ms=2200, weighted=True),
    "pushdown": dict(poses=[P(uaN=-4, faN=128, uaF=-6, faF=124), P(uaN=-2, faN=2, uaF=-4, faF=0)], ms=2200, props=["CABLE_TOP"]),
    "overhead_ext": dict(poses=[P(uaN=168, faN=-20, uaF=166, faF=-22), P(uaN=170, faN=176, uaF=168, faF=174)], ms=2400, weighted=True),
    "fly": dict(poses=[P(uaN=85, faN=88, thN=5, shN=5), P(uaN=-25, faN=-150, thN=5, shN=5)], ms=2600, view="FRONT", weighted=True),
    "shrug": dict(poses=[P(uaN=4, faN=4, thN=5, shN=5), P(uaN=4, faN=4, thN=5, shN=5, shrug=1.0)], ms=2000, view="FRONT", weighted=True),
    "carry": dict(poses=[P(thN=22, shN=6, thF=-16, shF=-28, footF=60), P(thN=-16, shN=-28, thF=22, shF=6, footN=60)],
                  ms=1100, cycle=True, weighted=True),
    "calf_raise": dict(poses=[P(), P(footN=38, footF=38)], ms=2000, weighted=True),
    "plank": dict(poses=[P(torso=102, uaN=0, faN=90, uaF=-2, faF=88, **legs_both(-79, -79), footN=0, footF=0),
                         P(torso=104, uaN=0, faN=90, uaF=-2, faF=88, **legs_both(-78, -78), footN=0, footF=0)],
                  ms=3000, anchor="FIXED"),
    "bridge": dict(poses=[P(torso=-88, uaN=-80, faN=-85, uaF=-82, faF=-86, thN=125, shN=25, thF=123, shF=23, footN=110, footF=110),
                          P(torso=-68, uaN=-60, faN=-65, uaF=-62, faF=-66, thN=100, shN=10, thF=98, shF=8, footN=100, footF=100)],
                   ms=2400),
    "leg_curl": dict(poses=[P(torso=-90, head=10, **arms_both(-90, -90, 2), **legs_both(90, 90, 2), footN=0, footF=0),
                            P(torso=-90, head=10, **arms_both(-90, -90, 2), thN=90, shN=205, thF=88, shF=203, footN=110, footF=110)],
                     ms=2400, anchor="FIXED", props=["BENCH"]),
    "leg_extension": dict(poses=[P(torso=176, **arms_both(8, 8, 2), **legs_both(90, 4, 2)),
                                 P(torso=176, **arms_both(8, 8, 2), **legs_both(90, 86, 2), footN=170, footF=170)],
                          ms=2400, anchor="FIXED", props=["SEAT"]),
    "abduction": dict(poses=[P(thN=4, shN=4, thF=4, shF=4), P(thN=34, shN=34, thF=4, shF=4)], ms=2200, view="FRONT", asym=True),
    "leg_swing": dict(poses=[P(uaN=90, faN=90, thN=-35, shN=-38), P(uaN=90, faN=90, thN=58, shN=56)], ms=1600),
    # ---------------- core / floor ----------------
    "crunch": dict(poses=[P(torso=-90, uaN=95, faN=95, uaF=93, faF=93, thN=140, shN=40, thF=138, shF=38, footN=120, footF=120),
                          P(torso=-122, uaN=115, faN=110, uaF=113, faF=108, thN=140, shN=40, thF=138, shF=38, footN=120, footF=120)],
                   ms=2200, anchor="FIXED"),
    "dead_bug": dict(poses=[P(torso=-90, **arms_both(180, 180, 2), thN=180, shN=90, thF=178, shF=90, footN=180, footF=180),
                            P(torso=-90, uaN=-92, faN=-92, uaF=180, faF=180, thN=180, shN=90, thF=95, shF=95, footN=180, footF=180)],
                     ms=2600, anchor="FIXED"),
    "bird_dog": dict(poses=[P(torso=104, head=0, **arms_both(0, 0, 2), thN=0, shN=-90, thF=-2, shF=-90, footN=-90, footF=-90),
                            P(torso=104, head=0, uaN=100, faN=100, uaF=0, faF=0, thN=0, shN=-90, thF=-95, shF=-95, footN=-90, footF=-150)],
                     ms=2800, anchor="FIXED"),
    "cat_cow": dict(poses=[P(torso=104, head=-40, bend=0.05, **arms_both(0, 0, 2), thN=0, shN=-90, thF=-2, shF=-90, footN=-90, footF=-90),
                           P(torso=100, head=25, bend=-0.04, **arms_both(0, 0, 2), thN=0, shN=-90, thF=-2, shF=-90, footN=-90, footF=-90)],
                    ms=3400, anchor="FIXED"),
    "child_pose": dict(poses=[P(torso=84, head=-20, bend=0.03, **arms_both(92, 92, 2), thN=60, shN=-90, thF=58, shF=-90, footN=-90, footF=-90),
                              P(torso=90, head=-20, bend=0.05, **arms_both(95, 95, 2), thN=60, shN=-90, thF=58, shF=-90, footN=-90, footF=-90)],
                       ms=4000, anchor="FIXED", props=["BREATH"]),
    "floor_stretch": dict(poses=[P(torso=-90, uaN=150, faN=110, uaF=148, faF=108, thN=172, shN=80, thF=90, shF=90, footN=160, footF=180),
                                 P(torso=-90, uaN=160, faN=125, uaF=158, faF=122, thN=200, shN=100, thF=90, shF=90, footN=170, footF=180)],
                          ms=3600, anchor="FIXED"),
    "twist": dict(poses=[P(torso=168, uaN=80, faN=85, thN=5, shN=5), P(torso=192, uaN=95, faN=100, thN=5, shN=5)], ms=3000, view="FRONT"),
    "arm_stretch": dict(poses=[P(uaN=-82, faN=-86, uaF=-25, faF=-120, thN=5, shN=5, thF=5, shF=5), P(uaN=-88, faN=-95, uaF=-30, faF=-128, thN=5, shN=5, thF=5, shF=5)], ms=3200, view="FRONT", asym=True),
    "neck": dict(poses=[P(head=-32, thN=5, shN=5), P(head=32, thN=5, shN=5)], ms=3200, view="FRONT"),
    "arm_circle": dict(poses=[P(**arms_both(a, a, 0)) for a in (0, 90, 180, 270)], ms=2800, cycle=True),
    "breathing": dict(poses=[P(**arms_both(2, 2, 2)), P(**arms_both(10, 10, 2), shrug=0.3)], ms=4000, props=["BREATH"]),
    # ---------------- cardio ----------------
    "run": dict(poses=[RUN_A, RUN_B], ms=700, cycle=True),
    "walk": dict(poses=[WALK_A, WALK_B], ms=1100, cycle=True),
    "bike": dict(poses=bike_poses(), ms=1100, cycle=True, anchor="FIXED", props=["BIKE"]),
    "swim": dict(poses=[P(torso=90, head=10, uaN=a, faN=a, uaF=(a + 180) % 360, faF=(a + 180) % 360,
                          thN=-90 + k, shN=-90 + k, thF=-90 - k, shF=-90 - k, footN=-90, footF=-90)
                        for a, k in ((90, 6), (0, -6), (-90, 6), (180, -6))],
                 ms=2000, cycle=True, anchor="FIXED", props=["WATER"]),
    "jump": dict(poses=[P(torso=140, head=-10, **arms_both(-20, -10, 4), thN=96, shN=-27, thF=93, shF=-29),
                        P(**arms_both(172, 176, 4), lift=0.12, footN=30, footF=30)], ms=1500),
    "jumping_jack": dict(poses=[P(uaN=8, faN=8, thN=4, shN=4), P(uaN=165, faN=170, thN=18, shN=18, lift=0.04)], ms=1000, view="FRONT"),
    "wall_ball": dict(poses=[P(torso=145, head=-5, uaN=35, faN=150, uaF=32, faF=148, thN=96, shN=-27, thF=93, shF=-29),
                             P(uaN=168, faN=172, uaF=166, faF=170, lift=0.05, footN=40, footF=40)], ms=1600, props=["BALL"]),
}

for k, v in PATTERNS.items():
    v.setdefault("cycle", False)
    v.setdefault("view", "SIDE")
    v.setdefault("anchor", "GROUND")
    v.setdefault("props", [])
    v.setdefault("weighted", False)
    v.setdefault("asym", False)
    if v["view"] == "FRONT" and not v["asym"]:
        for pz in v["poses"]:
            for a, b in (("uaN", "uaF"), ("faN", "faF"), ("thN", "thF"), ("shN", "shF")):
                pz[b] = pz[a]


# ---------------- forward kinematics (mirrors the Kotlin renderer) ----------------
def d(a):
    r = math.radians(a)
    return math.sin(r), math.cos(r)


def add(p, a, l):
    s, c = d(a)
    return (p[0] + s * l, p[1] + c * l)


def points(pose, view="SIDE"):
    o = {}
    hip = (0.0, 0.0)
    if view == "SIDE":
        o["hip"] = hip
        o["neck"] = add(hip, pose["torso"], T)
        sh = add(hip, pose["torso"], T * SHOULDER_AT)
        sh = (sh[0], sh[1] - 0.035 * pose["shrug"])
        o["shN"] = o["shF"] = sh
        o["head"] = add(o["neck"], pose["torso"] + pose["head"], NECK + HEAD_R)
        o["hipN"] = o["hipF"] = hip
        for side in "NF":
            o["el" + side] = add(sh, pose["ua" + side], UA)
            o["wr" + side] = add(o["el" + side], pose["fa" + side], FA)
            o["kn" + side] = add(hip, pose["th" + side], TH)
            o["an" + side] = add(o["kn" + side], pose["sh" + side], SH)
            o["to" + side] = add(o["an" + side], pose["foot" + side], FOOT)
    else:  # FRONT: near = screen-right limbs, far = mirrored
        o["hip"] = hip
        o["neck"] = add(hip, pose["torso"], T)
        top = add(hip, pose["torso"], T * SHOULDER_AT)
        lift = 0.035 * pose["shrug"]
        o["shN"] = (top[0] + FRONT_SHOULDER_W, top[1] - lift)
        o["shF"] = (top[0] - FRONT_SHOULDER_W, top[1] - lift)
        o["head"] = add(o["neck"], 180 + pose["head"], NECK + HEAD_R)
        o["hipN"] = (FRONT_HIP_W, 0.0)
        o["hipF"] = (-FRONT_HIP_W, 0.0)
        for side, sgn in (("N", 1), ("F", -1)):
            o["el" + side] = add(o["sh" + side], sgn * pose["ua" + side], UA)
            o["wr" + side] = add(o["el" + side], sgn * pose["fa" + side], FA)
            o["kn" + side] = add(o["hip" + side], sgn * pose["th" + side], TH)
            o["an" + side] = add(o["kn" + side], sgn * pose["sh" + side], SH)
            o["to" + side] = (o["an" + side][0] + sgn * 0.02, o["an" + side][1] + 0.0)
    return o


def lerp_angle(a, b, t):
    diff = (b - a + 540) % 360 - 180
    return a + diff * t


def ease(t):
    return t * t * (3 - 2 * t)


def pose_at(pattern, t):
    poses = pattern["poses"]
    if pattern["cycle"]:
        n = len(poses)
        x = (t % 1.0) * n
        i = int(x) % n
        f = x - int(x)
        a, b = poses[i], poses[(i + 1) % n]
        f = f if n > 2 else ease(f)
    else:
        a, b = poses[0], poses[-1]
        # hold 15%, move 35%, hold 15%, return 35%
        t = t % 1.0
        if t < 0.15: f = 0
        elif t < 0.5: f = ease((t - 0.15) / 0.35)
        elif t < 0.65: f = 1
        else: f = 1 - ease((t - 0.65) / 0.35)
    out = {}
    for k in a:
        if k in ("lift", "shrug", "bend"):
            out[k] = a[k] + (b[k] - a[k]) * f
        else:
            out[k] = lerp_angle(a[k], b[k], f)
    return out


def placed(pattern, t, ground_y=None, hand_y=None):
    """Points after applying the anchor. Returns (points, ground_line_y or None)."""
    pose = pose_at(pattern, t)
    pts = points(pose, pattern["view"])
    if pattern["anchor"] == "GROUND":
        g = max(p[1] for p in pts.values()) + 0.0
        dy = -g - pose["lift"]
        pts = {k: (v[0], v[1] + dy) for k, v in pts.items()}
        return pts, 0.0
    if pattern["anchor"] == "HANDS":
        w = pts["wrN"]
        dy = -w[1]
        dx = -w[0]
        pts = {k: (v[0] + dx, v[1] + dy) for k, v in pts.items()}
        return pts, None
    return pts, None

import json, re, sys
from content_strength import STRENGTH
from content_other import CARDIO, MOBILITY, WARMUP, COOLDOWN

BP = {}
def bp(type_, pairs):
    for i, n in pairs:
        BP[i] = (n, type_)

bp("MUSCLE", [("neck","Neck flexors & extensors"),("upper_traps","Upper trapezius"),("mid_traps","Middle trapezius"),
  ("lower_traps","Lower trapezius"),("rhomboids","Rhomboids"),("lats","Latissimus dorsi (lats)"),("teres_major","Teres major"),
  ("erectors","Erector spinae (lower back)"),("front_delt","Front delts"),("side_delt","Side delts"),("rear_delt","Rear delts"),
  ("rotator_cuff","Rotator cuff"),("serratus","Serratus anterior"),("upper_chest","Upper chest"),("mid_chest","Mid chest"),
  ("lower_chest","Lower chest"),("biceps_long","Biceps long head"),("biceps_short","Biceps short head"),("brachialis","Brachialis"),
  ("brachioradialis","Brachioradialis"),("triceps_long","Triceps long head"),("triceps_lateral","Triceps lateral head"),
  ("triceps_medial","Triceps medial head"),("forearm_flexors","Forearm flexors"),("forearm_extensors","Forearm extensors"),
  ("grip","Grip"),("rectus_abdominis","Rectus abdominis"),("obliques","Obliques"),("tva","Transverse abdominis (deep core)"),
  ("hip_flexors","Hip flexors"),("glute_max","Gluteus maximus"),("glute_med","Gluteus medius & minimus"),
  ("hip_rotators","Deep hip rotators (piriformis)"),("adductors","Adductors (inner thigh)"),("quads","Quadriceps"),
  ("rectus_femoris","Rectus femoris"),("vastus_lateralis","Vastus lateralis"),("vastus_medialis","Vastus medialis"),
  ("hams_bf","Hamstrings – biceps femoris"),("hams_medial","Hamstrings – semitendinosus/membranosus"),
  ("gastrocnemius","Gastrocnemius"),("soleus","Soleus"),("tibialis","Tibialis anterior")])
bp("JOINT", [("j_cervical","Neck (cervical spine)"),("j_thoracic","Upper back (thoracic spine)"),("j_lumbar","Lower back (lumbar spine)"),
  ("j_shoulder","Shoulder"),("j_scapula","Shoulder blades"),("j_elbow","Elbow"),("j_wrist","Wrist"),("j_hip","Hip"),
  ("j_knee","Knee"),("j_ankle","Ankle & foot")])
bp("SYSTEM", [("cardio_system","Heart & lungs")])

CATEGORIES = [
    ("strength", "Muscle Building", "Train every muscle down to the sub-muscle", "strength", STRENGTH),
    ("cardio", "Cardio", "VO2 max, Zone 2, fat loss and more", "cardio", CARDIO),
    ("mobility", "Mobility", "Joint-by-joint drills and daily flows", "mobility", MOBILITY),
    ("warmup", "Warm-up", "Guided routines before you train", "warmup", WARMUP),
    ("cooldown", "Cool-down", "Stretch, breathe and recover", "cooldown", COOLDOWN),
]

def slug(s):
    return re.sub(r"[^a-z0-9]+", "_", s.lower()).strip("_")

used = set()
errors = []

def fix(acts, prefix):
    for a in acts:
        base = f"{prefix}__{slug(a['name'])}"
        i, aid = 2, base
        while aid in used:
            aid = f"{base}_{i}"; i += 1
        used.add(aid)
        a["id"] = aid
        for k in ("primary", "secondary"):
            for b in a[k]:
                if b not in BP:
                    errors.append(f"{aid}: unknown body part '{b}'")
        if not a["primary"]:
            errors.append(f"{aid}: no primary target")
        if a.get("plan"):
            a["seconds"] = sum(s["seconds"] for s in a["plan"])
        # Re-order keys with id first for readability
        a_copy = dict(a); a.clear(); a.update({"id": aid, **{k: v for k, v in a_copy.items() if k != "id"}})

cats = []
total = 0
for cid, name, tagline, icon, groups in CATEGORIES:
    for g in groups:
        g_id = f"{cid}__{g['id']}"
        g["id"] = g_id
        for t in g.get("targets", []):
            t["id"] = f"{g_id}__{t['id']}"
            fix(t["activities"], t["id"]); total += len(t["activities"])
        if g.get("activities"):
            fix(g["activities"], g_id); total += len(g["activities"])
    cats.append(dict(id=cid, name=name, tagline=tagline, icon=icon, groups=groups))

if errors:
    print("\n".join(errors)); sys.exit(1)

out = dict(version=1, bodyParts=[dict(id=k, name=v[0], type=v[1]) for k, v in BP.items()], categories=cats)
path = sys.argv[1]
with open(path, "w", encoding="utf-8") as f:
    json.dump(out, f, ensure_ascii=False, indent=1)
print("activities:", total, "groups:", sum(len(c["groups"]) for c in cats))

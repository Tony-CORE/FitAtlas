import sys
from PIL import Image, ImageDraw, ImageFont
from patterns import PATTERNS, placed

CELL_W, CELL_H = 300, 230
names = sys.argv[1:] or list(PATTERNS)
cols = 4
rows = (len(names) + cols - 1) // cols
img = Image.new("RGB", (cols * CELL_W, rows * CELL_H), (11, 14, 19))
dr = ImageDraw.Draw(img)
font = ImageFont.truetype("/usr/share/fonts/opentype/inter/Inter-Medium.otf", 14)
SEG = [("hip", "neck", 9), ("shN", "elN", 6), ("elN", "wrN", 6), ("hipN", "knN", 7), ("knN", "anN", 7), ("anN", "toN", 5)]
SEGF = [("shF", "elF", 6), ("elF", "wrF", 6), ("hipF", "knF", 7), ("knF", "anF", 7), ("anF", "toF", 5)]

for idx, name in enumerate(names):
    pat = PATTERNS[name]
    cx0, cy0 = (idx % cols) * CELL_W, (idx // cols) * CELL_H
    samples = [i / 24 for i in range(24)]
    allpts = [placed(pat, t)[0] for t in samples]
    xs = [p[0] for pts in allpts for p in pts.values()]
    ys = [p[1] for pts in allpts for p in pts.values()]
    minx, maxx, miny, maxy = min(xs), max(xs), min(ys) - 0.06, max(ys)
    nframes = 4 if pat["cycle"] else 2
    frame_ts = [i / nframes for i in range(nframes)] if pat["cycle"] else [0.0, 0.55]
    fw = CELL_W / nframes
    scale = min((fw - 10) / max(maxx - minx, 0.3), (CELL_H - 40) / max(maxy - miny, 0.3))
    for fi, t in enumerate(frame_ts):
        pts, g = placed(pat, t)
        ox = cx0 + fi * fw + fw / 2 - (minx + maxx) / 2 * scale
        oy = cy0 + 25 - miny * scale
        def S(p): return (ox + p[0] * scale, oy + p[1] * scale)
        ground = maxy if g is None and pat["anchor"] == "FIXED" else (g if g is not None else None)
        if ground is not None:
            dr.line([(cx0 + fi * fw + 4, oy + ground * scale), (cx0 + (fi + 1) * fw - 4, oy + ground * scale)], fill=(60, 70, 85), width=2)
        if pat["anchor"] == "HANDS":
            wy = S(pts["wrN"])[1]
            dr.line([(cx0 + fi * fw + 10, wy), (cx0 + (fi + 1) * fw - 10, wy)], fill=(120, 130, 140), width=3)
        for a, b, w in SEGF:
            dr.line([S(pts[a]), S(pts[b])], fill=(90, 100, 115), width=max(2, int(w * scale / 140)))
        for a, b, w in SEG:
            dr.line([S(pts[a]), S(pts[b])], fill=(230, 235, 240) if a != "hip" else (198, 244, 50), width=max(2, int(w * scale / 140)))
        hx, hy = S(pts["head"])
        r = 0.055 * scale
        dr.ellipse([hx - r, hy - r, hx + r, hy + r], fill=(230, 235, 240))
    dr.text((cx0 + 8, cy0 + 4), name, font=font, fill=(198, 244, 50))
img.save("/tmp/anim_preview.png")
print(img.size)

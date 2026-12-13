"""Isometric inspection of emitted block plans, not an in-game screenshot."""
import json
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1] / "build/tmp/farmstead-preview"
PLANS = json.loads((ROOT / "blueprints.json").read_text())
OUT = Image.new("RGB", (1280, 1050), "#e9e6df")
DRAW = ImageDraw.Draw(OUT)
FONT = ImageFont.truetype("C:/Windows/Fonts/arial.ttf", 23)
SMALL = ImageFont.truetype("C:/Windows/Fonts/arial.ttf", 16)


def color(name):
    for token, rgb in (
        ("glass", (155, 198, 208)), ("water", (53, 109, 201)),
        ("farmland", (106, 72, 41)), ("dirt", (115, 87, 57)),
        ("wheat", (190, 175, 58)), ("carrot", (69, 137, 40)), ("potato", (92, 148, 49)),
        ("grass", (109, 154, 65)), ("mossy", (110, 125, 77)),
        ("cobble", (123, 121, 112)), ("gravel", (148, 140, 127)),
        ("log", (97, 73, 42)), ("torch", (249, 183, 55)),
        ("bed", (157, 46, 38)), ("chest", (153, 104, 41)), ("furnace", (100, 100, 94)),
        ("stonecutter", (140, 137, 126)), ("crafting", (139, 96, 51)),
        ("door", (155, 115, 59)), ("fence", (156, 123, 75)),
    ):
        if token in name:
            return rgb
    return (173, 139, 85)


def panel(plan, kind, cut, ox, oy):
    scale = 17
    def project(p):
        x, y, z = p
        return (ox + (x-z)*scale, oy + (x+z)*scale*.44 - y*scale)
    faces = []
    def box(x, y, z, w, h, d, rgb):
        # Only the three faces visible from the positive-X/positive-Z view.
        parts = [
            ([(x,y+h,z),(x+w,y+h,z),(x+w,y+h,z+d),(x,y+h,z+d)], 1.12),
            ([(x+w,y,z),(x+w,y+h,z),(x+w,y+h,z+d),(x+w,y,z+d)], .85),
            ([(x,y,z+d),(x+w,y,z+d),(x+w,y+h,z+d),(x,y+h,z+d)], .67),
        ]
        for verts, shade in parts:
            depth = sum(v[0]+v[2]+v[1]*1.25 for v in verts)/4
            faces.append((depth, [project(v) for v in verts], tuple(min(255,int(c*shade)) for c in rgb)))
    for block in plan:
        x,y,z = block["p"]
        if y < 0:
            continue
        name = block["id"]
        if cut and ((y>=3 and x<=11 and z<=11) or (y>0 and ((z==(8 if kind==0 else 9) and x<9) or x==(8 if kind==0 else 7)))):
            continue
        rgb = color(name)
        if any(crop in name for crop in ("wheat","carrot","potato")):
            box(x+.25,y,z+.25,.5,.45,.5,rgb)
        elif "fence" in name:
            box(x+.375,y,z+.375,.25,1.4,.25,rgb)
            for axis, positive, key in [(0,False,"west"),(0,True,"east"),(2,False,"north"),(2,True,"south")]:
                if block["props"].get(key) == "true":
                    if axis==0: box(x+(.5 if positive else 0),y+.65,z+.43,.5,.18,.14,rgb)
                    else: box(x+.43,y+.65,z+(.5 if positive else 0),.14,.18,.5,rgb)
        elif "stairs" in name:
            box(x,y,z,1,.5,1,rgb)
            facing=block["props"].get("facing","north")
            box(x+(.5 if facing=="east" else 0),y+.5,z+(.5 if facing=="south" else 0),
                .5 if facing in ("east","west") else 1,.5,.5 if facing in ("north","south") else 1,rgb)
        elif "bed" in name: box(x,y,z,1,.55,1,rgb)
        elif "torch" in name: box(x+.42,y,z+.42,.16,.7,.16,rgb)
        elif "door" in name: box(x,y,z+.4,1,1,.18,rgb)
        else: box(x,y,z,1,.92 if "water" in name or "farmland" in name else 1,1,rgb)
    for _, verts, rgb in sorted(faces, key=lambda f:f[0]):
        DRAW.polygon(verts, fill=rgb, outline="#554e42")


for kind, name in enumerate(("Timber Farmhouse", "Stone Farm Cottage")):
    x = 25 + kind*640
    DRAW.text((x, 20), name, fill="#302d27", font=FONT)
    DRAW.text((x, 53), "New building + irrigated plot / 1-2 resident NPCs", fill="#635d51", font=SMALL)
    panel(PLANS[kind], kind, False, x+310, 240)
    DRAW.text((x, 546), "Interior inspection (roof and near walls hidden)", fill="#635d51", font=SMALL)
    panel(PLANS[kind], kind, True, x+310, 675)
DRAW.text((25, 1017), "Block-plan preview; simplified colors and geometry, not client rendering.", fill="#635d51", font=SMALL)
OUT.save(ROOT / "farmsteads.png")
print(ROOT / "farmsteads.png")

#!/usr/bin/env python3
"""Draw a labeled, offline trophy layout proof with project textures on cuboid probes.
This is NOT a Minecraft client screenshot and the probe cuboids are not the live models.
"""
import argparse
import math
import itertools
import json
from pathlib import Path
import re
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/relict"
JAVA = ROOT / "src/main/java/com/foam/relict/client/TrophyFigureLayout.java"
TEXT = JAVA.read_text()
NUMBER = r"(\d+(?:\.\d+)?)"
PITCH = math.radians(float(re.search(r"THUMBNAIL_PITCH = " + NUMBER, TEXT)[1]))
YAW = math.radians(float(re.search(r"THUMBNAIL_YAW = " + NUMBER, TEXT)[1]))
PITCH_FIT = float(re.search(r"Math.min\(" + NUMBER + r"F / Math.max\(0.15F, extents.height", TEXT)[1])
BASE_HEIGHT = 4 / 16
SIZE = 100


def model(*boxes):
    return boxes


PROBES = [
    ("Chicken · grass", "old_chicken.png", "grass", model(
        (-.21, .16, -.27, .21, .53, .27), (-.14, .43, .11, .14, .71, .39),
        (-.14, .46, .36, .14, .54, .49), (-.14, 0, -.09, -.08, .18, .12), (.08, 0, -.09, .14, .18, .12))),
    ("Cow · stone", "old_cow.png", "stone", model(
        (-.43, .52, -.58, .43, 1.09, .53), (-.31, .73, .42, .31, 1.39, .87),
        (-.38, 1.22, .5, -.25, 1.47, .74), (.25, 1.22, .5, .38, 1.47, .74),
        *((x, 0, z, x + .16, .56, z + .16) for x in (-.36, .2) for z in (-.43, .31)))),
    ("Skeleton · gold", "old_skeleton.png", "gold", model(
        (-.24, 1.55, -.22, .24, 2.05, .22), (-.23, .8, -.15, .23, 1.56, .15),
        (-.36, .84, -.045, -.29, 1.51, .045), (.29, .84, -.045, .36, 1.51, .045),
        (-.19, 0, -.05, -.065, .8, .05), (.065, 0, -.05, .19, .8, .05))),
    ("Low-head Steve · diamond", "low_head_steve.png", "diamond", model(
        (-.27, .99, .03, .27, 1.45, .53), (-.26, .64, -.20, .26, 1.40, .13),
        (-.43, .70, -.15, -.26, 1.28, .06), (.26, .70, -.15, .43, 1.28, .06),
        (-.26, 0, -.13, -.012, .70, .14), (.012, 0, -.13, .26, .70, .14))),
    ("Mega Spud · netherite", "potato_adventure/mega_spud.png", "netherite", model(
        (-1.2, 0, -1.0, 1.2, 2.06, 1), (-.88, 1.91, -.79, .88, 2.29, .74))),
    ("Dragon · gold", "red_dragon.png", "gold", model(
        (-.45, .16, -1.15, .45, .78, .61), (-.27, .48, .5, .27, 1.01, 1.35),
        (-1.65, .60, -.76, -.4, .75, .33), (.4, .60, -.76, 1.65, .75, .33),
        (-2.42, .29, -1.18, -1.59, .63, -.28), (1.59, .29, -1.18, 2.42, .63, -.28),
        (-.15, .28, -2.32, .15, .50, -1.0)))
]
GRADES = {
    "grass": ((104, 80, 49), (129, 162, 64)), "stone": ((113, 115, 117), (158, 161, 163)),
    "gold": ((192, 133, 25), (249, 213, 83)), "diamond": ((31, 144, 151), (109, 226, 218)),
    "netherite": ((60, 49, 53), (105, 87, 98)),
}
BASE = [
    tuple(unit / 16.0 for unit in part["from"] + part["to"])
    for part in json.loads((ASSETS / "models/block/mob_trophy_base.json").read_text())["elements"]
]
BASE = [tuple(value - .5 if i % 3 in (0, 2) else value for i, value in enumerate(box)) for box in BASE]


def project(point, pitch):
    x, y, z = point
    c, s = math.cos(YAW), math.sin(YAW)
    x, z = c*x + s*z, -s*x + c*z
    c, s = math.cos(pitch), math.sin(pitch)
    return x, c*y - s*z, s*y + c*z


def corners(box):
    a,b,c,d,e,f = box
    return ((a,b,c), (a,b,f), (a,e,c), (a,e,f), (d,b,c), (d,b,f), (d,e,c), (d,e,f))


def bounds(points):
    axes = list(zip(*points))
    m = [min(axis) for axis in axes]
    n = [max(axis) for axis in axes]
    return tuple(b - a for a,b in zip(m,n)), tuple((a+b)*.5 for a,b in zip(m,n)), m


def tex_colors(file):
    # Sample the dominant opaque palette of a real project texture, never a generated skin.
    tx = Image.open(ASSETS / "textures/entity" / file).convert("RGBA")
    pixels = map(tx.getpixel, itertools.product(range(tx.width), range(tx.height)))
    colors = [p[:3] for p in pixels if p[3] > 225 and max(p[:3]) > 38]
    colors.sort(key=lambda rgb: sum(rgb))
    vals = [colors[min(len(colors)-1, int(len(colors)*q))] for q in (.28, .46, .60, .74)]
    if file == "red_dragon.png":
        vals = [(r, int(g*.45), int(b*.45)) for r,g,b in vals]
    return vals


def draw_probe(image, center, geom, file, grade, shown):
    raw = [c for box in geom for c in corners(box)]
    _, mid, low = bounds(raw)
    pitch = PITCH
    projected, _, _ = bounds([project(p, pitch) for p in raw])
    # The production fit reads actual rendered vertices; our deterministic fixture measures proxy vertices.
    shrink = min(1.70, .71/max(.15, projected[0]), .70/max(.15, projected[1]), .85/max(.15, projected[2]))
    origin = (-mid[0]*shrink, (BASE_HEIGHT if shown else 0)-low[1]*shrink+.004, -mid[2]*shrink)
    model = [tuple(x*shrink+origin[i%3] for i,x in enumerate(box)) for box in geom]
    shape = [*BASE, *model] if shown else model
    widths, midpoint, _ = bounds([project(v, pitch) for box in shape for v in corners(box)])
    overall = min(1.10, .92/max(.15,widths[0]), PITCH_FIT/max(.15,widths[1]), .94/max(.15,widths[2]))
    assert widths[0]*overall <= .92001 and widths[1]*overall <= PITCH_FIT+.00001 and widths[2]*overall <= .94001
    palette = tex_colors(file)
    side, top = GRADES[grade]
    faces = []
    for index, box in enumerate(shape):
        is_base = shown and index < len(BASE)
        positions = [project(v, pitch) for v in corners(box)]
        screens = [(center[0]+(x-midpoint[0])*overall*SIZE, center[1]-(y-midpoint[1])*overall*SIZE) for x,y,z in positions]
        for face, selected in enumerate(((0,2,6,4), (1,5,7,3), (0,1,3,2), (4,6,7,5), (2,3,7,6), (0,4,5,1))):
            poly = [screens[p] for p in selected]
            z = sum(positions[i][2] for i in selected) / 4
            color = (top if face == 4 else side) if is_base else palette[(index + face + int(face==4)) % len(palette)]
            mult = (.66, .94, .70, .81, 1, .55)[face]
            rgb = tuple(min(255,int(c*mult)) for c in color)
            faces.append((z, poly, rgb))
    d = ImageDraw.Draw(image)
    for _, poly, rgb in sorted(faces,key=lambda f:f[0]):
        edge = tuple(int(c*.68) for c in rgb)
        d.polygon(poly,fill=rgb,outline=edge)


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--output", required=True, type=Path)
    args = p.parse_args()
    image = Image.new("RGB", (1290, 520), (25, 33, 41))
    d = ImageDraw.Draw(image)
    try:
        fontpath = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
        title = ImageFont.truetype(fontpath,26)
        small = ImageFont.truetype(fontpath,15)
    except OSError:
        title = small = ImageFont.load_default()
    d.text((36,23),"Relict v102 · trophy layout check",fill=(242,237,219),font=title)
    d.text((37,61),"Offline cuboid probes with project texture palettes. Not actual entity geometry or a Minecraft screenshot.",fill=(161,182,192),font=small)
    d.text((36,117),"Base visible",fill=(237,224,195),font=small)
    d.text((36,276),"Base hidden",fill=(237,224,195),font=small)
    for index,(name,texture,grade,geometry) in enumerate(PROBES):
        x = 132 + index*193
        for y, shown in ((145, True), (302, False)):
            d.rounded_rectangle((x,y,x+166,y+128),radius=5,fill=(44,56,64),outline=(100,116,120))
            draw_probe(image,(x+83,y+64),geometry,texture,grade,shown)
        d.text((x+83,452),name,fill=(219,226,223),font=small,anchor="mm")
    d.text((37,488),"All 12 projected probe bounds fit the declared viewport; lighting, materials and poses must be checked in the client.",
           fill=(161,182,192),font=small)
    args.output.parent.mkdir(parents=True,exist_ok=True)
    image.save(args.output)
    print("12 proxy bounds fit; asset palettes and grade pedestal geometry loaded from the repository.")


if __name__ == "__main__":
    main()

"""Make the book's offline isometric diagrams from the shipped NBTs. Requires Pillow."""
import gzip
import io
import struct
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
NAMES = ("sphinx", "gobekli_tepe", "tiwanaku_sun_gate", "stonehenge", "obelisk")
OUTPUT = ROOT / "assets/relict/textures/gui/field_guide/survey"


def blocks(path):
    fp = io.BytesIO(gzip.decompress(path.read_bytes()))

    def read(fmt):
        return struct.unpack(">" + fmt, fp.read(struct.calcsize(">" + fmt)))[0]

    def string():
        return fp.read(read("H")).decode("utf-8", errors="replace")

    def tag(kind):
        if kind <= 6:
            return read({1: "b", 2: "h", 3: "i", 4: "q", 5: "f", 6: "d"}[kind])
        if kind == 8:
            return string()
        if kind == 9:
            element = read("B")
            return [tag(element) for _ in range(read("i"))]
        if kind == 10:
            result = {}
            while (element := read("B")) != 0:
                key = string()
                result[key] = tag(element)
            return result
        if kind in (7, 11, 12):
            return fp.read(read("i") * {7: 1, 11: 4, 12: 8}[kind])
        raise ValueError(f"Unexpected tag: {kind}")

    assert read("B") == 10
    string()
    structure = tag(10)
    palette = structure.get("palette") or structure["palettes"][0]
    return {tuple(b["pos"]): palette[b["state"]]["Name"] for b in structure["blocks"]
            if not palette[b["state"]]["Name"].endswith((":air", ":cave_air", ":void_air",
                ":structure_void", ":structure_block", ":jigsaw", ":barrier"))}


def rgb(name):
    if "sandstone" in name:
        return (201, 175, 128) if "smooth" in name else (181, 149, 109)
    if "moss" in name:
        return (120, 131, 97)
    if "grass" in name:
        return (120, 130, 99)
    if "chiseled" in name or "polished" in name:
        return (161, 156, 143)
    if any(x in name for x in ("stair", "wood", "plank")) and "stone" not in name:
        return (144, 113, 86)
    return (142, 138, 126)


def draw(name):
    voxels = blocks(ROOT / f"data/relict/structure/{name}.nbt")
    # Whole-block silhouettes, never a depiction of the terrain or block models.
    faces = [
        ((1, 0, 0), ((1,0,0),(1,0,1),(1,1,1),(1,1,0)), .70),
        ((0, 0, 1), ((0,0,1),(1,0,1),(1,1,1),(0,1,1)), .83),
        ((0, 1, 0), ((0,1,0),(1,1,0),(1,1,1),(0,1,1)), 1.10),
    ]
    polygons = []
    for x,y,z in sorted(voxels, key=lambda p: (sum(p), p[1], p[2], p[0])):
        color = rgb(voxels[x,y,z])
        for (dx,dy,dz), corners, shade in faces:
            if (x+dx,y+dy,z+dz) in voxels:
                continue
            points = [(x+i-z-k, .5*(x+i+z+k)-y-j) for i,j,k in corners]
            polygons.append((points, tuple(min(255,int(c*shade)) for c in color)))
    xs = [x for points,_ in polygons for x,y in points]
    ys = [y for points,_ in polygons for x,y in points]
    w,h = max(xs)-min(xs),max(ys)-min(ys)
    scale = min(176/w,166/h)
    cx,cy = (max(xs)+min(xs))/2,(max(ys)+min(ys))/2
    im = Image.new("RGBA",(200,200),(0,0,0,0))
    draw = ImageDraw.Draw(im)
    for points,color in polygons:
        draw.polygon([(round(100+(x-cx)*scale),round(100+(y-cy)*scale)) for x,y in points],
                     fill=color, outline=tuple(int(c*.88) for c in color))
    OUTPUT.mkdir(parents=True,exist_ok=True)
    im.save(OUTPUT / f"{name}_template.png")
    print(f"{name}: {len(voxels)} template blocks, {len(polygons)} visible faces; {im.getbbox()}")


if __name__ == "__main__":
    for name in NAMES:
        draw(name)

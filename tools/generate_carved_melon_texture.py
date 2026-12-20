"""Generate the carved face using Relict's classic melon side as the rind."""
from pathlib import Path
from PIL import Image

root = Path(__file__).resolve().parents[1]
textures = root / "src/main/resources/assets/relict/textures/block"
rind = Image.open(textures / "classic_melon_side.png").convert("RGBA")
assert rind.size == (16, 16)
carved = rind.copy()
mask = (
    "................",
    "................",
    "................",
    "...r.......r....",
    "..rrr.....rrr...",
    "..rrrr...rrrr...",
    "..rrrr...rrrr...",
    ".......rr.......",
    ".......rr.......",
    "..r..........r..",
    "..rr.r..r.r.rr..",
    "...rrrrrrrrrr...",
    "....rr.rr.rr....",
    "................",
    "................",
    "................",
)
for y, row in enumerate(mask):
    for x, color in enumerate(row):
        if color != "r":
            continue
        upper = mask[y-1][x] == "."
        left = row[x-1] == "."
        lower = mask[y+1][x] == "."
        color = (101, 37, 26) if upper else (155, 46, 34) if left else (
            (235, 112, 90) if lower else (199 + (x*11+y*7)%33, 55 + (x*7+y*5)%29, 54))
        if (x, y) in {(4, 5), (11, 5), (5, 11), (10, 11), (8, 12)}:
            color = (58, 28, 26)
        carved.putpixel((x, y), (*color, 255))
carved.save(textures / "carved_melon_front.png")
if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview", type=Path)
    args = parser.parse_args()
    if args.preview:
        pair = Image.new("RGB", (34, 16), "#524c45")
        pair.paste(rind.convert("RGB"), (0, 0))
        pair.paste(carved.convert("RGB"), (18, 0))
        pair.resize((544, 256), Image.Resampling.NEAREST).save(args.preview)

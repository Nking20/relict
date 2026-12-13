"""Bake PRIM's authored compatibility textures from their pixel coordinates and UVs.

Requires Pillow. This script reads no historical or Minecraft image files.
The separate prepare_april_historical_pack.py handles local reference assets.
"""
from pathlib import Path

from PIL import Image, ImageDraw

from prepare_april_historical_pack import gear_frames

ROOT = Path(__file__).resolve().parents[1]
TEXTURES = ROOT / "src/main/resources/assets/relict/textures"


def save(image, path):
    destination = TEXTURES / path
    destination.parent.mkdir(parents=True, exist_ok=True)
    image.save(destination)


def sprite(size=(16, 16)):
    image = Image.new("RGBA", size)
    return image, ImageDraw.Draw(image)


def quiver():
    image, pen = sprite()
    # Cloth loop, diagonal leather sleeve, lip and fletching.
    pen.line([(3, 11), (2, 9), (3, 6), (5, 4), (7, 4), (9, 6)], fill="#282622", width=2)
    pen.line([(3, 9), (4, 6), (5, 5), (7, 5)], fill="#635344")
    pen.line([(9, 7), (12, 3)], fill="#776c61", width=2)
    pen.line([(11, 4), (12, 2), (13, 3), (14, 3)], fill="#d8d6cd", width=2)
    pen.point((13, 2), fill="#f0eadc")
    pen.point((14, 4), fill="#a9ada6")
    pen.polygon([(2, 12), (4, 9), (8, 5), (10, 5), (12, 7), (11, 9), (6, 14), (4, 14)], fill="#45281f")
    pen.polygon([(3, 12), (5, 9), (8, 6), (10, 6), (11, 7), (10, 9), (5, 13)], fill="#a95635")
    pen.line([(4, 12), (5, 10), (8, 7)], fill="#d28052", width=1)
    pen.line([(6, 13), (9, 10), (10, 8)], fill="#783c29")
    pen.line([(9, 5), (11, 6), (12, 7), (11, 8)], fill="#633526", width=2)
    pen.point((9, 6), fill="#b86d43")
    return image


def gear():
    outer, pen = sprite((32, 32))
    # Eight square-ended teeth and broad, low-contrast bevels.
    upright_tooth = [(13, 1), (17, 1), (17, 7), (13, 7)]
    diagonal_tooth = [(5, 3), (7, 3), (13, 10), (9, 13), (3, 7), (3, 5)]
    for tooth in (upright_tooth, diagonal_tooth):
        for _ in range(4):
            pen.polygon(tooth, fill="#777977")
            pen.line(tooth[:2], fill="#a2a6a1")
            tooth = [(31 - y, x) for x, y in tooth]
    pen.polygon([(11, 4), (19, 4), (27, 11), (27, 20), (20, 27),
                 (11, 27), (4, 20), (4, 11)], fill="#858785")
    pen.polygon([(12, 6), (18, 6), (25, 12), (25, 19), (19, 25),
                 (12, 25), (6, 19), (6, 12)], fill="#b8bbb6")
    pen.line([(7, 18), (12, 24), (18, 24), (24, 18)], fill="#999c99")
    pen.line([(7, 12), (13, 7), (18, 7), (23, 11)], fill="#cbcdc6")

    hub, pen = sprite()
    pen.rectangle((4, 4, 11, 11), fill="#777b77")
    pen.rectangle((5, 5, 10, 10), fill="#bfc0bc")
    pen.rectangle((6, 6, 9, 9), fill="#747873")
    pen.rectangle((7, 7, 8, 8), fill="#d6d7d1")
    pen.point((8, 8), fill="#a8aba5")

    frames = gear_frames(outer, hub)
    strip = Image.new("RGBA", (16, 1024))
    for index, frame in enumerate(frames):
        strip.paste(frame, (0, index * 16))
    save(strip, "block/classic_gear.png")
    save(strip, "block/classic_gear_reverse.png")
    save(frames[0], "item/classic_gear.png")


def uv_box(image, u, v, width, height, depth, tones, wear=False):
    """Paint the six faces of a vanilla ModelPart cuboid on its UV atlas."""
    faces = (
        ("top", u + depth, v, width, depth),
        ("bottom", u + depth + width, v, width, depth),
        ("left", u, v + depth, depth, height),
        ("front", u + depth, v + depth, width, height),
        ("right", u + depth + width, v + depth, depth, height),
        ("back", u + width + 2 * depth, v + depth, width, height),
    )
    pen = ImageDraw.Draw(image)
    for index, (_, x, y, w, h) in enumerate(faces):
        lit, mid, dark = tones
        pen.rectangle((x, y, x + w - 1, y + h - 1), fill=(mid if index in (0, 3) else dark))
        pen.line([(x, y), (x + w - 1, y)], fill=lit if index in (0, 3) else mid)
        if w > 2 and h > 2:
            pen.line([(x, y + 1), (x, y + h - 2)], fill=mid)
            pen.line([(x + 1, y + h - 1), (x + w - 1, y + h - 1)], fill=dark)
        if wear and w >= 4 and h >= 4:
            for row in range(1, h - 1):
                col = 1 + (row * 7 + index * 3 + u) % (w - 2)
                if (row + index) % 3 == 0:
                    pen.point((x + col, y + row), fill=lit)
    return u + depth, v + depth


def wither_skin():
    image, pen = sprite((64, 64))
    bone = ("#eb6bb2", "#c93683", "#961857")
    face = ("#ff81c3", "#da418e", "#a62265")
    for cube in ((0, 16, 20, 3, 3), (0, 22, 3, 10, 3),
                 (12, 22, 3, 6, 3), (24, 22, 11, 2, 2)):
        uv_box(image, *cube, bone, wear=True)
    for u, size in ((0, 8), (32, 6)):
        x, y = uv_box(image, u, 0, size, size, size, face, wear=True)
        for eye in (1, size - 2):
            pen.point((x + eye, y + 2), fill="#fff0dc")
        pen.line([(x + 2, y + size - 3), (x + size - 3, y + size - 3)], fill="#54163c")
        pen.point((x + 1, y + size - 4), fill="#8e2255")
        pen.point((x + size - 2, y + size - 4), fill="#8e2255")
    return image


def golem_skin():
    image, pen = sprite((128, 128))
    stone = ("#f4d6d2", "#d8afb2", "#af858d")
    for cube in ((0, 70, 9, 5, 6), (60, 21, 4, 30, 6), (60, 58, 4, 30, 6),
                 (37, 0, 6, 16, 5), (60, 0, 6, 16, 5)):
        uv_box(image, *cube, stone, wear=True)
    x, y = uv_box(image, 0, 0, 8, 10, 8, stone, wear=True)
    pen.line([(x + 1, y + 4), (x + 2, y + 4)], fill="#59323c")
    pen.line([(x + 5, y + 4), (x + 6, y + 4)], fill="#59323c")
    pen.point((x + 2, y + 4), fill="#b24758")
    pen.point((x + 5, y + 4), fill="#b24758")
    pen.line([(x + 2, y + 8), (x + 5, y + 8)], fill="#956b72")
    uv_box(image, 24, 0, 2, 4, 2, ("#e0b8b3", "#c2969c", "#a57980"))
    x, y = uv_box(image, 0, 40, 18, 12, 11, stone, wear=True)
    pen.line([(x + 1, y + 1), (x + 3, y + 3), (x + 2, y + 5),
              (x + 4, y + 7), (x + 3, y + 9)], fill="#637348")
    pen.line([(x + 2, y + 4), (x + 1, y + 5)], fill="#a6a365")
    pen.polygon([(x + 9, y + 4), (x + 10, y + 3), (x + 11, y + 4), (x + 12, y + 3),
                 (x + 13, y + 4), (x + 13, y + 5), (x + 11, y + 8), (x + 9, y + 6)], fill="#ad384b")
    pen.point((x + 10, y + 4), fill="#dc6570")
    for arm in (27, 64):
        pen.line([(66, arm + 2), (67, arm + 5), (68, arm + 6), (67, arm + 9)], fill="#6e7e4e")
        pen.point((68, arm + 7), fill="#a2a564")
    return image


def boat_item():
    image, pen = sprite()
    pen.polygon([(1, 9), (3, 6), (10, 2), (13, 3), (15, 6), (14, 10),
                 (8, 14), (5, 14), (2, 12)], fill="#15121e")
    pen.polygon([(2, 9), (5, 11), (8, 12), (14, 7), (13, 10), (8, 13),
                 (5, 13), (2, 11)], fill="#332644")
    pen.polygon([(3, 8), (10, 4), (13, 4), (14, 6), (8, 10), (6, 11)], fill="#22192e")
    pen.line([(3, 7), (10, 3), (12, 3), (14, 5)], fill="#51405e")
    pen.line([(3, 9), (5, 10), (7, 11), (9, 10), (14, 6)], fill="#604d73")
    pen.line([(6, 9), (11, 6)], fill="#3d2d51")
    pen.point((11, 10), fill="#755b86")
    return image


def burnt_torch():
    image, pen = sprite()
    pen.line([(7, 6), (7, 15)], fill="#745837")
    pen.line([(8, 6), (8, 15)], fill="#513b28")
    pen.line([(7, 6), (7, 8)], fill="#4a4641")
    pen.line([(8, 6), (8, 8)], fill="#312d2a")
    pen.point((7, 6), fill="#635c55")
    pen.point((7, 11), fill="#927047")
    pen.point((7, 14), fill="#83623c")
    return image


if __name__ == "__main__":
    gear()
    save(quiver(), "item/classic_quiver.png")
    save(wither_skin(), "entity/pink_wither.png")
    save(golem_skin(), "entity/love_golem.png")
    save(boat_item(), "item/obsidian_boat.png")
    save(burnt_torch(), "block/burnt_out_torch.png")

"""Build original, redistributable fallback art and resource definitions for PRIM's potato blocks."""

import json
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "resources"
ASSETS = ROOT / "assets" / "relict"


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def grain(name, palette):
    random = Random(name)
    image = Image.new("RGB", (16, 16))
    image.putdata([random.choice(palette) for _ in range(256)])
    return image


def save(name, image):
    path = ASSETS / "textures" / "block" / "potato_island" / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def art():
    stone = [(141, 83, 29), (159, 101, 44), (149, 91, 36), (169, 111, 53), (124, 69, 23)]
    soil = [(159, 114, 53), (176, 127, 53), (194, 148, 69), (148, 96, 35), (203, 159, 79)]
    lawn = [(131, 128, 42), (142, 140, 49), (108, 117, 45), (165, 149, 49), (120, 127, 34)]
    decay = [(42, 82, 54), (51, 101, 63), (53, 89, 60), (73, 115, 73), (30, 63, 48)]
    save("potone", grain("potone", stone))
    save("terredepomme", grain("terredepomme", soil))
    for top, side, palette in (("peelgrass_block_top", "peelgrass_block_side", lawn),
                               ("corrupted_peelgrass_block", "corrupted_peelgrass_block_side", decay)):
        save(top, grain(top, palette))
        wall = grain(side, soil)
        top_pattern = grain(side, palette)
        for x in range(16):
            for y in range(2 + (x * 19 % 5)):
                wall.putpixel((x, y), top_pattern.getpixel((x, y)))
        save(side, wall)
    stem = grain("stem", [(44, 143, 54), (38, 164, 58), (62, 155, 67), (32, 127, 53)])
    pen = ImageDraw.Draw(stem)
    for x in (2, 6, 12):
        pen.line((x, 0, x + 1, 15), fill=(30, 117, 47))
    save("potato_stem", stem)
    rings = grain("rings", [(58, 151, 62), (80, 164, 79), (71, 147, 65)])
    pen = ImageDraw.Draw(rings)
    pen.rectangle((3, 3, 12, 12), outline=(41, 115, 47))
    pen.rectangle((6, 6, 9, 9), outline=(103, 180, 90))
    save("potato_stem_top", rings)

    leaves = Image.new("RGBA", (16, 16))
    rng = Random("potato leaves")
    for y in range(16):
        for x in range(16):
            value = rng.choice((120, 144, 152, 171, 186))
            if rng.randrange(8) != 0:
                leaves.putpixel((x, y), (value, value, value, 255))
    save("potato_leaves", leaves)
    sprouts = Image.new("RGBA", (16, 16))
    pen = ImageDraw.Draw(sprouts)
    for stem in [[(7, 15), (7, 7), (5, 4)], [(9, 15), (10, 10), (12, 7)], [(5, 15), (3, 10)]]:
        pen.line(stem, fill="#8b9850", width=2)
        x, y = stem[-1]
        pen.rectangle((x - 1, y, x + 1, y + 1), fill="#c8ae73")
    save("potato_sprouts", sprouts)
    roots = Image.new("RGBA", (16, 16))
    pen = ImageDraw.Draw(roots)
    pen.line([(6, 0), (5, 6), (7, 10), (6, 15)], fill="#8d832e", width=3)
    pen.line([(9, 0), (10, 5), (8, 11), (9, 15)], fill="#5e6120", width=2)
    pen.line([(6, 4), (2, 7), (1, 12)], fill="#66692b", width=2)
    pen.line([(9, 8), (13, 11), (14, 15)], fill="#a09134", width=2)
    save("strong_roots", roots)
    bricks = grain("bricks", [(173, 112, 39), (163, 96, 27), (188, 125, 48), (184, 118, 32)])
    pen = ImageDraw.Draw(bricks)
    for y in range(0, 16, 4):
        pen.line((0, y, 15, y), fill=(116, 74, 32))
        for x in range((y // 4 % 2) * 4, 16, 8):
            pen.line((x, y, x, y + 3), fill=(116, 74, 32))
    save("baked_potato_bricks", bricks)


def resources():
    materials = {
        "potone": ("cube_all", {"all": "potone"}),
        "terre_de_pomme": ("cube_all", {"all": "terredepomme"}),
        "peelgrass_block": ("cube_bottom_top", {"top": "peelgrass_block_top", "side": "peelgrass_block_side", "bottom": "terredepomme"}),
        "corrupted_peelgrass_block": ("cube_bottom_top", {"top": "corrupted_peelgrass_block", "side": "corrupted_peelgrass_block_side", "bottom": "terredepomme"}),
        "potato_stem": ("cube_column", {"end": "potato_stem_top", "side": "potato_stem"}),
        "potato_leaves": ("leaves", {"all": "potato_leaves"}),
        "potato_sprouts": ("cross", {"cross": "potato_sprouts"}),
        "baked_potato_bricks": ("cube_all", {"all": "baked_potato_bricks"}),
    }
    for name, (parent, slots) in materials.items():
        model = {"parent": "minecraft:block/" + parent,
                 "textures": {key: "relict:block/potato_island/" + value for key, value in slots.items()}}
        if parent in ("cross", "leaves"):
            model["render_type"] = "minecraft:cutout_mipped" if parent == "leaves" else "minecraft:cutout"
        write(ASSETS / "models" / "block" / (name + ".json"), model)
        block_model = "relict:block/" + name
        item = {"parent": block_model}
        if parent == "cross":
            item = {"parent": "minecraft:item/generated", "textures": {"layer0": model["textures"]["cross"]}}
        write(ASSETS / "models" / "item" / (name + ".json"), item)
        variants = {"": {"model": block_model}}
        if name == "potato_stem":
            variants = {"axis=y": {"model": block_model}, "axis=x": {"model": block_model, "x": 90, "y": 90},
                        "axis=z": {"model": block_model, "x": 90}}
        write(ASSETS / "blockstates" / (name + ".json"), {"variants": variants})
        write(ROOT / "data" / "relict" / "loot_table" / "blocks" / (name + ".json"),
              {"type": "minecraft:block", "pools": [{"rolls": 1,
                 "entries": [{"type": "minecraft:item", "name": "relict:" + name}],
                 "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


if __name__ == "__main__":
    art()
    resources()

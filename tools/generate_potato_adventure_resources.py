"""Generate PRIM's distributable potato adventure models, loot and fallback item art."""

from itertools import product
from PIL import Image, ImageColor, ImageDraw

from generate_potato_island_resources import ASSETS, ROOT, grain, save, write

DATA = ROOT / "data" / "relict"


def model(name, parent, textures=None):
    content = {"parent": parent}
    if textures is not None:
        content["textures"] = textures
    write(ASSETS / "models" / (name + ".json"), content)


def loot(name, entries, rolls=1, category="chest"):
    write(DATA / "loot_table" / (name + ".json"), {"type": "minecraft:" + category,
          "pools": [{"rolls": rolls, "entries": [{"type": "minecraft:item", "name": item} for item in entries]}]})


def resources():
    save("potato_planks", grain("potato-planks", [ImageColor.getrgb(c)
         for c in ("#a9a443", "#b4ac49", "#9c9340", "#c6b353", "#7e7c32")]))
    tex = ASSETS / "textures" / "block" / "potato_island" / "potato_planks.png"
    with Image.open(tex) as source:
        image = source.copy()
    draw = ImageDraw.Draw(image)
    for y in range(0, 16, 4):
        draw.line((0, y, 15, y), fill="#686529")
        draw.line((4 + (y % 3) * 3, y, 4 + (y % 3) * 3, y + 3), fill="#686529")
    image.save(tex)
    save("pedestal", grain("pedestal", [ImageColor.getrgb(c) for c in ("#8c4c2c", "#aa7b43", "#cf9b56", "#d2a353")]))
    model("block/potato_planks", "minecraft:block/cube_all", {"all": "relict:block/potato_island/potato_planks"})
    for name, palette in (
        ("taterstone", ("#665539", "#715d3d", "#786347", "#594b34")),
        ("charred_baked_potato_bricks", ("#54401d", "#684e27", "#7a5b2e", "#674922")),
    ):
        image = grain(name, [ImageColor.getrgb(c) for c in palette])
        if name.startswith("charred"):
            pen = ImageDraw.Draw(image)
            for y in (0, 4, 8, 12):
                pen.line((0, y, 15, y), fill="#3c2e19")
                for x in range((y // 4 % 2) * 4, 16, 8):
                    pen.line((x, y, x, y + 3), fill="#3c2e19")
        save(name, image)
        model("block/" + name, "minecraft:block/cube_all", {"all": "relict:block/potato_island/" + name})
    for suffix in ("", "_inner", "_outer"):
        parent = {"": "stairs", "_inner": "inner_stairs", "_outer": "outer_stairs"}[suffix]
        model("block/potato_stairs" + suffix, "minecraft:block/" + parent, dict.fromkeys(
            ("bottom", "side", "top"), "relict:block/potato_island/potato_planks"))
    pedestal = {
        "parent": "minecraft:block/block",
        "textures": {"surface": "relict:block/potato_island/pedestal", "particle": "#surface"},
        "elements": [{"from": [start, y0, start], "to": [end, y1, end],
                      "faces": {face: {"texture": "#surface"} for face in ("north", "south", "east", "west", "up", "down")}}
                     for start, y0, end, y1 in ((0, 0, 16, 2), (2, 2, 14, 14), (0, 14, 16, 16))],
    }
    write(ASSETS / "models/block/potato_pedestal.json", pedestal)
    for name in ("potato_planks", "potato_stairs", "potato_pedestal", "taterstone", "charred_baked_potato_bricks"):
        model("item/" + name, "relict:block/" + name)
        loot("blocks/" + name, ["relict:" + name], category="block")
        if name != "potato_stairs":
            write(ASSETS / "blockstates" / (name + ".json"), {"variants": {"": {"model": "relict:block/" + name}}})
    rotations = dict(east=0, south=90, west=180, north=270)
    stairs = {}
    for facing, half, shape in product(rotations, ("bottom", "top"), ("straight", "inner_left", "inner_right", "outer_left", "outer_right")):
        suffix = "" if shape == "straight" else "_" + shape.split("_")[0]
        turn = (rotations[facing] + (-90 if shape.endswith("left") else 0)
                + (90 if half == "top" and shape != "straight" else 0)) % 360
        stairs[f"facing={facing},half={half},shape={shape}"] = {
            "model": "relict:block/potato_stairs" + suffix, "x": 180 if half == "top" else 0,
            "y": turn, "uvlock": True,
        }
    write(ASSETS / "blockstates/potato_stairs.json", {"variants": stairs})
    for name in ("arena", "village", "mine", "corruption"):
        write(ASSETS / "blockstates" / f"potato_{name}_anchor.json",
              {"variants": {"": {"model": "minecraft:block/air"}}})
    for name, palette in {
        "potato_eye": ("#493a19", "#b4a243", "#68a646"),
        "potato_staff": ("#64432a", "#d6ac53", "#90b552"),
        "mega_spud_medal": ("#54452a", "#f0c15f", "#81a74b"),
    }.items():
        image = Image.new("RGBA", (16, 16))
        draw = ImageDraw.Draw(image)
        dark, gold, green = palette
        if name == "potato_eye":
            draw.ellipse((1, 3, 14, 12), fill=gold, outline=dark)
            draw.ellipse((5, 4, 10, 11), fill=green, outline=dark)
            draw.line((7, 6, 7, 9), fill=dark)
        elif name == "potato_staff":
            draw.line((2, 14, 10, 5), fill=dark, width=3)
            draw.line((3, 13, 10, 5), fill=gold)
            draw.ellipse((7, 1, 14, 7), fill=green, outline=gold)
        else:
            draw.polygon(((3, 1), (6, 1), (8, 8), (10, 1), (13, 1), (11, 9), (5, 9)), fill=green)
            draw.ellipse((3, 6, 12, 15), fill=gold, outline=dark)
            draw.rectangle((6, 9, 9, 12), fill=green)
        path = ASSETS / "textures" / "item" / (name + ".png")
        image.save(path)
        model("item/" + name, "minecraft:item/generated", {"layer0": "relict:item/" + name})

    loot("chests/potato_village", ["minecraft:poisonous_potato", "minecraft:potato", "relict:potato_planks", "relict:strong_roots"], 4)
    loot("chests/potato_mineshaft", ["minecraft:poisonous_potato", "minecraft:rail", "relict:iron_ingot",
         "relict:potato_planks", "relict:temporal_dust"], 5)
    loot("chests/ruined_portatol", ["relict:potato_eye", "minecraft:poisonous_potato", "relict:baked_potato_bricks"], 3)
    loot("chests/potato_colosseum", ["relict:potato_eye", "minecraft:poisonous_potato", "relict:iron_ingot"], 4)
    loot("entities/poisonous_potato_zombie", ["minecraft:poisonous_potato"], category="entity")
    write(DATA / "recipe/potato_eye.json", {"type": "minecraft:crafting_shapeless",
          "ingredients": [{"item": "minecraft:poisonous_potato"}], "result": {"id": "relict:potato_eye", "count": 2}})
    write(DATA / "advancement/old_world/mega_spud.json", {
        "display": {"icon": {"id": "relict:potato_staff"},
                    "title": {"translate": "advancement.relict.mega_spud"},
                    "description": {"translate": "advancement.relict.mega_spud.desc"},
                    "frame": "challenge", "announce_to_chat": True},
        "criteria": {"defeat": {"trigger": "minecraft:player_killed_entity",
                               "conditions": {"entity": {"type": "relict:mega_spud"}}}},
    })
    write(DATA / "advancement/potato/good_plant.json", {
        "parent": "relict:old_world/mega_spud",
        "display": {"icon": {"id": "relict:potato_staff"},
                    "title": {"translate": "advancement.relict.potato.good_plant"},
                    "description": {"translate": "advancement.relict.potato.good_plant.desc"}},
        "criteria": {"compost_staff": {"trigger": "minecraft:impossible"}},
    })


if __name__ == "__main__":
    resources()

"""Mechanical snow/ice assets and bounded old-world ecology adjustments.

Original Java 1.0 terrain.png: snow (2,4), ice (3,4), snowy grass side (4,4).
Never overrides vanilla textures. Rerunning uses fixed target placements, not
repeated multipliers. Existing seven biome files and terrain noise stay intact.
"""
import copy
import json
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/relict"
DATA = RES / "data/relict"


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def add_tag(name, value):
    path = RES / f"data/minecraft/tags/block/{name}.json"
    tag = read(path) if path.exists() else {"replace": False, "values": []}
    if value not in tag["values"]:
        tag["values"].append(value)
    write(path, tag)


def main():
    with ZipFile(ROOT / "build/tmp/official_old_textures/minecraft-1.0-client.jar") as jar:
        atlas = Image.open(BytesIO(jar.read("terrain.png"))).convert("RGBA")
    assert atlas.size == (256, 256)
    for name, tile in [("snow", (2, 4)), ("grass_block_snow", (4, 4))]:
        x, y = tile
        original = atlas.crop((x * 16, y * 16, x * 16 + 16, y * 16 + 16))
        assert Image.open(ASSETS / f"textures/block/{name}.png").convert("RGBA").tobytes() == original.tobytes()
    atlas.crop((48, 64, 64, 80)).save(ASSETS / "textures/block/classic_ice.png")

    variants = {}
    for layers in range(1, 9):
        height = layers * 2
        name = "classic_snow" if layers == 8 else f"classic_snow_height{height}"
        variants[f"layers={layers}"] = {"model": f"relict:block/{name}"}
        model = ({"parent": "minecraft:block/cube_all", "textures": {"all": "relict:block/snow"}}
                 if layers == 8 else
                 {"parent": f"minecraft:block/snow_height{height}", "textures": {"texture": "relict:block/snow", "particle": "relict:block/snow"}})
        write(ASSETS / f"models/block/{name}.json", model)
    write(ASSETS / "blockstates/classic_snow.json", {"variants": variants})
    write(ASSETS / "models/item/classic_snow.json", {"parent": "relict:block/classic_snow_height2"})
    write(ASSETS / "blockstates/classic_ice.json", {"variants": {"": {"model": "relict:block/classic_ice"}}})
    write(ASSETS / "models/block/classic_ice.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "relict:block/classic_ice"}})
    write(ASSETS / "models/item/classic_ice.json", {"parent": "relict:block/classic_ice"})
    for locale, snow, ice, biome in [("en_us", "PRIM Snow", "PRIM Ice", "Old Snowy Plains"),
                                    ("zh_cn", "PRIM雪", "PRIM冰", "旧雪原")]:
        path = ASSETS / f"lang/{locale}.json"
        language = read(path)
        language.update({"block.relict.classic_snow": snow, "block.relict.classic_ice": ice,
                         "biome.relict.old_snowy_plains": biome})
        write(path, language)
    for tag, value in [("snow", "relict:classic_snow"), ("ice", "relict:classic_ice"),
                       ("snow_layer_cannot_survive_on", "relict:classic_ice"),
                       ("mineable/shovel", "relict:classic_snow"), ("mineable/pickaxe", "relict:classic_ice")]:
        add_tag(tag, value)
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    write(DATA / "loot_table/blocks/classic_ice.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "conditions": [silk], "entries": [{"type": "minecraft:item", "name": "relict:classic_ice"}]}]})
    counts = [{"function": "minecraft:set_count", "count": layers,
               "conditions": [{"condition": "minecraft:block_state_property", "block": "relict:classic_snow",
                               "properties": {"layers": str(layers)}}]} for layers in range(1, 9)]
    write(DATA / "loot_table/blocks/classic_snow.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "conditions": [{"condition": "minecraft:survives_explosion"}],
        "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": "relict:classic_snow", "conditions": [silk], "functions": counts},
            {"type": "minecraft:item", "name": "minecraft:snowball", "functions": counts}]}]}]})

    snowy = copy.deepcopy(read(DATA / "worldgen/biome/old_plains.json"))
    snowy.update(temperature=0.0, downfall=0.5)
    snowy["features"][9] = ["relict:old_snowy_trees"]
    snowy["features"][10] = ["relict:old_snow_surface"]
    write(DATA / "worldgen/biome/old_snowy_plains.json", snowy)
    trees = copy.deepcopy(read(DATA / "worldgen/placed_feature/old_oak.json"))
    trees["placement"][0] = {"type": "minecraft:rarity_filter", "chance": 5}
    write(DATA / "worldgen/placed_feature/old_snowy_trees.json", trees)
    write(DATA / "worldgen/configured_feature/old_snow_surface.json", {"type": "relict:old_snow_surface", "config": {}})
    write(DATA / "worldgen/placed_feature/old_snow_surface.json", {"feature": "relict:old_snow_surface", "placement": []})
    dimension = read(DATA / "dimension/old_world.json")
    dimension["generator"]["biome_source"]["biomes"][6] = "relict:old_snowy_plains"
    write(DATA / "dimension/old_world.json", dimension)

    placements = {"old_villages": (25, 9), "old_houses": (21, 10),
                  "old_stone_towers": (36, 18), "old_desert_temples": (29, 8)}
    for name, (spacing, separation) in placements.items():
        path = DATA / f"worldgen/structure_set/{name}.json"
        data = read(path)
        data["placement"].update(spacing=spacing, separation=separation)
        if name == "old_villages":
            # 28²/25² candidates, then thin to exactly 1.20 times the old density.
            data["placement"]["frequency"] = 1.2 * 25 ** 2 / 28 ** 2
        write(path, data)
    path = DATA / "worldgen/structure_set/old_mineshafts.json"
    data = read(path)
    data["placement"]["frequency"] = 0.0048
    write(path, data)
    for name in ["old_village", "old_house", "old_stone_tower", "old_mineshaft", "brick_pyramid", "old_stronghold"]:
        path = DATA / f"worldgen/structure/{name}.json"
        data = read(path)
        if "relict:old_snowy_plains" not in data["biomes"]:
            data["biomes"].append("relict:old_snowy_plains")
        write(path, data)
    print("S: snow biome + independent 1.0 snow/ice; village candidates +20%; bounded building placement changes.")


if __name__ == "__main__":
    main()

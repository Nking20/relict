"""Reproduce the scoped PRIM 0.2 resources; no game save inputs.

The reference directory contains four Mojang bedrock-samples old stonecutter PNGs.
The cached official 1.7.10 jar supplies the original flame flipbook. Neither the
downloaded archives nor this generator are packaged in the mod.
"""
import argparse
import json
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSET = RES / "assets/relict"
DATA = RES / "data/relict"
TMP = ROOT / "build/tmp"
OLD = TMP / "official_old_textures"


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    payload = json.dumps(value, indent=2, ensure_ascii=False) + "\n"
    if not path.exists() or path.read_text(encoding="utf-8") != payload:
        path.write_text(payload, encoding="utf-8")


def put(path, payload):
    path.parent.mkdir(parents=True, exist_ok=True)
    if not path.exists() or path.read_bytes() != payload:
        path.write_bytes(payload)


def asset(category, name, obj):
    write(ASSET / category / f"{name}.json", obj)


def data(category, name, obj):
    write(DATA / category / f"{name}.json", obj)


def lang(names):
    for i, language in enumerate(("zh_cn", "en_us")):
        p = ASSET / f"lang/{language}.json"
        write(p, read(p) | {key: pair[i] for key, pair in names.items()})


def generated_item(name, texture):
    asset("models/item", name, {"parent": "minecraft:item/generated", "textures": {"layer0": texture}})


def block_item(name, model=None):
    asset("models/item", name, {"parent": f"relict:block/{model or name}"})


def model_state(name, model=None):
    asset("blockstates", name, {"variants": {"": {"model": f"relict:block/{model or name}"}}})


def facing_state(name):
    asset("blockstates", name, {"variants": {
        f"facing={side}": {"model": f"relict:block/{name}"} | ({"y": angle} if angle else {})
        for side, angle in zip(("north", "east", "south", "west"), (0, 90, 180, 270))
    }})


def block_drop(name, item=None):
    data("loot_table/blocks", name, {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"relict:{item or name}"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]
    }]})


def cube_all(name, texture):
    asset("models/block", name, {"parent": "minecraft:block/cube_all", "textures": {"all": texture}})
    model_state(name)
    block_item(name)
    block_drop(name)


def tag(name, *values):
    p = RES / f"data/minecraft/tags/block/{name}.json"
    obj = read(p)
    obj["values"] = list(dict.fromkeys(obj["values"] + list(values)))
    write(p, obj)


def shaped(name, pattern, material, output, category, *, tag_input=False):
    ingredient = {"tag" if tag_input else "item": f"relict:{material}"}
    data("recipe", name, {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
         "key": {"#": ingredient}, "result": {"id": f"relict:{output}", "count": 1}})
    data("advancement/recipes/prim_history", name, {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_material": {"trigger": "minecraft:inventory_changed",
                             "conditions": {"items": [{"items": f"{'#' if tag_input else ''}relict:{material}"}]}}
        },
        "requirements": [["has_material"]], "rewards": {"recipes": [f"relict:{name}"]}
    })


def tier_one():
    with ZipFile(OLD / "minecraft-1.7.10-client.jar") as jar:
        for extension in (".png", ".png.mcmeta"):
            put(ASSET / f"textures/item/fire_item{extension}",
                jar.read(f"assets/minecraft/textures/blocks/fire_layer_0{extension}"))
    generated_item("fire_item", "relict:item/fire_item")

    name = "classic_stonecutter"
    for side in ("top", "bottom", "side", "other_side"):
        put(ASSET / f"textures/block/{name}_{side}.png",
            (TMP / "prim-020-reference" / f"stonecutter_{side}.png").read_bytes())
    asset("models/block", name, {"parent": "minecraft:block/cube", "textures": {
        face: f"relict:block/{name}_{tex}" for face, tex in {
            "up": "top", "down": "bottom", "north": "side", "east": "other_side",
            "south": "side", "west": "other_side", "particle": "side"
        }.items()
    }})
    facing_state(name)
    block_item(name)
    block_drop(name)
    tag("mineable/pickaxe", f"relict:{name}")
    shaped(name, ["##", "##"], "cobblestone", name, "decorations")
    data("tags/item", "chainmail_fire", {"replace": False, "values": ["relict:fire_item", "relict:soul_fire_item"]})
    for part, pattern in {
        "helmet": ["###", "# #"], "chestplate": ["# #", "###", "###"],
        "leggings": ["###", "# #", "# #"], "boots": ["# #", "# #"]
    }.items():
        shaped(f"classic_chainmail_{part}_from_fire", pattern, "chainmail_fire",
               f"classic_chainmail_{part}", "equipment", tag_input=True)

    for source, outputs in {
        "cobblestone": {"old_cobblestone_stairs": 1},
        "stone": {"classic_stone_bricks": 1, "classic_stone_brick_stairs": 1, "classic_stone_brick_slab": 2},
        "classic_stone_bricks": {"classic_stone_brick_stairs": 1, "classic_stone_brick_slab": 2},
        "classic_sandstone": {"classic_sandstone_stairs": 1, "classic_sandstone_slab": 2,
                             "classic_cut_sandstone": 1, "classic_chiseled_sandstone": 1},
    }.items():
        for output, count in outputs.items():
            data("recipe", f"cut_{source}_to_{output}", {"type": "minecraft:stonecutting",
                 "ingredient": {"item": f"relict:{source}"}, "result": {"id": f"relict:{output}", "count": count}})

    forest = read(DATA / "worldgen/biome/old_forest.json")
    forest.update(temperature=0.90, downfall=0.94)
    forest["effects"].update(grass_color=0x5FC842, foliage_color=0x37B812)
    forest["features"][9] = ["relict:rainforest_trees" if v == "relict:old_woodland_trees" else v
                             for v in forest["features"][9]]
    data("worldgen/biome", "rainforest", forest)
    configured = read(DATA / "worldgen/configured_feature/old_oak_variants.json")
    large = configured["config"]["features"][0]
    large["chance"] = 0.27
    large["feature"]["feature"]["config"]["decorators"] = []
    data("worldgen/configured_feature", "rainforest_trees", configured)
    placed = read(DATA / "worldgen/placed_feature/old_woodland_trees.json")
    placed["feature"] = "relict:rainforest_trees"
    placed["placement"][0]["count"] = 22
    data("worldgen/placed_feature", "rainforest_trees", placed)
    dimension = DATA / "dimension/old_world.json"
    obj = read(dimension)
    biomes = obj["generator"]["biome_source"]["biomes"]
    if "relict:rainforest" not in biomes:
        biomes.append("relict:rainforest")
    write(dimension, obj)

    # Forest-only content still applies if the forest climate resolves to rainforest.
    for p in [*(DATA / "worldgen/structure").glob("*.json"), DATA / "neoforge/biome_modifier/add_cyan_roses.json"]:
        obj = read(p)
        biomes = obj.get("biomes")
        if isinstance(biomes, list) and "relict:old_forest" in biomes and "relict:rainforest" not in biomes:
            biomes.append("relict:rainforest")
            write(p, obj)

    # Apply optional biome tint without modifying the baked historical leaf texture.
    asset("models/block", "oak_leaves", {"parent": "minecraft:block/block", "render_type": "minecraft:solid",
          "textures": {"leaf": "relict:block/oak_leaves", "particle": "#leaf"},
          "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
              face: {"texture": "#leaf", "cullface": face, "tintindex": 0}
              for face in ("down", "up", "north", "south", "west", "east")
          }}]})
    lang({
        "item.relict.fire_item": ("火", "Fire"),
        "block.relict.classic_stonecutter": ("PRIM旧式切石机", "PRIM Classic Stonecutter"),
        "biome.relict.rainforest": ("PRIM雨林", "PRIM Rainforest"),
        "itemGroup.relict.technical_relics": ("技术遗物", "Technical Relics")
    })


def tier_two():
    generated_item("soul_fire_item", "minecraft:block/soul_fire_0")
    torch = "unlit_redstone_torch"
    wall = "unlit_wall_redstone_torch"
    tex = "minecraft:block/redstone_torch_off"
    generated_item(torch, tex)
    for name, model in ((torch, "template_torch"), (wall, "template_torch_wall")):
        asset("models/block", name, {"parent": f"minecraft:block/{model}", "render_type": "minecraft:cutout",
              "textures": {"torch": tex}})
        block_drop(name, torch)
    model_state(torch)
    # The vanilla wall torch template points east before model rotation.
    asset("blockstates", wall, {"variants": {
        f"facing={side}": {"model": f"relict:block/{wall}"} | ({"y": angle} if angle else {})
        for side, angle in zip(("east", "south", "west", "north"), (0, 90, 180, 270))
    }})
    lang({
        "item.relict.soul_fire_item": ("灵魂火", "Soul Fire"),
        "block.relict.unlit_redstone_torch": ("熄灭的红石火把", "Unlit Redstone Torch"),
        "block.relict.unlit_wall_redstone_torch": ("熄灭的壁挂红石火把", "Unlit Wall Redstone Torch"),
    })


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    stages = {"one": tier_one, "two": tier_two}
    parser.add_argument("stage", choices=stages)
    stages[parser.parse_args().stage]()

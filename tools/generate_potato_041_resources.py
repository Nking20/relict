"""Generate Relict data and compatible assets using the verified local snapshot as reference."""

import json
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
RESOURCES = ROOT / "src/main/resources"
DATA = RESOURCES / "data/relict"
ASSETS = RESOURCES / "assets/relict"
WORLDGEN = DATA / "worldgen"
SNAPSHOT = ROOT / "research/historical_assets/24w14potato.jar"
VANILLA = ROOT / "build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar"

COLORS = {
    "white": "白色", "orange": "橙色", "magenta": "品红色", "light_blue": "淡蓝色",
    "yellow": "黄色", "lime": "黄绿色", "pink": "粉红色", "gray": "灰色",
    "light_gray": "淡灰色", "cyan": "青色", "purple": "紫色", "blue": "蓝色",
    "brown": "棕色", "green": "绿色", "red": "红色", "black": "黑色",
}
ORE_TYPES = {"copper": "铜", "iron": "铁", "gold": "金", "lapis": "青金石", "redstone": "红石", "diamond": "钻石"}
MASONRY = {
    "potone": ("potone", "relict:block/potato_island/potone", "马铃薯石"),
    "taterstone": ("taterstone", "relict:block/potato_island/taterstone", "薯石"),
    "baked_potato_brick": ("baked_potato_bricks", "relict:block/potato_island/baked_potato_bricks", "烤马铃薯砖"),
    "charred_baked_potato_brick": ("charred_baked_potato_bricks", "relict:block/potato_island/charred_baked_potato_bricks", "焦烤马铃薯砖"),
}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def read(archive, path):
    return json.loads(archive.read(path))


def transform(value, replace):
    if isinstance(value, list):
        return [transform(entry, replace) for entry in value]
    if isinstance(value, dict):
        return {key: transform(entry, replace) for key, entry in value.items()}
    return replace.get(value, value) if isinstance(value, str) else value


def normalize_providers(value):
    if isinstance(value, dict):
        if value.get("type") == "minecraft:uniform" and isinstance(value.get("value"), dict):
            value.update(value.pop("value"))
        for entry in value.values():
            normalize_providers(entry)
    elif isinstance(value, list):
        for entry in value:
            normalize_providers(entry)


def item_model(name, texture=None, parent=None):
    write(ASSETS / f"models/item/{name}.json", {"parent": parent} if parent else
          {"parent": "minecraft:item/generated", "textures": {"layer0": texture}})


def cube(name, texture, lit=False):
    model = "relict:block/" + name
    variants = {s: {"model": model} for s in (("lit=false", "lit=true") if lit else ("",))}
    write(ASSETS / f"blockstates/{name}.json", {"variants": variants})
    write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": texture}})
    item_model(name, parent=model)


def shaped_family(vanilla, base, name, texture, suffixes, inventory="", double_block=None):
    old = "minecraft:block/" + base
    new = "relict:block/" + name
    mapping = {old + suffix: new + suffix for suffix in suffixes}
    states = read(vanilla, f"assets/minecraft/blockstates/{base}.json")
    if double_block:
        double = states["variants"]["type=double"]["model"]
        mapping[double] = "relict:block/" + double_block
    write(ASSETS / f"blockstates/{name}.json", transform(states, mapping))
    for suffix in suffixes:
        model = read(vanilla, f"assets/minecraft/models/block/{base + suffix}.json")
        textures = {slot: texture for slot in model["textures"]}
        model["textures"] = textures
        write(ASSETS / f"models/block/{name + suffix}.json", model)
    item_model(name, parent=new + inventory)
    return [name + suffix for suffix in suffixes]


def update_tag(path, add, remove=()):
    target = RESOURCES / f"data/minecraft/tags/block/{path}.json"
    value = json.loads(target.read_text(encoding="utf-8")) if target.exists() else {"replace": False, "values": []}
    value["values"] = [entry for entry in value["values"] if entry not in remove]
    value["values"].extend(entry for entry in add if entry not in value["values"])
    write(target, value)


def underground(snapshot):
    configured = "data/minecraft/worldgen/configured_feature/"
    placed = "data/minecraft/worldgen/placed_feature/"
    special = {
        "ore_tatterstone": "ore_taterstone", "ore_amber": "ore_amber", "ore_gravtater": "ore_gravtater",
        "ore_poisonous_potato": "ore_poisonous_potato",
    }
    loot_blocks = {"taterstone", "resin_ore", "gravtater", "poisonous_potato_ore"}
    kinds = ("fields", "arboretum", "corruption", "hash", "wasteland")
    source_biomes = {kind: read(snapshot, "data/minecraft/worldgen/biome/" + kind + ".json") for kind in kinds}
    source_features = {entry for biome in source_biomes.values() for entry in biome["features"][6]}
    ores = []
    for raw in sorted(name for name in snapshot.namelist() if name.startswith(placed) and name.endswith(".json")):
        name = Path(raw).stem
        if "minecraft:" + name not in source_features:
            continue
        p = read(snapshot, raw)
        config_id = p["feature"]
        if not isinstance(config_id, str) or not config_id.startswith("minecraft:ore_"):
            continue
        config = read(snapshot, configured + config_id.split(":")[1] + ".json")
        targets = config.get("config", {}).get("targets", [])
        if name in special:
            filtered = [target for target in targets if "deepslate" not in target["state"]["Name"]]
        else:
            filtered = [target for target in targets if "minecraft:potone_" in target["state"]["Name"]]
        if not filtered:
            continue
        for target in filtered:
            target["state"]["Name"] = target["state"]["Name"].replace("minecraft:", "relict:")
            target["target"] = {"predicate_type": "minecraft:block_match", "block": "relict:potone"}
        config["config"]["targets"] = filtered
        custom_id = "potato_" + name
        p["feature"] = "relict:" + custom_id
        # Relict's ground starts at Y=0. Retain the upper endpoints and distribution.
        below_ground = False
        for modifier in p["placement"]:
            if modifier["type"] != "minecraft:height_range":
                continue
            height = modifier["height"]
            low = height["min_inclusive"]
            if low.get("absolute", 1) < 1 or low.get("above_bottom", 1) < 1:
                height["min_inclusive"] = {"absolute": 1}
            high = height["max_inclusive"]
            if high.get("absolute", 1) < 1 or high.get("above_bottom", 1) < 1:
                below_ground = True
            if high.get("below_top") == 0 or high.get("absolute", 0) > 95 or high.get("above_bottom", 0) > 95:
                height["max_inclusive"] = {"absolute": 95}
        if below_ground:
            continue
        normalize_providers(p)
        write(WORLDGEN / f"configured_feature/{custom_id}.json", config)
        write(WORLDGEN / f"placed_feature/{custom_id}.json", p)
        ores.append("relict:" + custom_id)
    geode = read(snapshot, configured + "potato_geode.json")
    geode = transform(geode, {
        "minecraft:poisonous_potato_block": "relict:poisonous_potato_block",
        "minecraft:terredepomme": "relict:terre_de_pomme",
        "minecraft:cobblestone": "relict:cobblestone",
        "minecraft:granite": "relict:potone",
    })
    normalize_providers(geode)
    # 1.21.1 requires a nonempty list even for geodes without crystals.
    geode["config"]["blocks"]["inner_placements"] = [{"Name": "minecraft:air"}]
    geode["config"]["use_potential_placements_chance"] = 0.0
    write(WORLDGEN / "configured_feature/potato_geode.json", geode)
    p = read(snapshot, placed + "potato_geode.json")
    p["feature"] = "relict:potato_geode"
    write(WORLDGEN / "placed_feature/potato_geode.json", p)
    for kind in kinds:
        path = WORLDGEN / f"biome/potato_{kind}.json"
        biome = json.loads(path.read_text(encoding="utf-8"))
        source_biome = source_biomes[kind]
        biome["spawners"] = transform(source_biome["spawners"], {
            "minecraft:batato": "relict:batato",
            "minecraft:poisonous_potato_zombie": "relict:poisonous_potato_zombie",
            "minecraft:toxifin": "relict:toxifin",
            "minecraft:cow": "relict:old_cow",
            "minecraft:pig": "relict:old_pig",
            "minecraft:sheep": "relict:old_sheep",
            "minecraft:chicken": "relict:old_chicken",
            "minecraft:zombie": "relict:old_zombie",
            "minecraft:skeleton": "relict:old_skeleton",
            "minecraft:wither_skeleton": "relict:old_skeleton",
            "minecraft:spider": "relict:classic_spider",
            "minecraft:wolf": "relict:classic_wolf",
        })
        # Keep historical Relict equivalents and potato-native mobs in the natural spawn pools.
        for category, mobs in biome["spawners"].items():
            biome["spawners"][category] = [mob for mob in mobs if mob["type"].startswith("relict:")]
        biome["features"][2] = ["relict:potato_geode"]
        biome["features"][6] = ores
        write(path, biome)
    return loot_blocks


def main():
    with ZipFile(SNAPSHOT) as source, ZipFile(VANILLA) as vanilla:
        reference_lang = read(source, "assets/minecraft/lang/en_us.json")
        blocks = {
            "resin_ore": ("raw_copper_block", "树脂矿石"),
            "poisonous_potato_ore": ("iron_ore", "毒马铃薯矿石"),
            "poisonous_potato_block": ("moss_block", "毒马铃薯块"),
            "amber_block": ("honeycomb_block", "琥珀块"),
        }
        items = {
            "amber_gem": ("gold_nugget", "琥珀宝石"),
            "toxic_resin": ("slime_ball", "毒树脂"),
            "potato_peeler": ("shears", "马铃薯削皮器"),
            "corrupted_potato_peels": ("poisonous_potato", "腐化马铃薯皮"),
        }
        for mineral, zh in ORE_TYPES.items():
            blocks[f"potone_{mineral}_ore"] = (mineral + "_ore", "马铃薯石" + zh + "矿石")
        shade_blocks = {"gray_potato_peels_block", "green_potato_peels_block", "lime_potato_peels_block"}
        for dye, chinese in COLORS.items():
            prefix = "" if dye == "white" else dye + "_"
            items[prefix + "potato_peels"] = (dye + "_dye", chinese + "马铃薯皮")
            block = prefix + "potato_peels_block"
            if block not in shade_blocks:
                blocks[block] = (dye + "_terracotta", chinese + "马铃薯皮块")
        blocks["corrupted_potato_peels_block"] = ("green_terracotta", "腐化马铃薯皮块")
        for name, (texture, _) in blocks.items():
            cube(name, "minecraft:block/" + texture, name == "potone_redstone_ore")
        for name, (texture, _) in items.items():
            item_model(name, texture="minecraft:item/" + texture)

        morphology = {}
        for root, (block, texture, zh) in MASONRY.items():
            patterns = (
                ("slab", "stone_slab", ("", "_top"), ""),
                ("stairs", "stone_stairs", ("", "_inner", "_outer"), ""),
                ("wall", "cobblestone_wall", ("_post", "_side", "_side_tall", "_inventory"), "_inventory"),
            )
            for kind, base, suffixes, inventory in patterns:
                name = f"{root}_{kind}"
                shaped_family(vanilla, base, name, texture, suffixes, inventory, block if kind == "slab" else None)
                morphology[name] = zh + {"slab": "台阶", "stairs": "楼梯", "wall": "墙"}[kind]
        potato_planks = "relict:block/potato_island/potato_planks"
        shaped_family(vanilla, "oak_slab", "potato_slab", potato_planks, ("", "_top"), double_block="potato_planks")
        shaped_family(vanilla, "oak_fence", "potato_fence", potato_planks, ("_post", "_side", "_inventory"), "_inventory")
        morphology.update(potato_slab="马铃薯木台阶", potato_fence="马铃薯木栅栏")

        ore_loot = underground(source) | {f"potone_{kind}_ore" for kind in ORE_TYPES}
        ids = set(blocks) | set(morphology) | set(items) | shade_blocks | ore_loot | {
            "potone", "potato_leaves", "potato_sprouts", "potato_stem", "potato_planks", "potato_stairs",
            "baked_potato_bricks", "charred_baked_potato_bricks", "vicious_potato",
        }
        mapped = {"minecraft:" + name: "relict:" + name for name in ids}
        mapped["minecraft:terredepomme"] = "relict:terre_de_pomme"
        for name in sorted(set(blocks) | set(morphology) | {"potone", "potato_leaves", "taterstone", "gravtater"}):
            path = f"data/minecraft/loot_tables/blocks/{name}.json"
            value = transform(read(source, path), mapped)
            if name == "poisonous_potato_ore":
                value["pools"] = value["pools"][:1]
            if name == "resin_ore":
                children = value["pools"][0]["entries"][0]["children"]
                entries = children[1]["value"]["pools"][0]["entries"]
                for entry, quality in zip(entries, ("a", "c", "e"), strict=True):
                    entry["functions"] = [{"function": "minecraft:set_custom_data",
                                           "tag": '{RelictResinQuality:"' + quality + '"}'}]
                child = children[1]
                child["value"]["pools"][0].pop("functions", None)
                for entry in entries:
                    entry["functions"].extend([
                        {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                        {"function": "minecraft:explosion_decay"},
                    ])
                child.pop("functions", None)
            write(DATA / f"loot_table/blocks/{name}.json", value)

        recipes = set(morphology) | {"potone", "potato_planks", "potato_stairs", "amber_block", "amber_gem",
            "poisonous_potato_block", "poisonous_potato_from_poisonous_potato_block_unpacking",
            "potato_peeler", "vicious_potato", "baked_potato_bricks_from_terredepomme", "charred_baked_potato_bricks"}
        recipes |= {name for name in set(items) | set(blocks) | shade_blocks if "potato_peels" in name}
        for name in morphology:
            for prefix, (block, _, _) in MASONRY.items():
                if name.startswith(prefix + "_"):
                    recipes.add(f"{name}_from_{block}_stonecutting")
        for name in sorted(recipes):
            path = f"data/minecraft/recipes/{name}.json"
            if path not in source.namelist():
                continue
            value = transform(read(source, path), mapped)
            if name == "charred_baked_potato_bricks":
                value["ingredient"] = {"item": "relict:baked_potato_bricks"}
            write(DATA / f"recipe/{name}.json", value)

        for locale in ("en_us", "zh_cn"):
            path = ASSETS / f"lang/{locale}.json"
            current = json.loads(path.read_text(encoding="utf-8"))
            current.pop("entity.relict.potato_villager", None)
            current.pop("item.relict.potato_villager_spawn_egg", None)
            current.pop("block.relict.deepslate_poisonous_potato_ore", None)
            current.pop("message.relict.resin.needs_arrow", None)
            block_names = {name: ch for name, (_, ch) in blocks.items()} | morphology
            item_names = {name: ch for name, (_, ch) in items.items()}
            for form, table in (("block", block_names), ("item", item_names)):
                for name, ch in table.items():
                    current[f"{form}.relict.{name}"] = ch if locale == "zh_cn" else reference_lang.get(
                        f"{form}.minecraft.{name}", name.replace("_", " ").title())
            current.update({
                "tooltip.relict.resin.quality": "净度 %s/%s" if locale == "zh_cn" else "Clarity %s/%s",
                "tooltip.relict.resin.fletching": ("副手持羽毛，在马铃薯地区右键制箭台提纯"
                    if locale == "zh_cn" else "Hold a feather in your offhand and use a fletching table in a potato region."),
                "message.relict.resin.needs_feather": ("提纯毒树脂需要在副手拿一根羽毛。"
                    if locale == "zh_cn" else "Hold a feather in your offhand to refine toxic resin."),
            })
            write(path, current)

        hoe = ["relict:" + name for name in sorted(set(morphology) - {"potato_slab", "potato_fence"} | {
            "potone", "taterstone", "baked_potato_bricks", "charred_baked_potato_bricks", "resin_ore",
        } | {f"potone_{kind}_ore" for kind in ORE_TYPES})]
        update_tag("mineable/hoe", [*hoe, "relict:potato_leaves"])
        update_tag("mineable/pickaxe", ["relict:amber_block", "relict:poisonous_potato_block",
                   "relict:poisonous_potato_ore"], hoe + ["relict:deepslate_poisonous_potato_ore"])
        update_tag("mineable/shovel", ["relict:gravtater", "relict:peelgrass_block", "relict:corrupted_peelgrass_block"])
        update_tag("needs_stone_tool", ["relict:" + n for n in ("poisonous_potato_ore",
                   "potone_iron_ore", "potone_lapis_ore", "potone_copper_ore")], ["relict:deepslate_poisonous_potato_ore"])
        update_tag("needs_iron_tool", ["relict:" + n for n in ("amber_block", "potone_diamond_ore", "potone_gold_ore", "potone_redstone_ore")])
        update_tag("mineable/axe", ["relict:potato_slab", "relict:potato_fence", "relict:strong_roots", "relict:vicious_potato"])
        update_tag("mineable/shovel", ["relict:poison_farmland"])
        update_tag("mineable/pickaxe", ["relict:corrupted_potato_peels_block"] + [
            "relict:" + ("" if dye == "white" else dye + "_") + "potato_peels_block" for dye in COLORS
        ])
        update_tag("wooden_slabs", ["relict:potato_slab"])
        update_tag("wooden_fences", ["relict:potato_fence"])
        update_tag("planks", ["relict:potato_planks"])
        update_tag("logs_that_burn", ["relict:potato_stem"])


if __name__ == "__main__":
    main()

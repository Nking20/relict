"""Compare 0.1/0.2 registries and resolve all new item/block model and sprite references."""
from io import BytesIO
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
BUILD = ROOT / "build"
RES = ROOT / "src/main/resources"
ARTIFACTS = BUILD / "moddev/artifacts"


def load_ids(version):
    return {tuple(line.split("\t")) for line in
            (BUILD / f"tmp/prim-020-{version}-ids.tsv").read_text(encoding="utf-8").splitlines()}


def resource_key(path, section, suffix):
    namespace, key = path.split(":", 1) if ":" in path else ("minecraft", path)
    return f"assets/{namespace}/{section}/{key}{suffix}"


def main():
    old, new = load_ids("baseline"), load_ids("current")
    assert old <= new, sorted(old - new)
    added = new - old
    items = sorted(id.split(":")[1] for kind, id in added if kind == "item")
    blocks = sorted(id.split(":")[1] for kind, id in added if kind == "block")
    mobs = sorted(id.split(":")[1] for kind, id in added if kind == "entity_type")
    assert (len(items), len(blocks), len(mobs)) == (15, 9, 3)
    retired = {
        "flowing_water_item", "flowing_lava_item", "redstone_wire_item", "tripwire_item", "lit_redstone_lamp_item",
        "lit_redstone_ore_item", "powered_repeater_item", "powered_comparator_item", "classic_double_stone_slab_item",
        "black_steve", "rana", "black_steve_spawn_egg", "rana_spawn_egg", "monster", "monster_spawn_egg",
    }
    assert not {id.split(":")[1] for _, id in new} & retired
    data_root = RES / "data/relict"
    lang = [json.loads((RES / f"assets/relict/lang/{locale}.json").read_text(encoding="utf-8"))
            for locale in ("zh_cn", "en_us")]
    expected = {"itemGroup.relict.technical_relics", "biome.relict.rainforest", "biome.relict.classic_jungle"}
    expected |= {f"block.relict.{id}" for id in blocks}
    expected |= {f"item.relict.{id}" for id in items if id not in blocks}
    expected |= {f"entity.relict.{id}" for id in mobs}
    for translations in lang:
        assert all(translations.get(key, "").strip() for key in expected), expected - translations.keys()
        for key in ("itemGroup.relict.technical_relics", "item.relict.fire_item", "item.relict.soul_fire_item",
                    "block.relict.unlit_redstone_torch", "item.relict.stationary_water_item", "item.relict.stationary_lava_item",
                    "block.relict.nether_portal_item", "block.relict.end_portal_item", "block.relict.lit_furnace_item",
                    "block.relict.piston_head_item", "block.relict.moving_piston_item"):
            assert not translations[key].startswith("PRIM"), key
        assert not any(key.startswith("tooltip.relict.technical.") for key in translations)

    jar_path = BUILD / "libs/relict-0.2.0.jar"
    with ZipFile(ARTIFACTS / "neoforge-21.1.219-client-extra-aka-minecraft-resources.jar") as vanilla, \
            ZipFile(BUILD / "libs/relict-0.1.0.jar") as prior, ZipFile(jar_path) as jar:
        files = set(jar.namelist())
        assert {path for path in prior.namelist() if path.startswith(("data/", "assets/"))} <= files
        assert "0.2.0" in jar.read("META-INF/neoforge.mods.toml").decode("utf-8")
        protected = ("data/minecraft/worldgen/", "data/minecraft/dimension/", "data/minecraft/dimension_type/")
        assert {p for p in files if p.startswith(protected)} == {p for p in prior.namelist() if p.startswith(protected)}
        for p in files:
            if p.startswith(protected) and not p.endswith("/"):
                assert prior.read(p) == jar.read(p)
        resolved, sprites = set(), set()

        def read(path):
            return (jar if path.startswith("assets/relict/") else vanilla).read(path)

        def texture(path):
            if path in sprites or path.startswith("#"):
                return
            sprites.add(path)
            name = resource_key(path, "textures", ".png")
            im = Image.open(BytesIO(read(name)))
            im.verify()
            try:
                animation = json.loads(read(name + ".mcmeta")).get("animation")
            except KeyError:
                animation = None
            if animation is not None:
                w = animation.get("width", im.width)
                h = animation.get("height", w)
                assert im.width % w == 0 and im.height % h == 0, name
                count = (im.width // w) * (im.height // h)
                for frame in animation.get("frames", []):
                    assert 0 <= (frame if isinstance(frame, int) else frame["index"]) < count, name

        def model(id):
            if id in resolved or id.startswith("builtin/"):
                return
            resolved.add(id)
            obj = json.loads(read(resource_key(id, "models", ".json")))
            if "parent" in obj:
                model(obj["parent"])
            for tex in obj.get("textures", {}).values():
                texture(tex)

        for id in items:
            model(f"relict:item/{id}")
        for id in blocks + ["oak_leaves"]:
            state = json.loads(read(f"assets/relict/blockstates/{id}.json"))
            assert state.get("variants")
            for variant in state["variants"].values():
                for obj in (variant if isinstance(variant, list) else [variant]):
                    model(obj["model"])
            if id != "oak_leaves":
                assert f"data/relict/loot_table/blocks/{id}.json" in files
        jungle_blocks = [
            *(f"relict:{key}" for key in ("mossy_cobblestone", "cobblestone", "old_cobblestone_stairs", "classic_melon")),
            *(f"minecraft:{key}" for key in ("jungle_log", "jungle_leaves", "cocoa", "vine", "fern", "short_grass",
                 "lever", "sticky_piston", "redstone_wire", "repeater", "tripwire", "tripwire_hook", "dispenser", "chest")),
        ]
        for id in jungle_blocks:
            state = json.loads(read(resource_key(id, "blockstates", ".json")))
            variants = list(state.get("variants", {}).values()) + [entry["apply"] for entry in state.get("multipart", [])]
            assert variants, id
            for variant in variants:
                for obj in (variant if isinstance(variant, list) else [variant]):
                    model(obj["model"])
        for id in ("relict:classic_melon", "relict:classic_melon_slice", "minecraft:cocoa_beans",
                   "minecraft:jungle_sapling", "minecraft:jungle_log", "minecraft:jungle_leaves"):
            model(id.replace(":", ":item/"))
        assert not any(path.endswith(("/ClassicJungleGameTest.class", "/HumanSaveGameTest.class")) for path in files), "QA class leaked into release JAR"
        for id in mobs:
            if id != "human_npc":  # Four separately named skins checked below.
                texture(f"relict:entity/{'monster' if id == 'low_head_steve' else id}")
            assert f"data/relict/loot_table/entities/{id}.json" in files
        texture("relict:entity/classic_human")
        assert "data/relict/loot_table/entities/human.json" in files
        assert not any(path.endswith(".primmesh") or "DockModel" in path for path in files)
        skins = set()
        for id in ("human_traveler", "human_roamer", "human_resident", "human_caretaker"):
            name = f"assets/relict/textures/entity/{id}.png"
            png = read(name)
            im = Image.open(BytesIO(png)).convert("RGBA")
            assert im.size == (64, 64) and im.crop((8, 8, 16, 16)).getchannel("A").getextrema() == (255, 255), name
            skins.add(png)
        assert len(skins) == 4
        for id in ("piston_head_item", "moving_piston_item"):
            state = json.loads(read(f"assets/relict/blockstates/{id}.json"))
            assert set(state["variants"]) == {f"facing={d}" for d in ("north", "east", "south", "west", "up", "down")}
        for path in files:
            if path.startswith("data/relict/neoforge/biome_modifier/") and path.endswith(".json"):
                contents = jar.read(path).decode()
                assert not any(f'"relict:{id}"' in contents for id in ("human", "human_npc", "low_head_steve", "black_steve", "rana", "monster"))
        recipes = list(data_root.joinpath("recipe").glob("cut_*_to_*.json"))
        cuts = [(r["ingredient"]["item"], r["result"]["id"]) for p in recipes
                if (r := json.loads(p.read_text(encoding="utf-8")))["type"] == "minecraft:stonecutting"]
        assert len(cuts) == len(set(cuts)) >= 10
        for material, output in cuts:
            assert ("item", material) in new and ("item", output) in new

        registry = set(new)
        for path in data_root.rglob("*.json"):
            rel = path.relative_to(data_root).as_posix()
            if rel.startswith(("dimension/", "dimension_type/", "worldgen/", "recipe/", "loot_table/", "neoforge/biome_modifier/")):
                category, name = rel[:-5].rsplit("/", 1)
                registry.add((category, "relict:" + name))
        inventory = ROOT / "docs/prim_0.2.0_registry_inventory.tsv"
        inventory.write_text("registry\tid\tstatus\n" + "".join(
            f"{kind}\t{id}\t{'existing' if (kind, id) in old or f'data/relict/{kind}/{id.split(chr(58))[1]}.json' in prior.namelist() else 'new'}\n"
            for kind, id in sorted(registry)), encoding="utf-8")
        print(f"RESOURCE PASS: {len(old)} -> {len(new)} native registrations; {len(registry)} listed IDs; "
              f"{len(resolved)} resolved models and {len(sprites)} PNGs; all {len(expected)} bilingual keys; "
              f"{len(cuts)} stonecutting pairs; original worldgen paths unchanged.")


if __name__ == "__main__":
    main()

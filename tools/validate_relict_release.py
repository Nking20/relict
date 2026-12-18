"""Check release resources and optionally verify the packaged JAR and local art."""
import argparse
from collections import Counter
import json
from pathlib import Path
import re
import tomllib
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent.parent
RESOURCES = ROOT / "src/main/resources"


def unique_object(pairs):
    obj = {}
    for key, value in pairs:
        if key in obj:
            raise ValueError(f"Duplicate JSON key {key}")
        obj[key] = value
    return obj


def parse_json(content):
    return json.loads(content.decode("utf-8-sig"), object_pairs_hook=unique_object)


def strings(value, field):
    if isinstance(value, dict):
        for key, nested in value.items():
            if key == field and isinstance(nested, str):
                yield nested
            yield from strings(nested, field)
    elif isinstance(value, list):
        for nested in value:
            yield from strings(nested, field)


def check_source():
    files = {p.relative_to(RESOURCES).as_posix(): p for p in RESOURCES.rglob("*") if p.is_file()}
    data = {name: parse_json(file.read_bytes()) for name, file in files.items() if file.suffix in (".json", ".mcmeta")}
    atlas_sprites = {source["sprite"] for path, atlas in data.items() if "/atlases/" in path
                     for source in atlas.get("sources", []) if "sprite" in source}
    english = data["assets/relict/lang/en_us.json"]
    chinese = data["assets/relict/lang/zh_cn.json"]
    assert english.keys() == chinese.keys(), (english.keys() - chinese.keys(), chinese.keys() - english.keys())
    markers = re.compile(r"%(?:([1-9]\d*)\$)?([sdf])")
    for key in english:
        assert english[key].strip() and chinese[key].strip(), key
        assert Counter(markers.findall(english[key])) == Counter(markers.findall(chinese[key])), key
    assert english["entity.relict.toxifin"] == "Toxifin"
    assert english["entity.relict.plaguewhale"] == "Plaguewhale"
    assert "台阶" not in chinese["item.relict.toxifin_spawn_egg"]
    assert "台阶" not in chinese["item.relict.plaguewhale_spawn_egg"]

    for path, entry in data.items():
        if path.startswith("data/relict/worldgen/biome/"):
            assert "biome.relict." + Path(path).stem in english, path
        if path.startswith("data/relict/advancement/"):
            for key in strings(entry.get("display", {}), "translate"):
                assert ".relict." not in key or key in english, (path, key)
        if path.startswith("data/relict/worldgen/structure/"):
            template = entry.get("template", "")
            if template.startswith("relict:"):
                assert f"data/relict/structure/{template[7:]}.nbt" in files, (path, template)
        elif path.startswith("data/relict/worldgen/structure_set/"):
            for structure in entry.get("structures", []):
                reference = structure["structure"]
                if reference.startswith("relict:"):
                    assert f"data/relict/worldgen/structure/{reference[7:]}.json" in files, (path, reference)
        if path.startswith("assets/relict/particles/"):
            for texture in entry.get("textures", []):
                if texture.startswith("relict:"):
                    assert f"assets/relict/textures/particle/{texture[7:]}.png" in files, (path, texture)
        if path.startswith("assets/relict/blockstates/"):
            model_refs = strings(entry, "model")
        elif path.startswith("assets/relict/models/"):
            model_refs = [entry.get("parent", ""), *strings(entry.get("overrides", []), "model")]
            for texture in entry.get("textures", {}).values():
                if isinstance(texture, str) and texture.startswith("relict:"):
                    assert texture in atlas_sprites or f"assets/relict/textures/{texture[7:]}.png" in files, (path, texture)
        else:
            continue
        for model in model_refs:
            if model.startswith("relict:"):
                assert f"assets/relict/models/{model[7:]}.json" in data, (path, model)

    tutorial_templates = ROOT / "research/historical_structures/adapted/templates"
    for template in tutorial_templates.glob("tu*.nbt"):
        assert f"data/relict/structure/tutorial/{template.name}" in files, template.name

    for event, info in data["assets/relict/sounds.json"].items():
        subtitle = info.get("subtitle", "")
        if subtitle.startswith("subtitles.relict."):
            assert subtitle in english, event
        for sound in info["sounds"]:
            if isinstance(sound, dict) and sound.get("type") == "event":
                continue
            name = sound if isinstance(sound, str) else sound["name"]
            if name.startswith("relict:"):
                assert f"assets/relict/sounds/{name[7:]}.ogg" in files, (event, name)

    recipes = {name: value for name, value in data.items() if name.startswith("data/minecraft/recipe/")}
    assert len(recipes) == 11, recipes.keys()
    assert all(value["type"] == "minecraft:crafting_shaped"
               and any(ingredient.get("type") == "neoforge:difference" for ingredient in value["key"].values())
               for value in recipes.values())
    conversions = {name: value for name, value in data.items() if "/recipe/temporal_conversion_" in name}
    inputs = set()
    for name, recipe in conversions.items():
        ingredients = recipe["ingredients"]
        assert recipe["type"] == "minecraft:crafting_shapeless" and recipe["result"]["count"] == 4, name
        assert len(ingredients) == 5 and ingredients[:4] == [ingredients[0]] * 4, name
        assert ingredients[4]["items"] == "relict:temporal_dust", name
        assert all(i["type"] == "neoforge:components" and i["strict"] for i in ingredients), name
        assert ingredients[0]["items"] not in inputs, name
        inputs.add(ingredients[0]["items"])
    required_texts = ("tsitems-GPL-3.0.txt", "tsitems-LGPL-3.0.txt", "tsitems-update-block.txt")
    assert all(f"META-INF/licenses/{path}" in files for path in required_texts)
    print(f"Source: {len(data)} unique-key JSON resources, {len(english)} bilingual entries, "
          f"{len(recipes)} reviewed overrides, {len(conversions)} unique temporal recipe inputs")
    return files


def check_jar(path, source, art_pack):
    with ZipFile(path) as jar:
        names = set(jar.namelist())
        assert jar.testzip() is None, path
        assert all(name in names for name in source), set(source) - names
        for name, file in source.items():
            if name.startswith(("assets/", "data/")):
                assert jar.read(name) == file.read_bytes(), name
        stray = [name for name in names if name.endswith((".java", ".jar", ".bbmodel", ".ps1", ".log"))
                 or name.startswith(("relict_survival_test/", "data/relict_survival_test/", "research/", "tools/",
                                     "com/foam/relict/qa/"))
                 or name.endswith("ReleaseValidationGameTest.class")]
        assert not stray, stray
        assert "data/minecraft/worldgen/world_preset/flat.json" not in names
        excluded = ("DevHistoricalPack", "MobTrophyCommands", "/qa/", "GameTest", "session.lock", "level.dat",
                    "codex", "chatgpt", "claude", ".idea/", "__pycache__/")
        assert not (stray := [name for name in names if any(word.casefold() in name.casefold() for word in excluded)]), stray
        mods = jar.read("META-INF/neoforge.mods.toml").decode("utf-8")
        metadata = tomllib.loads(mods)
        properties = dict(line.split("=", 1) for line in (ROOT / "gradle.properties").read_text(encoding="utf-8").splitlines()
                          if "=" in line and not line.lstrip().startswith("#"))
        assert [(mod["modId"], mod["version"]) for mod in metadata["mods"]] == [("relict", properties["mod_version"])]
        dependencies = {dependency["modId"]: dependency for dependency in metadata["dependencies"]["relict"]}
        assert dependencies["minecraft"]["versionRange"] == properties["minecraft_version_range"], dependencies["minecraft"]
        assert dependencies["neoforge"]["versionRange"] == properties["neo_version_range"], dependencies["neoforge"]
        assert all(dependencies[name]["side"] == "BOTH" for name in ("minecraft", "neoforge"))
        assert all(chr(36) + "{" not in jar.read(name).decode() for name in ("META-INF/neoforge.mods.toml", "pack.mcmeta"))
        assert "com/foam/relict/block/ClassicSpongeBlock.class" in names
        assert "com/foam/relict/world/InfdevMonoliths.class" in names
        assert not any(b"relict.devHistoricalPack" in jar.read(name) for name in names if name.endswith(".class"))
        print("Release scan: exact Minecraft version, NeoForge floor and development-file exclusions checked")
        if art_pack:
            with ZipFile(art_pack) as pack:
                sound_definitions = "assets/relict/sounds.json"
                overlays = {info.filename for info in pack.infolist() if not info.is_dir() and info.filename.startswith("assets/")}
                assert "assets/relict/textures/block/classic_sponge.png" in overlays
                assets = overlays - {sound_definitions}
                missing = assets - names
                assert not missing, missing
                assert all(jar.read(name) == pack.read(name) for name in assets)

                expected_sounds = parse_json(source[sound_definitions].read_bytes())
                if sound_definitions in overlays:
                    expected_sounds.update(parse_json(pack.read(sound_definitions)))
                assert parse_json(jar.read(sound_definitions)) == expected_sounds, sound_definitions
                for event, definition in expected_sounds.items():
                    for sound in definition["sounds"]:
                        key = sound if isinstance(sound, str) else sound["name"]
                        if key.startswith("relict:") and (not isinstance(sound, dict) or sound.get("type") != "event"):
                            assert f"assets/relict/sounds/{key[7:]}.ogg" in names, (event, key)
                print(f"Embedded historical resources: {len(assets)} byte-identical entries; {len(expected_sounds)} merged sound events")
        print(f"JAR: {path} verified, {len(names)} ZIP entries")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path)
    parser.add_argument("--art-pack", type=Path)
    args = parser.parse_args()
    source = check_source()
    if args.jar:
        check_jar(args.jar, source, args.art_pack)


if __name__ == "__main__":
    main()

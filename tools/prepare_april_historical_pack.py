"""Prepare a local-only resource pack from user-supplied historical client JARs.

Requires Pillow. Run from any directory. The archives and generated pack are
research inputs, outside Gradle's resources and the published mod JAR.
"""
import argparse
import hashlib
import io
import json
import math
from pathlib import Path
from struct import pack, unpack
from zipfile import ZIP_DEFLATED, ZipFile

from PIL import Image, ImageOps
from earth_mob_assets import add_earth_mobs

ROOT = Path(__file__).resolve().parents[1]
RESEARCH = ROOT / "research/historical_assets"
ASSETS = "assets/relict/"
PACK = RESEARCH / "PRIM-Historical-Local.zip"
POTATO_TEXTURES = ("potone", "terredepomme", "peelgrass_block_top", "peelgrass_block_side",
                   "corrupted_peelgrass_block", "corrupted_peelgrass_block_side", "potato_stem",
                   "potato_stem_top", "potato_leaves", "potato_sprouts", "strong_roots", "baked_potato_bricks",
                   "potato_planks", "pedestal", "taterstone", "charred_baked_potato_bricks")
POTATO_SOUNDS = ("entity.megaspud.idle", "entity.megaspud.hurt", "entity.megaspud.death",
                 "entity.megaspud.summon", "entity.megaspud.fireball", "entity.toxifin.ambient",
                 "entity.plaguewhale.ambient")
POTATO_REGIONAL_MODELS = {
    "gravtater": ("all", "gravtater"),
    "poison_path": ("top", "poison_path_top"),
    "poison_farmland": ("top", "poison_farmland"),
    "poison_farmland_moist": ("top", "poison_farmland_moist"),
    "gray_potato_peels_block": ("all", "gray_potato_peels_block"),
    "green_potato_peels_block": ("all", "green_potato_peels_block"),
    "lime_potato_peels_block": ("all", "lime_potato_peels_block"),
    "vicious_potato": ("all", "vicious_potato"),
    "vicious_potato_enabled": ("all", "vicious_potato_enabled"),
}
POTATO_ORE_TEXTURES = ("resin_ore", "poisonous_potato_ore",
                       "poisonous_potato_block", "amber_block", "potone_copper_ore", "potone_iron_ore",
                       "potone_gold_ore", "potone_lapis_ore", "potone_redstone_ore", "potone_diamond_ore")
POTATO_ENTITY_VARIANTS = (
    "armadillo_potato.png", "bee/bee_potato.png", "bee/bee_angry_potato.png", "bee/bee_nectar_potato.png",
    "bee/bee_angry_nectar_potato.png", "chicken_potato.png", "cow/cow_potato.png", "creeper/creeper_potato.png",
    "enderman/enderman_potato.png", "pig/pig_potato.png", "sheep/sheep_potato.png", "sheep/sheep_fur_potato.png",
    "skeleton/skeleton_potato.png", "spider/spider_potato.png", "villager/villager_potato.png",
    "villager/type/potato.png", "zombie/husk_potato.png", "zombie/zombie_potato.png",
)


def png(image):
    output = io.BytesIO()
    image.save(output, format="PNG")
    return output.getvalue()


def gear_frames(outer, hub):
    def f32(value):
        return unpack("<f", pack("<f", value))[0]

    def sample(angle_index):
        return f32(math.sin((angle_index & 65535) * math.tau / 65536))

    frames = []
    for step in range(64):
        angle = f32(f32(step / 64 * f32(math.pi)) * 2)
        index = f32(angle * f32(10430.378))
        sine, cosine = sample(int(index)), sample(int(f32(index + 16384)))
        frame = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                u = f32(f32(f32(x / 15) - 0.5) * 31)
                v = f32(f32(f32(y / 15) - 0.5) * 31)
                sx = int(f32(16 + f32(f32(cosine * u) - f32(sine * v))))
                sy = int(f32(16 + f32(f32(sine * u) + f32(cosine * v))))
                if 0 <= sx < 32 and 0 <= sy < 32:
                    middle = hub.getpixel((x, y))
                    pixel = middle if middle[3] > 128 else outer.getpixel((sx, sy))
                    frame.putpixel((x, y), (*pixel[:3], 255 if pixel[3] > 128 else 0))
        frames.append(frame)
    return frames


def add_image(pack, path, blob):
    pack.writestr(ASSETS + "textures/" + path, blob)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source-dir", type=Path, default=RESEARCH,
                        help="directory containing your local historical client JARs")
    parser.add_argument("--output", type=Path, default=None, help="destination ZIP path")
    args = parser.parse_args()
    source_dir = args.source_dir.resolve()
    output = (args.output or source_dir / PACK.name).resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    references = []

    def read(archive, path):
        with ZipFile(source_dir / archive) as source:
            blob = source.read(path)
        image = Image.open(io.BytesIO(blob)).convert("RGBA")
        references.append({"archive": archive, "path": path, "size": list(image.size),
                           "sha256": hashlib.sha256(blob).hexdigest()})
        return blob, image

    indev = next((name for name in ("in-20100128-2304.jar", "in-20100129-1452.jar")
                  if (source_dir / name).is_file()), None)
    if not indev:
        parser.error(f"No supported Indev client JAR in {source_dir}")
    for archive in ("1.5.1.jar", "15w14a.jar"):
        if not (source_dir / archive).is_file():
            parser.error(f"Missing {archive} in {source_dir}")

    # Prefer a size-checked original from either archived 2.0 client, if supplied.
    burnt = pink = None
    for edition in ("2.0-purple.jar", "2.0-blue.jar"):
        if not (source_dir / edition).is_file():
            continue
        with ZipFile(source_dir / edition) as source:
            for path in source.namelist():
                basename = Path(path).name.lower()
                if burnt is None and basename in {"torch_off.png", "torchoff.png", "off_torch.png", "torch_dead.png"}:
                    blob, image = read(edition, path)
                    if image.size == (16, 16):
                        burnt = blob
                if pink is None and basename == "wither_pink.png":
                    blob, image = read(edition, path)
                    if image.size == (64, 64):
                        pink = blob
    _, atlas = read(indev, "gui/items.png")
    quiver = atlas.crop((64, 32, 80, 48))
    _, standalone = read("1.5.1.jar", "textures/items/quiver.png")
    squid, _ = read("1.5.1.jar", "mob/squid.png")
    assert quiver.tobytes() == standalone.tobytes(), "Indev atlas and 1.5.1 quiver differ"
    _, outer = read(indev, "misc/gear.png")
    _, hub = read(indev, "misc/gearmiddle.png")
    _, terrain = read(indev, "terrain.png")
    for index in (62, 63):
        x, y = (index % 16) * 16, (index // 16) * 16
        terrain.crop((x, y, x + 16, y + 16)).save(output.parent / f"gear-placeholder-{index}.png")
    frames = gear_frames(outer, hub)
    strip = Image.new("RGBA", (16, 16 * 64))
    for step, frame in enumerate(frames):
        strip.paste(frame, (0, 16 * step))
    # Indev's two direction slots use the same frames with reversed ordering.
    temp_pack = output.with_suffix(".tmp")
    with ZipFile(temp_pack, "w", ZIP_DEFLATED) as pack:
        pack.writestr("pack.mcmeta", json.dumps({"pack": {
            "pack_format": 34, "description": "Relict historical artwork from local reference clients"}}))
        add_image(pack, "entity/old_squid.png", squid)
        for suffix, order in (("", list(range(64))), ("_reverse", [0] + list(range(63, 0, -1)))):
            path = ASSETS + "textures/block/classic_gear" + suffix + ".png"
            pack.writestr(path, png(strip))
            pack.writestr(path + ".mcmeta", json.dumps({"animation": {"frametime": 1, "frames": order}}))
            model = "models/block/classic_gear" + suffix + ".json"
            model_path = ROOT / "src/main/resources" / ASSETS / model
            model_data = json.loads(model_path.read_text(encoding="utf-8"))
            model_data["textures"] = {"surface": "relict:block/classic_gear" + suffix, "particle": "minecraft:block/iron_block"}
            pack.writestr(ASSETS + model, json.dumps(model_data))
        add_image(pack, "item/classic_gear.png", png(frames[0]))
        add_image(pack, "item/classic_quiver.png", png(quiver))
        if (source_dir / "1.7.10.jar").is_file():
            potato_source = ("1.7.10.jar", "assets/minecraft/textures/items/potato_poisonous.png")
        else:
            # This earlier client has the same pixels under the pre-resource-pack path.
            potato_source = ("1.5.1.jar", "textures/items/potatoPoisonous.png")
        old_potato_blob, old_potato = read(*potato_source)
        if old_potato.size != (16, 16):
            raise ValueError(f"Expected a 16x16 poisonous potato texture from {potato_source[0]}")
        add_image(pack, "item/poisonous_potato.png", old_potato_blob)
        for name in ("classic_gear", "classic_quiver", "obsidian_boat", "poisonous_potato", "love_arrow"):
            pack.writestr(ASSETS + "models/item/" + name + ".json", json.dumps({
                "parent": "minecraft:item/generated", "textures": {"layer0": "relict:item/" + name}}))
        asset15 = "assets/minecraft/textures/"
        for source, target in (("entity/iron_golem.png", "entity/love_golem.png"),
                               ("entity/obsidian_boat.png", "entity/obsidian_boat.png"),
                               ("items/obsidian_boat.png", "item/obsidian_boat.png"),
                               ("items/arrow.png", "item/love_arrow.png"),
                               ("entity/arrow.png", "entity/love_arrow.png")):
            add_image(pack, target, read("15w14a.jar", asset15 + source)[0])
        add_image(pack, "entity/pink_wither.png", pink or read("15w14a.jar", asset15 + "entity/wither/wither.png")[0])
        if (source_dir / "24w14potato.jar").is_file():
            for name in POTATO_TEXTURES:
                data, _ = read("24w14potato.jar", f"assets/minecraft/textures/block/{name}.png")
                add_image(pack, f"block/potato_island/{name}.png", data)
            for model, (slot, name) in POTATO_REGIONAL_MODELS.items():
                data, _ = read("24w14potato.jar", f"assets/minecraft/textures/block/{name}.png")
                add_image(pack, f"block/potato_island/{name}.png", data)
                model_path = f"models/block/{model}.json"
                authored = json.loads((ROOT / "src/main/resources" / ASSETS / model_path).read_text(encoding="utf-8"))
                authored["textures"][slot] = f"relict:block/potato_island/{name}"
                if model == "poison_path":
                    side, _ = read("24w14potato.jar", "assets/minecraft/textures/block/poison_path_side.png")
                    add_image(pack, "block/potato_island/poison_path_side.png", side)
                    authored["textures"]["side"] = "relict:block/potato_island/poison_path_side"
                pack.writestr(ASSETS + model_path, json.dumps(authored))
            for target, original in {
                "batato": "batato", "poisonous_potato_zombie": "zombie/poisonous_potato_zombie",
                "toxifin": "toxifin", "plaguewhale": "plaguewhale", "mega_spud": "slime/mega_spud",
                "mega_spud_armor": "wither/wither_armor",
            }.items():
                data, _ = read("24w14potato.jar", f"assets/minecraft/textures/entity/{original}.png")
                add_image(pack, f"entity/potato_adventure/{target}.png", data)
            # Vanilla-compatible door/trapdoor shapes are already in the mod. This pack only swaps their textures.
            for name in ("potato_door_top", "potato_door_bottom", "potato_trapdoor"):
                data, _ = read("24w14potato.jar", f"assets/minecraft/textures/block/{name}.png")
                add_image(pack, f"block/potato_island/{name}.png", data)
            data, _ = read("24w14potato.jar", "assets/minecraft/textures/item/potato_door.png")
            add_image(pack, "item/potato_door.png", data)
            pack.writestr(ASSETS + "models/item/potato_door.json", json.dumps({
                "parent": "minecraft:item/generated", "textures": {"layer0": "relict:item/potato_door"}
            }))
            for name in ("potato_door", "potato_trapdoor"):
                for model in sorted((ROOT / "src/main/resources" / ASSETS / "models/block").glob(name + "_*.json")):
                    authored = json.loads(model.read_text(encoding="utf-8"))
                    for slot in ("bottom", "top") if name == "potato_door" else ("texture",):
                        texture = f"potato_door_{slot}" if name == "potato_door" else "potato_trapdoor"
                        authored["textures"][slot] = f"relict:block/potato_island/{texture}"
                    pack.writestr(ASSETS + "models/block/" + model.name, json.dumps(authored))
            with ZipFile(source_dir / "24w14potato.jar") as reference:
                for prefix in ("compressed", "double_compressed", "triple_compressed", "quadruple_compressed"):
                    name = f"{prefix}_poisonous_potato_block"
                    original = f"assets/minecraft/textures/block/{name}.png"
                    if original not in reference.namelist():
                        continue
                    data, _ = read("24w14potato.jar", original)
                    add_image(pack, f"block/potato_island/{name}.png", data)
                    pack.writestr(ASSETS + f"models/block/{name}.json", json.dumps({
                        "parent": "minecraft:block/cube_all", "textures": {"all": f"relict:block/potato_island/{name}"}
                    }))
            for item in ("potato_eye", "potato_staff"):
                data, _ = read("24w14potato.jar", f"assets/minecraft/textures/item/{item}.png")
                add_image(pack, f"item/{item}.png", data)
            with ZipFile(source_dir / "24w14potato.jar") as potato:
                for variant in POTATO_ENTITY_VARIANTS:
                    source = f"assets/minecraft/textures/entity/{variant}"
                    add_image(pack, f"entity/potato_variants/{variant}", read("24w14potato.jar", source)[0])
                _, zombie = read("24w14potato.jar", "assets/minecraft/textures/entity/zombie/zombie_potato.png")
                # Classic Zombie mirrors the upper 32 pixels for both limbs.
                add_image(pack, "entity/potato_variants/zombie/classic_zombie_potato.png",
                          png(zombie.crop((0, 0, zombie.width, zombie.height // 2))))
                # The snapshot has no potato wolf. Adapt Relict's existing classic coat for both models.
                for suffix in ("", "_tame", "_angry"):
                    with Image.open(ROOT / "src/main/resources" / ASSETS / f"textures/entity/classic_wolf{suffix}.png") as source:
                        wolf = source.convert("RGBA")
                    recolored = ImageOps.colorize(wolf.convert("L"), "#251b12", "#f2cf79", mid="#9f7238")
                    recolored.putalpha(wolf.getchannel("A"))
                    add_image(pack, f"entity/potato_variants/wolf/potato{suffix}.png", png(recolored))
                profession_root = "assets/minecraft/textures/entity/villager/profession/"
                for source in potato.namelist():
                    if source.startswith(profession_root) and source.endswith("_potato.png"):
                        name = source.removeprefix(profession_root)
                        add_image(pack, f"entity/potato_variants/villager/profession/{name}", read("24w14potato.jar", source)[0])
                for name in POTATO_ORE_TEXTURES + tuple(
                        Path(entry).stem for entry in potato.namelist()
                        if entry.startswith("assets/minecraft/textures/block/") and entry.endswith("potato_peels_block.png")
                        and Path(entry).stem not in POTATO_REGIONAL_MODELS):
                    model = ROOT / "src/main/resources" / ASSETS / f"models/block/{name}.json"
                    if not model.is_file():
                        continue
                    data, _ = read("24w14potato.jar", f"assets/minecraft/textures/block/{name}.png")
                    add_image(pack, f"block/potato_island/{name}.png", data)
                    authored = json.loads(model.read_text(encoding="utf-8"))
                    authored["textures"]["all"] = f"relict:block/potato_island/{name}"
                    pack.writestr(ASSETS + f"models/block/{name}.json", json.dumps(authored))
                for source in potato.namelist():
                    if not source.startswith("assets/minecraft/textures/item/") or not source.endswith(".png"):
                        continue
                    name = Path(source).stem
                    if name not in {"amber_gem", "toxic_resin", "potato_peeler", "lashing_potato"} and not name.endswith("potato_peels"):
                        continue
                    model = ROOT / "src/main/resources" / ASSETS / f"models/item/{name}.json"
                    if model.is_file():
                        add_image(pack, f"item/{name}.png", read("24w14potato.jar", source)[0])
                        pack.writestr(ASSETS + f"models/item/{name}.json", json.dumps({
                            "parent": "minecraft:item/generated", "textures": {"layer0": f"relict:item/{name}"}}))
                sound_root = "assets/nothingtoseeheremovealong/"
                source_sounds = json.loads(potato.read(sound_root + "sounds.json"))
                local_sounds = {}
                extracted = set()
                for key in POTATO_SOUNDS:
                    names = []
                    for entry in source_sounds[key]["sounds"]:
                        options = entry.copy() if isinstance(entry, dict) else {"name": entry}
                        path = options["name"].split(":", 1)[1]
                        original = sound_root + "sounds/" + path + ".ogg"
                        target = "sounds/potato_adventure/" + path + ".ogg"
                        if target not in extracted:
                            sound = potato.read(original)
                            pack.writestr(ASSETS + target, sound)
                            references.append({"archive": "24w14potato.jar", "path": original,
                                               "sha256": hashlib.sha256(sound).hexdigest()})
                            extracted.add(target)
                        options["name"] = "relict:potato_adventure/" + path
                        names.append(options)
                    local_sounds[key] = {"replace": True, "sounds": names,
                                         "subtitle": "subtitles.relict." + key}
                pack.writestr(ASSETS + "sounds.json", json.dumps(local_sounds))
                pedestal = json.loads(potato.read("assets/minecraft/models/block/pedestal.json"))
                pedestal["textures"] = {"0": "relict:block/potato_island/pedestal",
                                       "particle": "relict:block/potato_island/pedestal"}
                pack.writestr(ASSETS + "models/block/potato_pedestal.json", json.dumps(pedestal))
                pack.writestr(ASSETS + "textures/block/potato_island/potato_stem.png.mcmeta",
                              potato.read("assets/minecraft/textures/block/potato_stem.png.mcmeta"))

        add_legacy_1710(pack, source_dir, read)
        add_gift_update_assets(pack, source_dir, read)
        classic = source_dir / "c0.30_01c.jar"
        if classic.is_file():
            if hashlib.sha1(classic.read_bytes()).hexdigest() != "54622801f5ef1bcc1549a842c5b04cb5d5583005":
                parser.error("c0.30_01c.jar does not match the Mojang client SHA-1")
            _, atlas = read(classic.name, "terrain.png")
            tile = atlas.crop((0, 48, 16, 64))
            add_image(pack, "block/classic_sponge.png", png(tile))
            pack.writestr(ASSETS + "models/block/classic_sponge.json", json.dumps({
                "parent": "minecraft:block/cube_all",
                "textures": {"all": "relict:block/classic_sponge"}
            }))
        add_paeonia(pack, source_dir, read)
        add_earth_mobs(pack, source_dir, references)
        for variant in ("desertgriefer", "deserthunter", "deserttamer"):
            skin = source_dir / "wanderer_skins" / f"{variant}.png"
            if skin.is_file():
                blob = skin.read_bytes()
                with Image.open(io.BytesIO(blob)) as texture:
                    if texture.size != (64, 64):
                        parser.error(f"{skin} is not a 64×64 player skin")
                    texture.verify()
                add_image(pack, f"entity/wanderer/{variant}.png", blob)
                references.append({"archive": "Legacy Skin Packs", "path": str(skin.relative_to(source_dir)),
                                   "sha256": hashlib.sha256(blob).hexdigest()})
        if burnt:
            add_image(pack, "block/burnt_out_torch.png", burnt)
            add_torch_models(pack, "burnt_out_torch")
    temp_pack.replace(output)

    (output.parent / "asset-ledger.json").write_text(json.dumps(references, indent=2) + "\n", encoding="utf-8")
    board = Image.new("RGBA", (8 * 96, 2 * 96), "#292929")
    for index in range(8):
        board.alpha_composite(frames[index * 4].resize((96, 96), Image.Resampling.NEAREST), (index * 96, 0))
    for index, image in enumerate((outer, hub, quiver, standalone)):
        board.alpha_composite(image.resize((96, 96), Image.Resampling.NEAREST), (index * 96, 96))
    for index, name in enumerate(("previous-gear.png", "previous-quiver.png"), start=4):
        path = source_dir / name
        if path.exists():
            board.alpha_composite(Image.open(path).convert("RGBA").resize((96, 96), Image.Resampling.NEAREST), (index * 96, 96))
    board.save(output.parent / "indev-comparison.png")
    print(output)
    if burnt is None:
        print("No verified 2.0 burnt-out torch PNG was supplied. The mod's compatibility texture remains active.")


def add_gift_update_assets(pack, source_dir, read):
    """Use the original Java client entries without altering their pixels."""
    for version, expected in (
        ("19w34a", "9d74a00192ffc6b83c8b3c754619d057a9353754"),
        ("1.7.10", "e80d9b3bf5085002218d4be59e668bac718abbc6"),
    ):
        archive = source_dir / f"{version}.jar"
        if not archive.is_file() or hashlib.sha1(archive.read_bytes()).hexdigest() != expected:
            raise ValueError(f"The historical pack needs the verified {version} client")
    references = (
        ("1.7.10.jar", "blocks/flower_rose.png", "block/classic_poppy.png"),
        ("19w34a.jar", "block/wax_block.png", "block/wax_block.png"),
        ("19w34a.jar", "item/crystallized_honey.png", "item/crystallized_honey.png"),
        ("25w14craftmine.jar", "item/shazboots.png", "item/springstep_boots.png"),
    )
    for version, source, target in references:
        blob, _ = read(version, "assets/minecraft/textures/" + source)
        add_image(pack, target, blob)

    models = (
        ("block/classic_poppy", "cross", "block/classic_poppy"),
        ("block/potted_classic_poppy", "plant", "block/classic_poppy"),
        ("item/classic_poppy", "layer0", "block/classic_poppy"),
        ("block/wax_block", "all", "block/wax_block"),
        ("item/crystallized_honey", "layer0", "item/crystallized_honey"),
        ("item/springstep_boots", "layer0", "item/springstep_boots"),
    )
    project_models = ROOT / "src/main/resources/assets/relict/models"
    for path, key, texture in models:
        model = json.loads((project_models / (path + ".json")).read_text(encoding="utf-8"))
        model["textures"][key] = "relict:" + texture
        pack.writestr(ASSETS + "models/" + path + ".json", json.dumps(model))


def add_legacy_1710(pack, source_dir, read):
    archive = source_dir / "1.7.10.jar"
    if not archive.is_file():
        print("1.7.10.jar is missing. Relict will use the vanilla 1.21.1 compatibility textures.")
        return
    with archive.open("rb") as source:
        if hashlib.file_digest(source, "sha1").hexdigest() != "e80d9b3bf5085002218d4be59e668bac718abbc6":
            print("1.7.10.jar does not match the official client. Skipping its historical overrides.")
            return

    replacements = {
        "spruce_log": ("log_spruce", "classic_spruce_log"),
        "spruce_log_top": ("log_spruce_top", "classic_spruce_log_top"),
        "spruce_leaves": ("leaves_spruce", "classic_spruce_leaves"),
        "spruce_planks": ("planks_spruce", "classic_spruce_planks"),
        "spruce_sapling": ("sapling_spruce", "classic_spruce_sapling"),
        "dead_bush": ("deadbush", "old_shrub"),
    }
    for original, target in replacements.values():
        blob, image = read(archive.name, f"assets/minecraft/textures/blocks/{original}.png")
        if image.size != (16, 16):
            raise ValueError(f"Unexpected dimensions for 1.7.10 {original}: {image.size}")
        add_image(pack, f"block/{target}.png", blob)

    source_assets = ROOT / "src/main/resources" / ASSETS
    for directory in ("models/block", "models/item"):
        models = sorted((source_assets / directory).glob("classic_spruce_*.json"))
        for path in (*models, source_assets / directory / "old_shrub.json"):
            model = json.loads(path.read_text(encoding="utf-8"))
            changed = False
            for key, sprite in model.get("textures", {}).items():
                original = sprite.removeprefix("minecraft:block/")
                if original in replacements:
                    model["textures"][key] = "relict:block/" + replacements[original][1]
                    changed = True
            if changed:
                pack.writestr(ASSETS + path.relative_to(source_assets).as_posix(), json.dumps(model))
    for kind, original, target, model_kind, slot in (
        ("blocks", "soul_sand", "old_soul_sand", "block", "all"),
        ("items", "quartz", "old_quartz", "item", "layer0"),
        ("items", "clay_ball", "classic_clay_ball", "item", "layer0"),
        ("items", "brick", "classic_brick", "item", "layer0"),
    ):
        blob, texture = read(archive.name, f"assets/minecraft/textures/{kind}/{original}.png")
        if texture.size != (16, 16):
            raise ValueError(f"Unexpected dimensions for 1.7.10 {original}: {texture.size}")
        add_image(pack, f"{model_kind}/{target}.png", blob)
        path = f"models/{model_kind}/{target}.json"
        model = json.loads((source_assets / path).read_text(encoding="utf-8"))
        model["textures"][slot] = f"relict:{model_kind}/{target}"
        pack.writestr(ASSETS + path, json.dumps(model))

    block_sprites = {
        "clay": "clay",
        "quartz_block_side": "quartz_block_side",
        "quartz_block_top": "quartz_block_top",
        "quartz_block_bottom": "quartz_block_bottom",
        "chiseled_quartz_block": "quartz_block_chiseled",
        "chiseled_quartz_block_top": "quartz_block_chiseled_top",
        "quartz_pillar": "quartz_block_lines",
        "quartz_pillar_top": "quartz_block_lines_top",
        "brown_mushroom": "mushroom_brown",
        "red_mushroom": "mushroom_red",
    }
    for sprite, original in block_sprites.items():
        blob, texture = read(archive.name, f"assets/minecraft/textures/blocks/{original}.png")
        if texture.size != (16, 16):
            raise ValueError(f"Unexpected dimensions for 1.7.10 {original}: {texture.size}")
        add_image(pack, f"block/classic_{sprite}.png", blob)
    model_names = ("classic_clay", "classic_quartz_*", "classic_chiseled_quartz_block",
                   "classic_smooth_quartz", "classic_brown_mushroom", "classic_red_mushroom")
    for directory in ("models/block", "models/item"):
        for pattern in model_names:
            for path in sorted((source_assets / directory).glob(pattern + ".json")):
                model = json.loads(path.read_text(encoding="utf-8"))
                textures = model.get("textures", {})
                changed = False
                for key, sprite in textures.items():
                    name = sprite.removeprefix("minecraft:").removeprefix("block/")
                    if name in block_sprites:
                        textures[key] = f"relict:block/classic_{name}"
                        changed = True
                if changed:
                    pack.writestr(ASSETS + path.relative_to(source_assets).as_posix(), json.dumps(model))


def add_paeonia(pack, source_dir, read):
    archive = source_dir / "13w36a.jar"
    if not archive.is_file():
        print("13w36a.jar is missing. Relict will use the vanilla pink tulip texture for paeonia.")
        return
    with archive.open("rb") as source:
        if hashlib.file_digest(source, "sha1").hexdigest() != "875b8f0cd1397b6eaaaef71090649382d46de2d6":
            print("13w36a.jar does not match the official client. Skipping the paeonia override.")
            return

    sprite = "assets/minecraft/textures/blocks/flower_paeonia.png"
    blob, image = read(archive.name, sprite)
    if image.size != (16, 16):
        raise ValueError(f"Unexpected dimensions for 13w36a flower_paeonia: {image.size}")
    add_image(pack, "block/paeonia.png", blob)
    source_assets = ROOT / "src/main/resources" / ASSETS
    for path, slot in (
        ("models/block/paeonia.json", "cross"),
        ("models/block/potted_paeonia.json", "plant"),
        ("models/item/paeonia.json", "layer0"),
    ):
        model = json.loads((source_assets / path).read_text(encoding="utf-8"))
        model["textures"][slot] = "relict:block/paeonia"
        pack.writestr(ASSETS + path, json.dumps(model))


def add_torch_models(pack, name):
    for suffix, parent in (("", "template_torch"), ("_wall", "template_torch_wall")):
        pack.writestr(ASSETS + "models/block/" + name + suffix + ".json", json.dumps({
            "parent": "minecraft:block/" + parent, "render_type": "minecraft:cutout",
            "textures": {"torch": "relict:block/" + name}}))
    pack.writestr(ASSETS + "models/item/" + name + ".json", json.dumps({
        "parent": "minecraft:item/generated", "textures": {"layer0": "relict:block/" + name}}))


if __name__ == "__main__":
    main()

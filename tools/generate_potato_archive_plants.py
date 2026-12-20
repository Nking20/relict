#!/usr/bin/env python3
"""Import the official 24w14potato asset subset; no game installation is needed."""
from pathlib import Path
from zipfile import ZipFile
import argparse
import hashlib
import json
import re

parser = argparse.ArgumentParser()
parser.add_argument("snapshot", type=Path)
args = parser.parse_args()
digest = hashlib.sha1(args.snapshot.read_bytes()).hexdigest()
assert digest == "b3be1d7926319d4d58f3d8f25d648bf7d1e43970", digest

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ART = ROOT / "assets/relict"
DATA = ROOT / "data/relict"
names = re.compile(r"^(?:potato_(?:fruit|flower|pedicule|bud)|potted_potato_flower|expired_baked_potato_brick)(?:[_.s]|$)")

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)

def json_write(path, obj):
    write(path, (json.dumps(obj, indent=2) + "\n").encode())

with ZipFile(args.snapshot) as snapshot:
    for name in sorted(snapshot.namelist()):
        path = Path(name)
        if not names.match(path.name):
            continue
        if name.startswith(("assets/minecraft/models/", "assets/minecraft/textures/",
                            "assets/minecraft/blockstates/")):
            target = ART / Path(*path.parts[2:])
            if target.suffix == ".json":
                raw = snapshot.read(name).decode()
                raw = re.sub(r'(?:"minecraft:|")((?:block|item)/)((?:potato_(?:fruit|flower|pedicule|bud)|potted_potato_flower|expired_baked_potato_brick)[^"]*)"',
                             r'"relict:\1\2"', raw)
                obj = json.loads(raw)
                if name.startswith("assets/minecraft/models/block/") and not path.name.startswith("expired"):
                    obj["render_type"] = "minecraft:cutout"
                json_write(target, obj)
            else:
                write(target, snapshot.read(name))
        elif name.startswith(("data/minecraft/recipes/", "data/minecraft/loot_tables/blocks/")):
            folder = "recipe" if "/recipes/" in name else "loot_table/blocks"
            raw = snapshot.read(name).decode()
            raw = re.sub(r'"minecraft:((?:blocks/)?(?:potato_(?:fruit|flower|pedicule|bud)|potted_potato_flower|expired_baked_potato_brick)[^"]*)"',
                         r'"relict:\1"', raw)
            obj = json.loads(raw)
            if path.name == "expired_baked_potato_bricks.json" and folder == "recipe":
                obj["key"]["#"] = {"tag": "relict:baked_potatoes"}
                obj["key"]["X"] = {"tag": "relict:poisonous_potatoes"}
                json_write(DATA / "tags/item/baked_potatoes.json",
                           {"replace": False, "values":["minecraft:baked_potato", "relict:baked_potato"]})
            json_write(DATA / folder / path.name, obj)

for tag, ids in {
    "mineable/pickaxe": ["expired_baked_potato_bricks","expired_baked_potato_brick_slab",
                        "expired_baked_potato_brick_stairs","expired_baked_potato_brick_wall"],
    "walls": ["expired_baked_potato_brick_wall"],
    "stairs": ["expired_baked_potato_brick_stairs"],
    "slabs": ["expired_baked_potato_brick_slab"],
    "flowers": ["potato_flower"],
    "small_flowers": ["potato_flower"],
}.items():
    p = ROOT / "data/minecraft/tags/block" / (tag + ".json")
    obj = json.loads(p.read_text()) if p.exists() else {"replace":False,"values":[]}
    for i in ids:
        if "relict:" + i not in obj["values"]:
            obj["values"].append("relict:" + i)
    json_write(p, obj)

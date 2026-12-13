"""Import original farming/village pixels. Text/registry assets are managed separately."""
from hashlib import sha1
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
import argparse
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/relict/textures"
ARCHIVES = {"1.0": "b679fea27f2284836202e9365e13a82552092e5d", "1.5.2": "465378c9dc2f779ae1d6e8046ebc46fb53a57968"}

def expected():
    result = {}
    for version, digest in ARCHIVES.items():
        path = ROOT / f"build/tmp/official_old_textures/minecraft-{version}-client.jar"
        if sha1(path.read_bytes()).hexdigest() != digest:
            raise SystemExit(f"Official archive hash mismatch: {version}")
        with ZipFile(path) as archive:
            def png(name): return Image.open(BytesIO(archive.read(name))).convert("RGBA")
            if version == "1.0":
                terrain, items = png("terrain.png"), png("gui/items.png")
                tiles = {"oak_planks": (4, 0), "glass": (1, 3)}
                tiles.update({f"wheat_stage{i}": (8+i, 5) for i in range(8)})
                for name, (x, y) in tiles.items():
                    result[f"block/{name}.png"] = terrain.crop((x*16, y*16, (x+1)*16, (y+1)*16))
                for name, (x, y) in {"wheat_seeds": (9, 0), "wheat": (9, 1), "bread": (9, 2)}.items():
                    result[f"item/{name}.png"] = items.crop((x*16, y*16, (x+1)*16, (y+1)*16))
            else:
                for name, source in {"carrot": "carrots", "potato": "potato", "baked_potato": "potatoBaked"}.items():
                    result[f"item/{name}.png"] = png(f"textures/items/{source}.png")
                for name in ("farmland_dry", "farmland_wet"):
                    result[f"block/{name}.png"] = png(f"textures/blocks/{name}.png")
                for crop in ("carrots", "potatoes"):
                    for age in range(4):
                        result[f"block/{crop}_stage{age}.png"] = png(f"textures/blocks/{crop}_{age}.png")
    return result

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    images = expected()
    for name, source in images.items():
        target = ASSETS / name
        if not args.check:
            if target.exists() and Image.open(target).convert("RGBA").tobytes() != source.tobytes():
                raise SystemExit(f"Refusing to overwrite a different asset: {target}")
            target.parent.mkdir(parents=True, exist_ok=True)
            source.save(target)
        if not target.exists(): raise SystemExit(f"Missing {name}")
        actual = Image.open(target).convert("RGBA")
        if actual.size != source.size or actual.tobytes() != source.tobytes():
            raise SystemExit(f"Pixels differ: {name}")
    print(f"PASS: {len(images)} original 1.0 / 1.5.2 farming and village textures")

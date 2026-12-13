"""Import exact release-1.0 terrain, item tiles and mob skins from the official JAR.

The archive stays under build/tmp. Only requested PNG assets enter the mod.
Use --check to verify the installed pixels without writing any files.
"""
from __future__ import annotations

import argparse
from hashlib import sha1
from io import BytesIO
from pathlib import Path
from shutil import copy2
from zipfile import ZipFile

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
OFFICIAL_SHA1 = "b679fea27f2284836202e9365e13a82552092e5d"
BLOCK_TILES = {
    "grass_block_top": (0, 0), "stone": (1, 0), "dirt": (2, 0), "grass_block_side": (3, 0),
    "cobblestone": (0, 1), "sand": (2, 1), "gravel": (3, 1),
    "oak_log": (4, 1), "oak_log_top": (5, 1), "oak_leaves": (4, 3), "oak_sapling": (15, 0),
    "gold_ore": (0, 2), "iron_ore": (1, 2), "coal_ore": (2, 2), "mossy_cobblestone": (4, 2),
    "grass_block_side_overlay": (6, 2), "short_grass": (7, 2),
    "diamond_ore": (2, 3), "redstone_ore": (3, 3), "lapis_ore": (0, 10),
    "poppy": (12, 0), "dandelion": (13, 0),
}
ITEM_TILES = {
    "ancestral_coal": (7, 0), "iron_ingot": (7, 1), "gold_ingot": (7, 2),
    "iron_sword": (2, 4), "iron_shovel": (2, 5), "iron_pickaxe": (2, 6),
    "iron_axe": (2, 7), "iron_hoe": (2, 8),
}
MOBS = ("cow", "pig", "chicken", "sheep", "sheep_fur", "zombie", "skeleton")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archive", type=Path, default=ROOT / "build/tmp/official_old_textures/minecraft-1.0-client.jar")
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--replace", action="store_true", help="Back up differing installed textures before replacing")
    args = parser.parse_args()
    if sha1(args.archive.read_bytes()).hexdigest() != OFFICIAL_SHA1:
        raise SystemExit("Archive is not the verified official release-1.0 client")

    assets = ROOT / "src/main/resources/assets/relict/textures"
    expected = {}
    with ZipFile(args.archive) as archive:
        atlas = Image.open(BytesIO(archive.read("terrain.png"))).convert("RGBA")
        for name, (x, y) in BLOCK_TILES.items():
            expected[assets / "block" / f"{name}.png"] = atlas.crop((x * 16, y * 16, (x + 1) * 16, (y + 1) * 16))
        items = Image.open(BytesIO(archive.read("gui/items.png"))).convert("RGBA")
        for name, (x, y) in ITEM_TILES.items():
            expected[assets / "item" / f"{name}.png"] = items.crop((x * 16, y * 16, (x + 1) * 16, (y + 1) * 16))
        for animal in MOBS:
            expected[assets / "entity" / f"old_{animal}.png"] = Image.open(BytesIO(archive.read(f"mob/{animal}.png"))).convert("RGBA")

    for path, source in expected.items():
        if not args.check:
            if path.exists():
                installed = Image.open(path).convert("RGBA")
                if installed.size != source.size or installed.tobytes() != source.tobytes():
                    if not args.replace:
                        raise SystemExit(f"Differing texture; use --replace for a backed-up replacement: {path}")
                    digest = sha1(path.read_bytes()).hexdigest()[:12]
                    backup = ROOT / "build/tmp/classic-texture-backup" / path.relative_to(assets)
                    backup = backup.with_name(f"{backup.stem}-{digest}{backup.suffix}")
                    backup.parent.mkdir(parents=True, exist_ok=True)
                    if not backup.exists():
                        copy2(path, backup)
            path.parent.mkdir(parents=True, exist_ok=True)
            source.save(path)
        if not path.exists():
            raise SystemExit(f"Missing texture: {path}")
        installed = Image.open(path).convert("RGBA")
        if installed.size != source.size or installed.tobytes() != source.tobytes():
            raise SystemExit(f"Pixels differ from official 1.0 asset: {path}")
        print(f"OK {path.name} {source.width}x{source.height}")

    if not args.check:
        preview = Image.new("RGBA", (640, ((len(expected) + 3) // 4) * 175), "#27302a")
        draw = ImageDraw.Draw(preview)
        for index, (path, source) in enumerate(expected.items()):
            left, top = (index % 4) * 160, (index // 4) * 175
            scale = min(128 // source.width, 128 // source.height)
            enlarged = source.resize((source.width * scale, source.height * scale), Image.Resampling.NEAREST)
            preview.alpha_composite(enlarged, (left + 16, top + 12))
            draw.text((left + 12, top + 145), path.stem, fill="#e5e5d5")
        preview.save(ROOT / "build/tmp/classic_ecology_assets.png")


if __name__ == "__main__":
    main()

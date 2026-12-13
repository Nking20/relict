"""Record the origin evidence and release risk of each packaged Relict asset."""
import argparse
from collections import Counter, defaultdict
import hashlib
import io
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image


ROOT = Path(__file__).resolve().parent.parent
RISK = {
    "minecraft_reference": "Uses installed Minecraft resources through resource IDs. Confirm provenance of the model wrapper separately.",
    "archive_match": "Matches archival bytes or pixels. Archive authenticity does not grant redistribution permission.",
    "historical_overlay_review": "Assembled by the historical pack tooling. Check linked inputs and transformation rights before distributing.",
    "tsitems_notice": "Third-party PNG with an LGPL notice. Confirm individual asset scope and redistribution obligations with the author.",
    "project_path_review": "Present in Relict source. Individual authorship and any upstream derivative work still need provenance confirmation.",
}


def digest(blob):
    return hashlib.sha256(blob).hexdigest()


def pixels(blob):
    with Image.open(io.BytesIO(blob)) as image:
        rgba = image.convert("RGBA")
        return (rgba.size, digest(rgba.tobytes()))


def entries(jar):
    return {info.filename: jar.read(info) for info in jar.infolist()
            if not info.is_dir() and info.filename.startswith("assets/relict/")}


def matches(archives, wanted):
    byte_index = defaultdict(list)
    pixel_index = defaultdict(list)
    wanted_bytes = {digest(blob) for blob in wanted.values()}
    wanted_pixels = {pixels(blob) for path, blob in wanted.items() if path.endswith(".png")}
    for archive in archives:
        with ZipFile(archive) as jar:
            for item in jar.infolist():
                if not item.filename.endswith((".png", ".ogg", ".json")):
                    continue
                blob = jar.read(item)
                identity = digest(blob)
                ref = f"{archive.name}!{item.filename}"
                if identity in wanted_bytes:
                    byte_index[identity].append(ref)
                if not item.filename.endswith(".png"):
                    continue
                try:
                    pix = pixels(blob)
                except OSError:
                    continue
                if pix in wanted_pixels:
                    pixel_index[pix].append(ref)
                if item.filename == "terrain.png":
                    with Image.open(io.BytesIO(blob)) as image:
                        image = image.convert("RGBA")
                        for y in range(0, image.height - 15, 16):
                            for x in range(0, image.width - 15, 16):
                                tile = image.crop((x, y, x + 16, y + 16))
                                key = (tile.size, digest(tile.tobytes()))
                                if key in wanted_pixels:
                                    pixel_index[key].append(f"{ref}#{x},{y},16,16")
    return byte_index, pixel_index


def make_record(path, blob, overlay, byte_index, pixel_index):
    identity = digest(blob)
    references = list(byte_index.get(identity, []))
    if path.endswith(".png"):
        references = sorted(set(references + pixel_index.get(pixels(blob), [])))
    if path == "assets/relict/textures/block/update_block.png":
        origin = "tsitems_notice"
        references = ["META-INF/licenses/tsitems-update-block.txt", "https://modrinth.com/mod/tutes-cn-sweetinks-items/version/v1.2.0beta"]
    elif references:
        origin = "archive_match"
    elif overlay:
        origin = "historical_overlay_review"
        references = ["tools/prepare_april_historical_pack.py", "tools/earth_mob_assets.py"]
    elif "/models/" in path and b'"minecraft:' in blob and b'"relict:' not in blob:
        origin = "minecraft_reference"
        references = ["src/main/resources/" + path]
    else:
        origin = "project_path_review"
        references = ["src/main/resources/" + path]
    return {"sha256": identity, "origin": origin, "source_evidence": references}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("ordinary", "local", "ledger", "output"):
        parser.add_argument("--" + name, required=True, type=Path)
    args = parser.parse_args()
    with ZipFile(args.ordinary) as jar:
        ordinary = entries(jar)
    with ZipFile(args.local) as jar:
        local = entries(jar)
    delta = {name: blob for name, blob in local.items() if ordinary.get(name) != blob}
    assert ordinary.keys() <= local.keys()
    archived = sorted((ROOT / "research/historical_assets").glob("*.jar"))
    archived += sorted((ROOT / "build/tmp/official_old_textures").glob("*.jar"))
    # A separate key preserves the hashes of the ordinary assets replaced by the local pack.
    byte_index, pixel_index = matches(archived, ordinary | {f"local/{name}": blob for name, blob in delta.items()})
    records = {
        "risk_classes": RISK,
        "meaning": "Every assets/relict entry is inventoried. Unconfirmed source or rights remain visible.",
        "archives_scanned": [p.relative_to(ROOT).as_posix() for p in archived],
        "historical_pack_inputs": json.loads(args.ledger.read_text(encoding="utf-8")),
        "ordinary": {name: make_record(name, blob, False, byte_index, pixel_index) for name, blob in sorted(ordinary.items())},
        "local_delta": {name: make_record(name, blob, True, byte_index, pixel_index) for name, blob in sorted(delta.items())},
    }
    args.output.write_text(json.dumps(records, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    for group in ("ordinary", "local_delta"):
        print(group, len(records[group]), dict(Counter(record["origin"] for record in records[group].values())))


if __name__ == "__main__":
    main()

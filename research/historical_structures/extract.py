"""Read Java Anvil regions and export unchanged block palettes as Java structure NBT."""

import argparse
from collections import Counter
from copy import deepcopy
from functools import lru_cache
import gzip
import hashlib
import io
import json
from pathlib import Path
import zlib

import nbtlib as nbt
import numpy as np

ROOT = Path(__file__).resolve().parent
MASK = (1 << 64) - 1
AIR = nbt.Compound({"Name": nbt.String("minecraft:air")})
DISPLAY_ENTITIES = {
    "minecraft:painting", "minecraft:item_frame", "minecraft:glow_item_frame",
    "minecraft:armor_stand", "minecraft:minecart", "minecraft:chest_minecart",
    "minecraft:hopper_minecart", "minecraft:furnace_minecart",
}


def state_key(state):
    return str(state["Name"]), tuple(sorted((k, str(v)) for k, v in state.get("Properties", {}).items()))


def unpack_section(palette, data, version):
    if len(palette) == 1:
        return np.zeros(4096, dtype=np.int32)
    bits = max(4, (len(palette) - 1).bit_length())
    index_mask = (1 << bits) - 1
    values = [int(v) & MASK for v in data]
    if version >= 2529:
        per_word = 64 // bits
        unpacked = [(values[i // per_word] >> ((i % per_word) * bits)) & index_mask for i in range(4096)]
    else:
        unpacked = []
        for i in range(4096):
            entry, offset = divmod(i * bits, 64)
            word = values[entry] >> offset
            if offset + bits > 64:
                word |= values[entry + 1] << (64 - offset)
            unpacked.append(word & index_mask)
    return np.asarray(unpacked, dtype=np.int32)


class World:
    def __init__(self, tu):
        self.directory = ROOT / "source_regions" / f"TU{tu}"
        self.palette = [AIR]
        self.ids = {state_key(AIR): 0}

    def state_id(self, state):
        key = state_key(state)
        if key not in self.ids:
            self.ids[key] = len(self.palette)
            self.palette.append(state)
        return self.ids[key]

    @lru_cache(maxsize=10)
    def region(self, rx, rz):
        return (self.directory / f"r.{rx}.{rz}.mca").read_bytes()

    @lru_cache(maxsize=384)
    def chunk(self, cx, cz):
        region = self.region(cx // 32, cz // 32)
        index = 4 * (cx % 32 + 32 * (cz % 32))
        sector = int.from_bytes(region[index:index + 3], "big")
        if not sector:
            raise ValueError(f"Source chunk {cx}, {cz} is not present")
        offset = sector * 4096
        length = int.from_bytes(region[offset:offset + 4], "big")
        compression = region[offset + 4]
        raw = region[offset + 5:offset + 4 + length]
        data = {1: gzip.decompress, 2: zlib.decompress, 3: bytes}[compression](raw)
        document = nbt.File.parse(io.BytesIO(data))
        version = int(document["DataVersion"])
        body = document.get("Level", document)
        if (int(body["xPos"]), int(body["zPos"])) != (cx, cz):
            raise ValueError(f"Wrong coordinates in chunk {cx}, {cz}")
        sections = {}
        for section in body.get("Sections", body.get("sections", ())):
            storage = section.get("block_states")
            palette = storage.get("palette") if storage is not None else section.get("Palette")
            if not palette:
                if "Blocks" in section:
                    raise ValueError(f"Pre-flattening chunk in {cx}, {cz}")
                continue
            data = storage.get("data") if storage is not None else section.get("BlockStates")
            ids = np.asarray([self.state_id(state) for state in palette], dtype=np.int32)
            sections[int(section["Y"])] = ids[unpack_section(palette, data, version)].reshape((16, 16, 16))
        return version, sections, body.get("TileEntities", body.get("block_entities", ())), body.get("Entities", ())

    def box(self, lo, hi):
        x0, y0, z0 = lo
        x1, y1, z1 = hi
        volume = np.zeros((y1-y0+1, z1-z0+1, x1-x0+1), dtype=np.int32)
        tiles, entities, versions = [], [], set()
        for cz in range(z0 // 16, z1 // 16 + 1):
            for cx in range(x0 // 16, x1 // 16 + 1):
                version, sections, block_entities, local_entities = self.chunk(cx, cz)
                versions.add(version)
                xa, xb = max(x0, cx*16), min(x1+1, (cx+1)*16)
                za, zb = max(z0, cz*16), min(z1+1, (cz+1)*16)
                for sy in range(y0 // 16, y1 // 16 + 1):
                    if sy not in sections:
                        continue
                    ya, yb = max(y0, sy*16), min(y1+1, (sy+1)*16)
                    volume[ya-y0:yb-y0, za-z0:zb-z0, xa-x0:xb-x0] = sections[sy][
                        ya-sy*16:yb-sy*16, za-cz*16:zb-cz*16, xa-cx*16:xb-cx*16]
                tiles.extend(tile for tile in block_entities
                             if all(a <= tile[k] <= b for k, a, b in zip("xyz", lo, hi)))
                entities.extend(entity for entity in local_entities
                                if str(entity.get("id")) in DISPLAY_ENTITIES and "Pos" in entity
                                and all(a <= p < b+1 for p, a, b in zip(entity["Pos"], lo, hi)))
        return volume, tiles, entities, versions


def material_counts(world, volume):
    counts = Counter()
    states, totals = np.unique(volume, return_counts=True)
    for index, total in zip(states, totals):
        counts[str(world.palette[index]["Name"])] += int(total)
    return dict(counts.most_common())


def tile_record(tile):
    record = {"id": str(tile["id"]), "xyz": [int(tile[a]) for a in "xyz"]}
    if tile.get("Items"):
        record["items"] = [{"slot": int(item.get("Slot", -1)), "id": str(item["id"]),
                            "count": int(item.get("Count", item.get("count", 1)))}
                           for item in tile["Items"]]
    if tile.get("LootTable"):
        record["loot_table"] = str(tile["LootTable"])
    spawn = tile.get("SpawnData", {})
    if spawn:
        record["spawn_data"] = nbt.serialize_tag(spawn, compact=True)
    return record


def ivec(values):
    return nbt.List[nbt.Int](map(nbt.Int, values))


def write_structure(path, world, lo, volume, tiles, entities, version):
    entities_by_pos = {tuple(int(t[a])-b for a, b in zip("xyz", lo)): t for t in tiles}
    global_ids = np.unique(volume)
    local_ids = {int(index): i for i, index in enumerate(global_ids)}
    palette = nbt.List[nbt.Compound](world.palette[i] for i in global_ids)
    blocks = nbt.List[nbt.Compound]()
    for (y, z, x), index in np.ndenumerate(volume):
        local = (x, y, z)
        block = nbt.Compound({"pos": ivec(local), "state": nbt.Int(local_ids[int(index)])})
        if local in entities_by_pos:
            tile = deepcopy(entities_by_pos[local])
            for axis in "xyz":
                del tile[axis]
            block["nbt"] = tile
        blocks.append(block)
    displays = nbt.List[nbt.Compound]()
    for original in entities:
        data = deepcopy(original)
        pos = [float(a)-b for a, b in zip(data["Pos"], lo)]
        data["Pos"] = nbt.List[nbt.Double](map(nbt.Double, pos))
        for i, key in enumerate(("TileX", "TileY", "TileZ")):
            if key in data:
                data[key] = nbt.Int(int(data[key])-lo[i])
        for key in ("UUID", "UUIDMost", "UUIDLeast"):
            data.pop(key, None)
        block_pos = [int(np.floor(x)) for x in pos]
        if all(key in data for key in ("TileX", "TileY", "TileZ")):
            block_pos = [int(data[key]) for key in ("TileX", "TileY", "TileZ")]
        displays.append(nbt.Compound({"pos": data["Pos"], "blockPos": ivec(block_pos), "nbt": data}))
    size = (volume.shape[2], volume.shape[0], volume.shape[1])
    structure = nbt.File({"DataVersion": nbt.Int(version), "size": ivec(size), "palette": palette,
                          "blocks": blocks, "entities": displays})
    buf = io.BytesIO()
    structure.write(buf)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(buf.getvalue(), mtime=0))
    del structure, blocks, displays, buf

    loaded = nbt.load(path)
    assert tuple(loaded["size"]) == size and int(loaded["DataVersion"]) == version
    assert len(loaded["blocks"]) == volume.size and len(loaded["entities"]) == len(entities)
    restored = np.full_like(volume, -1)
    export_to_source = [world.ids[state_key(s)] for s in loaded["palette"]]
    for block in loaded["blocks"]:
        x, y, z = map(int, block["pos"])
        restored[y, z, x] = export_to_source[int(block["state"])]
        tile = entities_by_pos.get((x, y, z))
        if tile is not None:
            expected = nbt.Compound({k: v for k, v in tile.items() if k not in {"x", "y", "z"}})
            assert block["nbt"].snbt(compact=True) == expected.snbt(compact=True)
        else:
            assert "nbt" not in block
    assert np.array_equal(volume, restored), path
    return list(size)


def export():
    catalog = json.loads((ROOT / "selection.json").read_text(encoding="utf-8"))
    records = []
    for entry in catalog:
        if "min" not in entry:
            records.append(entry)
            continue
        world = World(entry["tu"])
        volume, tiles, entities, versions = world.box(entry["min"], entry["max"])
        if len(versions) != 1:
            raise ValueError(f"Mixed chunk DataVersions: {entry['id']} {versions}")
        version = next(iter(versions))
        markers = []
        for marker in entry.get("markers", ()):
            x, y, z = local = [a-b for a, b in zip(marker["xyz"], entry["min"])]
            assert 0 <= x < volume.shape[2] and 0 <= y < volume.shape[0] and 0 <= z < volume.shape[1], marker
            actual, properties = state_key(world.palette[volume[y, z, x]])
            assert marker["block"] == actual, (entry["id"], marker, actual)
            markers.append({**marker, "local_xyz": local, "state_properties": dict(properties)})
        name = f"templates/tu{entry['tu']}_{entry['id']}.nbt"
        path = ROOT / name
        size = write_structure(path, world, entry["min"], volume, tiles, entities, version)
        records.append({**entry, "nbt": name, "size_xyz": size, "data_version": version,
                        "markers": markers, "materials": material_counts(world, volume),
                        "block_entities": [tile_record(t) for t in tiles],
                        "display_entities": dict(Counter(str(e["id"]) for e in entities)),
                        "sha256": hashlib.sha256(path.read_bytes()).hexdigest()})
        print(name, size, "DataVersion", version, "block entities", len(tiles), flush=True)
    (ROOT / "catalog.json").write_text(json.dumps(records, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--export", action="store_true")
    parser.add_argument("--probe", type=int, metavar="TU")
    parser.add_argument("--min", nargs=3, type=int)
    parser.add_argument("--max", nargs=3, type=int)
    args = parser.parse_args()
    if args.export:
        export()
    else:
        world = World(args.probe)
        volume, tiles, entities, versions = world.box(args.min, args.max)
        print(json.dumps({"data_versions": sorted(versions), "materials": material_counts(world, volume),
                          "block_entities": [tile_record(t) for t in tiles]}, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()

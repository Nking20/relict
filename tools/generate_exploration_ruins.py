"""Write Relict's original sparse exploration templates with standard-library NBT."""

import gzip
import io
import struct
from pathlib import Path


DESTINATION = Path(__file__).resolve().parents[1] / "src/main/resources/data/relict/structure/exploration"
AIR = "minecraft:air"
COBBLE = "relict:cobblestone"
MOSS = "relict:mossy_cobblestone"
BRICK = "relict:classic_bricks"
WOOD = "relict:oak_planks"
LOG = "relict:oak_log"
LEAVES = "relict:oak_leaves"


def nbt_string(value):
    data = value.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def nbt_value(value):
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        return 8, nbt_string(value)
    if isinstance(value, list):
        entries = [nbt_value(item) for item in value]
        return 9, struct.pack(">Bi", entries[0][0] if entries else 0, len(entries)) + b"".join(
            payload for _, payload in entries
        )
    if isinstance(value, dict):
        result = io.BytesIO()
        for name, item in value.items():
            kind, payload = nbt_value(item)
            result.write(bytes([kind]) + nbt_string(name) + payload)
        result.write(b"\0")
        return 10, result.getvalue()
    raise TypeError(type(value))


class Template:
    def __init__(self, size):
        self.size = size
        self.blocks = {}

    def put(self, pos, block, **properties):
        if any(not 0 <= coordinate < limit for coordinate, limit in zip(pos, self.size)):
            raise ValueError(f"{pos} is outside {self.size}")
        self.blocks[pos] = (block, properties, None)

    def fill(self, start, end, block, **properties):
        for y in range(start[1], end[1] + 1):
            for z in range(start[2], end[2] + 1):
                for x in range(start[0], end[0] + 1):
                    self.put((x, y, z), block, **properties)

    def room(self, start, end, wall, floor):
        x, y, z = start
        ex, ey, ez = end
        self.fill(start, end, wall)
        self.fill((x, y, z), (ex, y, ez), floor)
        self.fill((x + 1, y + 1, z + 1), (ex - 1, ey - 1, ez - 1), AIR)

    def chest(self, pos, facing, table, wet=False):
        self.blocks[pos] = ("minecraft:chest", {
            "facing": facing, "type": "single", "waterlogged": str(wet).lower()
        }, {"id": "minecraft:chest", "LootTable": f"relict:chests/exploration_{table}"})

    def spawner(self, pos, mob):
        self.blocks[pos] = ("relict:classic_spawner", {}, {
            "id": "relict:classic_spawner",
            "Delay": 40,
            "MinSpawnDelay": 320,
            "MaxSpawnDelay": 640,
            "SpawnCount": 2,
            "MaxNearbyEntities": 3,
            "RequiredPlayerRange": 12,
            "SpawnRange": 2,
            "SpawnData": {"entity": {"id": mob}},
        })

    def write(self, name):
        palette = []
        indexes = {}
        blocks = []
        for pos, (block, properties, data) in sorted(self.blocks.items()):
            key = block, tuple(sorted(properties.items()))
            if key not in indexes:
                indexes[key] = len(palette)
                state = {"Name": block}
                if properties:
                    state["Properties"] = properties
                palette.append(state)
            entry = {"pos": list(pos), "state": indexes[key]}
            if data is not None:
                entry["nbt"] = data
            blocks.append(entry)
        _, payload = nbt_value({
            "DataVersion": 3955, "size": list(self.size), "palette": palette, "blocks": blocks, "entities": []
        })
        (DESTINATION / f"{name}.nbt").write_bytes(gzip.compress(b"\x0a\0\0" + payload, mtime=0))


def forest_stash():
    t = Template((11, 13, 9))
    t.put((3, 0, 4), "relict:dirt")
    t.put((8, 0, 3), "relict:dirt")
    t.fill((3, 1, 4), (3, 10, 4), LOG, axis="y")
    t.fill((8, 1, 3), (8, 9, 3), LOG, axis="y")
    t.fill((3, 7, 3), (8, 7, 6), WOOD)
    t.fill((3, 1, 5), (3, 8, 5), "minecraft:ladder", facing="south", waterlogged="false")
    t.put((3, 7, 4), LOG, axis="y")
    t.put((8, 7, 3), LOG, axis="y")
    t.fill((4, 8, 6), (8, 8, 6), "relict:classic_oak_slab", type="bottom", waterlogged="false")
    t.fill((1, 10, 2), (5, 11, 6), LEAVES, distance="1", persistent="true", waterlogged="false")
    t.fill((6, 9, 1), (9, 10, 5), LEAVES, distance="1", persistent="true", waterlogged="false")
    t.fill((2, 12, 3), (4, 12, 5), LEAVES, distance="1", persistent="true", waterlogged="false")
    t.put((3, 10, 4), LOG, axis="y")
    t.put((8, 9, 3), LOG, axis="y")
    t.put((2, 1, 6), MOSS)
    t.put((6, 9, 5), AIR)
    # The canopy chest uses the open side of the platform, with clear space over its lid.
    t.chest((6, 8, 5), "south", "woodland")
    return t


def bank_ruins():
    t = Template((11, 4, 9))
    for x, z in [(1, 3), (1, 4), (2, 2), (3, 2), (4, 1), (5, 1), (6, 1),
                 (7, 2), (8, 2), (9, 3), (9, 4), (8, 6), (7, 7)]:
        t.put((x, 0, z), COBBLE)
        t.put((x, 1, z), MOSS if (x + z) % 3 else COBBLE)
    for x, z, top in [(2, 2, 2), (5, 1, 3), (9, 3, 2), (8, 6, 2)]:
        t.fill((x, 1, z), (x, top, z), MOSS)
    t.fill((3, 0, 3), (7, 0, 5), BRICK)
    t.chest((7, 1, 3), "south", "woodland")
    return t


def cellar():
    t = Template((11, 12, 10))
    t.room((1, 0, 1), (8, 4, 8), COBBLE, BRICK)
    t.fill((5, 0, 5), (6, 2, 5), MOSS)
    t.fill((1, 6, 2), (7, 6, 8), WOOD)
    t.fill((1, 7, 2), (1, 9, 8), WOOD)
    t.fill((1, 7, 2), (7, 8, 2), WOOD)
    t.fill((1, 10, 2), (7, 10, 8), "relict:classic_oak_slab", type="bottom", waterlogged="false")
    t.fill((7, 7, 8), (7, 9, 8), LOG, axis="y")
    t.fill((2, 1, 7), (2, 7, 7), COBBLE)
    t.fill((2, 1, 6), (2, 6, 6), "minecraft:ladder", facing="north", waterlogged="false")
    t.put((2, 7, 6), "minecraft:oak_trapdoor", facing="west", half="bottom", open="false",
          powered="false", waterlogged="false")
    t.put((2, 8, 6), AIR)
    t.put((4, 1, 2), "minecraft:torch")
    t.chest((7, 1, 2), "south", "hillside")
    return t


def mining_shelter():
    t = Template((11, 7, 9))
    t.room((0, 0, 2), (10, 4, 6), COBBLE, "relict:stone")
    t.fill((0, 1, 3), (0, 3, 5), AIR)
    t.fill((3, 1, 2), (4, 2, 2), AIR)
    t.fill((3, 0, 1), (4, 3, 1), MOSS)
    t.fill((0, 1, 2), (0, 4, 2), LOG, axis="y")
    t.fill((0, 1, 6), (0, 4, 6), LOG, axis="y")
    t.fill((0, 4, 3), (0, 4, 5), LOG, axis="z")
    t.put((3, 1, 3), "minecraft:torch")
    t.chest((9, 1, 3), "west", "mining_shelter")
    return t


def hill_shrine():
    t = Template((11, 12, 14))
    t.room((3, 1, 8), (9, 6, 13), MOSS, BRICK)
    for z, base in enumerate([6, 6, 6, 6, 5, 4, 3, 2, 1]):
        t.fill((3, base, z), (7, base + 4, z), COBBLE)
        t.fill((4, base + 1, z), (6, base + 3, z), AIR)
        if 3 <= z <= 7:
            t.fill((4, base + 1, z), (6, base + 1, z), "minecraft:cobblestone_stairs",
                   facing="north", half="bottom", shape="straight", waterlogged="false")
    t.fill((4, 2, 8), (6, 4, 8), AIR)
    t.put((4, 7, 1), "minecraft:torch")
    t.put((7, 2, 10), "minecraft:torch")
    t.fill((6, 1, 12), (8, 1, 12), BRICK)
    t.put((8, 2, 12), BRICK)
    t.chest((6, 2, 12), "north", "hillside")
    return t


def wreck():
    t = Template((7, 7, 15))
    for z in range(15):
        margin = 2 if z < 3 or z > 12 else 0
        t.fill((margin, 0, z), (6 - margin, 0, z), WOOD)
        for x in (margin, 6 - margin):
            if z not in (4, 5, 6):
                t.put((x, 1, z), LOG if z % 3 == 0 else WOOD, **({"axis": "z"} if z % 3 == 0 else {}))
    t.fill((2, 2, 10), (4, 2, 12), WOOD)
    t.fill((3, 1, 6), (3, 5, 6), LOG, axis="y")
    t.fill((2, 4, 6), (4, 4, 6), LOG, axis="x")
    t.chest((3, 1, 2), "south", "wreck", wet=True)
    t.chest((4, 1, 8), "west", "wreck", wet=True)
    t.chest((3, 3, 11), "north", "wreck", wet=True)
    return t


def roadside_cache():
    t = Template((7, 4, 7))
    t.fill((1, 0, 1), (5, 0, 4), COBBLE)
    t.fill((1, 1, 1), (1, 2, 4), MOSS)
    t.fill((1, 1, 1), (5, 2, 1), MOSS)
    t.fill((2, 3, 1), (4, 3, 1), BRICK)
    t.put((5, 1, 2), COBBLE)
    t.put((5, 1, 3), MOSS)
    t.chest((2, 1, 2), "south", "woodland")
    return t


def ruined_reactor():
    t = Template((9, 4, 9))
    for x, z in [(3, 3), (4, 3), (2, 4), (3, 4), (4, 4), (3, 2)]:
        t.put((x, 0, z), COBBLE)
    t.put((2, 0, 2), "relict:classic_gold_block")
    t.put((3, 1, 3), "relict:nether_reactor_core", phase="0")
    t.put((2, 1, 2), COBBLE)
    t.put((4, 1, 4), COBBLE)
    t.put((4, 2, 3), COBBLE)
    for x, z in [(1, 2), (1, 3), (4, 5), (5, 4), (5, 6), (6, 6), (7, 5)]:
        t.put((x, 0, z), "relict:old_netherrack" if x + z > 7 else MOSS)
    t.put((6, 1, 6), "relict:old_netherrack")
    return t


def desert_altar():
    t = Template((9, 4, 8))
    for x, z in [(1, 1), (2, 1), (4, 1), (5, 1), (6, 2), (6, 3), (7, 4), (2, 5), (3, 5), (4, 6)]:
        t.put((x, 0, z), "relict:classic_sandstone")
    t.fill((1, 1, 1), (1, 2, 1), "relict:classic_sandstone")
    t.put((7, 1, 4), "relict:classic_sandstone_slab", type="bottom", waterlogged="false")
    t.put((4, 0, 3), MOSS)
    t.put((4, 1, 3), "relict:old_netherrack")
    t.put((3, 0, 2), "relict:classic_gold_block")
    t.put((5, 0, 4), "relict:classic_sandstone")
    t.put((3, 1, 2), "minecraft:redstone_torch", lit="true")
    t.put((5, 1, 4), "minecraft:redstone_torch", lit="true")
    return t


def hillside_spawner_room():
    t = Template((9, 6, 10))
    t.room((1, 0, 2), (7, 4, 9), COBBLE, BRICK)
    t.fill((3, 0, 0), (5, 0, 1), MOSS)
    t.fill((3, 1, 0), (5, 2, 2), AIR)
    t.fill((2, 1, 1), (2, 2, 2), MOSS)
    t.fill((6, 1, 0), (6, 2, 2), COBBLE)
    t.fill((2, 3, 2), (6, 3, 2), BRICK)
    t.put((2, 0, 7), MOSS)
    t.put((6, 0, 8), MOSS)
    t.spawner((4, 1, 7), "relict:human")
    t.chest((2, 1, 4), "east", "watchroom_supplies")
    t.chest((6, 1, 8), "west", "watchroom_route")
    return t


if __name__ == "__main__":
    DESTINATION.mkdir(parents=True, exist_ok=True)
    for name, build in {
        "forest_stash": forest_stash, "bank_ruins": bank_ruins, "cellar": cellar,
        "mining_shelter": mining_shelter, "hill_shrine": hill_shrine, "wreck": wreck,
        "roadside_cache": roadside_cache, "ruined_reactor": ruined_reactor, "desert_altar": desert_altar,
        "hillside_spawner_room": hillside_spawner_room,
    }.items():
        build().write(name)

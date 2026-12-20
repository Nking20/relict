"""Idempotently append the v91 independent accessory roll to active Old World chests."""
import json
from pathlib import Path

CHESTS = ("old_dungeon", "old_desert_temple", "old_stronghold_library")
POOL = {
    "rolls": 1,
    "conditions": [{"condition": "minecraft:random_chance", "chance": 0.1}],
    "entries": [{"type": "minecraft:item", "name": "relict:" + name, "weight": 1}
                for name in ("gold_ring", "gold_amulet")],
}
root = Path(__file__).resolve().parents[1] / "src/main/resources/data/relict/loot_table/chests"
for chest in CHESTS:
    path = root / (chest + ".json")
    raw = path.read_bytes()
    if POOL in json.loads(raw)["pools"]:
        continue
    # Keep the complete original pools and their formatting unchanged.
    nl = b"\r\n" if b"\r\n" in raw else b"\n"
    pos = raw.rindex(b"  ]")
    prev = raw[:pos].rstrip()
    assert prev.endswith(b"}")
    extra = nl.join(b"    " + line for line in json.dumps(POOL, indent=2).encode().splitlines())
    new = prev + b"," + nl + extra + nl + raw[pos:]
    assert json.loads(new)["pools"] == json.loads(raw)["pools"] + [POOL]
    path.write_bytes(new)

"""Launch a packaged Relict JAR in an isolated, installed NeoForge client/server."""
import argparse
import gzip
import hashlib
import json
import os
from pathlib import Path
import queue
import re
import shutil
import struct
import subprocess
import threading
import time


PORT = 25583
DIMENSION = "relict:old_world"
CLIENTS = ("FreezeAlpha", "FreezeBeta")
WORLD = "relict-freeze"


def install_mod(directory, jar):
    mods = directory / "mods"
    mods.mkdir(parents=True, exist_ok=True)
    existing = list(mods.glob("*.jar"))
    if existing and (existing != [mods / jar.name] or existing[0].read_bytes() != jar.read_bytes()):
        raise RuntimeError(f"Unexpected mod in isolated instance {mods}")
    shutil.copyfile(jar, mods / jar.name)


def eligible(rules):
    if not rules:
        return True
    value = False
    for rule in rules:
        system = rule.get("os", {})
        if system.get("name", "windows") != "windows" or system.get("arch", "x86_64") not in ("x86_64", "amd64"):
            continue
        if any(rule.get("features", {}).values()):
            continue
        value = rule["action"] == "allow"
    return value


def arguments(entries):
    for entry in entries:
        if isinstance(entry, str):
            yield entry
        elif eligible(entry["rules"]):
            values = entry["value"]
            yield from ([values] if isinstance(values, str) else values)


def start_client(java, pcl, version, directory, jar, name):
    install_mod(directory, jar)
    base = pcl / "versions" / version
    metadata = json.loads((base / f"{version}.json").read_text(encoding="utf-8-sig"))
    libraries = pcl / "libraries"
    natives = directory / "natives"
    natives.mkdir(exist_ok=True)
    paths = []
    for library in metadata["libraries"]:
        if not eligible(library.get("rules")):
            continue
        entry = library.get("downloads", {}).get("artifact")
        if entry is not None:
            paths.append(libraries / entry["path"])
    paths.append(base / f"{version}.jar")
    paths = list(dict.fromkeys(paths))
    missing = [str(path) for path in paths if not path.is_file()]
    if missing:
        raise RuntimeError(f"Missing launcher library: {missing[:8]}")
    values = {
        "natives_directory": natives.as_posix(), "launcher_name": "RelictValidation", "launcher_version": "1",
        "classpath": os.pathsep.join(path.as_posix() for path in paths), "classpath_separator": os.pathsep,
        "library_directory": libraries.as_posix(), "auth_player_name": name,
        "version_name": version, "game_directory": directory.as_posix(), "assets_root": (pcl / "assets").as_posix(),
        "assets_index_name": metadata["assetIndex"]["id"], "auth_uuid": hashlib.md5(name.encode()).hexdigest(),
        "auth_access_token": "0", "clientid": "0", "auth_xuid": "0", "user_type": "legacy", "version_type": "release",
    }

    def substitute(value):
        return re.sub(r"\$\{([^}]+)\}", lambda match: values[match[1]], value)

    args = ["-Xmx1400m", *map(substitute, arguments(metadata["arguments"]["jvm"])), metadata["mainClass"],
            *map(substitute, arguments(metadata["arguments"]["game"])),
            "--quickPlayMultiplayer", f"127.0.0.1:{PORT}"]
    (directory / "options.txt").write_text(
        "onboardAccessibility:false\nrenderDistance:3\nsimulationDistance:5\nmaxFps:30\nfullscreen:false\n"
        "soundCategory_master:0.0\n", encoding="ascii")
    startup = subprocess.STARTUPINFO()
    startup.dwFlags |= subprocess.STARTF_USESHOWWINDOW
    startup.wShowWindow = 7  # SW_SHOWMINNOACTIVE
    with (directory / "launch.log").open("wb") as log:
        return subprocess.Popen([str(java), *args], cwd=directory, stdout=log, stderr=subprocess.STDOUT,
                                startupinfo=startup)


class Server:
    def __init__(self, java, directory, phase):
        args = directory / "libraries/net/neoforged/neoforge/21.1.219/win_args.txt"
        self.process = subprocess.Popen(
            [str(java), "-Xmx2400m", "@" + str(args), "nogui"], cwd=directory,
            stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
            text=True, encoding="utf-8", errors="replace", bufsize=1)
        self.lines = queue.Queue()
        self.reader = threading.Thread(target=self.read, args=(directory / f"{phase}.log",), daemon=True)
        self.reader.start()

    def read(self, path):
        with path.open("w", encoding="utf-8") as log:
            for line in self.process.stdout:
                log.write(line)
                log.flush()
                self.lines.put(line)

    def wait(self, pattern, timeout=75):
        end = time.monotonic() + timeout
        while time.monotonic() < end:
            try:
                line = self.lines.get(timeout=min(1, max(0.01, end - time.monotonic())))
            except queue.Empty:
                if self.process.poll() is not None:
                    raise RuntimeError(f"Server exited waiting for {pattern}: {self.process.returncode}")
                continue
            if pattern in line:
                return line
        raise TimeoutError(pattern)

    def command(self, command):
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()

    def check(self, command, marker, timeout=25):
        end = time.monotonic() + timeout
        while time.monotonic() < end:
            self.command(f"{command} run say {marker}")
            try:
                self.wait("] " + marker, 0.6)
                return
            except TimeoutError:
                continue
        raise AssertionError(f"{marker} failed: {command}")

    def stop(self):
        if self.process.poll() is None:
            self.command("stop")
        assert self.process.wait(timeout=45) == 0
        self.reader.join(timeout=5)


def in_old(command):
    return f"execute in {DIMENSION} run {command}"


def test_sponge_before_restart(server):
    for command in (
        "forceload add 0 32 31 47",
        "fill 11 159 31 20 159 33 minecraft:stone",
        "fill 11 160 31 20 160 31 minecraft:stone",
        "fill 11 160 33 20 160 33 minecraft:stone",
        "setblock 11 160 32 minecraft:stone",
        "setblock 12 160 32 minecraft:water",
        "setblock 13 160 32 minecraft:water",
        "setblock 16 160 32 minecraft:water",
        "setblock 15 160 32 relict:classic_sponge",
        "setblock 18 160 32 relict:classic_sponge",
    ):
        server.command(in_old(command))
    server.check(f"execute in {DIMENSION} if block 13 160 32 minecraft:air if block 16 160 32 minecraft:air",
                 "FREEZE_SPONGE_BEFORE_RESTART")


def test_sponge_after_restart(server):
    server.check(f"execute in {DIMENSION} if block 13 160 32 minecraft:air if block 16 160 32 minecraft:air",
                 "FREEZE_SPONGE_PERSISTED")
    server.command(in_old("setblock 15 160 32 minecraft:air"))
    server.check(f"execute in {DIMENSION} if block 13 160 32 minecraft:water if block 16 160 32 minecraft:air",
                 "FREEZE_SPONGE_OVERLAP_REFILL")
    print("SPONGE_OK restart, cross-chunk refill, overlap", flush=True)


def test_boss_chunk(server):
    pos = "400 190 400"
    selector = "@e[type=relict:mega_spud,tag=freeze_boss]"
    server.command(in_old("forceload add 400 400"))
    server.command(in_old("setblock 400 189 400 minecraft:obsidian"))
    server.command(in_old(f'summon relict:mega_spud {pos} {{Tags:["freeze_boss"],NoAI:1b,NoGravity:1b,Stage:4}}'))
    server.check(f"execute in {DIMENSION} if entity {selector[:-1]},nbt={{Stage:4}}]", "FREEZE_BOSS_INITIAL")
    server.command(in_old("forceload remove 400 400"))
    server.check(f"execute in {DIMENSION} unless entity {selector}", "FREEZE_BOSS_UNLOADED", timeout=45)
    server.command(in_old("forceload add 400 400"))
    server.check(f"execute in {DIMENSION} if entity {selector[:-1]},nbt={{Stage:4}}]", "FREEZE_BOSS_RELOADED")
    print("BOSS_OK stage 4 retained across actual chunk unload/reload", flush=True)


def tag(kind, name, payload):
    encoded = name.encode()
    return bytes([kind]) + struct.pack(">H", len(encoded)) + encoded + payload


def nbt_string(value):
    encoded = value.encode()
    return struct.pack(">H", len(encoded)) + encoded


def compound(*tags):
    return b"".join(tags) + b"\0"


def write_portal_links(directory):
    def endpoint(name, dimension):
        position = (48 & 0x3ffffff) << 38 | (170 & 0xfff)
        return tag(10, name, compound(tag(8, "Dimension", nbt_string(dimension)), tag(4, "Album", struct.pack(">q", position))))

    pair = compound(endpoint("Outside", "minecraft:overworld"), endpoint("Inside", DIMENSION))
    body = tag(10, "data", compound(tag(9, "Pairs", b"\x0a" + struct.pack(">i", 1) + pair)))
    path = directory / WORLD / "data" / "relict_album_portals.dat"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(gzip.compress(tag(10, "", compound(body, tag(3, "DataVersion", struct.pack(">i", 3955))))))


def prepare_portals(server):
    for dimension in ("minecraft:overworld", DIMENSION):
        run = f"execute in {dimension} run "
        for command in (
            "forceload add 48 0", "fill 47 169 -3 49 169 3 minecraft:stone",
            "setblock 48 170 0 relict:old_album[facing=north]",
            "setblock 48 171 0 relict:album_portal[facing=north,half=lower]",
            "setblock 48 172 0 relict:album_portal[facing=north,half=upper]",
        ):
            server.command(run + command)
        server.check(f"execute in {dimension} if block 48 171 0 relict:album_portal if block 48 172 0 relict:album_portal",
                     "FREEZE_PORTAL_TEMPLATE_OK")


def test_two_portal_players(server):
    for client in CLIENTS:
        server.command(f"gamemode creative {client}")
        server.command(f"tag {client} add freeze_client")
    server.command("execute as @a[tag=freeze_client] in minecraft:overworld run tp @s 48.5 171 0.5")
    for client in CLIENTS:
        server.check(f"execute as {client} at @s if dimension {DIMENSION}", f"FREEZE_IN_{client}", timeout=35)
    time.sleep(1.4)
    server.command(f"execute as @a[tag=freeze_client] in {DIMENSION} run tp @s 48.5 171 0.5")
    for client in CLIENTS:
        server.check(f"execute as {client} at @s if dimension minecraft:overworld", f"FREEZE_OUT_{client}", timeout=35)
    print("PORTAL_OK two installed clients completed both directions", flush=True)


def test_terrain(server):
    # Fixed seed 0 candidate found by the same Old World generator.
    x, z = -5767, 2169
    server.check(f"execute in {DIMENSION} if block {x} 127 {z} relict:grass_block", "FREEZE_MONOLITH_CAP", timeout=40)
    load_terrain_batches(server, ((x + dx, z + dz) for dz in (-64, 64) for dx in (-64, 64)), "TERRAIN")


def load_terrain_batches(server, origins, label):
    for index, (bx, bz) in enumerate(origins):
        start = time.monotonic()
        server.command(in_old(f"forceload add {bx} {bz} {bx + 112} {bz + 112}"))
        positions = " ".join(f"if loaded {bx + dx} 127 {bz + dz}" for dx in range(0, 128, 16) for dz in range(0, 128, 16))
        server.check(f"execute in {DIMENSION} {positions}", f"FREEZE_{label}_BATCH_{index}", timeout=60)
        server.command(in_old(f"forceload remove {bx} {bz} {bx + 112} {bz + 112}"))
        print(f"{label} batch=64 elapsed={time.monotonic() - start:.2f}s", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("java", "pcl", "server", "clients", "jar"):
        parser.add_argument("--" + name, required=True, type=lambda path: Path(path).resolve())
    parser.add_argument("--version", default="1.21.1-NeoForge_21.1.220")
    parser.add_argument("--two-clients", action="store_true")
    parser.add_argument("--resume-multiplayer", action="store_true", help="Reuse the already prepared isolated world")
    parser.add_argument("--terrain-soak", action="store_true", help="Load 32 batches of 64 Old World chunks after joining")
    args = parser.parse_args()
    assert "eula=true" in (args.server / "eula.txt").read_text(), "Only use an authorized test server"
    if (args.server / WORLD).exists() and not args.resume_multiplayer:
        raise RuntimeError("Use a fresh test world or retain previous evidence under a different name")
    install_mod(args.server, args.jar)
    (args.server / "server.properties").write_text(
        f"level-name={WORLD}\nlevel-seed=0\nserver-ip=127.0.0.1\nserver-port={PORT}\n"
        "online-mode=false\nenforce-secure-profile=false\nview-distance=3\nsimulation-distance=3\n"
        "spawn-protection=0\ngamemode=creative\nmax-tick-time=120000\n", encoding="ascii")
    if not args.resume_multiplayer:
        write_portal_links(args.server)
    clients = []
    server = Server(args.java, args.server, "standalone-multiplayer" if args.resume_multiplayer else "standalone-first")
    try:
        print(server.wait("Done (", 120).strip(), flush=True)
        if not args.resume_multiplayer:
            test_sponge_before_restart(server)
            server.stop()
            server = Server(args.java, args.server, "standalone-restart")
            print(server.wait("Done (", 120).strip(), flush=True)
            test_sponge_after_restart(server)
            test_boss_chunk(server)
            server.command(in_old("forceload add -5767 2169"))
            test_terrain(server)
        prepare_portals(server)
        for name in (CLIENTS if args.two_clients else CLIENTS[:1]):
            clients.append(start_client(args.java, args.pcl, args.version, args.clients / name, args.jar, name))
            print(server.wait(name + " joined the game", 90).strip(), flush=True)
        if args.two_clients:
            test_two_portal_players(server)
        if args.terrain_soak:
            server.command("tick query")
            load_terrain_batches(server, ((-5504 + 128 * x, 1792 + 128 * z) for z in range(8) for x in range(4)),
                                 "TERRAIN_SOAK")
            server.command("tick query")
        print("STANDALONE_OK", flush=True)
    finally:
        for client in clients:
            if client.poll() is None:
                client.terminate()
        server.stop()


if __name__ == "__main__":
    main()

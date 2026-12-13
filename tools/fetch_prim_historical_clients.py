"""Fetch and verify PRIM's local-only Minecraft reference clients."""

from concurrent.futures import ThreadPoolExecutor
from hashlib import sha1, sha256
import io
import json
from pathlib import Path
from urllib.request import Request, urlopen
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1] / "research" / "historical_assets"
MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
COMMUNITY = "https://vault.omniarchive.uk/archive/java/client-april-fools/"
OFFICIAL = ("1.5.1", "1.7.10", "13w36a", "15w14a", "19w34a", "24w14potato", "25w14craftmine")
INDEV = "in-20100129-1452"
INDEV_SHA256 = "f39c5299a37a1b5a7f8f5d9160a9593b69b824f1ab357436a9c374bb8aae9e82"


def fetch(url, timeout=12):
    request = Request(url, headers={"User-Agent": "Mozilla/5.0", "Referer": "https://www.omniarchive.net/"})
    with urlopen(request, timeout=timeout) as response:
        return response.read(64 * 1024 * 1024)


def publish(version, data, source, **metadata):
    with ZipFile(io.BytesIO(data)) as jar:
        if jar.testzip():
            raise ValueError("ZIP integrity check failed")
    path = ROOT / (version + ".jar")
    if not path.exists():
        temp = path.with_suffix(".part")
        temp.write_bytes(data)
        temp.replace(path)
    return {"name": version, "artifact": source, "sha1": sha1(data).hexdigest(),
            "sha256": sha256(data).hexdigest(), "size": len(data), **metadata}


def official(version, entry):
    raw_metadata = fetch(entry["url"])
    if sha1(raw_metadata).hexdigest() != entry["sha1"]:
        raise ValueError("Mojang metadata SHA-1 mismatch")
    info = json.loads(raw_metadata)["downloads"]["client"]
    local = ROOT / (version + ".jar")
    data = local.read_bytes() if local.is_file() else fetch(info["url"])
    if len(data) != info["size"] or sha1(data).hexdigest() != info["sha1"]:
        raise ValueError("Mojang client hash or length mismatch")
    return publish(version, data, info["url"], url=entry["url"], provenance="Mojang manifest and CDN")


def indev():
    url = "https://vault.omniarchive.uk/archive/java/client-indev/" + INDEV + ".jar"
    local = ROOT / (INDEV + ".jar")
    data = local.read_bytes() if local.is_file() else fetch(url)
    if sha256(data).hexdigest() != INDEV_SHA256:
        raise ValueError("Indev archive does not match the previously verified copy")
    return publish(INDEV, data, url, provenance="Omniarchive; pinned SHA-256")


def april_2013(version):
    url = COMMUNITY + version + ".jar"
    local = ROOT / (version + ".jar")
    data = local.read_bytes() if local.is_file() else fetch(url, timeout=12)
    # These variants are absent from Mojang's manifest. Confirm expected format
    # and record the community artifact hash, never label it a Mojang checksum.
    with ZipFile(io.BytesIO(data)) as jar:
        paths = set(jar.namelist())
        if not {"lang/en_US.lang", "textures/blocks/torch.png"} <= paths:
            raise ValueError("not the expected pre-1.6 client format")
        lang = jar.read("lang/en_US.lang").lower()
        if b"tile.blockcoal" not in lang and b"coal block" not in lang and b"block of coal" not in lang:
            raise ValueError("Minecraft 2.0 block markers absent")
    return publish(version, data, url, provenance="Omniarchive; local SHA-256, no Mojang checksum")


def guarded(version, action):
    try:
        result = action()
        print(version, result["sha256"], flush=True)
        return result
    except Exception as error:
        print(version, "unavailable:", error, flush=True)
        return {"name": version, "failed": str(error)}


def main():
    ROOT.mkdir(parents=True, exist_ok=True)
    with ThreadPoolExecutor(max_workers=7) as pool:
        jobs = [pool.submit(guarded, INDEV, indev)]
        jobs.extend(pool.submit(guarded, name, lambda name=name: april_2013(name))
                    for name in ("2.0-purple", "2.0-blue"))
        entries = {entry["id"]: entry for entry in json.loads(fetch(MANIFEST))["versions"]}
        jobs.extend(pool.submit(guarded, name, lambda name=name: official(name, entries[name])) for name in OFFICIAL)
        results = [job.result() for job in jobs]
    path = ROOT / "archives.json"
    saved = {entry["name"]: entry for entry in json.loads(path.read_text(encoding="utf-8"))} if path.exists() else {}
    saved.update((entry["name"], entry) for entry in results)
    path.write_text(json.dumps(list(saved.values()), indent=2) + "\n", encoding="utf-8")
    if any("failed" in entry for entry in results if not entry["name"].startswith("2.0-")):
        raise SystemExit(1)


if __name__ == "__main__":
    main()

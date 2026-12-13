"""Read the local Minecraft Earth Genoa pack and adapt its mesh format to Java."""

import hashlib
import json


WOLF = "mobs/wolf/skeleton_wolf/"
GOLEM = "mobs/snow_golem/melon_golem/"
# Unchanged files in the first commit of the archived Genoa pack.
SOURCES = {
    WOLF + "skeleton_wolf.geo.json": "faea7a50430d791078ad773bb68d0b065d53f33c",
    WOLF + "skeleton_wolf.anim.json": "bb60402c30aeea5ef7cab755c67f2654e2c4f986",
    WOLF + "skeleton_wolf.png": "cc9fd0432eef83280c5fb58531c052b62b72ab95",
    WOLF + "skeleton_wolf_angry.png": "e29bc40755636565ea5bae78a5d10981dff4be84",
    GOLEM + "melon_golem.geo.json": "b2f62072904ebcc3d0dc6af616bfafa35097a961",
    GOLEM + "melon_golem_attack.anim.json": "9e4c33d6d101fb53c27e305bf1649430e0b0050f",
    GOLEM + "melon_golem.png": "4166644c699e87f9403d06b6f7183239b06e62a2",
    GOLEM + "melon_golem_projectile.geo.json": "ca56399e155155dde9ee8fcfb3e6175eaf1194a9",
    GOLEM + "melon_golem_projectile.png": "ac3d13d4d2fe8f753c3d8ffacbd8922b4c44ba3c",
}


def git_blob_sha1(data):
    return hashlib.sha1(f"blob {len(data)}\0".encode("ascii") + data).hexdigest()


def mesh_parts(geometry):
    parts = []
    for bone in geometry["bones"]:
        part = {
            "name": bone["name"],
            "parent": bone.get("parent"),
            "pivot": bone["pivot"],
            "rotation": bone.get("rotation", [0, 0, 0]),
            "vertices": [],
        }
        if mesh := bone.get("poly_mesh"):
            if not mesh["normalized_uvs"] or any(len(face) != 4 for face in mesh["polys"]):
                raise ValueError("Expected Genoa's normalized quad mesh")
            for face in mesh["polys"]:
                for pi, ni, ui in face:
                    u, v = mesh["uvs"][ui]
                    part["vertices"].extend((*mesh["positions"][pi], *mesh["normals"][ni], u, 1 - v))
        parts.append(part)
    return parts


def keyframes(animation, parts):
    names = {part["name"] for part in parts}
    return {
        name: {
            channel: [[float(at), *vec] for at, vec in sorted(track.items(), key=lambda frame: float(frame[0]))]
            for channel, track in channels.items() if channel in ("position", "rotation")
        }
        for name, channels in animation.get("bones", {}).items() if name in names
    }


def add_earth_mobs(pack, source_dir, references):
    source = source_dir / "earth-genoa"
    if not source.is_dir():
        return
    try:
        header = json.loads((source / "manifest.json").read_bytes())["header"]
        if header["uuid"] != "dba38e59-091a-4826-b76a-a08d7de5a9e2" or header["version"] != [2020, 1214, 4]:
            raise ValueError("expected Genoa resource pack 2020.1214.4")
        files = {path: (source / path).read_bytes() for path in SOURCES}
        for path, sha1 in SOURCES.items():
            data = files[path]
            candidate = data.replace(b"\r\n", b"\n") if path.endswith(".json") else data
            if sha1 not in (git_blob_sha1(data), git_blob_sha1(candidate)):
                raise ValueError(f"unexpected source hash for {path}")
    except (OSError, ValueError, KeyError) as error:
        print(f"Earth mob overrides skipped: {error}")
        return

    variants = (
        (WOLF, "skeleton_wolf", "skeleton_wolf", "skeleton_wolf.anim.json", "animation.skeleton_wolf.howl"),
        (GOLEM, "melon_golem", "melon_golem", "melon_golem_attack.anim.json", "animation.melon_golem.attack"),
        (GOLEM, "melon_golem_projectile", "melon_seed", None, None),
    )
    outputs = {}
    for folder, original, name, anim_file, anim_id in variants:
        geometry = json.loads(files[folder + original + ".geo.json"])["geometry.genoa." + original]
        parts = mesh_parts(geometry)
        animation = json.loads(files[folder + anim_file])["animations"][anim_id] if anim_file else {}
        outputs[f"earth/{name}.json"] = json.dumps({"parts": parts, "animation": keyframes(animation, parts)})
        outputs[f"textures/entity/earth/{name}.png"] = files[folder + original + ".png"]
    outputs["textures/entity/earth/skeleton_wolf_angry.png"] = files[WOLF + "skeleton_wolf_angry.png"]
    for path, data in outputs.items():
        pack.writestr("assets/relict/" + path, data)
    for path, data in files.items():
        references.append({"archive": "Genoa 2020.1214.4", "path": path, "sha256": hashlib.sha256(data).hexdigest()})

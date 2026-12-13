"""Convert a frozen pose from the original Mojang Indev clients to PRM1 + Blockbench.

See PRIM_0.2.0_CONTENT_AUDIT.md for archive URLs. Never execute these archives.
Run: py -3 tools/import_indev_md3.py
"""
import base64
import hashlib
from io import BytesIO
import json
from math import cos, floor, hypot, radians, sin
from pathlib import Path
from struct import pack, unpack_from
from uuid import NAMESPACE_URL, uuid5
from zipfile import ZipFile

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
REF = ROOT / "build/tmp/prim-020-reference"
ASSET = ROOT / "src/main/resources/assets/relict"
ART = ROOT / "art/models/history020"
SOURCES = {
    "black_steve": ("in-20100129-1452.jar", "f39c5299a37a1b5a7f8f5d9160a9593b69b824f1ab357436a9c374bb8aae9e82",
                    "mcexport01.MD3", "mcexport2.png", 0, 1.72),
    "rana": ("in-20100104-2258.jar", "e003072ffc46ad9b599f4cfb5aaf9560632a633b14b50c9df308392924ba0081",
             "test2.md3", "cube-nes.png", 0, 1.50),
}


def difference(a, b):
    return tuple(a[i] - b[i] for i in range(3))


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def read_mesh(model, frame, height):
    magic, version, _, _, frames, _, surfaces, _, _, _, offset, end = unpack_from("<4si64s9i", model)
    assert (magic, version) == (b"IDP3", 15) and frame < frames and end == len(model)
    verts, tris = [], []
    for _ in range(surfaces):
        ident, _, _, count, _, points, faces, triangles, _, uv, xyz, size = unpack_from("<4s64s10i", model, offset)
        assert ident == b"IDP3" and frame < count and offset + size <= end
        begin = len(verts)
        for i in range(points):
            x, y, z, _ = unpack_from("<hhhh", model, offset + xyz + (frame * points + i) * 8)
            u, v = unpack_from("<ff", model, offset + uv + i * 8)
            verts.append((x, y, z, u, v))
        for i in range(faces):
            a, b, c = unpack_from("<iii", model, offset + triangles + i * 12)
            assert all(0 <= j < points for j in (a, b, c))
            tris.append((begin + a, begin + b, begin + c))
        offset += size
    minimum = min(v[2] for v in verts)
    scale = height / (max(v[2] for v in verts) - minimum)
    # Original -90° X and inverted Y, converted to LivingEntityRenderer axes.
    # Preserve repeat UVs used by Dock's palette. Center the feet and apply the
    # modern renderer's 1.501 unit model-origin correction.
    verts = [(-x * scale, 1.501 - (z - minimum) * scale, y * scale, u, v) for x, y, z, u, v in verts]
    unique, indices, faces, seen = [], {}, [], set()
    for a, b, c in tris:
        a, b, c = verts[a], verts[b], verts[c]
        if hypot(*cross(difference(b, a), difference(c, a))) < 1e-10:
            continue
        triangle = []
        for vertex in (a, b, c):
            if vertex not in indices:
                indices[vertex] = len(unique)
                unique.append(vertex)
            triangle.append(indices[vertex])
        signature = tuple(sorted(triangle))
        if signature not in seen:
            faces.append(tuple(triangle))
            seen.add(signature)
    return unique, faces


def blockbench(name, verts, faces, png):
    texture = Image.open(BytesIO(png))
    uid = lambda label: str(uuid5(NAMESPACE_URL, f"prim-history020:{name}:{label}"))
    element = {"name": name, "type": "mesh", "uuid": uid("mesh"), "origin": [0, 0, 0],
               "vertices": {str(i): [round(x * 16, 5), round((1.501 - y) * 16, 5), round(z * 16, 5)]
                            for i, (x, y, z, u, v) in enumerate(verts)}, "faces": {}}
    for n, face in enumerate(faces):
        # Per-face whole-tile translation gives the same UVs on the repeat atlas.
        du = floor(min(verts[i][3] for i in face) + 1e-5)
        dv = floor(min(verts[i][4] for i in face) + 1e-5)
        element["faces"][str(n)] = {"vertices": list(map(str, reversed(face))), "texture": 0,
             "uv": {str(i): [round((verts[i][3] - du) * texture.width, 5),
                             round((verts[i][4] - dv) * texture.height, 5)] for i in face}}
    return {
        "meta": {"format_version": "4.10", "model_format": "free", "box_uv": False},
        "name": name, "resolution": {"width": texture.width, "height": texture.height},
        "elements": [element], "outliner": [uid("mesh")],
        "textures": [{"name": f"{name}.png", "id": "0", "uuid": uid("texture"),
                      "width": texture.width, "height": texture.height,
                      "source": "data:image/png;base64," + base64.b64encode(png).decode("ascii"), "mode": "bitmap",
                      "saved": True}],
    }


def preview(verts, faces, png, yaw):
    tex = Image.open(BytesIO(png)).convert("RGBA")
    yaw, pitch = radians(yaw), radians(17)
    view = []
    for x, y, z, _, _ in verts:
        x, z = cos(yaw) * x + sin(yaw) * z, -sin(yaw) * x + cos(yaw) * z
        y -= .75
        y, z = cos(pitch) * y + sin(pitch) * z, -sin(pitch) * y + cos(pitch) * z
        view.append((x * 148 + 130, y * 148 + 140, z))
    w, h = 260, 300
    image = Image.new("RGBA", (w, h), (51, 58, 66, 255))
    depth = [float("inf")] * (w * h)
    for i, j, k in faces:
        a, b, c = view[i], view[j], view[k]
        ab, ac = difference(b, a), difference(c, a)
        det = ab[0] * ac[1] - ab[1] * ac[0]
        if abs(det) < 1e-7:
            continue
        normal = cross(difference(verts[j], verts[i]), difference(verts[k], verts[i]))
        light = .68 + .32 * abs((normal[0] * .30 - normal[1] * .84 - normal[2] * .45) / hypot(*normal))
        for y in range(max(0, floor(min(a[1], b[1], c[1]))), min(h, 1 + floor(max(a[1], b[1], c[1])))):
            for x in range(max(0, floor(min(a[0], b[0], c[0]))), min(w, 1 + floor(max(a[0], b[0], c[0])))):
                dx, dy = x + .5 - a[0], y + .5 - a[1]
                t, s = (dx * ac[1] - dy * ac[0]) / det, (ab[0] * dy - ab[1] * dx) / det
                if min(t, s, 1 - t - s) < -1e-6:
                    continue
                d = a[2] + ab[2] * t + ac[2] * s
                if d >= depth[y * w + x]:
                    continue
                u, v = [verts[i][q] * (1 - t - s) + verts[j][q] * t + verts[k][q] * s for q in (3, 4)]
                rgba = tex.getpixel((floor((u % 1) * tex.width), floor((v % 1) * tex.height)))
                if rgba[3] < 26:
                    continue
                depth[y * w + x] = d
                image.putpixel((x, y), (*[round(c * light) for c in rgba[:3]], 255))
    return image


def main():
    meshes = ASSET / "models/entity"
    textures = ASSET / "textures/entity"
    meshes.mkdir(parents=True, exist_ok=True)
    ART.mkdir(parents=True, exist_ok=True)
    sheet = Image.new("RGBA", (1040, 300))
    for index, (name, (file, sha256, mesh, skin, frame, height)) in enumerate(SOURCES.items()):
        path = REF / file
        assert hashlib.sha256(path.read_bytes()).hexdigest() == sha256, f"Unexpected source archive: {file}"
        with ZipFile(path) as archive:
            verts, faces = read_mesh(archive.read(mesh), frame, height)
            png = archive.read(skin)
        payload = pack(">4sHH", b"PRM1", len(verts), len(faces))
        payload += b"".join(pack(">5f", *vertex) for vertex in verts)
        payload += b"".join(pack(">3H", *face) for face in faces)
        (meshes / f"{name}.primmesh").write_bytes(payload)
        (textures / f"{name}.png").write_bytes(png)
        (ART / f"{name}.bbmodel").write_text(json.dumps(blockbench(name, verts, faces, png), separators=(",", ":")) + "\n",
                                            encoding="utf-8")
        for view, yaw in enumerate((0, -34)):
            sheet.alpha_composite(preview(verts, faces, png, yaw), ((2 * index + view) * 260, 0))
        print(f"{name}: {len(verts)} UV vertices, {len(faces)} nondegenerate triangles")
    sheet.save(REF / "dock-mesh-preview.png")

    with ZipFile(ROOT / "build/tmp/official_old_textures/minecraft-infdev-client.jar") as archive:
        (textures / "monster.png").write_bytes(archive.read("char.png"))
    giant = Image.new("RGBA", (64, 64))
    giant.paste(Image.open(textures / "old_zombie.png").convert("RGBA"), (0, 0))
    giant.save(textures / "giant.png")


if __name__ == "__main__":
    raise SystemExit("Archived: Indev MD3 characters are not part of the current PRIM release.")

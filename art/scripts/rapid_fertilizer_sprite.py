"""Generate Relict's original fertilizer icon; no Education Edition image is used."""
from pathlib import Path
import struct
import zlib

PIXELS = (
    "................",
    "........z.......",
    ".......zz..z....",
    "......zgz.zz....",
    "......zgzgz.....",
    "....wwzgzzww....",
    "....dltggtld....",
    ".....dttttd.....",
    "....dtlllwtd....",
    "...dtlwwwwttd...",
    "...dltwgwwttd...",
    "...dltgggtttd...",
    "...dttgtlttdd...",
    "....ddtttddd....",
    ".....ddddd......",
    "................",
)
PALETTE = {
    ".": (0, 0, 0, 0),
    "z": (32, 83, 53, 255),
    "g": (127, 194, 76, 255),
    "d": (72, 43, 37, 255),
    "t": (152, 94, 61, 255),
    "l": (199, 138, 85, 255),
    "w": (244, 213, 149, 255),
}


def chunk(kind, payload):
    return struct.pack(">I", len(payload)) + kind + payload + struct.pack(">I", zlib.crc32(kind + payload))


def main():
    assert len(PIXELS) == 16 and all(len(row) == 16 for row in PIXELS)
    rows = b"".join(b"\0" + b"".join(bytes(PALETTE[pixel]) for pixel in row) for row in PIXELS)
    png = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b""))
    repo = Path(__file__).resolve().parents[2]
    (repo / "src/main/resources/assets/relict/textures/item/rapid_fertilizer.png").write_bytes(png)


if __name__ == "__main__":
    main()

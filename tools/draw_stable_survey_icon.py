"""Draw Relict's original 8x8 barn-and-stall survey glyph. Standard library only."""
from pathlib import Path
import struct
import zlib

art = ("...##...", "..#++#..", ".#++++#.", "########", ".#+oo+#.", ".#+oo+#.", ".#+oo+#.", ".######.")
colors = {".":(0,0,0,0), "#":(45,29,24,255), "+":(181,122,70,255), "o":(229,198,117,255)}
def chunk(kind, data):
    return struct.pack(">I",len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
pixels = b"".join(b"\0" + bytes(c for i in row for c in colors[i]) for row in art)
out = Path(__file__).resolve().parents[1] / "src/main/resources/assets/relict/textures/map/decorations/survey_abandoned_stable.png"
out.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR",struct.pack(">IIBBBBB",8,8,8,6,0,0,0))
                + chunk(b"IDAT",zlib.compress(pixels,9)) + chunk(b"IEND",b""))

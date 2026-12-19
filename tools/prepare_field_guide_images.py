"""Pad book illustrations to Patchouli 1.21.1's 256² atlas, active corner 200².

Run after an art generator. Small specimen icons are centred and enlarged using
nearest neighbours to keep them sharp. Existing padded images are left intact.
"""
from pathlib import Path
import json
from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets"
source = ROOT / "relict/patchouli_books/field_guide"
found = set()
for entry in source.glob("*/entries/**/*.json"):
    for page in json.loads(entry.read_text(encoding="utf-8"))["pages"]:
        if isinstance(page,dict) and page.get("type")=="patchouli:image":
            found.update(page["images"])
for rid in sorted(found):
    namespace,path = rid.split(":",1)
    image_file = ROOT / namespace / path
    with Image.open(image_file) as read:
        img = read.convert("RGBA")
    if img.size == (256,256):
        assert img.crop((200,0,256,256)).getbbox() is None, rid
        assert img.crop((0,200,200,256)).getbbox() is None, rid
        continue
    side = max(img.size)
    factor = 2 if side<=64 else min(1,200/side)
    if factor != 1:
        img = img.resize(tuple(round(n*factor) for n in img.size), Image.Resampling.NEAREST)
    padded=Image.new("RGBA",(256,256))
    padded.paste(img,((200-img.width)//2,(200-img.height)//2))
    padded.save(image_file)
print(f"Patchouli 1.21.1 image canvas checked: {len(found)}")

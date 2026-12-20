"""Compare v101 Moai silhouettes and potato pedestal with the original Git baseline."""
import argparse
import io
import json
import subprocess
import zipfile
from pathlib import Path
from PIL import Image,ImageDraw
from generate_v101_relic_skins import ASSETS,TEX,SPEC,SIDES,slot,faces,plane

cli=argparse.ArgumentParser()
cli.add_argument("--base",default="5656062")
cli.add_argument("--snapshot",type=Path)
cli.add_argument("--pedestal-preview",type=Path)
args=cli.parse_args()
def previous(p):return subprocess.check_output(["git","show",f"{args.base}:{p}"])
def shape(d):return [(e["from"],e["to"],e.get("rotation"),set(e["faces"])) for e in d["elements"]]
checked=0
for key in SPEC:
    model=ASSETS/f"models/block/{key}.json"
    now=json.loads(model.read_text())
    before=json.loads(previous(model))
    assert shape(now)==shape(before) and now["display"]==before["display"],key
    atlas=Image.open(TEX/f"{key}_skin.png").convert("RGBA")
    assert atlas.size==(64,64)
    for e in now["elements"]:
        corners=faces(e["from"],e["to"])
        for side, f in e["faces"].items():
            a,b=slot(side)
            u,v=plane(side,corners[side][0])
            U,V=plane(side,corners[side][2])
            assert f["texture"]=="#skin" and f["uv"]==[round(i/4,5) for i in (a+u,b+v,a+U,b+V)]
            assert atlas.crop((int(a+u),int(b+v),int(a+U+.99999),int(b+V+.99999))).getextrema()[3]==(255,255)
            checked+=1
    for type_ in ["models/item","blockstates"]:
        untouched=ASSETS/f"{type_}/{key}.json"
        assert untouched.read_bytes()==previous(untouched)
ped=ASSETS/"models/block/potato_pedestal.json"
now=json.loads(ped.read_text())
old=json.loads(previous(ped))
assert shape(old)==shape(now) and now["textures"]==old["textures"] and now.get("display")==old.get("display")
assert now["render_type"]=="minecraft:cutout" and not now["ambientocclusion"]
assert all("cullface" not in f for f in now["elements"][-1]["faces"].values())
assert old["elements"][:-1]==now["elements"][:-1]
ped_png=TEX/"pedestal.png"
blob=ped_png.read_bytes()
assert blob==previous(ped_png)
if args.snapshot:
    with zipfile.ZipFile(args.snapshot) as jar:
        assert blob==jar.read("assets/minecraft/textures/block/pedestal.png")
img=Image.open(io.BytesIO(blob)).convert("RGBA")
ornament=img.crop((0,0,16,16))
base=img.crop((16,16,32,32))
assert ornament.getchannel("A").histogram()[0]==148
assert base.getchannel("A").getextrema()==(255,255)
if args.pedestal_preview:
    alpha=ornament.getchannel("A")
    composed=Image.composite(ornament,base,alpha)
    assert all(composed.getpixel((x,y))==base.getpixel((x,y)) for x in range(16) for y in range(16) if not alpha.getpixel((x,y)))
    proof=Image.new("RGB",(350,142),"#29333c")
    draw=ImageDraw.Draw(proof)
    draw.text((8,6),"Pedestal alpha proof - not a Minecraft screenshot",fill="white")
    for x,name,layer in [(8,"Opaque cap",base),(120,"148 transparent px",ornament),(232,"Cutout result",composed)]:
        draw.text((x,126),name,fill="white")
        resized=layer.resize((96,96),Image.Resampling.NEAREST)
        proof.paste(resized,(x,23),resized)
    proof.save(args.pedestal_preview)
print(f"Checked 4 unchanged silhouettes, {checked} opaque atlas faces, pedestal alpha/culling, and unchanged block/item orientation.")

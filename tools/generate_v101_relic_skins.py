"""Rebuild the original Relict art and verify it; optional offline PNG proof sheet."""
import argparse
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ASSETS = Path("src/main/resources/assets/relict")
TEX = ASSETS / "textures/block/potato_island"
SIDES = ("north", "east", "south", "west", "up", "down")
SPEC = {
    "potato_moai": ("potato_peels_block", "#574024 #886438 #ae8245 #cca363 #e0bc7d"),
    "corrupted_potato_moai": ("corrupted_potato_peels_block", "#292a27 #484735 #626047 #84845d #a2a171"),
    "baked_potato_moai": ("baked_potato_bricks", "#4a2820 #75412d #9e633c #bf8956 #dba76b"),
    "golden_potato_moai": ("pedestal", "#59401c #916525 #b98b35 #ddb14e #f5d77b"),
}
SHIFTS = {"north": 0, "east": 0, "south": -1, "west": 0, "up": 1, "down": -1}


def faces(p, q):
    x, y, z = p
    X, Y, Z = q
    return {
        "north": ((X,Y,z),(x,Y,z),(x,y,z),(X,y,z)),
        "east": ((X,Y,Z),(X,Y,z),(X,y,z),(X,y,Z)),
        "south": ((x,Y,Z),(X,Y,Z),(X,y,Z),(x,y,Z)),
        "west": ((x,Y,z),(x,Y,Z),(x,y,Z),(x,y,z)),
        "up": ((x,Y,z),(X,Y,z),(X,Y,Z),(x,Y,Z)),
        "down": ((x,y,Z),(X,y,Z),(X,y,z),(x,y,z)),
    }


def plane(side, xyz):
    x, y, z = xyz
    return {"north": (16-x,16-y), "south": (x,16-y), "east": (16-z,16-y),
            "west": (z,16-y), "up": (x,z), "down": (x,16-z)}[side]


def slot(side):
    i = SIDES.index(side)
    return (2+20*(i%3), 2+20*(i//3))


def make_atlas(source, colors):
    from PIL.ImageColor import getrgb
    palette = [getrgb(c) for c in colors.split()]
    material = Image.open(TEX/f"{source}.png").convert("RGBA")
    out = Image.new("RGBA",(64,64))
    for side in SIDES:
        a,b = slot(side)
        for yy in range(-2,18):
            for xx in range(-2,18):
                x,y = max(0,min(15,xx)),max(0,min(15,yy))
                r,g,bl,alpha = material.getpixel((x,y if side!="up" or source!="pedestal" else y+16))
                lum = (3*r+6*g+bl)//10 if alpha else 125
                tone = 2 + (-1 if lum<85 else 1 if lum>165 else 0) + SHIFTS[side]
                if side in SIDES[:4]:
                    if y>=13: tone-=1                 # shared base wraps around all sides
                    if y in (2,3): tone+=1            # forehead/crown band wraps too
                    if side=="north":
                        if y==5 and x in (5,6,9,10): tone=0
                        if y==4 and x in (5,6,9,10): tone+=1
                        if y in (5,6,7) and x==7: tone+=1
                        if y==8 and 6<=x<=9: tone-=1
                    if side in ("east","west") and y in (5,6) and x in (6,7,8): tone-=1
                out.putpixel((a+xx,b+yy),(*palette[max(0,min(4,tone))],255))
    return out


def rebuild(key, source, palette):
    model = ASSETS/f"models/block/{key}.json"
    d = json.loads(model.read_text())
    dimensions = [(e["from"],e["to"],e.get("rotation"),set(e["faces"])) for e in d["elements"]]
    atlas = make_atlas(source,palette)
    atlas.save(TEX/f"{key}_skin.png")
    d["textures"] = {"skin":f"relict:block/potato_island/{key}_skin","particle":"#skin"}
    for e in d["elements"]:
        corners = faces(e["from"],e["to"])
        for side, face in e["faces"].items():
            a,b = slot(side)
            u,v = plane(side,corners[side][0])
            U,V = plane(side,corners[side][2])
            face.update(texture="#skin",uv=[round(c/4,5) for c in (a+u,b+v,a+U,b+V)])
            face.pop("rotation",None)
    assert dimensions == [(e["from"],e["to"],e.get("rotation"),set(e["faces"])) for e in d["elements"]]
    model.write_text(json.dumps(d,indent=2)+"\n")
    bb = Path(f"art/models/{key}.bbmodel")
    data = json.loads(bb.read_text())
    data["resolution"] = {"width":64, "height":64}
    old = data["textures"][0]
    old.update(name=f"{key}_skin.png",id="0",namespace="relict",folder="block/potato_island",
               path=f"../../{TEX}/{key}_skin.png",relative_path=f"../../{TEX}/{key}_skin.png")
    data["textures"]=[old]
    assert len(data["elements"])==len(d["elements"])
    for e, runtime in zip(data["elements"],d["elements"]):
        assert e["from"]==runtime["from"] and e["to"]==runtime["to"]
        for side,v in e["faces"].items():
            v.update(texture=0,uv=[coord*4 for coord in runtime["faces"][side]["uv"]])
            v.pop("rotation",None)
    bb.write_text(json.dumps(data,indent=2)+"\n")
    return d,atlas


def glove():
    rows = [
        "................",
        "......Ho........",
        "...Ho.ls.Ho.....",
        "...ls.ls.ls.....",
        "...ls.ls.ls.Ho..",
        "...ls.ls.ls.ls..",
        "...lsslslsl.ls..",
        "...olllllllls...",
        "...ollllllss.sH.",
        "...olllllsssslso",
        "....olllsslslsso",
        "....oollllllsoo.",
        ".....occcccsso..",
        ".....ocHccsso...",
        ".....oosssso....",
        "................",
    ]
    colors = {".":"#00000000","H":"#e4b37a","l":"#ad724c","s":"#724633","o":"#382828","c":"#546555"}
    from PIL.ImageColor import getcolor
    out = Image.new("RGBA",(16,16))
    for y,row in enumerate(rows):
        assert len(row)==16
        for x,p in enumerate(row):out.putpixel((x,y),getcolor(colors[p],"RGBA"))
    # Four narrow fingers along the top edge and a separate thumb/joint at the right.
    for x,y in ((3,2),(6,1),(9,2),(12,4),(14,8)):
        assert out.getpixel((x,y))[3] and not out.getpixel((x,y-1))[3]
    out.save(ASSETS/"textures/item/handling_glove.png")
    return out


def preview(model, atlas, degrees, elevation=25):
    angle = math.radians(degrees)
    c,s=math.cos(angle),math.sin(angle)
    tilt=math.radians(elevation)
    h,k=math.cos(tilt),math.sin(tilt)
    def point(pos):
        x,y,z=(p-8 for p in pos)
        u,v=x*c+z*s,-x*s+z*c
        return (64+7*u,67+7*(-y*h-v*k),-v*h+y*k)
    out = Image.new("RGB",(128,128),"#29333c")
    draw=ImageDraw.Draw(out)
    polygons=[]
    for element in model["elements"]:
        cube=faces(element["from"],element["to"])
        for side,face in element["faces"].items():
            A,B,C,D=map(point,cube[side])
            if (B[0]-A[0])*(D[1]-A[1])-(B[1]-A[1])*(D[0]-A[0])>=0: continue
            u,v,U,V=(f*4 for f in face["uv"])
            nx,ny=max(1,math.ceil(U-u)),max(1,math.ceil(V-v))
            def edge(i,j):
                return tuple(a+(b-a)*i+(d-a)*j for a,b,d in zip(A,B,D))
            for i in range(nx):
                for j in range(ny):
                    points=[edge(ix/nx,jy/ny) for ix,jy in ((i,j),(i+1,j),(i+1,j+1),(i,j+1))]
                    rgb=atlas.getpixel((int(u+(U-u)*(i+.5)/nx),int(v+(V-v)*(j+.5)/ny)))[:3]
                    polygons.append((sum(p[2] for p in points),[p[:2] for p in points],rgb))
    for _,poly,rgb in sorted(polygons): draw.polygon(poly,fill=rgb)
    return out


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--preview",type=Path)
    args=parser.parse_args()
    art=[(key,*rebuild(key,*parameters)) for key,parameters in SPEC.items()]
    hand=glove()
    if args.preview:
        out=Image.new("RGB",(800,610),"#29333c")
        draw=ImageDraw.Draw(out)
        draw.text((12,7),"Relict v101 - offline model proof; not a Minecraft screenshot",fill="white")
        angles=[("GUI-like",153),("Held-like",-28),("N",161),("E",251),("S",341),("W",71)]
        for j,(label,_) in enumerate(angles):draw.text((12+128*j,25),label,fill="white")
        for i,(name,model,atlas) in enumerate(art):
            for j,(_,ang) in enumerate(angles):out.paste(preview(model,atlas,ang),(128*j,42+i*133))
            draw.text((8,46+i*133),name,fill="white")
        out.paste(hand.resize((32,32),Image.Resampling.NEAREST),(16,576),hand.resize((32,32),Image.Resampling.NEAREST))
        draw.text((54,580),"Handling glove (2x proof)",fill="white")
        out.save(args.preview)


if __name__=="__main__":
    main()

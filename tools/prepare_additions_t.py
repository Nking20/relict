"""Native-grid additions, editable models and four-view previews; --install after review.

Local Mojang Java 1.0 boat/TNT textures; b1.8.1 cow UV adapted to a yellow
coat. Moobloom is an independent concept-based reconstruction, not a ripped
Friends & Foes/Minecraft Earth texture. No global pixel-tool settings changed.
"""
import argparse
import base64
import importlib.util
import io
import json
import math
import shutil
import uuid
from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageChops, ImageDraw
from prepare_beta_life_k import COW

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build/tmp/additions-t-preview"
ASSETS = ROOT / "src/main/resources/assets/relict"
DATA = ROOT / "src/main/resources/data/relict"
OUT.mkdir(parents=True, exist_ok=True)


def read(p):
    return json.loads(p.read_text(encoding="utf-8"))


def write(p, value):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def tnt_art():
    palette = {"g": "#4e7950", "h": "#698e50", "s": "#304c38", "d": "#25332c",
               "w": "#e8dec5", "i": "#bdc8bc", "b": "#695039", "o": "#b8904a"}
    candidates = []
    for index, label in enumerate(["白带铁镐", "交叉束带", "木匣矿标", "双带矿钻"]):
        pixels = [[("h" if x % 4 == 0 else "s" if x % 4 == 3 else "g") for x in range(16)] for y in range(16)]
        if index == 0:
            for y in range(5, 12):
                pixels[y] = list("w" * 16)
            for x in range(4, 12):
                pixels[6][x] = "d";pixels[7][x] = "i"
            for k in range(5):
                pixels[8+k][9-k] = "b"
            pixels[8][11] = "i"
        elif index == 1:
            for y in range(16):
                for x in range(16):
                    if abs(x-y)<2 or abs(x+y-15)<2:pixels[y][x]="d"
            for y in range(5, 11):
                for x in range(5, 11):pixels[y][x]="w"
            for y,x in [(6,7),(7,6),(7,7),(7,8),(8,7),(8,8),(9,8)]:pixels[y][x]="o"
        elif index == 2:
            for y in range(16):
                for x in range(16):
                    if x in (0,1,14,15) or y in (1,2,13,14):pixels[y][x]="b"
            for y in range(5, 11):
                for x in range(4, 12):pixels[y][x]="s" if (x+y)%3 else "i"
        else:
            for y in (2,3,12,13):pixels[y]=list("d"*16)
            for y in range(5, 11):
                for x in range(6, 10):pixels[y][x]="w"
            for y in range(6, 10):pixels[y][7]="o"
            pixels[10][7]="d"
        candidates.append({"id": f"candidate_{index+1}", "label": label,
                           "design": label, "pixels": ["".join(row) for row in pixels]})
    recipe = {"name": "矿掘 TNT", "kind": "block", "size": 16,
              "brief": "旧式炸药筒；原生16像素、绿色筒体、可辨认的采矿标记，不使用现代机械装饰。",
              "palette": palette, "candidates": candidates}
    recipe_path = OUT / "mining-tnt.recipe.json"
    write(recipe_path, recipe)
    spec = importlib.util.spec_from_file_location("pixel_workbench", "C:/Users/潘迈杰/.codex/tools/minecraft-pixel-workbench/scripts/workbench.py")
    wb = importlib.util.module_from_spec(spec);spec.loader.exec_module(wb)
    settings = wb.settings();settings["output_root"] = str(ROOT / "art/texture-lab")
    wb.settings = lambda: settings
    destination = ROOT / "art/texture-lab/additions-t-tnt"
    if not destination.exists():wb.render(recipe_path, destination, "blockpixel")
    assert all(c["technical_pass"] for c in read(destination / "audit.json")["candidates"])
    write(destination / "selection.json", {"candidate": 1, "selected_by": "Codex",
          "reason": "保留经典炸药白色腰封与竖向药筒，铁镐轮廓比矿石斑点更易辨识。",
          "integration_target": "assets/relict/textures/block/mining_tnt_side.png"})
    return Image.open(destination / "candidate_1.png").convert("RGBA")


def faces(origin, size, uv):
    x,y,z=origin;w,h,d=size;u,v=uv
    return [
        ([(x,y,z),(x+w,y,z),(x+w,y+h,z),(x,y+h,z)], [u+d,v+d,u+d+w,v+d+h]),
        ([(x+w,y,z+d),(x,y,z+d),(x,y+h,z+d),(x+w,y+h,z+d)], [u+2*d+w,v+d,u+2*d+2*w,v+d+h]),
        ([(x,y,z+d),(x,y,z),(x,y+h,z),(x,y+h,z+d)], [u,v+d,u+d,v+d+h]),
        ([(x+w,y,z),(x+w,y,z+d),(x+w,y+h,z+d),(x+w,y+h,z)], [u+d+w,v+d,u+2*d+w,v+d+h]),
        ([(x,y,z+d),(x+w,y,z+d),(x+w,y,z),(x,y,z)], [u+d,v,u+d+w,v+d]),
        ([(x,y+h,z),(x+w,y+h,z),(x+w,y+h,z+d),(x,y+h,z+d)], [u+d+w,v,u+d+2*w,v+d])]


def transform(p, pivot, rx, ry):
    x,y,z=p;rx,ry=map(math.radians,(rx,ry))
    y,z=y*math.cos(rx)-z*math.sin(rx),y*math.sin(rx)+z*math.cos(rx)
    x,z=x*math.cos(ry)+z*math.sin(ry),-x*math.sin(ry)+z*math.cos(ry)
    return x+pivot[0],y+pivot[1],z+pivot[2]


def preview(boxes, textures, yaw):
    polygons=[];angle=math.radians(yaw)
    def project(p):
        x,y,z=p;depth=x*math.sin(angle)+z*math.cos(angle)
        return (x*math.cos(angle)-z*math.sin(angle),y*.94-depth*.34),depth+y*.1
    for name,uv,origin,size,pivot,rx,ry,texture in boxes:
        if name.startswith("flower"):
            verts=[(-size[0]/2,0,0),(size[0]/2,0,0),(size[0]/2,-size[1],0),(-size[0]/2,-size[1],0)]
            surfaces=[(verts,[0,16,16,0])]
        else:surfaces=faces(origin,size,uv)
        for verts,rect in surfaces:
            pairs=[project(transform(p,pivot,rx,ry)) for p in verts]
            polygons.append((sum(d for _,d in pairs)/4,[p for p,_ in pairs],rect,texture))
    all_points=[p for _,quad,_,_ in polygons for p in quad]
    lo=[min(p[i] for p in all_points) for i in (0,1)];hi=[max(p[i] for p in all_points) for i in (0,1)]
    scale=min(260/(hi[i]-lo[i]) for i in (0,1));cx,cy=[(lo[i]+hi[i])/2 for i in (0,1)]
    frame=Image.new("RGBA",(320,320),(49,59,58,255))
    for _,points,rect,texture in sorted(polygons,reverse=True,key=lambda p:p[0]):
        pts=[(160+(x-cx)*scale,160+(y-cy)*scale) for x,y in points]
        (x0,y0),(x1,y1),(x2,y2)=pts[:3];det=x0*(y1-y2)+x1*(y2-y0)+x2*(y0-y1)
        if abs(det)<.01:continue
        def solve(q0,q1,q2):
            return ((q0*(y1-y2)+q1*(y2-y0)+q2*(y0-y1))/det,
                    (q0*(x2-x1)+q1*(x0-x2)+q2*(x1-x0))/det,
                    (q0*(x1*y2-x2*y1)+q1*(x2*y0-x0*y2)+q2*(x0*y1-x1*y0))/det)
        u,v,u2,v2=rect;coefficients=solve(u,u2,u2)+solve(v,v,v2)
        face=textures[texture].transform(frame.size,Image.Transform.AFFINE,coefficients,resample=Image.Resampling.NEAREST)
        mask=Image.new("L",frame.size);ImageDraw.Draw(mask).polygon(pts,fill=255)
        frame.paste(face,(0,0),ImageChops.darker(mask,face.getchannel("A")))
    return frame


def model(name, boxes, textures):
    elements=[];groups=[]
    for part,uv,origin,size,pivot,rx,ry,texture in boxes:
        ident=str(uuid.uuid5(uuid.NAMESPACE_URL,name+part));low=[pivot[0]+origin[0],24-pivot[1]-origin[1]-size[1],pivot[2]+origin[2]]
        face_data={key:{"uv":rect,"texture":texture} for key,(_,rect) in zip(["north","south","west","east","up","down"],faces(origin,size,uv))}
        if part.startswith("flower"):face_data={key:{"uv":[0,0,16,16],"texture":texture} for key in ("north","south")}
        elements.append({"name":part,"uuid":ident,"from":low,"to":[low[i]+size[i] for i in range(3)],"box_uv":not part.startswith("flower"),"uv_offset":list(uv),"faces":face_data})
        groups.append({"name":part,"uuid":str(uuid.uuid5(uuid.NAMESPACE_URL,name+part+"group")),"origin":[pivot[0],24-pivot[1],pivot[2]],"rotation":[-rx,ry,0],"children":[ident]})
    skins=[]
    for i,texture in enumerate(textures):
        data=io.BytesIO();texture.save(data,format="PNG")
        skins.append({"name":name+str(i)+".png","id":str(i),"source":"data:image/png;base64,"+base64.b64encode(data.getvalue()).decode()})
    return {"meta":{"format_version":"4.10","model_format":"modded_entity","box_uv":True},"name":name,
            "resolution":{"width":textures[0].width,"height":textures[0].height},"elements":elements,"outliner":groups,"textures":skins}


def main(install):
    side=tnt_art()
    with ZipFile(ROOT / "build/tmp/official_old_textures/minecraft-1.0-client.jar") as jar:
        atlas=Image.open(io.BytesIO(jar.read("terrain.png"))).convert("RGBA")
        boat=Image.open(io.BytesIO(jar.read("item/boat.png"))).convert("RGBA")
        items=Image.open(io.BytesIO(jar.read("gui/items.png"))).convert("RGBA")
    assert boat.size==(64,32)
    boat.save(OUT/"classic_boat.png");items.crop((128,128,144,144)).save(OUT/"classic_boat_item.png")
    for name,tile in [("mining_tnt_top",(9,0)),("mining_tnt_bottom",(10,0))]:
        x,y=tile;image=atlas.crop((x*16,y*16,x*16+16,y*16+16))
        for py in range(16):
            for px in range(16):
                r,g,b,a=image.getpixel((px,py))
                if r>g*1.3:image.putpixel((px,py),(int(r*.4),int(r*.55),int(r*.35),a))
        image.save(OUT/(name+".png"))
    side.save(OUT/"mining_tnt_side.png")
    base=Image.open(ASSETS/"textures/entity/old_cow.png").convert("RGBA")
    skins=[]
    for candidate in range(4):
        skin=base.copy()
        for y in range(32):
            for x in range(64):
                r,g,b,a=base.getpixel((x,y))
                if not a:continue
                lum=(r+g+b)/3
                if 6<=x<14 and 6<=y<14 and lum<32:color=(37,30,18,a)
                elif max(r,g,b)-min(r,g,b)<23 and lum>75:color=(min(255,int(lum*.37+164)),min(255,int(lum*.37+155)),min(255,int(lum*.28+140)),a)
                elif r>g*1.18 and b>g*.9 and lum>85:color=(213,153,130,a)
                else:
                    t=min(1,lum/115);color=(int(192+t*61),int(141+t*72),int(23+t*47),a)
                skin.putpixel((x,y),color)
        if candidate:
            draw=ImageDraw.Draw(skin)
            for patch in [[(29,19,34,25),(46,16,51,20)],[(28,15,39,19),(51,22,61,28)],[(30,23,35,29),(42,19,48,23),(53,16,59,20)]][candidate-1]:draw.rectangle(patch,fill=(255,245,206,255))
        skin.save(OUT/f"moobloom-{candidate+1}.png");skins.append(skin)
    cow_boxes=[(n,uv,origin,size,pivot,rx,0,0) for n,uv,origin,size,pivot,rx in COW]
    for i,(pivot,height,width) in enumerate([((0,2,-4),10.4,9.36),((0,2,5.6),10.4,9.36),((0,0,-10.4),7.2,6.48)]):
        for plane in range(2):cow_boxes.append((f"flower_{i}_{plane}",(0,0),(-width/2,-height,0),(width,height,0),pivot,0,45+90*plane,1))
    flower=Image.open(ASSETS/"textures/block/dandelion.png").convert("RGBA")
    boat_boxes=[("bottom",(0,8),(-12,-8,-3),(24,16,4),(0,4,0),90,0,0),
                ("bow",(0,0),(-10,-7,-1),(20,6,2),(-11,4,0),0,270,0),
                ("stern",(0,0),(-10,-7,-1),(20,6,2),(11,4,0),0,90,0),
                ("port",(0,0),(-10,-7,-1),(20,6,2),(0,4,-9),0,180,0),
                ("starboard",(0,0),(-10,-7,-1),(20,6,2),(0,4,9),0,0,0)]
    for name,boxes,textures in [("moobloom",cow_boxes,[skins[0],flower]),("classic_boat",boat_boxes,[boat])]:
        write(OUT/(name+".bbmodel"),model(name,boxes,textures))
        sheet=Image.new("RGBA",(1280,345),(49,59,58,255));d=ImageDraw.Draw(sheet)
        for i,yaw in enumerate([0,90,180,270]):sheet.paste(preview(boxes,textures,yaw),(i*320,25));d.text((i*320+10,7),f"{name} / {yaw} deg",fill="white")
        sheet.save(OUT/(name+"-views.png"))
    comparisons=Image.new("RGBA",(1280,345),(49,59,58,255))
    for i,skin in enumerate(skins):comparisons.paste(preview(cow_boxes,[skin,flower],40),(i*320,25))
    comparisons.save(OUT/"moobloom-candidates.png")
    write(OUT/"selection.json",{"selected_by":"Codex","moobloom":1,"reason":"保留旧牛的斑块和面部，只换黄色/奶白配色；不增加杂乱的皮肤符号。"})
    if not install:
        print("T previews ready:",OUT);return

    for name in ["mining_tnt_top","mining_tnt_bottom","mining_tnt_side"]:shutil.copy2(OUT/(name+".png"),ASSETS/f"textures/block/{name}.png")
    shutil.copy2(OUT/"moobloom-1.png",ASSETS/"textures/entity/moobloom.png")
    shutil.copy2(OUT/"classic_boat.png",ASSETS/"textures/entity/classic_boat.png")
    shutil.copy2(OUT/"classic_boat_item.png",ASSETS/"textures/item/classic_boat.png")
    for name in ["moobloom","classic_boat"]:shutil.copy2(OUT/(name+".bbmodel"),ROOT/f"art/models/{name}.bbmodel")
    write(ASSETS/"blockstates/mining_tnt.json",{"variants":{"":{"model":"relict:block/mining_tnt"}}})
    write(ASSETS/"models/block/mining_tnt.json",{"parent":"minecraft:block/cube_bottom_top","textures":{"top":"relict:block/mining_tnt_top","bottom":"relict:block/mining_tnt_bottom","side":"relict:block/mining_tnt_side"}})
    write(ASSETS/"models/item/mining_tnt.json",{"parent":"relict:block/mining_tnt"})
    write(ASSETS/"models/item/classic_boat.json",{"parent":"minecraft:item/generated","textures":{"layer0":"relict:item/classic_boat"}})
    write(ASSETS/"models/item/moobloom_spawn_egg.json",{"parent":"minecraft:item/template_spawn_egg"})
    write(DATA/"recipe/mining_tnt.json",{"type":"minecraft:crafting_shaped","category":"misc","pattern":[" I ","STS"," I "],"key":{"I":{"item":"relict:iron_ingot"},"S":{"item":"minecraft:string"},"T":{"item":"relict:classic_tnt"}},"result":{"id":"relict:mining_tnt","count":1}})
    write(DATA/"recipe/classic_boat.json",{"type":"minecraft:crafting_shaped","category":"misc","pattern":["P P","PPP"],"key":{"P":{"item":"relict:oak_planks"}},"result":{"id":"relict:classic_boat","count":1}})
    write(DATA/"loot_table/blocks/mining_tnt.json",{"type":"minecraft:block","pools":[{"rolls":1,"entries":[{"type":"minecraft:item","name":"relict:mining_tnt"}]}]})
    write(DATA/"loot_table/entities/moobloom.json",read(DATA/"loot_table/entities/old_cow.json"))
    for name in ["old_plains","old_forest","old_birch_forest"]:
        p=DATA/f"worldgen/biome/{name}.json";biome=read(p)
        biome["spawners"]["creature"]=[s for s in biome["spawners"]["creature"] if s["type"]!="relict:moobloom"]+[{"type":"relict:moobloom","weight":2,"minCount":1,"maxCount":2}]
        biome["spawn_costs"]["relict:moobloom"]={"energy_budget":.455,"charge":1.0};write(p,biome)
    allowed=["relict:"+n for n in ["old_plains","old_forest","old_birch_forest","old_snowy_plains"]]
    for name,grave,spacing,separation,salt in [("old_grave",True,20,8,766531),("abandoned_house",False,24,10,766532)]:
        write(DATA/f"worldgen/structure/{name}.json",{"type":"relict:old_ruin","grave":grave,"biomes":allowed,"step":"surface_structures","spawn_overrides":{},"terrain_adaptation":"none"})
        write(DATA/f"worldgen/structure_set/{name}s.json",{"structures":[{"structure":"relict:"+name,"weight":1}],"placement":{"type":"minecraft:random_spread","spacing":spacing,"separation":separation,"salt":salt,"exclusion_zone":{"other_set":"relict:old_villages","chunk_count":4}}})
    labels={"block.relict.mining_tnt":("矿掘TNT","Mining TNT"),"entity.relict.mining_tnt":("矿掘TNT","Mining TNT"),"entity.relict.moobloom":("哞花","Moobloom"),"item.relict.moobloom_spawn_egg":("哞花刷怪蛋","Moobloom Spawn Egg"),"entity.relict.classic_boat":("PRIM橡木船","PRIM Oak Boat"),"item.relict.classic_boat":("PRIM橡木船","PRIM Oak Boat"),"structure.relict.old_grave":("苔石坟墓","Mossy Grave"),"structure.relict.abandoned_house":("破旧屋子","Abandoned House")}
    for index,locale in enumerate(["zh_cn","en_us"]):
        p=ASSETS/f"lang/{locale}.json";language=read(p);language.update({k:v[index] for k,v in labels.items()});write(p,language)
    print("T installed independent TNT, flower cow, single-seat boat and two old-world ruins; previews/recipes retained.")


if __name__=="__main__":
    parser=argparse.ArgumentParser();parser.add_argument("--install",action="store_true")
    main(parser.parse_args().install)

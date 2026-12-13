"""Adapt pre-upgraded tutorial-world structure NBT and render local section previews."""
import argparse
from collections import Counter, deque
from copy import deepcopy
import gzip
import hashlib
import html
import io
import json
from pathlib import Path

import nbtlib as nbt
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent
SOURCE = ROOT.parent
AIR = {"air", "cave_air", "void_air"}
FLUID = {"water", "lava", "bubble_column"}
TERRAIN = set(("stone dirt grass_block coarse_dirt podzol mud sand red_sand sandstone gravel clay granite "
               "diorite andesite bedrock deepslate tuff calcite infested_stone coal_ore iron_ore gold_ore "
               "diamond_ore redstone_ore lapis_ore emerald_ore").split())
PLANTS = set(("grass short_grass tall_grass fern large_fern dandelion poppy dead_bush sugar_cane vine "
              "seagrass tall_seagrass kelp kelp_plant lily_pad snow").split())
RELICT = {"stone", "cobblestone", "mossy_cobblestone", "oak_log", "oak_leaves", "oak_planks", "oak_stairs", "glass"}
CONTAINERS = {"chest", "trapped_chest", "barrel"}
MECHANICAL = set("lever redstone_wire repeater comparator piston sticky_piston piston_head moving_piston redstone_torch redstone_wall_torch".split())
DIRS = [(1,0,0), (-1,0,0), (0,1,0), (0,-1,0), (0,0,1), (0,0,-1)]
FACING = dict(zip(("east","west","up","down","south","north"), DIRS))


def add(a, b):
    return tuple(x+y for x,y in zip(a,b))


def sub(a, b):
    return tuple(x-y for x,y in zip(a,b))


def inside(p, box):
    return all(a <= x <= b for a,x,b in zip(box[0],p,box[1]))


def name(state):
    return str(state["Name"]).split(":")[-1]


def ivec(values):
    return nbt.List[nbt.Int](map(nbt.Int, values))


def load(path, origin):
    tag = nbt.load(path)
    cells = {add(tuple(map(int,b["pos"])),origin): (tag["palette"][int(b["state"])],b.get("nbt"))
             for b in tag["blocks"]}
    return int(tag["DataVersion"]), cells


def connected(seeds, domain):
    found = set(seeds) & domain
    pending = deque(found)
    while pending:
        current = pending.popleft()
        for offset in DIRS:
            p = add(current,offset)
            if p in domain and p not in found:
                found.add(p)
                pending.append(p)
    return found


def cavities(names, zones, allowed):
    selected = set()
    for lo, hi, start in zones:
        domain = {p for p,k in names.items() if k in allowed and inside(p,(lo,hi))}
        def distance(p):
            return sum((a-b)**2 for a,b in zip(p,start))
        if not domain or min(map(distance,domain)) > 9:
            raise ValueError(f"Interior seed missed the room at {start}")
        seed = min(domain,key=lambda p:(distance(p),p))
        selected |= connected([seed],domain)
    return selected


def loot(items):
    return nbt.List[nbt.Compound](nbt.Compound({"Slot":nbt.Byte(i),"id":nbt.String("minecraft:"+k),"count":nbt.Int(n)})
                                 for i,(k,n) in enumerate(items))


def adapt(profile, source, properties):
    names = {p:name(state) for p,(state,_) in source.items()}
    air = cavities(names,profile.get("air",[]),AIR)
    fluids = cavities(names,profile.get("fluid",[]),set(profile.get("fluid_names",[])))
    solid = {p for p,k in names.items() if k not in AIR | FLUID | TERRAIN | PLANTS
             and not k.endswith(("_sign","_wall_sign","_hanging_sign","_log","_leaves"))}
    if profile.get("keep_logs"):
        solid |= {p for p,k in names.items() if k.endswith("_log")}
    if "trunks" in profile:
        logs = {p for p,k in names.items() if k.endswith("_log")}
        leaves = {p for p,k in names.items() if k.endswith("_leaves")}
        own = connected(map(tuple,profile["trunks"]), logs)
        if not own:
            raise ValueError("Tree root misses source trunk")
        frontier, foliage = own, set()
        for _ in range(6):
            frontier = ({add(p,d) for p in frontier for d in DIRS} & leaves) - foliage
            foliage |= frontier
        solid |= own | foliage
    lining = {add(p,d) for p in air | fluids for d in DIRS if names.get(add(p,d)) in TERRAIN}
    if "foot" in profile:
        p = tuple(profile["foot"])
        if names.get(p) in TERRAIN:
            lining.add(p)
    # Keep original supports for hanging components and the wiring bed.
    for p in solid:
        state = source[p][0]
        props = state.get("Properties",{})
        k = names[p]
        support = None
        if k in {"ladder","wall_torch","redstone_wall_torch","lever","stone_button"} and props.get("face","wall") == "wall" and "facing" in props:
            support = sub(p,FACING[str(props["facing"])])
        elif k in MECHANICAL | {"torch"} or props.get("face") == "floor":
            support = add(p,(0,-1,0))
        if names.get(support) in TERRAIN:
            lining.add(support)
    supplies = {tuple(p):items for p,items in profile.get("loot",[])}
    actual = set()
    stripped = Counter()
    result = {}
    for p in sorted(solid | lining | air | fluids):
        state,tile = deepcopy(source[p])
        k = names[p]
        if k.endswith("_ore") or k == "infested_stone":
            state = nbt.Compound({"Name":nbt.String("minecraft:stone")})
        elif k.startswith("infested_"):
            state = nbt.Compound({"Name":nbt.String("minecraft:"+k.removeprefix("infested_"))})
        vanilla_id = str(state["Name"])
        for prop in list(state.get("Properties",{})):
            if prop not in properties[vanilla_id]:
                stripped[f"{vanilla_id}.{prop}"] += 1
                del state["Properties"][prop]
        if state.get("Properties") == {}:
            state.pop("Properties",None)
        if name(state) in RELICT:
            state["Name"] = nbt.String("relict:"+name(state))
        if k in CONTAINERS:
            if tile is None or p not in supplies:
                raise ValueError(f"{profile['id']} unexpected container {p}")
            for tag in ("LootTable","LootTableSeed","Lock","CustomName"):
                tile.pop(tag,None)
            tile["Items"] = loot(supplies[p])
            actual.add(p)
        elif tile and k == "spawner" and profile.get("spawner"):
            tile["SpawnData"] = nbt.Compound({"entity":nbt.Compound({"id":nbt.String(profile["spawner"])})})
            tile["SpawnPotentials"] = nbt.List[nbt.Compound]()
        elif tile and "Items" in tile:
            tile["Items"] = loot([])
        result[p] = state,tile
    assert actual == set(supplies), (profile["id"], actual)
    counts = Counter(name(s) for s,_ in result.values())
    assert all(counts[k] == n for k,n in profile.get("mechanism",{}).items()), (profile["id"],counts)
    return result, len(air), len(fluids), dict(stripped)


def save(path, cells, version):
    lo = tuple(min(p[i] for p in cells) for i in range(3))
    hi = tuple(max(p[i] for p in cells) for i in range(3))
    size = tuple(b-a+1 for a,b in zip(lo,hi))
    ids, palette, blocks = {}, nbt.List[nbt.Compound](), nbt.List[nbt.Compound]()
    for p,(state,tile) in cells.items():
        token = state.snbt(compact=True)
        if token not in ids:
            ids[token] = len(palette)
            palette.append(state)
        record = nbt.Compound({"pos":ivec(sub(p,lo)),"state":nbt.Int(ids[token])})
        if tile is not None:
            record["nbt"] = tile
        blocks.append(record)
    tag = nbt.File({"DataVersion":nbt.Int(version),"size":ivec(size),"palette":palette,"blocks":blocks,
                    "entities":nbt.List[nbt.Compound]()})
    buf = io.BytesIO()
    tag.write(buf)
    path.write_bytes(gzip.compress(buf.getvalue(),mtime=0))
    reopened_version, reopened = load(path,lo)
    assert version == reopened_version and set(reopened) == set(cells)
    for p, pair in cells.items():
        assert [n.snbt(compact=True) if n is not None else None for n in reopened[p]] == [
            n.snbt(compact=True) if n is not None else None for n in pair]
    return lo, hi, size


def openings(result, original, types):
    """Report missing neighbors of explicit air/fluid. The site must supply these faces."""
    faces = Counter()
    points = []
    for p,(state,_) in result.items():
        if name(state) not in types:
            continue
        for offset in DIRS:
            q = add(p,offset)
            if q in result:
                continue
            old = name(original[q][0]) if q in original else "outside_source"
            faces[old] += 1
            if len(points) < 12:
                points.append({"cell_xyz":p,"missing_xyz":q,"source_neighbor":old})
    return {"faces_by_source_neighbor":dict(faces),"sample":points}


def color(k):
    if k in AIR: return "#12202a"
    if k in FLUID: return "#c95b37" if k == "lava" else "#3a85aa"
    if k in CONTAINERS: return "#ffca66"
    if k in MECHANICAL: return "#e46b79"
    if k in {"spawner","cobweb","iron_bars"}: return "#b491d4"
    if k.endswith("_leaves") or k in PLANTS: return "#4f865e"
    if any(word in k for word in ("_log","planks","oak","spruce","jungle","ladder")): return "#be9264"
    if "torch" in k or k in {"glowstone","sea_lantern"}: return "#ffebb5"
    if k in {"grass_block","sand","dirt"}: return {"grass_block":"#637d42","sand":"#c5aa73","dirt":"#82664b"}[k]
    if k in TERRAIN: return "#52606b"
    return "#759580" if "mossy" in k else "#98acbc"


def preview(path, title, source, result, bounds, focus, layers, study):
    lo,hi = bounds
    scale = max(2,min(8,230//max(b-a+1 for a,b in zip(lo,hi))))
    width = max(180,(hi[0]-lo[0]+1)*scale+15,(hi[2]-lo[2]+1)*scale+15)
    height = max(96,max(hi[1]-lo[1]+1,hi[2]-lo[2]+1)*scale+50)
    image = Image.new("RGB",(width*4+32,height*2+153),"#1c2832")
    d = ImageDraw.Draw(image)
    font = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc",16)
    heading = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc",24)
    d.text((16,12),title+"  |  正交剖面",font=heading,fill="#f3f7fb")
    planes = [(1,layers[0],0,2),(1,layers[1],0,2),(0,focus[0],2,1),(2,focus[2],0,1)]
    for row,(label,cells) in enumerate((("原始选区",source),("地下研究选区" if study else "适配选区",result))):
        y0 = 63+row*(height+20)
        d.text((16,y0-19),label,font=font,fill="#d4e6f4")
        for column,(axis,plane,u,v) in enumerate(planes):
            x0 = 16+column*width
            d.text((x0,y0+2),f"{'XYZ'[axis]} = {plane}",font=font,fill="#c6d4de")
            for a in range(lo[u],hi[u]+1):
                for b in range(lo[v],hi[v]+1):
                    pos = [0,0,0]
                    pos[axis],pos[u],pos[v] = plane,a,b
                    pixel = cells.get(tuple(pos))
                    x = x0+(a-lo[u])*scale
                    y = y0+26+((hi[v]-b) if v==1 else (b-lo[v]))*scale
                    d.rectangle((x,y,x+scale-1,y+scale-1),fill=color(name(pixel[0])) if pixel else "#30404c")
    yy = image.height-37
    for i,(label,fill) in enumerate((("未写入","#30404c"),("空气","#12202a"),("水","#3a85aa"),
                                      ("木材","#be9264"),("宝箱","#ffca66"),("机关","#e46b79"))):
        x = 16+i*(image.width-20)//6
        d.rectangle((x,yy,x+11,yy+11),fill=fill)
        d.text((x+16,yy-4),label,font=font,fill="#d4e6f4")
    image.save(path)


def gallery(records):
    cards = []
    for r in records:
        link = f'<a href="{r["nbt"]}">下载研究 NBT</a>' if "nbt" in r else "地下截面研究"
        cards.append(f'<details><summary>{r["title"]} · TU{r["tu"]} · {r["pool"]} · {"×".join(map(str,r["size_xyz"]))}</summary>'
                     f'<p>{html.escape(r["environment"])} · 权重 {r["weight"]}</p><p>{html.escape(r["gameplay"])}</p>'
                     f'<p>{html.escape(r["issue"])}</p><p>{link}</p><a href="{r["preview"]}">'
                     f'<img loading="lazy" src="{r["preview"]}" alt="{r["title"]}的前后剖面"></a></details>')
    (ROOT/"index.html").write_text(
        '<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">'
        '<title>Relict 历史结构筛选</title><style>body{margin:30px auto;padding:0 18px;max-width:1060px;'
        'background:#162029;color:#e4edf2;font:16px system-ui}details{padding:13px 16px;margin:8px 0;'
        'background:#25333f;border-radius:6px}summary{font-weight:bold;cursor:pointer}a{color:#bce2ff}'
        'img{width:100%}</style><main><h1>Relict 历史结构筛选</h1><p>展开候选查看剖面、适用地形和待验证项。</p>'
        +"".join(cards)+"</main></html>\n",encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("upgraded",type=Path)
    args = parser.parse_args()
    sources = {r["id"]:r for r in json.loads((SOURCE/"catalog.json").read_text(encoding="utf-8"))}
    profile_list = json.loads((ROOT/"profiles.json").read_text(encoding="utf-8"))
    properties = {k:set(v.split(",")) for k,v in (s.split("\t") for s in
                  (args.upgraded/"states.tsv").read_text(encoding="utf-8").splitlines())}
    for d in ("templates","previews"):
        (ROOT/d).mkdir(exist_ok=True)
    records = []
    for profile in profile_list:
        original = sources[profile["id"]]
        filename = Path(original["nbt"]).name
        assert hashlib.sha256((SOURCE/original["nbt"]).read_bytes()).hexdigest() == original["sha256"]
        version,cells = load(args.upgraded/filename,original["min"])
        cropped = {p:pair for p,pair in cells.items() if inside(p,profile["crop"])}
        record = {**profile,"title":original["title"],"tu":original["tu"],"source_nbt":"../"+original["nbt"],
                  "source_sha256":original["sha256"],"source_size_xyz":original["size_xyz"],"data_version":version}
        study = profile["pool"] == "地下研究"
        if study:
            result = cropped
            record["size_xyz"] = [b-a+1 for a,b in zip(*profile["crop"])]
            bounds = original["min"],original["max"]
        else:
            result,air,fluid,stripped = adapt(profile,cropped,properties)
            path = ROOT/"templates"/filename
            lo,hi,size = save(path,result,version)
            record.update(nbt="templates/"+filename,min=lo,max=hi,size_xyz=size,writes=len(result),
                          explicit_air=air,explicit_fluid=fluid,stripped_properties=stripped,
                          materials=dict(Counter(str(s["Name"]) for s,_ in result.values())),
                          sha256=hashlib.sha256(path.read_bytes()).hexdigest())
            record["air_open_faces"] = openings(result,cells,AIR)
            record["fluid_open_faces"] = openings(result,cells,FLUID)
            record["anchors"] = [
                {"role":m["role"],"world_xyz":m["xyz"],"local_xyz":sub(m["xyz"],lo),
                 "state":str(result[tuple(m["xyz"])][0]["Name"])}
                for m in original["markers"] if tuple(m["xyz"]) in result
            ]
            assert len(record["anchors"]) == len(original["markers"]), (profile["id"],record["anchors"])
            bounds = original["min"],original["max"]
        image = ROOT/"previews"/(Path(filename).stem+".png")
        preview(image,record["title"],cells,result,bounds,profile.get("focus",original["anchor"]),profile["layers"],study)
        record["preview"] = "previews/"+image.name
        records.append(record)
        print(filename,record["size_xyz"],record.get("writes","study"),flush=True)
    (ROOT/"catalog.json").write_text(json.dumps(records,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
    gallery(records)


if __name__ == "__main__":
    main()

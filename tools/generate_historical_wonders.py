"""Generate original Relict landmark layouts and souvenir geometry (no asset downloads)."""
import argparse, gzip, json, math, struct
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
DATA=ROOT/'data/relict'
ART=ROOT/'assets/relict'
def js(path, obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n')
def num(n): return struct.pack('>i',n)
def string(s):
    x=s.encode()
    return struct.pack('>H',len(x))+x
def tag(t,k,v): return bytes([t])+string(k)+v
def li(kind, items): return bytes([kind])+num(len(items))+b''.join(items)
def comp(*fields): return b''.join(fields)+b'\0'

class Site:
    def __init__(self,x,y,z): self.size=(x,y,z);self.blocks={}
    def put(self,x,y,z,b):
        assert all(0<=v<d for v,d in zip((x,y,z),self.size)),(x,y,z)
        self.blocks[x,y,z]=b
    def box(self,x,y,z,X,Y,Z,b):
        for i in range(x,X+1):
            for j in range(y,Y+1):
                for k in range(z,Z+1):self.put(i,j,k,b)
    def save(self,key):
        p=DATA/'structure'/f'{key}.nbt'
        palette=sorted(set(self.blocks.values()))
        root=comp(tag(3,'DataVersion',num(3955)),tag(9,'size',li(3,[num(n) for n in self.size])),
          tag(9,'palette',li(10,[comp(tag(8,'Name',string(b))) for b in palette])),
          tag(9,'blocks',li(10,[comp(tag(9,'pos',li(3,[num(n) for n in pos])),tag(3,'state',num(palette.index(b))))
               for pos,b in sorted(self.blocks.items(),key=lambda n:(n[0][1],n[0][0],n[0][2]))])),
          tag(9,'entities',li(10,[])))
        p.write_bytes(gzip.compress(tag(10,'',root),mtime=0))
def ring(cx,cz,r,n):
    return [(round(cx+r*math.cos(2*math.pi*i/n)),round(cz+r*math.sin(2*math.pi*i/n))) for i in range(n)]
T='relict:stone'; P='relict:classic_stone_bricks'; S='relict:classic_sandstone'; A='minecraft:air'; C='relict:classic_cracked_stone_bricks'
def gobekli():
    s=Site(25,7,25)
    for cx,cz,r in [(8,10,7),(18,17,5)]:
        for x in range(cx-r,cx+r+1):
            for z in range(cz-r,cz+r+1):
                d=math.hypot(x-cx,z-cz)
                if d<=r:
                    s.put(x,0,z,T)
                    s.box(x,1,z,x,3,z,A)
                    if d>=r-1.4 and not (z>cz and abs(x-cx)<=1):
                        s.box(x,1,z,x,2+(d>r-.65),z,T)
        for x,z in ring(cx,cz,r-1,8)+[(cx-2,cz),(cx+2,cz)]:
            if z>cz and abs(x-cx)<=1:continue
            s.box(x,1,z,x,4,z,P)
            s.box(x-1,5,z,x+1,5,z,C)
    return s
def sunlight():
    s=Site(15,8,13)
    s.box(2,0,2,12,0,10,T)
    s.box(3,1,3,11,1,9,P)
    for x in (5,9):s.box(x,2,6,x,5,7,P)
    s.box(4,6,6,10,6,7,C)
    s.put(7,7,6,C)
    for x in [2,3,11,12]:s.put(x,1,10,T)
    for x in [2,3,12]:s.put(x,2,10,T)
    return s
def henge():
    s=Site(31,8,31)
    for i,(x,z) in enumerate(ring(15,15,12,16)):
        if i in (2,4,5,10,13):
            if i in (4,13):s.box(x-1,0,z,x+1,0,z,T)
            continue
        s.box(x,0,z,x,3,z,T)
    positions=ring(15,15,12,16)
    for i,j in [(0,1),(6,7),(8,9),(14,15)]:
        x,z=positions[i]; X,Z=positions[j]
        steps=max(abs(X-x),abs(Z-z))
        for step in range(steps+1):
            a=round(x+(X-x)*step/steps); b=round(z+(Z-z)*step/steps)
            s.put(a,4,b,P)
            # Fill the corner of a diagonal run; the edge must connect as stonework.
            if step and a!=prior[0] and b!=prior[1]:s.put(a,4,prior[1],P)
            prior=(a,b)
    for x,z,dx,dz,h in [(10,11,2,-2,5),(14,8,2,0,6),(19,9,2,2,5),(21,14,0,2,4),(9,15,0,2,4)]:
        s.box(x,0,z,x,h,z,P);s.box(x+dx,0,z+dz,x+dx,h,z+dz,T)
        for i in range(3):s.put(x+dx*i//2,h,z+dz*i//2,C)
    s.put(15,0,20,T);s.put(15,1,20,'relict:mini_stonehenge')
    return s
def obelisk():
    s=Site(9,12,9)
    s.box(1,0,1,7,0,7,'relict:classic_sandstone')
    s.box(2,1,2,6,1,6,S)
    s.box(3,2,3,5,2,5,'relict:classic_cut_sandstone')
    s.box(3,3,3,5,5,5,S)
    s.box(4,6,4,4,9,4,S)
    s.put(4,10,4,'relict:classic_chiseled_sandstone');s.put(4,11,4,'relict:classic_sandstone_slab')
    s.put(6,2,5,'relict:mini_obelisk')
    return s
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--placement-only", action="store_true", help="Keep the checked-in NBTs and model assets untouched")
placement_only = parser.parse_args().placement_only

for name,site,biomes,spacing,separation,salt,foundation in [
 ('gobekli_tepe',gobekli(),['old_plains','old_mountains'],23,10,81127831,2),
 ('tiwanaku_sun_gate',sunlight(),['old_mountains','old_plains'],21,9,81127853,0),
 ('stonehenge',henge(),['old_plains'],26,11,81127861,0),
 ('obelisk',obelisk(),['old_desert'],19,8,81127877,0)]:
    if not placement_only:
        site.save(name)
    js(DATA/'worldgen/structure'/f'{name}.json',dict(type='relict:tutorial_ruin',
       template=f'relict:{name}',site='upland_wonder' if 'old_mountains' in biomes else 'woods',foundation_layer=foundation,biomes=['relict:'+x for x in biomes],
       step='surface_structures',spawn_overrides={},terrain_adaptation='none'))
    js(DATA/'worldgen/structure_set'/f'{name}.json',dict(structures=[dict(structure='relict:'+name,weight=1)],
       placement=dict(type='minecraft:random_spread',spacing=spacing,separation=separation,salt=salt)))
MODEL_BOXES={
 'mini_obelisk':[(3,0,3,13,2,13),(5,2,5,11,4,11),(6,4,6,10,12,10),(7,12,7,9,15,9),(7.5,15,7.5,8.5,16,8.5)],
 'mini_stonehenge':[(2,0,2,14,1,14),(3,1,3,5,6,5),(7,1,2,9,6,4),(11,1,3,13,6,5),
 (2,1,7,4,6,9),(12,1,7,14,6,9),(3,1,11,5,6,13),(11,1,11,13,6,13),
 (3,6,3,9,7,5),(11,6,3,13,7,9),(2,6,7,4,7,13),(6,1,6,7,7,8),(9,1,6,10,7,8),(6,7,6,10,8,8),(7,1,12,10,2,13)]}
for name, boxes in (() if placement_only else MODEL_BOXES.items()):
    textures={'stone':'relict:block/classic_sandstone' if name.endswith('obelisk') else 'relict:block/stone',
              'cap':'relict:block/classic_cut_sandstone' if name.endswith('obelisk') else 'relict:block/classic_stone_bricks',
              'particle':'#stone'}
    js(ART/'models/block'/f'{name}.json',dict(parent='minecraft:block/block',textures=textures,
       elements=[{'from':b[:3],'to':b[3:],'faces':{d:{'texture':'#cap' if i%3==1 else '#stone'}
       for d in ['north','south','west','east','up','down']}} for i,b in enumerate(boxes)]))
    js(ART/'models/item'/f'{name}.json',dict(parent='relict:block/'+name))
    js(ART/'blockstates'/f'{name}.json',dict(variants={f'facing={d}':dict(model='relict:block/'+name,y=i*90)
       for i,d in enumerate(['north','east','south','west'])}))
    js(DATA/'loot_table/blocks'/f'{name}.json',dict(type='minecraft:block',pools=[dict(rolls=1,
       conditions=[dict(condition='minecraft:survives_explosion')],entries=[dict(type='minecraft:item',name='relict:'+name)])]))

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
    def __init__(self,x,y,z): self.size=(x,y,z);self.blocks={};self.block_entities={}
    def put(self,x,y,z,b):
        assert all(0<=v<d for v,d in zip((x,y,z),self.size)),(x,y,z)
        self.blocks[x,y,z]=b
        self.block_entities.pop((x,y,z),None)
    def box(self,x,y,z,X,Y,Z,b):
        for i in range(x,X+1):
            for j in range(y,Y+1):
                for k in range(z,Z+1):self.put(i,j,k,b)
    def save(self,key):
        p=DATA/'structure'/f'{key}.nbt'
        palette=sorted(set(self.blocks.values()))
        root=comp(tag(3,'DataVersion',num(3955)),tag(9,'size',li(3,[num(n) for n in self.size])),
          tag(9,'palette',li(10,[comp(tag(8,'Name',string(b))) for b in palette])),
          tag(9,'blocks',li(10,[comp(tag(9,'pos',li(3,[num(n) for n in pos])),tag(3,'state',num(palette.index(b))),
               *([tag(10,'nbt',self.block_entities[pos])] if pos in self.block_entities else []))
               for pos,b in sorted(self.blocks.items(),key=lambda n:(n[0][1],n[0][0],n[0][2]))])),
          tag(9,'entities',li(10,[])))
        p.write_bytes(gzip.compress(tag(10,'',root),mtime=0))
    def chest(self,x,y,z):
        self.put(x,y,z,'relict:classic_chest')
        self.block_entities[x,y,z]=comp(tag(8,'id',string('relict:classic_chest')),
            tag(8,'LootTable',string('relict:chests/historic_landmark')))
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

# Four compact, original interpretations of archaeological sites, not imported schematics.
COBBLE='relict:cobblestone'; MOSSY='relict:mossy_cobblestone'; GRASS='relict:grass_block'
DIRT='relict:dirt'; CUT='relict:classic_cut_sandstone'; CHISELED='relict:classic_chiseled_sandstone'
QUARTZ='relict:classic_quartz_block'; MOSSY_BRICKS='relict:classic_mossy_stone_bricks'

def newgrange():
    # The circular mound, low quartz front, kerbstones, passage and cruciform chamber.
    s=Site(31,10,31)
    cx,cz,radius=15,14,13
    for x in range(2,29):
        for z in range(1,28):
            distance=math.hypot(x-cx,z-cz)
            if distance>radius: continue
            height=1+round(7*math.sqrt(max(0,1-distance**2/radius**2)))
            s.put(x,0,z,T)
            for y in range(1,height):
                s.put(x,y,z,DIRT if y==height-1 else T)
            s.put(x,height,z,GRASS)
            if distance>=radius-1.25:
                s.put(x,1,z,COBBLE)
                if z>cz+5 and abs(x-cx)>2:
                    s.put(x,2,z,QUARTZ)
    # Contrasting entrance stones and a low lintel under the mound.
    for x in (12,18):
        s.box(x,1,25,x+1,3,27,COBBLE)
    s.box(12,4,25,19,4,26,T)
    for z in range(17,30):
        s.box(14,0,z,16,0,z,P)
        s.box(14,1,z,16,3,z,A)
        if z<=25:
            s.box(13,1,z,13,3,z,T)
            s.box(17,1,z,17,3,z,T)
            s.box(13,4,z,17,4,z,T)
    # Corbelled stone chamber and three side recesses, with an unobstructed floor.
    s.box(11,0,9,19,0,17,P)
    s.box(10,1,8,20,4,18,T)
    s.box(11,1,9,19,3,17,A)
    s.box(12,4,10,18,4,16,A)
    s.box(13,5,11,17,5,15,T)
    s.box(10,1,12,11,3,14,A)
    s.box(19,1,12,20,3,14,A)
    s.box(14,1,8,16,3,9,A)
    s.box(14,1,17,16,3,18,A)
    s.chest(15,1,9)
    return s

def petra():
    # A compact sandstone outcrop, resembling the famous carved Treasury façade.
    s=Site(37,26,19)
    s.box(2,0,1,34,0,17,S)
    for x in range(1,36):
        edge=min(x,36-x)
        height=min(25,12+edge*2+(x//4)%3)
        for y in range(1,height+1):
            front=6 if 6<=x<=30 else 7+(x+y//4)%3
            back=17-(1 if y>height-3 else 0)
            for z in range(front,back+1):
                s.put(x,y,z,CUT if (y%6==0 and z==front) else S)
    # Two stories on the central cliff face, with a recessed lower doorway.
    s.box(7,1,3,29,2,6,CUT)
    s.box(8,3,5,28,10,6,S)
    s.box(15,2,3,21,8,13,A)
    s.box(12,2,8,24,7,14,A)
    s.box(12,1,8,24,1,14,CUT)
    s.box(16,2,4,20,8,7,A)
    for x in (8,13,23,28):
        s.box(x-1,2,2,x+1,3,4,CUT)
        s.box(x,4,3,x,9,4,S)
        s.box(x-1,10,2,x+1,10,4,CHISELED)
    s.box(6,11,2,30,11,6,CUT)
    s.box(7,12,3,29,12,6,CHISELED)
    # Fragmented split pediment, upper side niches and central rotunda.
    for step in range(4):
        s.box(7+step,13+step,3,12+step,13+step,5,CUT)
        s.box(24-step,13+step,3,29-step,13+step,5,CUT)
    s.box(15,13,3,21,14,6,CUT)
    s.box(15,15,5,21,19,6,S)
    for x in (15,21):
        s.box(x,15,2,x,19,3,S)
        s.box(x-1,20,2,x+1,20,4,CHISELED)
    s.box(17,16,3,19,19,4,A)
    s.box(14,21,2,22,21,6,CUT)
    s.box(15,22,3,21,22,5,CUT)
    s.box(17,23,3,19,23,5,S)
    s.put(18,24,4,CHISELED)
    # Smaller rock-cut tombs flank the façade, with shallow chambers.
    for x in (3,32):
        s.box(x-1,1,6,x+1,5,10,A)
        s.box(x-2,1,5,x+2,1,9,CUT)
        s.box(x-2,6,5,x+2,6,8,CUT)
        s.box(x-1,7,6,x+1,7,7,S)
    s.chest(22,2,13)
    return s

def great_zimbabwe():
    # The Great Enclosure's curved dry-stone wall, narrow passage and conical tower.
    s=Site(37,13,29)
    cx,cz=18,14
    def masonry(x,y,z):
        if (x*7+z*11+y*13)%17==0: return MOSSY
        return T if y%3==0 else COBBLE
    for x in range(1,36):
        for z in range(1,28):
            d=math.hypot((x-cx)/16.5,(z-cz)/12.0)
            if d<=1.02: s.put(x,0,z,DIRT)
            entrance=z>cz+8 and 13<=x<=15
            if .80<=d<=1.0 and not entrance:
                height=5+round(math.sin((x+z)/5))+int(z<cz)
                for y in range(0,height+1):
                    s.put(x,y,z,masonry(x,y,z))
            if .59<=d<=.73 and z>=cz-2 and x>=cx+1 and not (z>cz+6 and x<=23):
                for y in range(0,4): s.put(x,y,z,masonry(x,y,z))
    # A tall tapering stone tower, distinct from the outer enclosure.
    for y in range(1,11):
        radius=max(1.25,4.5-y*.31)
        for x in range(21,30):
            for z in range(6,15):
                if math.hypot(x-25,z-10)<=radius:
                    s.put(x,y,z,T if y%3==0 else COBBLE)
    # Low circular hut foundations leave the centre an open courtyard.
    for hx,hz in ((10,9),(10,19),(19,19)):
        for x in range(hx-4,hx+5):
            for z in range(hz-4,hz+5):
                distance=math.hypot(x-hx,z-hz)
                if distance<=4: s.put(x,0,z,T)
                if 3<=distance<=4 and not (abs(x-hx)<=1 and z>hz):
                    s.box(x,1,z,x,2,z,masonry(x,1,z))
    s.box(17,1,14,17,2,14,A)
    s.chest(10,1,8)
    return s

def nan_madol():
    # Three stone islets with navigable water channels and a central walled court.
    s=Site(33,21,29)
    def masonry(x,y,z):
        if (x*9+z*7+y*3)%19==0: return MOSSY_BRICKS
        return T if (y%3)==0 else COBBLE
    for x0,z0,x1,z1,wall_height in ((2,3,11,12,3),(2,17,11,25,2),(16,3,30,25,5)):
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                if (x in (x0,x1) and z in (z0,z1)): continue
                edge=x in (x0,x1) or z in (z0,z1)
                for y in range(0,13):
                    s.put(x,y,z,masonry(x,y,z) if edge else T)
                s.put(x,12,z,P if not edge else T)
                # Wide openings face the channel; each wall is thick and horizontally banded.
                gate=((x==x0 and x0==16) or (x==x1 and x1==11)) and abs(z-(z0+z1)//2)<=1
                if edge and not gate:
                    height=wall_height-(1 if (x+z)%7==0 else 0)
                    for y in range(13,13+height): s.put(x,y,z,masonry(x,y,z))
                    if x0==16 and x in (16,30) and z%5==0:
                        s.put(x,13+height,z,T)
    # Stone burial enclosure in the main court, with a broken upper corner.
    for x in range(20,27):
        for z in range(10,18):
            edge=x in (20,26) or z in (10,17)
            if edge and not (z==10 and 22<=x<=24):
                height=3 if x+z<40 else 2
                for y in range(13,13+height): s.put(x,y,z,masonry(x,y,z))
    s.chest(23,13,15)
    return s

NEW_SITES=[
    ('newgrange',newgrange,['old_plains'],'woods',14,6,81127901,0),
    ('petra',petra,['old_desert'],'woods',15,7,81127907,0),
    ('great_zimbabwe',great_zimbabwe,['old_plains','old_forest'],'woods',15,7,81127913,0),
    ('nan_madol',nan_madol,['old_ocean','old_river'],'coastal_isle',12,5,81127919,11),
]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--placement-only", action="store_true", help="Keep the checked-in NBTs and model assets untouched")
parser.add_argument("--new-landmarks-only", action="store_true", help="Generate the four additional exploration landmarks only")
args=parser.parse_args()
placement_only = args.placement_only

for name,site,biomes,spacing,separation,salt,foundation in ([] if args.new_landmarks_only else [
 ('gobekli_tepe',gobekli(),['old_plains','old_mountains'],14,6,81127831,2),
 ('tiwanaku_sun_gate',sunlight(),['old_mountains','old_plains'],13,5,81127853,0),
 ('stonehenge',henge(),['old_plains'],16,7,81127861,0),
 ('obelisk',obelisk(),['old_desert'],12,5,81127877,0)]):
    if not placement_only:
        site.save(name)
    js(DATA/'worldgen/structure'/f'{name}.json',dict(type='relict:tutorial_ruin',
       template=f'relict:{name}',site='upland_wonder' if 'old_mountains' in biomes else 'woods',foundation_layer=foundation,biomes=['relict:'+x for x in biomes],
       step='surface_structures',spawn_overrides={},terrain_adaptation='none'))
    js(DATA/'worldgen/structure_set'/f'{name}.json',dict(structures=[dict(structure='relict:'+name,weight=1)],
       placement=dict(type='minecraft:random_spread',spacing=spacing,separation=separation,salt=salt)))

for name,build,biomes,site_type,spacing,separation,salt,foundation in NEW_SITES:
    if not placement_only: build().save(name)
    js(DATA/'worldgen/structure'/f'{name}.json',dict(type='relict:tutorial_ruin',template=f'relict:{name}',
       site=site_type,foundation_layer=foundation,biomes=['relict:'+x for x in biomes],
       step='surface_structures',spawn_overrides={},terrain_adaptation='none'))
    js(DATA/'worldgen/structure_set'/f'{name}.json',dict(structures=[dict(structure='relict:'+name,weight=1)],
       placement=dict(type='minecraft:random_spread',spacing=spacing,separation=separation,salt=salt)))
MODEL_BOXES={
 'mini_obelisk':[(3,0,3,13,2,13),(5,2,5,11,4,11),(6,4,6,10,12,10),(7,12,7,9,15,9),(7.5,15,7.5,8.5,16,8.5)],
 'mini_stonehenge':[(2,0,2,14,1,14),(3,1,3,5,6,5),(7,1,2,9,6,4),(11,1,3,13,6,5),
 (2,1,7,4,6,9),(12,1,7,14,6,9),(3,1,11,5,6,13),(11,1,11,13,6,13),
 (3,6,3,9,7,5),(11,6,3,13,7,9),(2,6,7,4,7,13),(6,1,6,7,7,8),(9,1,6,10,7,8),(6,7,6,10,8,8),(7,1,12,10,2,13)]}
for name, boxes in (() if placement_only or args.new_landmarks_only else MODEL_BOXES.items()):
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

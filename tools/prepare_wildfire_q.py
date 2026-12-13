"""Independent Wildfire geometry; atlas uses local Mojang blaze/gold pixels, never Friends&Foes assets."""
import argparse, base64, io, json, math, uuid
from pathlib import Path
from zipfile import ZipFile
from PIL import Image, ImageDraw, ImageChops

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'build/tmp/wildfire-q-preview'
OUT.mkdir(parents=True, exist_ok=True)
ATLAS = Image.new('RGBA', (128, 64))
with ZipFile(ROOT / 'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar') as archive:
    blaze = Image.open(io.BytesIO(archive.read('assets/minecraft/textures/entity/blaze.png'))).convert('RGBA')
with ZipFile(ROOT / 'build/tmp/official_old_textures/minecraft-1.5.2-client.jar') as archive:
    gold = Image.open(io.BytesIO(archive.read('textures/blocks/blockGold.png'))).convert('RGBA')
ATLAS.paste(blaze.crop((0, 0, 32, 16)), (0, 0))
for left, top, width, height, tile in [(40, 0, 40, 13, gold), (40, 20, 26, 23, gold), (0, 20, 24, 18, blaze.crop((0, 16, 8, 26)))]:
    for x in range(width):
        for y in range(height):
            ATLAS.putpixel((left+x, top+y), tile.getpixel((x % tile.width, y % tile.height)))

# Same box/pivot/UV values as WildfireRenderer.layer(). Cube faces never share coplanar overlays.
BOXES = [
    ('head', (0,-6,0), (-4,-4,-4), (8,8,8), (0,0), 0),
    ('crown', (0,-6,0), (-5,-6,-5), (10,2.1,10), (40,0), 0),
    ('core', (0,4,0), (-3,-3,-3), (6,12,6), (0,20), 0),
]
for i in range(4):
    angle = i * math.pi/2
    BOXES.append((f'shield_{i}', (math.sin(angle)*12,2,math.cos(angle)*12), (-5,-2,-1.5), (10,20,3), (40,20), angle))

def cube_faces(origin, size, uv):
    x,y,z=origin;w,h,d=size;u,v=uv
    return [
        ([(x,y,z),(x+w,y,z),(x+w,y+h,z),(x,y+h,z)], [u+d,v+d,u+d+w,v+d+h]),
        ([(x+w,y,z+d),(x,y,z+d),(x,y+h,z+d),(x+w,y+h,z+d)], [u+2*d+w,v+d,u+2*d+2*w,v+d+h]),
        ([(x,y,z+d),(x,y,z),(x,y+h,z),(x,y+h,z+d)], [u,v+d,u+d,v+d+h]),
        ([(x+w,y,z),(x+w,y,z+d),(x+w,y+h,z+d),(x+w,y+h,z)], [u+d+w,v+d,u+2*d+w,v+d+h]),
        ([(x,y,z+d),(x+w,y,z+d),(x+w,y,z),(x,y,z)], [u+d,v,u+d+w,v+d]),
        ([(x,y+h,z),(x+w,y+h,z),(x+w,y+h,z+d),(x,y+h,z+d)], [u+d+w,v,u+d+2*w,v+d]),
    ]

def uid(name): return str(uuid.uuid5(uuid.NAMESPACE_URL, 'prim/wildfire/'+name))
for _,rect in cube_faces((-5,-2,-1.5),(10,20,3),(40,20)):
    u,v,u2,v2=map(round,rect)
    ATLAS.paste(gold.resize((u2-u,v2-v),Image.Resampling.NEAREST),(u,v))
ATLAS.save(OUT / 'wildfire.png')
elements=[];groups=[]
for name,pivot,origin,size,uv,angle in BOXES:
    lower=[pivot[0]+origin[0],24-pivot[1]-origin[1]-size[1],pivot[2]+origin[2]]
    upper=[lower[i]+size[i] for i in range(3)]
    faces={key:{'uv':rect,'texture':0} for key,(_,rect) in zip(['north','south','west','east','up','down'],cube_faces(origin,size,uv))}
    elements.append({'name':name,'uuid':uid(name),'box_uv':True,'uv_offset':list(uv),'from':lower,'to':upper,
                     'origin':[pivot[0],24-pivot[1],pivot[2]],'rotation':[0,math.degrees(angle),0],'faces':faces})
    groups.append({'name':name,'uuid':uid(name+'/group'),'origin':[pivot[0],24-pivot[1],pivot[2]],'children':[uid(name)]})
groups[0]['children'].append(groups[1])
groups=[groups[0],groups[2],{'name':'orbit','uuid':uid('orbit'),'origin':[0,24,0],'children':groups[3:]}]
buffer=io.BytesIO();ATLAS.save(buffer,format='PNG')
model={'meta':{'format_version':'4.10','model_format':'modded_entity','box_uv':True},'name':'PRIM Wildfire',
       'resolution':{'width':128,'height':64},'elements':elements,'outliner':groups,
       'textures':[{'name':'wildfire.png','id':'0','uuid':uid('texture'),'width':128,'height':64,
                    'source':'data:image/png;base64,'+base64.b64encode(buffer.getvalue()).decode()}],
       'notes':'Independent Mob D-inspired geometry. Local Mojang blaze and classic gold UV atlas. Friends&Foes analysis only.'}
(OUT/'wildfire.bbmodel').write_text(json.dumps(model,indent=2),encoding='utf-8')

def render(yaw, opened=False):
    frame=Image.new('RGBA',(340,360),(34,31,29,255));polygons=[]
    yaw=math.radians(yaw);pitch=.2
    def project(p):
        x,y,z=p;depth=x*math.sin(yaw)+z*math.cos(yaw)
        return (170+8*(x*math.cos(yaw)-z*math.sin(yaw)),175+8*(y*math.cos(pitch)-depth*math.sin(pitch))),depth+y*.1
    for name,pivot,origin,size,uv,angle in BOXES:
        for verts,rect in cube_faces(origin,size,uv):
            transformed=[]
            for x,y,z in verts:
                if opened and name.startswith('shield'):
                    y,z=y*math.cos(.65)-z*math.sin(.65),y*math.sin(.65)+z*math.cos(.65)
                transformed.append((pivot[0]+x*math.cos(angle)+z*math.sin(angle),pivot[1]+y,pivot[2]-x*math.sin(angle)+z*math.cos(angle)))
            pairs=[project(p) for p in transformed];polygons.append((sum(d for _,d in pairs)/4,[p for p,_ in pairs],rect))
    for _,pts,rect in sorted(polygons,reverse=True,key=lambda p:p[0]):
        # Inverse affine mapping keeps source pixels intact; nearest-neighbor is deliberate.
        (x0,y0),(x1,y1),(x2,y2)=pts[:3]
        det=x0*(y1-y2)+x1*(y2-y0)+x2*(y0-y1)
        if abs(det)<.01:continue
        def solve(q0,q1,q2):
            return ((q0*(y1-y2)+q1*(y2-y0)+q2*(y0-y1))/det,
                    (q0*(x2-x1)+q1*(x0-x2)+q2*(x1-x0))/det,
                    (q0*(x1*y2-x2*y1)+q1*(x2*y0-x0*y2)+q2*(x0*y1-x1*y0))/det)
        u1,v1,u2,v2=rect
        a=solve(u1,u2,u2);b=solve(v1,v1,v2)
        face=ATLAS.transform(frame.size,Image.Transform.AFFINE,tuple(a)+tuple(b),resample=Image.Resampling.NEAREST)
        mask=Image.new('L',frame.size);ImageDraw.Draw(mask).polygon(pts,fill=255)
        mask=ImageChops.darker(mask,face.getchannel('A'))
        frame.paste(face,(0,0),mask)
    return frame

sheet=Image.new('RGBA',(1360,395),(34,31,29,255));draw=ImageDraw.Draw(sheet)
for index,(angle,opened,title) in enumerate([(0,False,'FRONT'),(40,False,'THREE-QUARTER'),(130,False,'BACK / SIDE'),(40,True,'ATTACK / OPEN')]):
    sheet.paste(render(angle,opened),(index*340,25));draw.text((index*340+12,8),title,fill='white')
sheet.save(OUT/'wildfire-preview.png')
parser=argparse.ArgumentParser();parser.add_argument('--install',action='store_true');args=parser.parse_args()
if args.install:
    ATLAS.save(ROOT/'src/main/resources/assets/relict/textures/entity/wildfire.png')
    (ROOT/'art/models/wildfire.bbmodel').write_text(json.dumps(model,indent=2),encoding='utf-8')
print('Wildfire: 7 purpose-built cubes; 128x64 atlas; four inspection views; preview in',OUT)

"""Brown DEVELOPMENT spider reconstruction, NOT a recovered 2009 texture. Local historical audio is copied verbatim."""
import argparse, base64, hashlib, io, json, math, uuid
from pathlib import Path
from zipfile import ZipFile
from PIL import Image, ImageDraw, ImageChops

ROOT=Path(__file__).resolve().parents[1];OUT=ROOT/'build/tmp/classic-spider-r-preview';OUT.mkdir(parents=True,exist_ok=True)
with ZipFile(ROOT/'build/tmp/official_old_textures/minecraft-1.0-client.jar') as jar:
    base=Image.open(io.BytesIO(jar.read('mob/spider.png'))).convert('RGBA')
skin=base.copy()
for x in range(64):
    for y in range(32):
        r,g,b,a=base.getpixel((x,y));value=(r+g+b)/3
        color=(min(180,round(52+value*.9)),min(125,round(30+value*.58)),min(80,round(17+value*.32)),a)
        if r>60 and r>g*1.6 and r>b*1.6:color=(22,15,10,a)
        skin.putpixel((x,y),color)
# All four long faces of the shared 16x2x2 leg box, not arbitrary stripes across body UVs.
for left,top,width,height in [(20,2,16,2),(38,2,16,2),(20,0,16,2),(36,0,16,2)]:
    for dx in range(width):
        for dy in range(height):
            rgb=(173,132,85) if (dx//3)%2==0 else (76,47,27)
            skin.putpixel((left+dx,top+dy),(*rgb,255))
skin.save(OUT/'classic_spider.png')

# Original spider box layout, shared with the native SpiderModel layer; no eyes overlay.
parts=[('head',(0,15,-3),(-4,-4,-8),(8,8,8),(32,4),0,0,False),
       ('body0',(0,15,0),(-3,-3,-3),(6,6,6),(0,0),0,0,False),
       ('body1',(0,15,9),(-5,-4,-6),(10,8,12),(0,12),0,0,False)]
for index,(name,z,yaw,roll) in enumerate([('hind',2,math.pi/4,math.pi/4),('middle_hind',1,math.pi/8,.58119464),('middle_front',0,-math.pi/8,.58119464),('front',-1,-math.pi/4,math.pi/4)]):
    parts.append(('right_'+name+'_leg',(-4,15,z),(-15,-1,-1),(16,2,2),(18,0),yaw,-roll,False))
    parts.append(('left_'+name+'_leg',(4,15,z),(-1,-1,-1),(16,2,2),(18,0),-yaw,roll,True))

def faces(origin,size,uv):
    x,y,z=origin;w,h,d=size;u,v=uv
    return [
      ([(x,y,z),(x+w,y,z),(x+w,y+h,z),(x,y+h,z)],[u+d,v+d,u+d+w,v+d+h]),
      ([(x+w,y,z+d),(x,y,z+d),(x,y+h,z+d),(x+w,y+h,z+d)],[u+2*d+w,v+d,u+2*d+2*w,v+d+h]),
      ([(x,y,z+d),(x,y,z),(x,y+h,z),(x,y+h,z+d)],[u,v+d,u+d,v+d+h]),
      ([(x+w,y,z),(x+w,y,z+d),(x+w,y+h,z+d),(x+w,y+h,z)],[u+d+w,v+d,u+2*d+w,v+d+h]),
      ([(x,y,z+d),(x+w,y,z+d),(x+w,y,z),(x,y,z)],[u+d,v,u+d+w,v+d]),
      ([(x,y+h,z),(x+w,y+h,z),(x+w,y+h,z+d),(x,y+h,z+d)],[u+d+w,v,u+d+2*w,v+d])]

def uid(name):return str(uuid.uuid5(uuid.NAMESPACE_URL,'prim/classic-spider/'+name))
elements=[];groups=[]
for name,pivot,origin,size,uv,yaw,roll,mirror in parts:
    lo=[pivot[0]+origin[0],24-pivot[1]-origin[1]-size[1],pivot[2]+origin[2]]
    fs={n:{'uv':rect,'texture':0} for n,(_,rect) in zip(['north','south','west','east','up','down'],faces(origin,size,uv))}
    if mirror:
        for face in fs.values():face['uv'][0],face['uv'][2]=face['uv'][2],face['uv'][0]
    elements.append({'name':name,'uuid':uid(name),'box_uv':True,'mirror_uv':mirror,'uv_offset':list(uv),
        'from':lo,'to':[lo[i]+size[i] for i in range(3)],'origin':[pivot[0],24-pivot[1],pivot[2]],'faces':fs})
    groups.append({'name':name,'uuid':uid(name+'/group'),'origin':[pivot[0],24-pivot[1],pivot[2]],
        'rotation':[0,math.degrees(yaw),-math.degrees(roll)],'children':[uid(name)]})
b=io.BytesIO();skin.save(b,format='PNG')
model={'meta':{'format_version':'4.10','model_format':'modded_entity','box_uv':True},'name':'Classic Brown Spider (reconstructed)',
       'resolution':{'width':64,'height':32},'elements':elements,'outliner':groups,
       'textures':[{'name':'classic_spider.png','uuid':uid('texture'),'id':'0','width':64,'height':32,'source':'data:image/png;base64,'+base64.b64encode(b.getvalue()).decode()}],
       'notes':'Brown development appearance reconstructed from historical appearance; not an original recovered development texture. 1.0 Mojang UV template.'}
(OUT/'classic_spider.bbmodel').write_text(json.dumps(model,indent=2),encoding='utf-8')

def render(angle):
    frame=Image.new('RGBA',(360,260),(73,85,69,255));poly=[];angle=math.radians(angle)
    def project(p):
        x,y,z=p;depth=x*math.sin(angle)+z*math.cos(angle)
        return (180+8*(x*math.cos(angle)-z*math.sin(angle)),65+7*(y*.9-depth*.4)),depth+y*.25
    for name,pivot,origin,size,uv,yaw,roll,mirror in parts:
        for verts,rect in faces(origin,size,uv):
            points=[]
            for x,y,z in verts:
                x,z=x*math.cos(yaw)+z*math.sin(yaw),-x*math.sin(yaw)+z*math.cos(yaw)
                x,y=x*math.cos(roll)-y*math.sin(roll),x*math.sin(roll)+y*math.cos(roll)
                points.append(project((pivot[0]+x,pivot[1]+y,pivot[2]+z)))
            poly.append((sum(d for _,d in points)/4,[p for p,_ in points],rect))
    for _,pts,rect in sorted(poly,reverse=True,key=lambda f:f[0]):
        (x0,y0),(x1,y1),(x2,y2)=pts[:3];det=x0*(y1-y2)+x1*(y2-y0)+x2*(y0-y1)
        if abs(det)<.01:continue
        def solve(q0,q1,q2):return ((q0*(y1-y2)+q1*(y2-y0)+q2*(y0-y1))/det,(q0*(x2-x1)+q1*(x0-x2)+q2*(x1-x0))/det,(q0*(x1*y2-x2*y1)+q1*(x2*y0-x0*y2)+q2*(x0*y1-x1*y0))/det)
        u,v,u2,v2=rect;face=skin.transform(frame.size,Image.Transform.AFFINE,solve(u,u2,u2)+solve(v,v,v2),resample=Image.Resampling.NEAREST)
        mask=Image.new('L',frame.size);ImageDraw.Draw(mask).polygon(pts,fill=255);frame.paste(face,(0,0),ImageChops.darker(mask,face.getchannel('A')))
    return frame
preview=Image.new('RGBA',(1440,290),(73,85,69,255));draw=ImageDraw.Draw(preview)
for i,(angle,title) in enumerate([(0,'FRONT'),(45,'THREE-QUARTER'),(90,'SIDE'),(180,'BACK')]):
    preview.paste(render(angle),(i*360,22));draw.text((i*360+12,7),title,fill='white')
preview.save(OUT/'preview.png')

parser=argparse.ArgumentParser();parser.add_argument('--install',action='store_true');args=parser.parse_args()
if args.install:
    skin.save(ROOT/'src/main/resources/assets/relict/textures/entity/classic_spider.png')
    (ROOT/'art/models/classic_spider.bbmodel').write_text(json.dumps(model,indent=2),encoding='utf-8')
    assets=Path('E:/另一个PCl/.minecraft/assets');index=json.loads((assets/'indexes/pre-1.6.json').read_text(encoding='utf-8'))['objects']
    dest=ROOT/'src/main/resources/assets/relict/sounds/classic/spider';dest.mkdir(parents=True,exist_ok=True)
    for original,name in [(f'newsound/mob/spider{i}.ogg',f'say{i}.ogg') for i in range(1,5)]+[('newsound/mob/spiderdeath.ogg','death.ogg')]:
        digest=index[original]['hash'];data=(assets/'objects'/digest[:2]/digest).read_bytes();assert hashlib.sha1(data).hexdigest()==digest
        (dest/name).write_bytes(data)
print('11-cube old spider layout; brown development RECONSTRUCTION; 4 views; historical audio SHA1 verification on install')

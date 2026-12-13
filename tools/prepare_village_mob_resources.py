"""UV-aligned reference-derived guardian skins and authentic 1.0 pigman extraction."""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image, ImageDraw
import io,json,sys,uuid,base64

ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/relict'
OUT=ROOT/'build/tmp/village-mob-reference/candidates'
# Java local coordinates converted to feet-at-zero authoring coordinates; UVs match GuardModel.
BOXES=[('head',(-4,30,-4),(4,40,4),(0,0)),('nose',(-1,30,-7),(1,34,-4),(32,0)),
       ('body_chest',(-7,20,-3.5),(7,30,3.5),(0,24)),('body_waist',(-5,12,-3),(5,20,3),(0,44)),
       ('right_arm',(-12.75,6,-2.5),(-7.75,30,2.5),(48,24)),('left_arm',(7.75,6,-2.5),(12.75,30,2.5),(72,24)),
       ('right_leg',(-6.1,0,-3),(-.1,12,3),(0,64)),('left_leg',(.1,0,-3),(6.1,12,3),(32,64)),
       ('right_cuff',(-13.25,6.5,-3),(-7.25,13.5,3),(64,64)),('left_cuff',(7.25,6.5,-3),(13.25,13.5,3),(96,64))]

def shade(c,n):return tuple(max(0,min(255,x+n)) for x in c[:3])+(255,)
def cube(im,off,w,h,d,color):
    x,y=off;draw=ImageDraw.Draw(im)
    for box,delta in [((x,y+d,x+d-1,y+d+h-1),-13),((x+d,y+d,x+d+w-1,y+d+h-1),0),
                      ((x+d+w,y+d,x+2*d+w-1,y+d+h-1),-7),((x+2*d+w,y+d,x+2*d+2*w-1,y+d+h-1),-10),
                      ((x+d,y,x+d+w-1,y+d-1),10),((x+d+w,y,x+d+2*w-1,y+d-1),-18)]:draw.rectangle(box,fill=shade(color,delta))

def guardian(source,variant):
    im=Image.new('RGBA',(128,128));skin=(170,128,101);pants=(76,53,40)
    for name,lo,hi,uv in BOXES:
        w,h,d=[round(hi[i]-lo[i]) for i in (0,1,2)]
        color=(190,190,187) if 'cuff' in name else pants if 'leg' in name else skin
        cube(im,uv,w,h,d,color)
    im.paste(source.crop((0,0,32,18)),(0,0))
    draw=ImageDraw.Draw(im)
    # Old villager nose and original green eyes stay readable at the original pixel density.
    draw.rectangle((35,3,36,6),fill=(113,78,53,255))
    for u,v,w in [(6,50,10),(22,50,10),(0,50,6),(16,50,6)]:
        draw.rectangle((u,v+4,u+w-1,v+7),fill=shade(pants,0));draw.line((u,v+4,u+w-1,v+4),fill=shade(pants,-18))
    # Stronger broad pectorals; taper is geometry, not a drawn fake outline.
    for x in (8,15):
        draw.rectangle((x,32,x+4,35),fill=shade(skin,9));draw.line((x,36,x+4,36),fill=shade(skin,-24))
    draw.line((14,32,14,36),fill=shade(skin,-18))
    for y in (50,52):draw.line((8,y,10,y),fill=shade(skin,-17));draw.line((12,y,14,y),fill=shade(skin,-17))
    draw.rectangle((10,70,11,79),fill=shade(pants,-15));draw.rectangle((38,70,39,79),fill=shade(pants,-15))
    if variant==0: # Broad pectoral clusters, quiet belly: closest to the supplied screenshot.
        draw.line((8,37,12,38),fill=shade(skin,-18));draw.line((16,38,20,37),fill=shade(skin,-18))
    elif variant==1: # Squared pectorals and two separated abdomen clusters.
        draw.line((8,37,12,37),fill=shade(skin,-24));draw.line((16,37,20,37),fill=shade(skin,-24))
    elif variant==2: # Broad shoulder seam, open central chest and single waist seam.
        draw.line((8,31,20,31),fill=shade(skin,12));draw.line((14,37,14,40),fill=shade(skin,-16))
    else: # More segmented three-pair abdominal layout; deliberately rejected as too busy.
        for y in (37,39):draw.line((9,y,12,y),fill=shade(skin,-20));draw.line((16,y,19,y),fill=shade(skin,-20))
    for off in ((64,64),(96,64)):
        x,y=off
        for start in (0,6,12,18):
            draw.line((x+start,y+7,x+start+5,y+7),fill=(222,222,217,255));draw.line((x+start,y+12,x+start+5,y+12),fill=(137,138,136,255))
    for x in (0,32):draw.rectangle((x,80,x+23,81),fill=(47,40,35,255))
    return im

def preview(skin):
    result=Image.new('RGBA',(210,230),(52,61,72,255));draw=ImageDraw.Draw(result)
    def project(v):
        x,y,z=v;return (105+(x*.866+z*.5)*4.4,211-y*4.25+(z*.866-x*.5)*.65)
    faces=[]
    for name,lo,hi,(u,v) in BOXES:
        x,y,z=lo;X,Y,Z=hi;w,h,d=[round(hi[i]-lo[i]) for i in (0,1,2)]
        for corners,uv,sw,sh in [([(x,Y,z),(X,Y,z),(X,y,z),(x,y,z)],(u+d,v+d),w,h),
                                  ([(X,Y,z),(X,Y,Z),(X,y,Z),(X,y,z)],(u+d+w,v+d),d,h),
                                  ([(x,Y,Z),(X,Y,Z),(X,Y,z),(x,Y,z)],(u+d,v),w,d)]:
            depth=sum(p[0]*.5-p[2]*.866 for p in corners)/4
            faces.append((depth,corners,uv,sw,sh))
    for _,corners,(u,v),w,h in sorted(faces,key=lambda f:f[0]):
        def point(a,b):return project(tuple(corners[0][k]+(corners[1][k]-corners[0][k])*a+(corners[3][k]-corners[0][k])*b for k in range(3)))
        for px in range(w):
            for py in range(h):
                color=skin.getpixel((u+px,v+py))
                if color[3]:draw.polygon([point(px/w,py/h),point((px+1)/w,py/h),point((px+1)/w,(py+1)/h),point(px/w,(py+1)/h)],fill=color)
    return result

def main():
    OUT.mkdir(parents=True,exist_ok=True)
    with ZipFile(ROOT/'build/tmp/official_old_textures/minecraft-1.0-client.jar') as jar:
        villager=Image.open(io.BytesIO(jar.read('mob/villager/villager.png'))).convert('RGBA')
        pig=Image.open(io.BytesIO(jar.read('mob/pigman.png'))).convert('RGBA')
        zombie=Image.open(io.BytesIO(jar.read('mob/pigzombie.png'))).convert('RGBA')
    # Brown loincloth from the contemporary zombie-pigman UVs, not a modern piglin reskin.
    pig.paste(zombie.crop((16,29,40,32)),(16,29));pig.paste(zombie.crop((0,20,16,23)),(0,20))
    sheet=Image.new('RGBA',(840,255),(52,61,72,255));draw=ImageDraw.Draw(sheet);skins=[]
    for i in range(4):
        skin=guardian(villager,i);skins.append(skin);skin.save(OUT/f'guardian_{i+1}.png');sheet.alpha_composite(preview(skin),(i*210,20));draw.text((i*210+12,5),f'{i+1}: '+['broad chest','square chest','open chest','segmented chest'][i],fill='white')
    sheet.save(OUT/'comparison.png');pig.save(OUT/'living_pigman.png')
    (OUT/'selection.json').write_text(json.dumps({'selector':'Codex','candidate':1,'reason':'Closest broad silhouette and restrained chest clusters; original villager face retained.','references':['User screenshot 1 silhouette','Minecraft 1.0 mob/villager/villager.png pixel language'],'third_party_mod_assets_copied':False},indent=2),encoding='utf8')
    if '--install' not in sys.argv:print('Preview prepared; no production textures replaced.');return
    tex=A/'textures/entity';tex.mkdir(parents=True,exist_ok=True);skins[0].save(tex/'village_guard.png');pig.save(tex/'living_pigman.png')
    for name in ('village_guard','living_pigman'):
        path=A/f'models/item/{name}_spawn_egg.json';path.write_text('{"parent":"minecraft:item/template_spawn_egg"}\n',encoding='utf8')
    for lang,index in [('zh_cn',0),('en_us',1)]:
        path=A/f'lang/{lang}.json';data=json.loads(path.read_text(encoding='utf8'))
        for key,values in {'entity.relict.village_guard':('PRIM村庄守卫','PRIM Village Guard'),'item.relict.village_guard_spawn_egg':('PRIM村庄守卫刷怪蛋','PRIM Village Guard Spawn Egg'),
                           'entity.relict.living_pigman':('PRIM猪人','PRIM Pigman'),'item.relict.living_pigman_spawn_egg':('PRIM猪人刷怪蛋','PRIM Pigman Spawn Egg'),
                           'message.relict.reactor.remaining':('下界反应器：剩余 %s 秒','Nether reactor: %s seconds remaining')}.items():data[key]=values[index]
        path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    elements=[];groups=[];children={};pivots={'head':[0,30,0],'body':[0,24,0],'right_arm':[-7.75,28,0],'left_arm':[7.75,28,0],'right_leg':[-3.1,12,0],'left_leg':[3.1,12,0]}
    for name,lo,hi,uv in BOXES:
        group={'nose':'head','right_cuff':'right_arm','left_cuff':'left_arm','body_chest':'body','body_waist':'body'}.get(name,name);key=str(uuid.uuid5(uuid.NAMESPACE_URL,'prim:'+name));children.setdefault(group,[]).append(key)
        w,h,d=[round(hi[i]-lo[i]) for i in (0,1,2)];u,v=uv
        faces={'north':[u+d,v+d,u+d+w,v+d+h],'south':[u+2*d+w,v+d,u+2*d+2*w,v+d+h],
               'east':[u+d+w,v+d,u+2*d+w,v+d+h],'west':[u,v+d,u+d,v+d+h],
               'up':[u+d,v,u+d+w,v+d],'down':[u+d+w,v,u+d+2*w,v+d]}
        elements.append({'name':name,'type':'cube','from':lo,'to':hi,'origin':pivots[group],'box_uv':True,'uv_offset':uv,'autouv':0,'uuid':key,'faces':{f:{'uv':rect,'texture':0} for f,rect in faces.items()}})
    groups=[{'name':name,'origin':pivots[name],'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'prim-group:'+name)),'children':keys} for name,keys in children.items()]
    model={'meta':{'format_version':'4.10','model_format':'bedrock','box_uv':True},'name':'PRIM Village Guard','resolution':{'width':128,'height':128},'elements':elements,'outliner':groups,
           'textures':[{'id':'0','name':'village_guard.png','uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'prim-skin')),'source':'data:image/png;base64,'+base64.b64encode((tex/'village_guard.png').read_bytes()).decode(),'mode':'bitmap'}]}
    path=ROOT/'art/models/prim_village_guard.bbmodel';path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(model,indent=2),encoding='utf8')
    print('Installed 2 skins, 2 egg models, 10 language entries and editable guardian bbmodel.')

if __name__=='__main__':main()

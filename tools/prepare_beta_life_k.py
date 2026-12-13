"""Exact local b1.8.1 assets; independent food/plants, no vanilla overrides.
Run after earlier generators. --preview/--plan never replace production assets.
"""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
from hashlib import sha1
from copy import deepcopy
import argparse,base64,json,math,shutil,uuid
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[1];R=ROOT/'src/main/resources';A=R/'assets/relict';D=R/'data/relict'
PCL=Path('E:/另一个PCl/.minecraft');VERSION=PCL/'versions/b1.8.1'
PRE=ROOT/'build/tmp/beta-life-k-preview';BACK=ROOT/'build/tmp/beta-life-k-backup'
JAR_HASH='6b562463ccc2c7ff12ff350a2b04a67b3adcd37b'
FOODS={'classic_beef':(9,6),'classic_cooked_beef':(10,6),'classic_chicken':(9,7),'classic_cooked_chicken':(10,7),'classic_rotten_flesh':(11,5),'classic_porkchop':(7,5),'classic_cooked_porkchop':(8,5),'classic_melon_slice':(13,6)}
# name, UV, local box origin, size, pivot, X rotation. Matches the Java layer.
COW=[('head',(0,0),(-4,-4,-6),(8,8,6),(0,4,-8),0),('right_horn',(22,0),(-4,-5,-4),(1,3,1),(0,3,-7),0),('left_horn',(22,0),(3,-5,-4),(1,3,1),(0,3,-7),0),('body',(18,4),(-6,-10,-7),(12,18,10),(0,5,2),90),('udder',(52,0),(-2,-3,0),(4,6,2),(0,14,6),90),('right_hind_leg',(0,16),(-2,0,-2),(4,12,4),(-4,12,7),0),('left_hind_leg',(0,16),(-2,0,-2),(4,12,4),(4,12,7),0),('right_front_leg',(0,16),(-2,0,-2),(4,12,4),(-4,12,-6),0),('left_front_leg',(0,16),(-2,0,-2),(4,12,4),(4,12,-6),0)]
def read(p):return json.loads(p.read_text(encoding='utf8'))
def crop(im,x,y):return im.crop((16*x,16*y,16*x+16,16*y+16))
def remap(value,mapping):
    if isinstance(value,str):return mapping.get(value,value)
    if isinstance(value,list):return [remap(v,mapping) for v in value]
    if isinstance(value,dict):return {k:remap(v,mapping) for k,v in value.items()}
    return value
def bbmodel(skin):
    elements=[];outliner=[]
    for name,uv,origin,size,pivot,rot in COW:
        ident=str(uuid.uuid5(uuid.NAMESPACE_URL,'prim:beta_cow/'+name));group=str(uuid.uuid5(uuid.NAMESPACE_URL,'prim:beta_cow/bone/'+name))
        lo=[pivot[0]+origin[0],24-pivot[1]-origin[1]-size[1],pivot[2]+origin[2]]
        u,v=uv;w,h,d=size
        faces={'north':[u+d,v+d,u+d+w,v+d+h],'south':[u+2*d+w,v+d,u+2*d+2*w,v+d+h],'west':[u,v+d,u+d,v+d+h],'east':[u+d+w,v+d,u+2*d+w,v+d+h],'up':[u+d+w,v+d,u+d+2*w,v],'down':[u+d,v,u+d+w,v+d]}
        elements.append({'name':name,'box_uv':True,'uv_offset':list(uv),'from':lo,'to':[lo[i]+size[i] for i in range(3)],'origin':[pivot[0],24-pivot[1],pivot[2]],'faces':{face:{'uv':coords,'texture':0} for face,coords in faces.items()},'uuid':ident})
        outliner.append({'name':name,'origin':[pivot[0],24-pivot[1],pivot[2]],'rotation':[-rot,0,0],'uuid':group,'children':[ident]})
    return {'meta':{'format_version':'4.10','model_format':'modded_entity','box_uv':True},'name':'PRIM Beta 1.8.1 Cow','model_identifier':'beta_cow','resolution':{'width':64,'height':32},'elements':elements,'outliner':outliner,'textures':[{'name':'old_cow.png','id':'0','uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,'prim:beta_cow/skin')),'mode':'bitmap','source':'data:image/png;base64,'+base64.b64encode(skin).decode()}]}
def build():
    jar=VERSION/'b1.8.1.jar';assert sha1(jar.read_bytes()).hexdigest()==JAR_HASH
    with ZipFile(jar) as z:
        terrain=Image.open(BytesIO(z.read('terrain.png'))).convert('RGBA');items=Image.open(BytesIO(z.read('gui/items.png'))).convert('RGBA');skin=z.read('mob/cow.png')
    f={A/'textures/entity/old_cow.png':skin,ROOT/'art/models/beta_cow.bbmodel':bbmodel(skin)}
    for n,(x,y) in FOODS.items():
        f[A/f'textures/item/{n}.png']=crop(items,x,y);f[A/f'models/item/{n}.json']={'parent':'minecraft:item/generated','textures':{'layer0':'relict:item/'+n}}
    for n,x,y in [('classic_pumpkin_top',6,6),('classic_pumpkin_side',6,7),('classic_pumpkin_face',7,7),('classic_lapis_block',0,9),('classic_melon_side',8,8),('classic_melon_top',9,8),('classic_vine',15,8)]:f[A/f'textures/block/{n}.png']=crop(terrain,x,y)
    f[A/'models/block/classic_pumpkin.json']={'parent':'minecraft:block/orientable','textures':{'top':'relict:block/classic_pumpkin_top','side':'relict:block/classic_pumpkin_side','front':'relict:block/classic_pumpkin_face'}}
    f[A/'blockstates/classic_pumpkin.json']={'variants':{'facing='+face:{'model':'relict:block/classic_pumpkin',**({'y':angle} if angle else {})} for face,angle in [('north',0),('east',90),('south',180),('west',270)]}}
    f[A/'models/block/classic_melon.json']={'parent':'minecraft:block/cube_column','textures':{'end':'relict:block/classic_melon_top','side':'relict:block/classic_melon_side'}}
    f[A/'models/block/classic_lapis_block.json']={'parent':'minecraft:block/cube_all','textures':{'all':'relict:block/classic_lapis_block'}}
    with ZipFile(ROOT/'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar') as vanilla:
        vine=json.loads(vanilla.read('assets/minecraft/models/block/vine.json'));vine['textures']={'vine':'relict:block/classic_vine','particle':'relict:block/classic_vine'};vine['render_type']='minecraft:cutout';f[A/'models/block/classic_vine.json']=vine
        f[A/'blockstates/classic_vine.json']=remap(json.loads(vanilla.read('assets/minecraft/blockstates/vine.json')),{'minecraft:block/vine':'relict:block/classic_vine'})
        mapping={'minecraft:beef':'relict:classic_beef','minecraft:cooked_beef':'relict:classic_cooked_beef','minecraft:chicken':'relict:classic_chicken','minecraft:cooked_chicken':'relict:classic_cooked_chicken','minecraft:porkchop':'relict:classic_porkchop','minecraft:cooked_porkchop':'relict:classic_cooked_porkchop'}
        for animal in ['cow','pig','chicken']:
            source=json.loads(vanilla.read(f'data/minecraft/loot_table/entities/{animal}.json'));source=remap(source,mapping);source['random_sequence']='relict:entities/old_'+animal;f[D/f'loot_table/entities/old_{animal}.json']=source
        melon=remap(json.loads(vanilla.read('data/minecraft/loot_table/blocks/melon.json')),{'minecraft:melon':'relict:classic_melon','minecraft:melon_slice':'relict:classic_melon_slice'});f[D/'loot_table/blocks/classic_melon.json']=melon
        f[D/'loot_table/blocks/classic_vine.json']=remap(json.loads(vanilla.read('data/minecraft/loot_table/blocks/vine.json')),{'minecraft:vine':'relict:classic_vine'})
    for n in ['classic_melon','classic_lapis_block']:f[A/f'blockstates/{n}.json']={'variants':{'':{'model':'relict:block/'+n}}}
    for n in ['classic_pumpkin','classic_melon','classic_lapis_block','classic_vine']:
        f[A/f'models/item/{n}.json']={'parent':'minecraft:item/generated','textures':{'layer0':'relict:block/classic_vine'}} if n=='classic_vine' else {'parent':'relict:block/'+n}
        if n not in ['classic_melon','classic_vine']:f[D/f'loot_table/blocks/{n}.json']={'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'relict:'+n}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
    f[D/'loot_table/entities/old_zombie.json']=remap(read(D/'loot_table/entities/old_zombie.json'),{'minecraft:rotten_flesh':'relict:classic_rotten_flesh'})
    for meat in ['beef','chicken','porkchop']:
        for method,time in [('smelting',200),('smoking',100),('campfire_cooking',600)]:f[D/f'recipe/classic_{meat}_{method}.json']={'type':'minecraft:'+method,'category':'food','ingredient':{'item':'relict:classic_'+meat},'result':{'id':'relict:classic_cooked_'+meat,'count':1},'experience':.35,'cookingtime':time}
    f[D/'recipe/classic_melon.json']={'type':'minecraft:crafting_shaped','category':'building','pattern':['###']*3,'key':{'#':{'item':'relict:classic_melon_slice'}},'result':{'id':'relict:classic_melon','count':1}}
    f[D/'recipe/classic_lapis_block_from_modern.json']={'type':'minecraft:crafting_shapeless','category':'building','ingredients':[{'item':'minecraft:lapis_block'}],'result':{'id':'relict:classic_lapis_block','count':1}}
    f[D/'recipe/classic_lapis_block_lapis.json']={'type':'minecraft:crafting_shapeless','category':'misc','ingredients':[{'item':'relict:classic_lapis_block'}],'result':{'id':'minecraft:lapis_lazuli','count':9}}
    for tag,values in [('mineable/axe',['classic_pumpkin','classic_melon']),('mineable/pickaxe',['classic_lapis_block']),('needs_stone_tool',['classic_lapis_block']),('climbable',['classic_vine']),('replaceable_by_trees',['classic_vine'])]:
        p=R/f'data/minecraft/tags/block/{tag}.json';v=read(p) if p.exists() else {'replace':False,'values':[]};v['values']=list(dict.fromkeys(v['values']+['relict:'+n for n in values]));f[p]=v
    for tag in ['meat','wolf_food']:
        p=R/f'data/minecraft/tags/item/{tag}.json';v=read(p) if p.exists() else {'replace':False,'values':[]};v['values']=list(dict.fromkeys(v['values']+['relict:'+n for n in FOODS if n!='classic_melon_slice']));f[p]=v
    sounds=read(A/'sounds.json');index=read(PCL/'assets/indexes/pre-1.6.json')['objects']
    for event,prefix,total,volume,subtitle in [('beta_cow_ambient','cow',4,.8,'ambient'),('beta_cow_hurt','cowhurt',3,.65,'hurt')]:
        sounds[event]={'subtitle':'subtitles.relict.'+event,'sounds':[{'name':'relict:beta/cow/'+prefix+str(i),'volume':volume} for i in range(1,total+1)]}
        for i in range(1,total+1):
            p=VERSION/f'resources/newsound/mob/{prefix}{i}.ogg';data=p.read_bytes();assert sha1(data).hexdigest()==index[f'newsound/mob/{prefix}{i}.ogg']['hash'];f[A/f'sounds/beta/cow/{prefix}{i}.ogg']=data
    f[A/'sounds.json']=sounds
    labels={'classic_beef':('PRIM生牛肉','PRIM Beta Raw Beef'),'classic_cooked_beef':('PRIM牛排','PRIM Beta Steak'),'classic_chicken':('PRIM生鸡肉','PRIM Beta Raw Chicken'),'classic_cooked_chicken':('PRIM熟鸡肉','PRIM Beta Cooked Chicken'),'classic_rotten_flesh':('PRIM腐肉','PRIM Beta Rotten Flesh'),'classic_porkchop':('PRIM生猪肉','PRIM Beta Raw Porkchop'),'classic_cooked_porkchop':('PRIM熟猪排','PRIM Beta Cooked Porkchop'),'classic_melon_slice':('PRIM西瓜片','PRIM Beta Melon Slice')}
    blocks={'classic_pumpkin':('PRIM早期南瓜','PRIM Beta Pumpkin'),'classic_melon':('PRIM早期西瓜','PRIM Beta Melon'),'classic_lapis_block':('PRIM早期青金石块','PRIM Beta Lapis Block'),'classic_vine':('PRIM早期藤蔓','PRIM Beta Vines')}
    for locale,i in [('zh_cn',0),('en_us',1)]:
        p=A/f'lang/{locale}.json';v=read(p)
        for n,label in labels.items():v['item.relict.'+n]=label[i]
        for n,label in blocks.items():v['block.relict.'+n]=label[i]
        v['subtitles.relict.beta_cow_ambient']=('早期牛：哞哞叫','Beta Cow moos')[i];v['subtitles.relict.beta_cow_hurt']=('早期牛：受伤','Beta Cow hurts')[i];f[p]=v
    for plant,rarity in [('pumpkin',64),('melon',96)]:
        name='old_'+plant+'_patch';f[D/f'worldgen/configured_feature/{name}.json']={'type':'relict:old_gourd_patch','config':{'state':{'Name':'relict:classic_'+plant}}}
        f[D/f'worldgen/placed_feature/{name}.json']={'feature':'relict:'+name,'placement':[{'type':'minecraft:rarity_filter','chance':rarity},{'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'WORLD_SURFACE_WG'},{'type':'minecraft:biome'}]}
    for biome in ['old_plains','old_forest','old_birch_forest','old_mountains']:
        p=D/f'worldgen/biome/{biome}.json';v=read(p);v['features'][9]=list(dict.fromkeys(v['features'][9]+['relict:old_pumpkin_patch']+(['relict:old_melon_patch'] if biome in ['old_forest','old_birch_forest'] else [])));f[p]=v
    def decorate(v):
        if isinstance(v,dict):
            if v.get('type')=='minecraft:tree':v['config']['decorators']=[d for d in v['config']['decorators'] if d.get('type')!='relict:old_tree_vines']+[{'type':'relict:old_tree_vines'}]
            for x in v.values():decorate(x)
        elif isinstance(v,list):
            for x in v:decorate(x)
    for name in ['old_oak','old_oak_variants']:
        p=D/f'worldgen/configured_feature/{name}.json';v=read(p)
        if name=='old_oak':v['config']['decorators']=[d for d in v['config']['decorators'] if d.get('type')!='relict:old_tree_vines']+[{'type':'relict:old_tree_vines'}]
        else:decorate(v)
        f[p]=v
    return f

def previews(files):
    PRE.mkdir(parents=True,exist_ok=True);sheet=Image.new('RGBA',(8*104,2*116),(75,80,85,255));draw=ImageDraw.Draw(sheet)
    images=[(p,v) for p,v in files.items() if isinstance(v,Image.Image)]
    for i,(p,im) in enumerate(images):sheet.alpha_composite(im.resize((80,80),Image.Resampling.NEAREST),((i%8)*104+8,(i//8)*116+3));draw.text(((i%8)*104+2,(i//8)*116+86),p.stem.replace('classic_','')[:16],fill='white')
    sheet.save(PRE/'historical_assets.png')
    # Orthographic geometry preview: side and front, including separate horn/udder parts.
    out=Image.new('RGB',(720,420),(47,54,59));d=ImageDraw.Draw(out)
    for view in range(2):
        for name,uv,origin,size,pivot,rot in COW:
            points=[]
            for x in [origin[0],origin[0]+size[0]]:
                for y in [origin[1],origin[1]+size[1]]:
                    for z in [origin[2],origin[2]+size[2]]:
                        angle=math.radians(rot);yy=y*math.cos(angle)-z*math.sin(angle)+pivot[1];zz=y*math.sin(angle)+z*math.cos(angle)+pivot[2];xx=x+pivot[0];points.append((xx if view==0 else zz,yy))
            left=min(p[0] for p in points);right=max(p[0] for p in points);top=min(p[1] for p in points);bottom=max(p[1] for p in points);ox=180+view*360
            color=(175,135,97) if name not in ['udder','right_horn','left_horn'] else (198,146,162) if name=='udder' else (190,193,195)
            d.rectangle((ox+left*10,60+top*10,ox+right*10,60+bottom*10),fill=color,outline=(20,20,20),width=2)
        d.text((30+view*360,15),'BETA 1.8.1 / '+('FRONT' if view==0 else 'SIDE'),fill='white')
    d.text((30,350),'Geometry only. Separate horn pivots; 4x6x2 udder. Actual skin: PCL b1.8.1.',fill='white');out.save(PRE/'cow_geometry.png')
    current=Image.open(A/'textures/entity/old_cow.png').convert('RGBA');beta=Image.open(BytesIO(files[A/'textures/entity/old_cow.png'])).convert('RGBA');skin=Image.new('RGBA',(512,168),(70,70,70,255));skin.alpha_composite(current.resize((256,128),Image.Resampling.NEAREST),(0,20));skin.alpha_composite(beta.resize((256,128),Image.Resampling.NEAREST),(256,20));sd=ImageDraw.Draw(skin);sd.text((4,2),'CURRENT',fill='white');sd.text((260,2),'PCL BETA 1.8.1',fill='white');skin.save(PRE/'cow_skin_comparison.png')
    (PRE/'manifest.json').write_text(json.dumps({'source':str(VERSION),'jar_sha1':JAR_HASH,'files':[str(p.relative_to(ROOT)) for p in files],'cow_spec':COW,'food_tiles':FOODS},indent=2),encoding='utf8')
def main():
    p=argparse.ArgumentParser();p.add_argument('--plan',action='store_true');p.add_argument('--preview',action='store_true');p.add_argument('--install',action='store_true');p.add_argument('--check',action='store_true');a=p.parse_args();files=build()
    if a.plan:
        for path in files:print(path.relative_to(ROOT))
        print('PRODUCTION TARGETS',len(files));return
    if a.preview:previews(files);print('PREVIEW',PRE);return
    if a.install:
        for path,value in files.items():
            back=BACK/path.relative_to(ROOT)
            if path.exists() and not back.exists():back.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(path,back)
            path.parent.mkdir(parents=True,exist_ok=True)
            if isinstance(value,Image.Image):value.save(path)
            elif isinstance(value,bytes):path.write_bytes(value)
            else:path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
        print('INSTALLED',len(files),'targets; BACKUP',BACK)
    if a.check:
        for path,value in files.items():
            if isinstance(value,Image.Image):assert Image.open(path).convert('RGBA').tobytes()==value.tobytes(),path
            elif isinstance(value,bytes):assert path.read_bytes()==value,path
            else:assert read(path)==value,path
        assert len([p for p in files if p.suffix=='.ogg'])==7
        assert all('assets/minecraft' not in p.as_posix() for p in files)
        assert len(read(ROOT/'art/models/beta_cow.bbmodel')['elements'])==9
        print('K CHECK PASS: exact b1.8.1 PNG/OGG; 9-cube editable model; independent food/plants; no vanilla asset writes.')
if __name__=='__main__':main()

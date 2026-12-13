"""Historical source assets + E worldgen. --plan/--preview are non-production.
Run BakeOldLava.java first: lava comes from actual 1.0 bytecode, not painted noise.
"""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image, ImageDraw
import copy, hashlib, io, json, shutil, sys

ROOT=Path(__file__).resolve().parents[1]
R=ROOT/'src/main/resources'; A=R/'assets/relict'; D=R/'data/relict'
OLD=ROOT/'build/tmp/official_old_textures'; PRE=ROOT/'build/tmp/expansion-e-preview'
BACK=ROOT/'build/tmp/expansion-e-backup'

def read(p):return json.loads(p.read_text(encoding='utf8'))
def atlas(jar,name):
    with ZipFile(OLD/jar) as z:return Image.open(io.BytesIO(z.read(name))).convert('RGBA')
def tile(im,x,y):return im.crop((x*16,y*16,(x+1)*16,(y+1)*16))
def loot(name,count=1):return {'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'relict:'+name,'functions':[{'function':'minecraft:set_count','count':count}]}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
def build():
    assert hashlib.sha1((OLD/'minecraft-1.0-client.jar').read_bytes()).hexdigest()=='b679fea27f2284836202e9365e13a82552092e5d'
    files={};terrain=atlas('minecraft-1.0-client.jar','terrain.png');items=atlas('minecraft-1.0-client.jar','gui/items.png');alpha=atlas('minecraft-alpha-1.0.16.jar','terrain.png')
    def put(p,v):files[p]=v
    for name,x,y in [('cobblestone',0,1),('mossy_cobblestone',4,2)]:put(A/f'textures/block/{name}.png',tile(alpha,x,y))
    for name,x,y in [('classic_sandstone',0,12),('classic_sandstone_top',0,11),('classic_sandstone_bottom',0,13),('classic_obsidian',5,2),('classic_sugar_cane',9,4)]:put(A/f'textures/block/{name}.png',tile(terrain,x,y))
    put(A/'textures/item/classic_sugar_cane.png',tile(items,11,1));put(A/'textures/item/classic_lava_bucket.png',tile(items,12,4))
    for name in ['classic_lava_still','classic_lava_flow']:
        put(A/f'textures/block/{name}.png',Image.open(PRE/f'{name}.png').convert('RGBA'))
        put(A/f'textures/block/{name}.png.mcmeta',{'animation':{'frametime':1,'interpolate':False}})
    sandstone={'parent':'minecraft:block/cube_bottom_top','textures':{'top':'relict:block/classic_sandstone_top','bottom':'relict:block/classic_sandstone_bottom','side':'relict:block/classic_sandstone'}}
    models={'classic_sandstone':sandstone,'classic_obsidian':{'parent':'minecraft:block/cube_all','textures':{'all':'relict:block/classic_obsidian'}},'classic_sugar_cane':{'parent':'minecraft:block/cross','render_type':'minecraft:cutout','textures':{'cross':'relict:block/classic_sugar_cane'}},'classic_lava':{'textures':{'particle':'relict:block/classic_lava_still'}}}
    for name,model in models.items():
        put(A/f'models/block/{name}.json',model);put(A/f'blockstates/{name}.json',{'variants':{'':{'model':'relict:block/'+name}}})
        if name!='classic_lava':
            put(A/f'models/item/{name}.json',{'parent':'relict:block/'+name} if name!='classic_sugar_cane' else {'parent':'minecraft:item/generated','textures':{'layer0':'relict:item/classic_sugar_cane'}})
            put(D/f'loot_table/blocks/{name}.json',loot(name))
    put(A/'models/item/classic_lava_bucket.json',{'parent':'minecraft:item/generated','textures':{'layer0':'relict:item/classic_lava_bucket'}})
    for suffix,parent in [('', 'slab'),('_top','slab_top')]:put(A/f'models/block/classic_sandstone_slab{suffix}.json',{'parent':'minecraft:block/'+parent,'textures':sandstone['textures']})
    put(A/'models/item/classic_sandstone_slab.json',{'parent':'relict:block/classic_sandstone_slab'})
    put(A/'blockstates/classic_sandstone_slab.json',{'variants':{'type=bottom':{'model':'relict:block/classic_sandstone_slab'},'type=top':{'model':'relict:block/classic_sandstone_slab_top'},'type=double':{'model':'relict:block/classic_sandstone'}}})
    slab=loot('classic_sandstone_slab');slab['pools'][0]['entries'][0]['functions'][0]={'function':'minecraft:set_count','count':2,'conditions':[{'condition':'minecraft:block_state_property','block':'relict:classic_sandstone_slab','properties':{'type':'double'}}]};put(D/'loot_table/blocks/classic_sandstone_slab.json',slab)
    for name,pattern,ingredient,result,count in [('classic_sandstone',['##','##'],'sand','classic_sandstone',1),('classic_sandstone_slab',['###'],'classic_sandstone','classic_sandstone_slab',3),('classic_paper',['###'],'classic_sugar_cane','minecraft:paper',3)]:
        put(D/f'recipe/{name}.json',{'type':'minecraft:crafting_shaped','pattern':pattern,'key':{'#':{'item':'relict:'+ingredient}},'result':{'id':result if ':' in result else 'relict:'+result,'count':count}})
    put(D/'recipe/classic_sugar.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':'relict:classic_sugar_cane'}],'result':{'id':'minecraft:sugar','count':1}})
    def tag(p,values):
        v=read(p) if p.exists() else {'replace':False,'values':[]}
        for x in values:
            if x not in v['values']:v['values'].append(x)
        put(p,v)
    tag(R/'data/minecraft/tags/fluid/lava.json',['relict:classic_lava','relict:flowing_classic_lava'])
    tag(R/'data/minecraft/tags/block/mineable/pickaxe.json',['relict:classic_sandstone','relict:classic_sandstone_slab','relict:classic_obsidian'])
    tag(R/'data/minecraft/tags/block/needs_diamond_tool.json',['relict:classic_obsidian'])
    tag(R/'data/minecraft/tags/block/slabs.json',['relict:classic_sandstone_slab'])
    for feature in ['old_reeds','old_desert_well']:
        put(D/f'worldgen/configured_feature/{feature}.json',{'type':'relict:'+feature,'config':{}})
        mods=[{'type':'minecraft:rarity_filter','chance':6 if feature=='old_reeds' else 1000},{'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'WORLD_SURFACE_WG'},{'type':'minecraft:biome'}]
        put(D/f'worldgen/placed_feature/{feature}.json',{'feature':'relict:'+feature,'placement':mods})
    # Externalize D's valid inline selector now that the artificial file cap is
    # lifted. This also supports the same big-tree chance for PRIM saplings.
    oak_path=D/'worldgen/placed_feature/old_oak.json';oak=read(oak_path)
    variants=oak['feature'] if isinstance(oak['feature'],dict) else read(D/'worldgen/configured_feature/old_oak_variants.json')
    put(D/'worldgen/configured_feature/old_oak_variants.json',variants);oak['feature']='relict:old_oak_variants';put(oak_path,oak)
    for name in ['lake_lava_sparse','spring_lava_sparse']:
        path=D/f'worldgen/configured_feature/{name}.json';v=read(path)
        if name=='lake_lava_sparse':v['config']['fluid']['state']['Name']='relict:classic_lava'
        else:v['config']['state']['Name']='relict:classic_lava';v['config']['valid_blocks'].append('relict:classic_sandstone') if 'relict:classic_sandstone' not in v['config']['valid_blocks'] else None
        put(path,v)
    plains=read(D/'worldgen/biome/old_plains.json');forest=read(D/'worldgen/biome/old_birch_forest.json');desert=copy.deepcopy(plains)
    desert.update(temperature=2.0,downfall=0.0,has_precipitation=False);desert['spawners']['creature']=[];desert['features'][9]=[];desert['features'][4]=['relict:old_desert_well']
    for name,biome in [('old_plains',plains),('old_birch_forest',forest),('old_desert',desert)]:
        if 'relict:old_reeds' not in biome['features'][9]:biome['features'][9].append('relict:old_reeds')
        put(D/f'worldgen/biome/{name}.json',biome)
    path=D/'dimension/old_world.json';dim=read(path);base=dim['generator']['biome_source']['biomes'][0]['parameters'];entries=[]
    for name,temp,humidity in [('old_plains',[-1,.15],[-1,1]),('old_birch_forest',[.15,.55],[-1,1]),('old_birch_forest',[.55,1],[-.25,1]),('old_desert',[.55,1],[-1,-.25])]:
        p=copy.deepcopy(base);p.update(temperature=temp,humidity=humidity);entries.append({'biome':'relict:'+name,'parameters':p})
    dim['generator']['biome_source']['biomes']=entries;put(path,dim)
    path=D/'worldgen/noise_settings/old_world.json';noise=read(path);noise['noise_router']['vegetation']={'type':'minecraft:noise','noise':'minecraft:vegetation','xz_scale':.25,'y_scale':0}
    def depth(offset,add):return {'type':'minecraft:stone_depth','offset':offset,'add_surface_depth':add,'secondary_depth_range':0,'surface_type':'floor'}
    def block(name):return {'type':'minecraft:block','result_state':{'Name':'relict:'+name}}
    desert_rule={'type':'minecraft:condition','if_true':{'type':'minecraft:biome','biome_is':['relict:old_desert']},'then_run':{'type':'minecraft:condition','if_true':{'type':'minecraft:above_preliminary_surface'},'then_run':{'type':'minecraft:sequence','sequence':[{'type':'minecraft:condition','if_true':depth(0,True),'then_run':block('sand')},{'type':'minecraft:condition','if_true':depth(6,False),'then_run':block('classic_sandstone')}]}}}
    seq=noise['surface_rule']['sequence'];seq[:]=[s for s in seq if s.get('if_true',{}).get('biome_is')!=['relict:old_desert']];seq.insert(1,desert_rule);put(path,noise)
    for name in ['old_cave','old_canyon']:
        path=D/f'worldgen/configured_carver/{name}.json';v=read(path)
        if 'relict:classic_sandstone' not in v['config']['replaceable']:v['config']['replaceable'].append('relict:classic_sandstone')
        put(path,v)
    put(D/'worldgen/structure/old_stone_tower.json',{'type':'relict:old_stone_tower','biomes':['relict:old_plains','relict:old_birch_forest','relict:old_desert'],'step':'surface_structures','terrain_adaptation':'none','spawn_overrides':{}})
    put(D/'worldgen/structure_set/old_stone_towers.json',{'structures':[{'structure':'relict:old_stone_tower','weight':1}],'placement':{'type':'minecraft:random_spread','spacing':40,'separation':20,'salt':476534,'exclusion_zone':{'other_set':'relict:old_villages','chunk_count':6}}})
    for name in ['brick_pyramid','old_mineshaft','old_stronghold']:
        path=D/f'worldgen/structure/{name}.json'
        if path.exists():
            v=read(path);biomes=v['biomes']
            if isinstance(biomes,list) and 'relict:old_desert' not in biomes:biomes.append('relict:old_desert')
            put(path,v)
    for lang,zh in [('zh_cn',True),('en_us',False)]:
        path=A/f'lang/{lang}.json';v=read(path)
        for kind,name,cn,en in [('block','classic_sandstone','砂岩','Sandstone'),('block','classic_sandstone_slab','砂岩台阶','Sandstone Slab'),('block','classic_obsidian','黑曜石','Obsidian'),('block','classic_sugar_cane','甘蔗','Sugar Cane'),('block','classic_lava','岩浆','Lava'),('item','classic_lava_bucket','岩浆桶','Lava Bucket'),('biome','old_desert','沙漠','Desert')]:v[f'{kind}.relict.{name}']='PRIM'+cn if zh else 'PRIM '+en
        put(path,v)
    return files

def preview(files):
    PRE.mkdir(parents=True,exist_ok=True);sheet=Image.new('RGBA',(800,470),(48,52,58,255));draw=ImageDraw.Draw(sheet)
    samples=[('Alpha cobble','cobblestone',0),('Old mossy','mossy_cobblestone',0),('Cane block','classic_sugar_cane',0),('Cane item','classic_sugar_cane',1),('Sandstone','classic_sandstone',0),('Obsidian','classic_obsidian',0),('Lava bucket','classic_lava_bucket',1)]
    for i,(label,name,item) in enumerate(samples):
        p=A/f'textures/{"item" if item else "block"}/{name}.png';x=(i%4)*200;y=(i//4)*170;draw.text((x+10,y+8),label,fill='white');sheet.alpha_composite(files[p].resize((128,128),Image.Resampling.NEAREST),(x+10,y+30))
    lava=files[A/'textures/block/classic_lava_still.png']
    for i,frame in enumerate([0,31,63,95]):sheet.alpha_composite(lava.crop((0,frame*16,16,(frame+1)*16)).resize((96,96),Image.Resampling.NEAREST),(i*200+10,365));draw.text((i*200+10,347),'Lava frame '+str(frame),fill='white')
    sheet.save(PRE/'references.png');items=atlas('minecraft-1.0-client.jar','gui/items.png');items.resize((768,768),Image.Resampling.NEAREST).save(PRE/'items_reference.png')
    tile3=Image.new('RGBA',(48,48))
    for x in range(3):
        for y in range(3):tile3.paste(files[A/'textures/block/cobblestone.png'],(x*16,y*16))
    tile3.resize((384,384),Image.Resampling.NEAREST).save(PRE/'cobble_tile3.png')
    if (PRE/'tower_voxels.json').exists():
        voxels={tuple(p) for p in read(PRE/'tower_voxels.json')};stone=Image.open(A/'textures/block/stone.png').convert('RGBA')
        canvas=Image.new('RGBA',(416,460),(134,181,222,255));d=ImageDraw.Draw(canvas)
        def project(p):return (208+(p[0]-p[2])*12,350+(p[0]+p[2])*6-p[1]*12)
        faces=[((0,1,0),[(0,1,0),(1,1,0),(1,1,1),(0,1,1)],1.0),((1,0,0),[(1,1,0),(1,1,1),(1,0,1),(1,0,0)],.72),((0,0,1),[(1,1,1),(0,1,1),(0,0,1),(1,0,1)],.86)]
        for p in sorted(voxels,key=lambda p:sum(p)):
            for normal,corners,shade in faces:
                if tuple(p[i]+normal[i] for i in range(3)) in voxels:continue
                c=[project(tuple(p[i]+v[i] for i in range(3))) for v in corners]
                def point(u,v):return (c[0][0]+(c[1][0]-c[0][0])*u+(c[3][0]-c[0][0])*v,c[0][1]+(c[1][1]-c[0][1])*u+(c[3][1]-c[0][1])*v)
                for x in range(16):
                    for y in range(16):
                        rgb=stone.getpixel((x,y));color=tuple(int(v*shade) for v in rgb[:3])+(255,)
                        d.polygon([point(x/16,y/16),point((x+1)/16,y/16),point((x+1)/16,(y+1)/16),point(x/16,(y+1)/16)],fill=color)
        d.text((12,12),'PRIM stone tower / native geometry preview',fill=(255,255,255,255));canvas.save(PRE/'tower_preview.png')

def main():
    files=build();preview(files)
    plan=[str(p.relative_to(ROOT)) for p in files];(PRE/'planned_files.json').write_text(json.dumps(plan,ensure_ascii=False,indent=2),encoding='utf8')
    if '--plan' in sys.argv:print('\n'.join(plan));return
    if '--install' not in sys.argv:print('Preview ready; production untouched.');return
    for p,value in files.items():
        if p.exists():
            b=BACK/p.relative_to(ROOT);b.parent.mkdir(parents=True,exist_ok=True)
            if not b.exists():shutil.copy2(p,b)
        p.parent.mkdir(parents=True,exist_ok=True)
        if isinstance(value,Image.Image):value.save(p)
        else:p.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    manifest={'files':plan,'original_1_0_sha1':hashlib.sha1((OLD/'minecraft-1.0-client.jar').read_bytes()).hexdigest(),'alpha_jar_sha1':hashlib.sha1((OLD/'minecraft-alpha-1.0.16.jar').read_bytes()).hexdigest(),'lava':'Actual yu/ss TextureFX bytecode,128-frame modern loop','cobble':'a1.0.16 terrain.png[0,1]','source_owner':'Mojang','vanilla_assets_overridden':False}
    (PRE/'manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2),encoding='utf8');print('Installed',len(files),'scoped resources; vanilla textures unchanged.')

if __name__=='__main__':main()
